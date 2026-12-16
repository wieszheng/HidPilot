package com.example.data

enum class DeviceConnectionState(val label: String) {
    DISCOVERING("发现中"),
    CONNECTED("在线"),
    OFFLINE("离线缓存"),
    RECONNECTING("重启重连中"),
    PROVISIONING("配网中"),
    UNAUTHORIZED_401("需要访问令牌")
}

data class CapabilitiesInfo(
    val transitions: List<String> = listOf("slide", "wave", "fade"),
    val maxIcons: Int = 32,
    val authEnabled: Boolean = false,
    val timeFormats: List<String> = listOf("HH:mm", "HH:mm:ss", "h:mmA", "h:mm", "HH mm", "24h", "12h"),
    val dateFormats: List<String> = listOf("MM-DD", "DD.MM", "MM/DD", "YYYY-MM-DD"),
)

data class DeviceInfo(
    val id: String = "",
    val hostname: String = "",
    val ip: String = "",
    val apIp: String = "192.168.4.1",
    val rssi: Int = 0,
    val uptimeSec: Long = 0L,
    val freeHeap: Long = 0L,
    val ntpTz: String = "",
    val ntpServer: String = "",
    val firmwareVersion: String = ""
)

data class DisplayConfig(
    val brightness: Int = 64,
    val actualBrightness: Int = 64,
    val power: Boolean = true,
    val timeFormat: String = "HH:mm",
    val dateFormat: String = "MM-DD",
    val showWeekday: Boolean = true,
    val textColor: String? = null,
    val appDurationMs: Int = 7000,
    val transition: String = "slide",
    val transitionDir: String = "left",
    val transitionMs: Int = 450,
    val nightMode: Boolean = false,
    val nightBrightness: Int = 8,
    val nightStartHour: Int = 23,
    val nightEndHour: Int = 7,
    val autoBrightness: Boolean = false,
    val ldrRaw: Int = 0,
    val ldrAdcDark: Int = 200,
    val ldrAdcBright: Int = 3400,
    val ldrGamma: Float = 2.2f,
    val ldrSmoothingMs: Int = 800,
    val gamma: Float = 2.2f,
)

data class AppSlot(
    val name: String,
    val description: String = "",
    val enabled: Boolean = true,
    val durationMs: Int? = null,
    val icon: String? = null,
    val defaultIcon: String? = null,
    val isActive: Boolean = false,
    val settings: Map<String, String?> = emptyMap()
)

data class IconItem(
    val name: String,
    val builtin: Boolean = false,
    val width: Int = 8,
    val height: Int = 8,
    val frames: Int = 1,
    val frameMs: Int = 100,
    val vartime: Boolean = false,
    val format: String = "NCI2"
)

data class NotificationItem(
    val id: String = "",
    val name: String = "",
    val text: String = "",
    val durationMs: Int = 5000,
    val hold: Boolean = false,
    val priority: String = "normal",
    val ageMs: Long = 0L,
    val ttlMs: Long = 0L,
    val textColor: String? = null
)

data class NotificationsState(
    val active: NotificationItem? = null,
    val queue: List<NotificationItem> = emptyList(),
    val maxQueueSize: Int = 6
)

data class WeatherState(
    val temp: Double? = null,
    val code: Int? = null,
    val text: String? = null,
    val windSpeed: Double? = null,
    val windGust: Double? = null,
    val windDeg: Int? = null,
    val source: String = "none",
    val updatedAgoSec: Long? = null,
    val lastFetchOk: Boolean? = null,
    val lastError: String? = null,
    val lat: Double = 0.0,
    val lon: Double = 0.0,
    val autoUpdate: Boolean = false,
    val intervalMin: Int = 10,
    val windUnit: String = "ms",
    val weatherIcons: Map<String, String?> = emptyMap(),
    val windIcons: Map<String, String?> = emptyMap()
)

data class DiscoveredDevice(
    val hostname: String,
    val ip: String,
    val firmwareVersion: String,
    val port: Int = 80,
    val rssi: Int? = null
)

data class SavedDevice(
    val hostname: String,
    val displayName: String,
    val lastIp: String,
    val firmwareVersion: String,
    val lastSeenAtMillis: Long,
    val apiTokenSet: Boolean = false,
    val capabilities: CapabilitiesInfo = CapabilitiesInfo(),
    val cachedDisplay: DisplayConfig? = null,
    val cachedApps: List<AppSlot> = emptyList(),
    val cachedDeviceInfo: DeviceInfo? = null
)

data class NotificationTemplate(
    val id: Long = 0,
    val text: String,
    val name: String,
    val durationMs: Int = 5000,
    val hold: Boolean = false,
    val priority: String = "normal",
    val colorHex: String? = null
)

data class ApiLogEntry(
    val timestampMillis: Long,
    val method: String,
    val path: String,
    val statusCode: Int,
    val message: String
)

data class ProvisioningWifiNetwork(
    val ssid: String,
    val rssi: Int,
    val secured: Boolean
)

enum class WizardStep(val index: Int, val title: String) {
    W01_GUIDE(0, "准备配网"),
    W02_HOTSPOT(1, "连接设备热点"),
    W03_WIFI_SELECT(2, "选择家庭 WiFi"),
    W04_REBOOTING(3, "设备重启中"),
    W05_DONE(4, "配网完成")
}

enum class ContentSegment(val label: String) {
    NOTIFICATIONS("通知"),
    ICONS("图标"),
    WEATHER("天气")
}

enum class ThemePreset(val label: String, val subtitle: String, val category: String) {
    BREEZE("珍珠白磨砂", "温润珠光 · 曜石碳灰", "质感首选"),
    MINT("薄荷森氧", "淡雅青白 · 清新松石", "清爽桌搭"),
    SAND_AMBER("暖砂琥珀", "温润米白 · 焦糖琥珀", "极简工业"),
    SAGE("鼠尾草灰", "微暖石白 · 鼠尾草绿", "极简工业"),
    MACARON("马卡龙", "开心果绿 · 燕麦奶 · 柔雾灰", "温柔桌搭"),
    TWILIGHT("静谧深海", "柔雾夜色 · 清澈天青", "夜间护眼")
}

class ApiException(
    val statusCode: Int,
    val code: String,
    override val message: String,
    val field: String? = null
) : Exception(message)
