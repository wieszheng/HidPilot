package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ApiException
import com.example.data.ApiLogEntry
import com.example.data.AppSlot
import com.example.data.CapabilitiesInfo
import com.example.data.ContentSegment
import com.example.data.CuckooApiClient
import com.example.data.DeviceConnectionState
import com.example.data.DeviceInfo
import com.example.data.DeviceVault
import com.example.data.DiscoveredDevice
import com.example.data.DisplayConfig
import com.example.data.IconItem
import com.example.data.LametricCatalogItem
import com.example.data.LametricRepository
import com.example.data.LametricStats
import com.example.data.LametricTypeFilter
import com.example.data.NciConverter
import com.example.data.NciRawFrame
import com.example.data.NotificationItem
import com.example.data.NotificationTemplate
import com.example.data.NotificationsState
import com.example.data.NsdDiscoveryManager
import com.example.data.ProvisioningWifiNetwork
import com.example.data.SavedDevice
import com.example.data.ThemePreset
import com.example.data.WeatherState
import com.example.data.WifiProvisioningManager
import com.example.data.WizardStep
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

data class WizardUiState(
    val step: WizardStep = WizardStep.W01_GUIDE,
    val nearbyHotspots: List<ProvisioningWifiNetwork> = emptyList(),
    val selectedHotspotSsid: String = "",
    val homeWifiList: List<ProvisioningWifiNetwork> = emptyList(),
    val selectedHomeSsid: String = "",
    val homeWifiPassword: String = "",
    val isBusy: Boolean = false,
    val statusText: String = "",
    val errorText: String? = null,
    val reconnectTimedOut: Boolean = false,
    val connectedHostname: String = "",
    val connectedIp: String = "",
    val connectedVersion: String = ""
)

data class LametricUiState(
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val ready: Boolean = false,
    val error: String? = null,
    val stats: LametricStats = LametricStats(),
    val query: String = "",
    val typeFilter: LametricTypeFilter = LametricTypeFilter.ALL,
    val page: Int = 1,
    val pageSize: Int = 30,
    val totalMatched: Int = 0,
    val totalPages: Int = 1,
    val items: List<LametricCatalogItem> = emptyList()
) {
    val hasMore: Boolean
        get() = ready && items.size < totalMatched && page < totalPages
}

data class CuckooUiState(
    val initialized: Boolean = false,
    val initialStartAtDiscovery: Boolean = true,
    val savedDevices: List<SavedDevice> = emptyList(),
    val activeDevice: SavedDevice? = null,
    val connectionState: DeviceConnectionState = DeviceConnectionState.DISCOVERING,
    val discoveredDevices: List<DiscoveredDevice> = emptyList(),
    val isDiscovering: Boolean = false,
    val discoveryError: String? = null,
    val capabilities: CapabilitiesInfo = CapabilitiesInfo(),
    val deviceInfo: DeviceInfo = DeviceInfo(),
    val displayConfig: DisplayConfig = DisplayConfig(),
    val screenPixels: List<Int> = List(256) { 0 },
    val screenUpdatedAtMillis: Long? = null,
    val screenStale: Boolean = false,
    val apps: List<AppSlot> = defaultSevenApps(),
    val icons: List<IconItem> = emptyList(),
    val notifications: NotificationsState = NotificationsState(),
    val weather: WeatherState = WeatherState(),
    val authTokenSetOnDevice: Boolean = false,
    val showAuthDialog: Boolean = false,
    val authRetryAction: (suspend () -> Unit)? = null,
    val activeContentSegment: ContentSegment = ContentSegment.NOTIFICATIONS,
    val isWriting: Boolean = false,
    val bannerError: String? = null,
    val toastMessage: String? = null,
    val logs: List<ApiLogEntry> = emptyList(),
    val wizard: WizardUiState = WizardUiState(),
    val lametric: LametricUiState = LametricUiState()
)

private fun defaultSevenApps(): List<AppSlot> = listOf(
    AppSlot("Time", "时钟 · 5 种格式", true, null, null, "clock", true),
    AppSlot("Date", "日期 + 星期条", true, null, null, "calendar", false),
    AppSlot("Cuckoo", "全屏动画图标", true, null, null, "boot", false),
    AppSlot("Counter", "按键计数器", true, null, null, "counter", false),
    AppSlot("Weather", "天气图标 + 温度", true, null, null, "weather_sun", false),
    AppSlot("Countdown", "目标时刻倒计时", true, null, null, "countdown", false),
    AppSlot("Wind", "风速 / 风向", true, null, null, "wind", false)
)

class CuckooViewModel(application: Application) : AndroidViewModel(application) {

    private val vault = DeviceVault(application)
    private val logsFlow = MutableStateFlow<List<ApiLogEntry>>(emptyList())
    private val apiClient = CuckooApiClient { entry ->
        logsFlow.update { (listOf(entry) + it).take(60) }
    }
    private val nsdDiscovery = NsdDiscoveryManager(application, apiClient)
    val wifiProvisioning = WifiProvisioningManager(application)
    private val lametricRepo = LametricRepository(application)
    private var lametricSearchJob: Job? = null

    val themePreset: StateFlow<ThemePreset> = vault.themePreset.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        ThemePreset.BREEZE
    )
    val darkAppearance: StateFlow<Boolean> = vault.darkAppearance.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        false
    )
    val opaqueCardsFallback: StateFlow<Boolean> = vault.opaqueCardsFallback.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        false
    )
    val templates: StateFlow<List<NotificationTemplate>> = vault.templates.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    private val _uiState = MutableStateFlow(CuckooUiState())
    val uiState: StateFlow<CuckooUiState> = _uiState.asStateFlow()

    private var screenPollJob: Job? = null
    private var notifPollJob: Job? = null
    private var wizardJob: Job? = null

    init {
        viewModelScope.launch {
            launch {
                logsFlow.collect { entries ->
                    _uiState.update { it.copy(logs = entries) }
                }
            }
            val saved = vault.savedDevices.first()
            val activeHost = vault.activeHostname.first()
            val active = saved.firstOrNull { it.hostname == activeHost } ?: saved.firstOrNull()
            _uiState.update {
                it.copy(
                    initialized = true,
                    initialStartAtDiscovery = false,
                    savedDevices = saved,
                    activeDevice = active,
                    displayConfig = active?.cachedDisplay ?: DisplayConfig(),
                    deviceInfo = active?.cachedDeviceInfo ?: DeviceInfo(
                        hostname = active?.hostname.orEmpty(),
                        ip = active?.lastIp.orEmpty(),
                        firmwareVersion = active?.firmwareVersion.orEmpty()
                    ),
                    connectionState = if (active == null) DeviceConnectionState.OFFLINE else DeviceConnectionState.DISCOVERING
                )
            }
            if (active != null) {
                connectAndSyncDevice(active)
            }

            vault.savedDevices.collect { updatedList ->
                val curHost = vault.activeHostname.first()
                val curActive = updatedList.firstOrNull { it.hostname == curHost } ?: updatedList.firstOrNull()
                _uiState.update { it.copy(savedDevices = updatedList, activeDevice = curActive) }
            }
        }
    }

    fun clearToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    fun showToast(msg: String) {
        _uiState.update { it.copy(toastMessage = msg) }
    }

    fun setContentSegment(seg: ContentSegment) {
        _uiState.update { it.copy(activeContentSegment = seg) }
    }

    fun setThemePreset(preset: ThemePreset) {
        viewModelScope.launch { vault.setThemePreset(preset) }
    }

    fun setDarkAppearance(enabled: Boolean) {
        viewModelScope.launch { vault.setDarkAppearance(enabled) }
    }

    fun setOpaqueCardsFallback(enabled: Boolean) {
        viewModelScope.launch { vault.setOpaqueCardsFallback(enabled) }
    }

    fun discoverDevices() {
        viewModelScope.launch {
            _uiState.update { it.copy(isDiscovering = true, discoveryError = null) }
            val list = nsdDiscovery.discoverDevices(timeoutMs = 4500L)
            _uiState.update {
                it.copy(
                    isDiscovering = false,
                    discoveredDevices = list,
                    discoveryError = if (list.isEmpty()) "未在局域网发现 NeoClock 设备" else null
                )
            }
        }
    }

    fun probeAndConnectManualHost(rawHost: String, onSuccess: () -> Unit) {
        val clean = rawHost.trim().removePrefix("http://").removePrefix("https://").trimEnd('/')
        if (clean.isBlank()) {
            showToast("请输入 IP 地址或 .local 主机名")
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isDiscovering = true, discoveryError = null) }
            try {
                val caps = apiClient.getCapabilities(clean, null)
                val ver = runCatching { apiClient.getVersion(clean, null) }.getOrDefault("0.1.0")
                val dev = runCatching { apiClient.getDevice(clean, null) }.getOrNull()
                val hostname = dev?.hostname?.ifBlank { clean } ?: clean
                val saved = SavedDevice(
                    hostname = hostname,
                    displayName = hostname,
                    lastIp = dev?.ip?.ifBlank { clean } ?: clean,
                    firmwareVersion = ver,
                    lastSeenAtMillis = System.currentTimeMillis(),
                    capabilities = caps,
                    cachedDeviceInfo = dev
                )
                vault.upsertDevice(saved)
                _uiState.update { it.copy(isDiscovering = false) }
                connectAndSyncDevice(saved)
                onSuccess()
            } catch (e: ApiException) {
                if (e.statusCode == 401) {
                    val saved = SavedDevice(
                        hostname = clean,
                        displayName = clean,
                        lastIp = clean,
                        firmwareVersion = "0.1.0",
                        lastSeenAtMillis = System.currentTimeMillis()
                    )
                    vault.upsertDevice(saved)
                    _uiState.update {
                        it.copy(
                            isDiscovering = false,
                            connectionState = DeviceConnectionState.UNAUTHORIZED_401,
                            showAuthDialog = true,
                            authRetryAction = { connectAndSyncDevice(saved) }
                        )
                    }
                    onSuccess()
                } else {
                    _uiState.update {
                        it.copy(isDiscovering = false, discoveryError = "探测失败：${e.message}")
                    }
                }
            }
        }
    }

    fun selectDiscoveredDevice(device: DiscoveredDevice, onConnected: () -> Unit) {
        viewModelScope.launch {
            val saved = SavedDevice(
                hostname = device.hostname,
                displayName = device.hostname,
                lastIp = device.ip,
                firmwareVersion = device.firmwareVersion,
                lastSeenAtMillis = System.currentTimeMillis()
            )
            vault.upsertDevice(saved)
            connectAndSyncDevice(saved)
            onConnected()
        }
    }

    fun selectSavedDevice(device: SavedDevice, onSelected: () -> Unit) {
        viewModelScope.launch {
            vault.setActiveHostname(device.hostname)
            connectAndSyncDevice(device)
            onSelected()
        }
    }

    fun removeSavedDevice(hostname: String) {
        viewModelScope.launch {
            vault.removeDevice(hostname)
            showToast("已从本机移除 $hostname")
        }
    }

    fun reconnectActiveDevice() {
        val active = _uiState.value.activeDevice ?: return
        viewModelScope.launch { connectAndSyncDevice(active) }
    }

    private suspend fun resolveHost(device: SavedDevice): String {
        return device.lastIp.ifBlank { "${device.hostname}.local" }
    }

    private suspend fun connectAndSyncDevice(device: SavedDevice) {
        _uiState.update {
            it.copy(
                connectionState = DeviceConnectionState.DISCOVERING,
                bannerError = null
            )
        }
        val token = vault.getToken(device.hostname)
        var host = resolveHost(device)

        val caps = try {
            apiClient.getCapabilities(host, token)
        } catch (e: ApiException) {
            if (e.statusCode == 401) {
                _uiState.update {
                    it.copy(
                        connectionState = DeviceConnectionState.UNAUTHORIZED_401,
                        showAuthDialog = true,
                        bannerError = "设备启用了 API 鉴权，请输入访问令牌 (401)",
                        authRetryAction = { connectAndSyncDevice(device) }
                    )
                }
                return
            }
            // Retry via mDNS discovery in case DHCP changed IP
            val discovered = nsdDiscovery.discoverDevices(3500L)
                .firstOrNull { it.hostname == device.hostname }
            if (discovered != null) {
                host = discovered.ip
                runCatching { apiClient.getCapabilities(host, token) }.getOrNull()
            } else {
                null
            }
        }

        if (caps == null) {
            _uiState.update {
                it.copy(
                    connectionState = DeviceConnectionState.OFFLINE,
                    screenStale = true,
                    bannerError = "设备不可达 · 展示上次快照"
                )
            }
            return
        }

        val ver = runCatching { apiClient.getVersion(host, token) }.getOrDefault(device.firmwareVersion)
        val devInfo = runCatching { apiClient.getDevice(host, token) }.getOrNull()
        val display = runCatching { apiClient.getDisplay(host, token) }.getOrNull()
        val apps = runCatching { apiClient.getApps(host, token) }.getOrNull()
        val icons = runCatching { apiClient.getIcons(host, token) }.getOrNull()
        val notifs = runCatching { apiClient.getNotifications(host, token) }.getOrNull()
        val weather = runCatching { apiClient.getWeather(host, token) }.getOrNull()
        val windIcons = runCatching { apiClient.getWindIcons(host, token) }.getOrNull()
        val authSet = runCatching { apiClient.getSystemAuthSet(host, token) }.getOrDefault(caps.authEnabled)

        val updatedSaved = device.copy(
            lastIp = devInfo?.ip?.ifBlank { host } ?: host,
            firmwareVersion = ver,
            lastSeenAtMillis = System.currentTimeMillis(),
            apiTokenSet = authSet,
            capabilities = caps,
            cachedDisplay = display ?: device.cachedDisplay,
            cachedApps = apps ?: device.cachedApps,
            cachedDeviceInfo = devInfo ?: device.cachedDeviceInfo
        )
        vault.upsertDevice(updatedSaved)

        _uiState.update { state ->
            state.copy(
                activeDevice = updatedSaved,
                connectionState = DeviceConnectionState.CONNECTED,
                capabilities = caps,
                deviceInfo = devInfo ?: state.deviceInfo,
                displayConfig = display ?: state.displayConfig,
                apps = apps ?: state.apps,
                icons = icons ?: state.icons,
                notifications = notifs ?: state.notifications,
                weather = (weather ?: state.weather).copy(
                    windIcons = windIcons ?: state.weather.windIcons
                ),
                authTokenSetOnDevice = authSet,
                screenStale = false,
                bannerError = null
            )
        }
        fetchScreenOnce()
    }

    // --- Polling control (PRD §4.6) ---

    fun setOverviewVisible(visible: Boolean) {
        screenPollJob?.cancel()
        if (!visible) return
        screenPollJob = viewModelScope.launch {
            var tick = 0
            while (isActive) {
                if (_uiState.value.connectionState == DeviceConnectionState.CONNECTED) {
                    fetchScreenOnce()
                    if (tick > 0 && tick % 10 == 0) {
                        refreshDisplayAndDeviceQuietly()
                    }
                }
                tick++
                delay(3000L)
            }
        }
    }

    fun setNotificationsVisible(visible: Boolean) {
        notifPollJob?.cancel()
        if (!visible) return
        notifPollJob = viewModelScope.launch {
            while (isActive) {
                if (_uiState.value.connectionState == DeviceConnectionState.CONNECTED) {
                    refreshNotificationsQuietly()
                }
                delay(5000L)
            }
        }
    }

    private suspend fun fetchScreenOnce() {
        val dev = _uiState.value.activeDevice ?: return
        val token = vault.getToken(dev.hostname)
        val host = resolveHost(dev)
        try {
            val pixels = apiClient.getScreen(host, token)
            _uiState.update {
                it.copy(
                    screenPixels = pixels,
                    screenUpdatedAtMillis = System.currentTimeMillis(),
                    screenStale = false
                )
            }
        } catch (e: ApiException) {
            if (e.statusCode == 401) {
                trigger401 { fetchScreenOnce() }
            } else {
                _uiState.update { it.copy(screenStale = true) }
            }
        }
    }

    private suspend fun refreshDisplayAndDeviceQuietly() {
        val dev = _uiState.value.activeDevice ?: return
        val token = vault.getToken(dev.hostname)
        val host = resolveHost(dev)
        runCatching { apiClient.getDisplay(host, token) }.getOrNull()?.let { d ->
            _uiState.update { it.copy(displayConfig = d) }
        }
        runCatching { apiClient.getDevice(host, token) }.getOrNull()?.let { info ->
            _uiState.update { it.copy(deviceInfo = info) }
        }
    }

    private suspend fun refreshNotificationsQuietly() {
        val dev = _uiState.value.activeDevice ?: return
        val token = vault.getToken(dev.hostname)
        val host = resolveHost(dev)
        runCatching { apiClient.getNotifications(host, token) }.getOrNull()?.let { n ->
            _uiState.update { it.copy(notifications = n) }
        }
    }

    // --- 401 Token Handling ---

    private fun trigger401(retry: suspend () -> Unit) {
        _uiState.update {
            it.copy(
                connectionState = DeviceConnectionState.UNAUTHORIZED_401,
                showAuthDialog = true,
                bannerError = "401 未授权：请输入访问令牌",
                authRetryAction = retry
            )
        }
    }

    fun dismissAuthDialog() {
        _uiState.update { it.copy(showAuthDialog = false, authRetryAction = null) }
    }

    fun submitAuthTokenAndRetry(tokenInput: String) {
        val dev = _uiState.value.activeDevice ?: return
        val clean = tokenInput.trim()
        if (clean.length !in 8..32) {
            showToast("令牌长度需为 8..32 个字符")
            return
        }
        viewModelScope.launch {
            vault.saveToken(dev.hostname, clean)
            val retry = _uiState.value.authRetryAction
            _uiState.update { it.copy(showAuthDialog = false, authRetryAction = null) }
            if (retry != null) {
                retry()
            } else {
                connectAndSyncDevice(dev)
            }
        }
    }

    fun clearLocalToken() {
        val dev = _uiState.value.activeDevice ?: return
        viewModelScope.launch {
            vault.saveToken(dev.hostname, null)
            showToast("已擦除本机存储的访问令牌（固件设置不受影响）")
        }
    }

    // --- Write helper with serialized read-back ---

    private fun runDeviceWrite(
        block: suspend (host: String, token: String?) -> Unit,
        onError: ((ApiException) -> Unit)? = null
    ) {
        val dev = _uiState.value.activeDevice
        if (dev == null || _uiState.value.connectionState != DeviceConnectionState.CONNECTED) {
            showToast("当前设备未在线，无法执行写操作")
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isWriting = true, bannerError = null) }
            val token = vault.getToken(dev.hostname)
            val host = resolveHost(dev)
            try {
                block(host, token)
                _uiState.update { it.copy(isWriting = false) }
            } catch (e: ApiException) {
                _uiState.update { it.copy(isWriting = false) }
                if (e.statusCode == 401) {
                    trigger401 { block(host, vault.getToken(dev.hostname)) }
                } else {
                    onError?.invoke(e) ?: showToast(e.message)
                }
            }
        }
    }

    // --- S02 & S03 Display actions ---

    fun togglePower(powerOn: Boolean) {
        runDeviceWrite(
            block = { host, token ->
                apiClient.patchDisplay(host, token, mapOf("power" to powerOn))
                val updated = apiClient.getDisplay(host, token)
                _uiState.update { it.copy(displayConfig = updated) }
                fetchScreenOnce()
            }
        )
    }

    fun commitBrightness(brightness: Int) {
        val clamped = brightness.coerceIn(0, 255)
        runDeviceWrite(
            block = { host, token ->
                apiClient.patchDisplay(host, token, mapOf("brightness" to clamped))
                val updated = apiClient.getDisplay(host, token)
                _uiState.update { it.copy(displayConfig = updated) }
                fetchScreenOnce()
            }
        )
    }

    fun patchDisplayFields(dirtyFields: Map<String, Any?>, onComplete: (Boolean, String?) -> Unit) {
        if (dirtyFields.isEmpty()) {
            onComplete(true, null)
            return
        }
        runDeviceWrite(
            block = { host, token ->
                apiClient.patchDisplay(host, token, dirtyFields)
                val updated = apiClient.getDisplay(host, token)
                _uiState.update { it.copy(displayConfig = updated, toastMessage = "已保存并回读确认") }
                onComplete(true, null)
            },
            onError = { err ->
                val detail = if (err.field != null) {
                    "${err.field}: ${err.message}（部分字段可能已生效）"
                } else {
                    "${err.message}（部分字段可能已生效）"
                }
                _uiState.update { it.copy(bannerError = detail) }
                onComplete(false, detail)
            }
        )
    }

    fun switchAppNext() {
        runDeviceWrite(block = { host, token ->
            apiClient.postNextApp(host, token)
            val apps = apiClient.getApps(host, token)
            _uiState.update { it.copy(apps = apps, toastMessage = "已切到下一个应用") }
            fetchScreenOnce()
        })
    }

    fun switchAppPrevious() {
        runDeviceWrite(block = { host, token ->
            apiClient.postPreviousApp(host, token)
            val apps = apiClient.getApps(host, token)
            _uiState.update { it.copy(apps = apps, toastMessage = "已切到上一个应用") }
            fetchScreenOnce()
        })
    }

    // --- S04 & S05 App management ---

    fun setAppEnabled(name: String, enabled: Boolean) {
        val current = _uiState.value.apps
        if (!enabled && current.count { it.enabled } <= 1) {
            showToast("至少保留 1 个启用应用")
            return
        }
        runDeviceWrite(block = { host, token ->
            apiClient.putAppEnabled(host, token, name, enabled)
            val apps = apiClient.getApps(host, token)
            _uiState.update { it.copy(apps = apps) }
        })
    }

    fun saveAppOrderAndEnabled(orderedApps: List<AppSlot>) {
        if (orderedApps.none { it.enabled }) {
            showToast("至少保留 1 个启用应用")
            return
        }
        val order = orderedApps.map { it.name }
        val disabled = orderedApps.filterNot { it.enabled }.map { it.name }
        runDeviceWrite(block = { host, token ->
            apiClient.putAppsOrder(host, token, order, disabled)
            val apps = apiClient.getApps(host, token)
            _uiState.update { it.copy(apps = apps, toastMessage = "已保存应用顺序与开关") }
        })
    }

    fun activateAppNow(name: String) {
        runDeviceWrite(block = { host, token ->
            apiClient.putActiveApp(host, token, name)
            val apps = apiClient.getApps(host, token)
            _uiState.update { it.copy(apps = apps, toastMessage = "已切换显示：$name") }
        })
    }

    fun saveAppDetail(
        name: String,
        durationMs: Int?,
        iconName: String?,
        settings: Map<String, Any?>,
        displayFields: Map<String, Any?> = emptyMap(),
        onErrorMsg: (String?) -> Unit
    ) {
        runDeviceWrite(
            block = { host, token ->
                if (displayFields.isNotEmpty()) {
                    apiClient.patchDisplay(host, token, displayFields)
                }
                apiClient.putAppDuration(host, token, name, durationMs)
                apiClient.putAppIcon(host, token, name, iconName)
                if (settings.isNotEmpty()) {
                    apiClient.patchAppSettings(host, token, name, settings)
                }
                val updatedDisplay = if (displayFields.isNotEmpty()) {
                    apiClient.getDisplay(host, token)
                } else {
                    null
                }
                val apps = apiClient.getApps(host, token)
                _uiState.update {
                    it.copy(
                        displayConfig = updatedDisplay ?: it.displayConfig,
                        apps = apps,
                        toastMessage = "已保存 $name 设置"
                    )
                }
                onErrorMsg(null)
            },
            onError = { err ->
                val msg = if (err.statusCode == 404) {
                    "图标不存在，请先在图标库上传 (${err.message})"
                } else {
                    err.message
                }
                onErrorMsg(msg)
            }
        )
    }

    fun saveWindIcons(icons: Map<String, String?>) {
        runDeviceWrite(block = { host, token ->
            apiClient.putWindIcons(host, token, icons)
            val updated = apiClient.getWindIcons(host, token)
            _uiState.update {
                it.copy(
                    weather = it.weather.copy(windIcons = updated),
                    toastMessage = "已保存风向图标绑定"
                )
            }
        })
    }

    // --- S06 Notifications ---

    fun sendNotification(
        text: String,
        name: String,
        durationMs: Int,
        hold: Boolean,
        priority: String,
        colorHex: String?,
        saveTemplate: Boolean = false
    ) {
        if (text.toByteArray(Charsets.UTF_8).size !in 1..160) {
            showToast("通知文字长度需为 1..160 字节")
            return
        }
        runDeviceWrite(
            block = { host, token ->
                apiClient.postNotification(
                    host,
                    token,
                    NotificationItem(
                        name = name,
                        text = text,
                        durationMs = durationMs,
                        hold = hold,
                        priority = priority,
                        textColor = colorHex
                    )
                )
                if (saveTemplate) {
                    vault.addTemplate(
                        NotificationTemplate(
                            text = text,
                            name = name.ifBlank { text.take(8) },
                            durationMs = durationMs,
                            hold = hold,
                            priority = priority,
                            colorHex = colorHex
                        )
                    )
                }
                val notifs = apiClient.getNotifications(host, token)
                _uiState.update { it.copy(notifications = notifs, toastMessage = "通知已发送并回读队列") }
            },
            onError = { err ->
                if (err.statusCode == 409) {
                    showToast("队列已满（6 条），请先清空或等待播完")
                } else {
                    showToast(err.message)
                }
            }
        )
    }

    fun closeActiveNotification() {
        runDeviceWrite(block = { host, token ->
            apiClient.deleteActiveNotification(host, token)
            val notifs = apiClient.getNotifications(host, token)
            _uiState.update { it.copy(notifications = notifs, toastMessage = "已关闭当前通知") }
        })
    }

    fun clearNotificationQueue(name: String? = null) {
        runDeviceWrite(block = { host, token ->
            apiClient.deleteNotificationQueue(host, token, name)
            val notifs = apiClient.getNotifications(host, token)
            _uiState.update {
                it.copy(
                    notifications = notifs,
                    toastMessage = if (name.isNullOrBlank()) "已清空待播队列" else "已删除通知 $name"
                )
            }
        })
    }

    // --- S07 Icons ---

    fun findIconReferences(iconName: String): List<String> {
        val refs = mutableListOf<String>()
        _uiState.value.apps.forEach { app ->
            if (app.icon == iconName) refs += "应用 ${app.name}"
        }
        _uiState.value.weather.weatherIcons.forEach { (k, v) ->
            if (v == iconName) refs += "Weather.$k"
        }
        _uiState.value.weather.windIcons.forEach { (k, v) ->
            if (v == iconName) refs += "Wind.$k"
        }
        if (iconName == "boot") refs += "开机动画 (删除后恢复内置)"
        return refs
    }

    fun uploadIcon(name: String, bytes: ByteArray) {
        val cleanName = name.trim()
        if (cleanName.isBlank() || cleanName.length > 31) {
            showToast("图标名称需为 1..31 个字符")
            return
        }
        if (bytes.size > 32 * 1024) {
            showToast("图标文件超出 32 KB 上限")
            return
        }
        if (bytes.size < 4 || String(bytes.copyOfRange(0, 4), Charsets.US_ASCII) != "NCI2") {
            showToast("校验失败：非有效 NCI2 格式文件头")
            return
        }
        runDeviceWrite(block = { host, token ->
            apiClient.putIconBytes(host, token, cleanName, bytes)
            val icons = apiClient.getIcons(host, token)
            _uiState.update { it.copy(icons = icons, toastMessage = "图标 $cleanName 已上传") }
        })
    }

    fun deleteIcon(name: String) {
        runDeviceWrite(block = { host, token ->
            apiClient.deleteIcon(host, token, name)
            val icons = apiClient.getIcons(host, token)
            val apps = apiClient.getApps(host, token)
            val weather = apiClient.getWeather(host, token)
            _uiState.update {
                it.copy(
                    icons = icons,
                    apps = apps,
                    weather = weather,
                    toastMessage = "已删除图标 $name"
                )
            }
        })
    }

    // --- S07.5 LaMetric Cloud Icon Library ---

    fun ensureLametricLoaded(forceRefresh: Boolean = false) {
        val current = _uiState.value.lametric
        if (!forceRefresh && current.ready && current.items.isNotEmpty()) return
        searchLametricIcons(
            query = current.query,
            typeFilter = current.typeFilter,
            page = 1,
            forceRefresh = forceRefresh,
            append = false
        )
    }

    fun loadMoreLametricIcons() {
        val current = _uiState.value.lametric
        if (!current.hasMore || current.isLoading || current.isLoadingMore) return
        searchLametricIcons(
            query = current.query,
            typeFilter = current.typeFilter,
            page = current.page + 1,
            forceRefresh = false,
            append = true
        )
    }

    fun searchLametricIcons(
        query: String = _uiState.value.lametric.query,
        typeFilter: LametricTypeFilter = _uiState.value.lametric.typeFilter,
        page: Int = 1,
        forceRefresh: Boolean = false,
        append: Boolean = false
    ) {
        lametricSearchJob?.cancel()
        val isAppend = append && page > 1 && !forceRefresh
        _uiState.update {
            val prev = it.lametric
            it.copy(
                lametric = prev.copy(
                    query = query,
                    typeFilter = typeFilter,
                    page = if (isAppend) prev.page else page,
                    isLoading = if (isAppend) false else (!prev.ready || forceRefresh),
                    isLoadingMore = isAppend,
                    error = null
                )
            )
        }
        lametricSearchJob = viewModelScope.launch {
            if (!isAppend && query.isNotBlank() && _uiState.value.lametric.ready) {
                delay(140L)
            }
            try {
                if (forceRefresh) {
                    lametricRepo.ensureLoaded(forceRefresh = true)
                }
                val result = lametricRepo.search(
                    query = query,
                    typeFilter = typeFilter,
                    page = page,
                    pageSize = _uiState.value.lametric.pageSize
                )
                _uiState.update {
                    val prev = it.lametric
                    val mergedItems = if (isAppend && prev.query == query && prev.typeFilter == typeFilter) {
                        val seenIds = HashSet<Int>(prev.items.size + result.items.size)
                        val combined = ArrayList<LametricCatalogItem>(prev.items.size + result.items.size)
                        for (item in prev.items) {
                            if (seenIds.add(item.id)) combined += item
                        }
                        for (item in result.items) {
                            if (seenIds.add(item.id)) combined += item
                        }
                        combined
                    } else {
                        result.items
                    }
                    it.copy(
                        lametric = prev.copy(
                            isLoading = false,
                            isLoadingMore = false,
                            ready = result.stats.ready,
                            error = null,
                            stats = result.stats,
                            page = result.page,
                            totalMatched = result.total,
                            totalPages = result.totalPages,
                            items = mergedItems
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        lametric = it.lametric.copy(
                            isLoading = false,
                            isLoadingMore = false,
                            error = e.message ?: "无法加载像素图标目录"
                        )
                    )
                }
            }
        }
    }

    suspend fun loadLametricPreviewFrames(
        id: Int,
        width: Int = 8,
        height: Int = 8
    ): List<NciRawFrame>? {
        return runCatching {
            lametricRepo.getDecodedFrames(id, width = width, height = height)
        }.getOrNull()
    }

    fun uploadLametricIcon(
        id: Int,
        targetName: String,
        width: Int = 8,
        height: Int = 8,
        overrideFrameMs: Int = 0,
        onUploaded: ((String) -> Unit)? = null
    ) {
        val cleanName = targetName.trim().replace(Regex("[^A-Za-z0-9_-]"), "_").take(31)
        if (cleanName.isBlank()) {
            showToast("图标名称需为 1..31 位字母、数字、下划线或短横线")
            return
        }
        runDeviceWrite(block = { host, token ->
            val frames = lametricRepo.getDecodedFrames(id, width = width, height = height)
                ?: throw ApiException(-1, "notFound", "未能读取内置 #$id 图标数据")
            val built = NciConverter.buildNci2(
                frames = frames,
                width = width,
                height = height,
                overrideFrameMs = overrideFrameMs
            )
            if (built.bytes.size > NciConverter.MAX_NCI_BYTES) {
                throw ApiException(413, "tooLarge", "转换后的 .nci 超出 32 KB 上限")
            }
            apiClient.putIconBytes(host, token, cleanName, built.bytes)
            val icons = apiClient.getIcons(host, token)
            _uiState.update {
                it.copy(
                    icons = icons,
                    toastMessage = "已转换并上传图标 #$id → $cleanName (${built.frameCount} 帧, ${built.bytes.size} B)"
                )
            }
            onUploaded?.invoke(cleanName)
        })
    }

    // --- S08 Weather ---

    fun saveWeatherConfig(lat: Double, lon: Double, autoUpdate: Boolean, intervalMin: Int) {
        if (intervalMin !in 1..180) {
            showToast("更新周期需在 1..180 分钟之间")
            return
        }
        runDeviceWrite(block = { host, token ->
            apiClient.putWeatherConfig(host, token, lat, lon, autoUpdate, intervalMin)
            val weather = apiClient.getWeather(host, token)
            _uiState.update { it.copy(weather = weather, toastMessage = "已保存天气数据源配置") }
        })
    }

    fun pushManualWeather(temp: Double?, code: Int?, text: String?) {
        if (text != null && text.toByteArray(Charsets.UTF_8).size > 48) {
            showToast("自定义文字不能超过 48 字节")
            return
        }
        runDeviceWrite(block = { host, token ->
            apiClient.putWeatherData(host, token, temp, code, text)
            val weather = apiClient.getWeather(host, token)
            _uiState.update { it.copy(weather = weather, toastMessage = "已手动推送天气数据") }
        })
    }

    fun refreshWeatherAsync() {
        runDeviceWrite(block = { host, token ->
            apiClient.postWeatherRefresh(host, token)
            _uiState.update { it.copy(toastMessage = "请求已发出，稍后自动更新结果") }
            delay(2500L)
            val weather = apiClient.getWeather(host, token)
            _uiState.update { it.copy(weather = weather) }
        })
    }

    fun saveWeatherIcons(icons: Map<String, String?>) {
        runDeviceWrite(
            block = { host, token ->
                apiClient.putWeatherIcons(host, token, icons)
                val weather = apiClient.getWeather(host, token)
                _uiState.update { it.copy(weather = weather, toastMessage = "已保存天气图标绑定") }
            },
            onError = { err ->
                showToast("${err.message}（逐项生效，部分项可能已保存）")
            }
        )
    }

    // --- S09 System, Auth, Restart, OTA, Snapshot ---

    fun saveAuthSettings(enabled: Boolean, newToken: String) {
        if (enabled && newToken.length !in 8..32) {
            showToast("开启鉴权需要输入 8..32 字符令牌")
            return
        }
        val dev = _uiState.value.activeDevice ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isWriting = true) }
            val currentToken = vault.getToken(dev.hostname)
            val host = resolveHost(dev)
            try {
                apiClient.putSystemAuth(host, currentToken, enabled, newToken.ifBlank { null })
                if (enabled) {
                    vault.saveToken(dev.hostname, newToken)
                }
                _uiState.update {
                    it.copy(
                        isWriting = false,
                        authTokenSetOnDevice = enabled,
                        toastMessage = if (enabled) "已开启 API 鉴权并保存新令牌" else "已关闭 API 鉴权"
                    )
                }
            } catch (e: ApiException) {
                _uiState.update { it.copy(isWriting = false) }
                showToast(e.message)
            }
        }
    }

    fun triggerDeviceRestart(onEnterRebootWait: () -> Unit) {
        val dev = _uiState.value.activeDevice ?: return
        viewModelScope.launch {
            val host = resolveHost(dev)
            runCatching { apiClient.restartDevice(host) }
            startRebootReconnectFlow(expectedHostname = dev.hostname)
            onEnterRebootWait()
        }
    }

    fun uploadOtaFirmware(bytes: ByteArray, onEnterRebootWait: () -> Unit) {
        val dev = _uiState.value.activeDevice ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isWriting = true) }
            val token = vault.getToken(dev.hostname)
            val host = resolveHost(dev)
            try {
                apiClient.uploadFirmware(host, token, bytes)
                _uiState.update { it.copy(isWriting = false, toastMessage = "固件上传成功，设备正在重启") }
                startRebootReconnectFlow(expectedHostname = dev.hostname)
                onEnterRebootWait()
            } catch (e: ApiException) {
                _uiState.update { it.copy(isWriting = false) }
                if (e.code == "wrongImage" || e.statusCode == 400) {
                    showToast("固件校验失败 (400 wrongImage)：请选择正确的 NeoClock 固件镜像")
                } else {
                    showToast(e.message)
                }
            }
        }
    }

    fun buildSnapshotJson(): String {
        val s = _uiState.value
        val root = JSONObject().apply {
            put("schema", "cuckoo_snapshot_v1")
            put("exportedAtMillis", System.currentTimeMillis())
            put("firmwareVersion", s.deviceInfo.firmwareVersion.ifBlank { s.activeDevice?.firmwareVersion ?: "0.1.0" })
            put("hostname", s.activeDevice?.hostname ?: "")
            put("display", JSONObject().apply {
                put("brightness", s.displayConfig.brightness)
                put("power", s.displayConfig.power)
                put("timeFormat", s.displayConfig.timeFormat)
                put("dateFormat", s.displayConfig.dateFormat)
                put("showWeekday", s.displayConfig.showWeekday)
                put("appDurationMs", s.displayConfig.appDurationMs)
                put("transition", s.displayConfig.transition)
                put("transitionMs", s.displayConfig.transitionMs)
                put("nightMode", s.displayConfig.nightMode)
                put("nightBrightness", s.displayConfig.nightBrightness)
                put("nightStartHour", s.displayConfig.nightStartHour)
                put("nightEndHour", s.displayConfig.nightEndHour)
                put("gamma", s.displayConfig.gamma.toDouble())
            })
            val appsArr = JSONArray()
            s.apps.forEach { a ->
                appsArr.put(JSONObject().apply {
                    put("name", a.name)
                    put("enabled", a.enabled)
                    put("durationMs", a.durationMs ?: JSONObject.NULL)
                    put("icon", a.icon ?: JSONObject.NULL)
                })
            }
            put("apps", appsArr)
            put("weather", JSONObject().apply {
                put("lat", s.weather.lat)
                put("lon", s.weather.lon)
                put("autoUpdate", s.weather.autoUpdate)
                put("intervalMin", s.weather.intervalMin)
            })
        }
        return root.toString(2)
    }

    fun restoreSnapshotJson(rawJson: String) {
        runDeviceWrite(block = { host, token ->
            val root = JSONObject(rawJson)
            // Strict restore order per FR-H06: 图标检查 -> 绑定 -> 轮换 -> 逐应用设置
            val availableIcons = apiClient.getIcons(host, token).map { it.name }.toSet()
            val appsArr = root.optJSONArray("apps") ?: JSONArray()
            val order = mutableListOf<String>()
            val disabled = mutableListOf<String>()

            for (i in 0 until appsArr.length()) {
                val a = appsArr.getJSONObject(i)
                val name = a.getString("name")
                order += name
                if (!a.optBoolean("enabled", true)) disabled += name
                val icon = a.optString("icon").takeIf { it.isNotBlank() && it != "null" }
                if (icon != null && icon in availableIcons) {
                    apiClient.putAppIcon(host, token, name, icon)
                }
            }
            if (order.isNotEmpty() && disabled.size < order.size) {
                apiClient.putAppsOrder(host, token, order, disabled)
            }
            root.optJSONObject("display")?.let { d ->
                val map = buildMap<String, Any?> {
                    put("brightness", d.optInt("brightness", 64))
                    put("power", d.optBoolean("power", true))
                    put("timeFormat", d.optString("timeFormat", "HH:mm"))
                    put("dateFormat", d.optString("dateFormat", "MM-DD"))
                    put("showWeekday", d.optBoolean("showWeekday", true))
                    put("appDurationMs", d.optInt("appDurationMs", 7000))
                    put("transition", d.optString("transition", "slide"))
                    put("transitionMs", d.optInt("transitionMs", 450))
                    put("nightMode", d.optBoolean("nightMode", false))
                    put("nightBrightness", d.optInt("nightBrightness", 8))
                }
                apiClient.patchDisplay(host, token, map)
            }
            root.optJSONObject("weather")?.let { w ->
                apiClient.putWeatherConfig(
                    host,
                    token,
                    w.optDouble("lat", 0.0),
                    w.optDouble("lon", 0.0),
                    w.optBoolean("autoUpdate", false),
                    w.optInt("intervalMin", 10)
                )
            }
            val active = _uiState.value.activeDevice
            if (active != null) connectAndSyncDevice(active)
            showToast("快照已按 图标→绑定→轮换→设置 顺序还原")
        })
    }

    // --- W01 ~ W05 Provisioning Wizard ---

    fun startProvisioningWizard() {
        wizardJob?.cancel()
        wifiProvisioning.releaseBoundNetwork()
        _uiState.update {
            it.copy(
                wizard = WizardUiState(step = WizardStep.W01_GUIDE)
            )
        }
    }

    fun canWizardStepBack(): Boolean {
        val step = _uiState.value.wizard.step
        return step == WizardStep.W01_GUIDE ||
            step == WizardStep.W02_HOTSPOT ||
            step == WizardStep.W03_WIFI_SELECT
    }

    fun wizardStepBack(): Boolean {
        val step = _uiState.value.wizard.step
        return when (step) {
            WizardStep.W01_GUIDE -> true // allow exiting wizard back to caller
            WizardStep.W02_HOTSPOT -> {
                _uiState.update { it.copy(wizard = it.wizard.copy(step = WizardStep.W01_GUIDE, errorText = null)) }
                false
            }
            WizardStep.W03_WIFI_SELECT -> {
                wifiProvisioning.releaseBoundNetwork()
                _uiState.update { it.copy(wizard = it.wizard.copy(step = WizardStep.W02_HOTSPOT, errorText = null)) }
                false
            }
            WizardStep.W04_REBOOTING, WizardStep.W05_DONE -> false // W03 之后禁止回退到 W02
        }
    }

    fun scanHotspotsAndMoveToW02() {
        val spots = wifiProvisioning.scanNearbyNeoClockHotspots()
        _uiState.update {
            it.copy(
                wizard = it.wizard.copy(
                    step = WizardStep.W02_HOTSPOT,
                    nearbyHotspots = spots,
                    selectedHotspotSsid = spots.firstOrNull()?.ssid.orEmpty(),
                    errorText = if (spots.isEmpty()) "未扫描到 NeoClock_xxxxxx 热点，可确认设备显示 SETUP 后重试或手动输入热点名称" else null
                )
            )
        }
    }

    fun refreshHotspotsInW02() {
        val spots = wifiProvisioning.scanNearbyNeoClockHotspots()
        _uiState.update {
            it.copy(
                wizard = it.wizard.copy(
                    nearbyHotspots = spots,
                    selectedHotspotSsid = spots.firstOrNull()?.ssid ?: it.wizard.selectedHotspotSsid,
                    errorText = if (spots.isEmpty()) "暂未扫描到 NeoClock_ 热点" else null
                )
            )
        }
    }

    fun updateSelectedHotspotSsid(ssid: String) {
        _uiState.update { it.copy(wizard = it.wizard.copy(selectedHotspotSsid = ssid)) }
    }

    fun connectHotspotAndScanHomeWifi(hotspotSsid: String) {
        val ssid = hotspotSsid.trim()
        if (ssid.isBlank()) {
            _uiState.update { it.copy(wizard = it.wizard.copy(errorText = "请先选择或输入设备热点 SSID")) }
            return
        }
        wizardJob?.cancel()
        wizardJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    wizard = it.wizard.copy(
                        isBusy = true,
                        statusText = "正在连接 $ssid 并绑定局域网请求…",
                        errorText = null
                    )
                )
            }
            val network = wifiProvisioning.connectToSoftAp(ssid)
            val socketFactory = network?.socketFactory
            val scanned = runCatching {
                apiClient.scanApWifi("192.168.4.1", socketFactory)
            }.getOrElse { err ->
                _uiState.update {
                    it.copy(
                        wizard = it.wizard.copy(
                            isBusy = false,
                            errorText = if (network == null) {
                                "未能连接到设备热点 $ssid，请在系统弹窗确认连接后重试"
                            } else {
                                "读取附近 WiFi 失败：${err.message}"
                            }
                        )
                    )
                }
                return@launch
            }
            _uiState.update {
                it.copy(
                    wizard = it.wizard.copy(
                        step = WizardStep.W03_WIFI_SELECT,
                        isBusy = false,
                        homeWifiList = scanned,
                        selectedHomeSsid = scanned.firstOrNull()?.ssid.orEmpty(),
                        errorText = null
                    )
                )
            }
        }
    }

    fun updateHomeWifiInput(ssid: String, password: String) {
        _uiState.update {
            it.copy(wizard = it.wizard.copy(selectedHomeSsid = ssid, homeWifiPassword = password))
        }
    }

    fun submitHomeWifiAndStartRebootWait() {
        val w = _uiState.value.wizard
        val ssid = w.selectedHomeSsid.trim()
        if (ssid.isBlank()) {
            _uiState.update { it.copy(wizard = it.wizard.copy(errorText = "家庭 WiFi 名称不能为空")) }
            return
        }
        wizardJob?.cancel()
        wizardJob = viewModelScope.launch {
            _uiState.update {
                it.copy(wizard = it.wizard.copy(isBusy = true, errorText = null, statusText = "正在写入 WiFi 凭据…"))
            }
            val sf = wifiProvisioning.currentBoundNetwork()?.socketFactory
            try {
                apiClient.connectApWifi("192.168.4.1", ssid, w.homeWifiPassword, sf)
            } catch (e: ApiException) {
                _uiState.update {
                    it.copy(wizard = it.wizard.copy(isBusy = false, errorText = "写入凭据失败：${e.message}"))
                }
                return@launch
            }
            val expectedHost = w.selectedHotspotSsid.ifBlank { null }
            startRebootReconnectFlow(expectedHostname = expectedHost)
        }
    }

    fun startRebootReconnectFlow(expectedHostname: String?) {
        wizardJob?.cancel()
        wifiProvisioning.releaseBoundNetwork()
        _uiState.update {
            it.copy(
                connectionState = DeviceConnectionState.RECONNECTING,
                wizard = it.wizard.copy(
                    step = WizardStep.W04_REBOOTING,
                    isBusy = true,
                    reconnectTimedOut = false,
                    errorText = null,
                    statusText = "配置已保存，设备正在重启（不轮询 /status）…"
                )
            )
        }

        wizardJob = viewModelScope.launch {
            delay(3000L)
            val deadline = System.currentTimeMillis() + 60_000L
            while (System.currentTimeMillis() < deadline && isActive) {
                val found = nsdDiscovery.discoverDevices(2500L)
                val target = if (!expectedHostname.isNullOrBlank()) {
                    found.firstOrNull { it.hostname.equals(expectedHostname, ignoreCase = true) }
                        ?: found.firstOrNull()
                } else {
                    found.firstOrNull()
                }
                if (target != null) {
                    val saved = SavedDevice(
                        hostname = target.hostname,
                        displayName = target.hostname,
                        lastIp = target.ip,
                        firmwareVersion = target.firmwareVersion,
                        lastSeenAtMillis = System.currentTimeMillis()
                    )
                    vault.upsertDevice(saved)
                    _uiState.update {
                        it.copy(
                            wizard = it.wizard.copy(
                                step = WizardStep.W05_DONE,
                                isBusy = false,
                                reconnectTimedOut = false,
                                connectedHostname = target.hostname,
                                connectedIp = target.ip,
                                connectedVersion = target.firmwareVersion
                            )
                        )
                    }
                    connectAndSyncDevice(saved)
                    return@launch
                }
                delay(3000L)
            }

            _uiState.update {
                it.copy(
                    wizard = it.wizard.copy(
                        isBusy = false,
                        reconnectTimedOut = true,
                        errorText = "60 秒内未在家庭 WiFi 发现设备"
                    )
                )
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        screenPollJob?.cancel()
        notifPollJob?.cancel()
        wizardJob?.cancel()
        wifiProvisioning.releaseBoundNetwork()
    }
}
