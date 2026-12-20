package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.DeviceConnectionState
import com.example.ui.CuckooUiState
import com.example.ui.components.ColorPaletteDialog
import com.example.ui.components.ColorSwatchPicker
import com.example.ui.components.CompactToolbar
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassInfoBanner
import com.example.ui.components.GlassKeyValue
import com.example.ui.components.GlassNoteBox
import com.example.ui.components.GlassRow
import com.example.ui.components.GlassTextField
import com.example.ui.components.GlassWarnBox
import com.example.ui.components.IosPrimaryButton
import com.example.ui.components.IosSlider
import com.example.ui.components.IosSwitch
import com.example.ui.components.IosTonalButton
import com.example.ui.theme.LocalCuckooTokens
import kotlin.math.roundToInt

/**
 * 通知页 (Root Tab 4)
 */
@Composable
fun NotificationsScreen(
    uiState: CuckooUiState,
    onNotificationsVisibleChanged: (Boolean) -> Unit,
    onDevicePillClick: () -> Unit,
    onGearClick: () -> Unit,
    onSendNotification: (String, String, Int, Boolean, String, String?, Boolean) -> Unit,
    onCloseActiveNotification: () -> Unit,
    onClearQueue: (String?) -> Unit,
    isScreenVisible: Boolean = true,
    scrollToTopTrigger: Int = 0,
    onScrollAtTopChanged: (Boolean) -> Unit = {}
) {
    val isOnline = uiState.connectionState == DeviceConnectionState.CONNECTED

    LaunchedEffect(isScreenVisible) {
        onNotificationsVisibleChanged(isScreenVisible)
    }
    DisposableEffect(Unit) {
        onDispose { onNotificationsVisibleChanged(false) }
    }

    NotificationsSection(
        uiState = uiState,
        isOnline = isOnline,
        onDevicePillClick = onDevicePillClick,
        onSendNotification = onSendNotification,
        onCloseActiveNotification = onCloseActiveNotification,
        onClearQueue = onClearQueue,
        scrollToTopTrigger = scrollToTopTrigger,
        onScrollAtTopChanged = onScrollAtTopChanged
    )
}

/**
 * 天气中心子页（由应用页 Weather 入口进入）
 */
@Composable
fun WeatherCenterScreen(
    uiState: CuckooUiState,
    onBack: () -> Unit,
    onDevicePillClick: () -> Unit,
    onSaveWeatherConfig: (Double, Double, Boolean, Int) -> Unit,
    onPushManualWeather: (Double?, Int?, String?) -> Unit,
    onRefreshWeatherAsync: () -> Unit,
    onSaveWeatherIcons: (Map<String, String?>) -> Unit
) {
    val isOnline = uiState.connectionState == DeviceConnectionState.CONNECTED

    Column(modifier = Modifier.fillMaxSize()) {
        CompactToolbar(
            isRootTab = false,
            pageTitle = "天气中心",
            showBack = true,
            showGear = false,
            onBackClick = onBack
        )

        if (!isOnline) {
            GlassInfoBanner(
                text = "当前未连接时钟 · 连接设备后可同步天气与图标绑定",
                actionText = "连接设备",
                onAction = onDevicePillClick,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }

        WeatherSection(
            uiState = uiState,
            isOnline = isOnline,
            onSaveWeatherConfig = onSaveWeatherConfig,
            onPushManualWeather = onPushManualWeather,
            onRefreshWeatherAsync = onRefreshWeatherAsync,
            onSaveWeatherIcons = onSaveWeatherIcons
        )
    }
}

@Composable
private fun NotificationsSection(
    uiState: CuckooUiState,
    isOnline: Boolean,
    onDevicePillClick: () -> Unit,
    onSendNotification: (String, String, Int, Boolean, String, String?, Boolean) -> Unit,
    onCloseActiveNotification: () -> Unit,
    onClearQueue: (String?) -> Unit,
    scrollToTopTrigger: Int = 0,
    onScrollAtTopChanged: (Boolean) -> Unit = {}
) {
    val tokens = LocalCuckooTokens.current
    var text by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var durationSec by remember { mutableIntStateOf(6) }
    var colorHex by remember { mutableStateOf("#FFB000") }
    var showNotifPalette by remember { mutableStateOf(false) }
    var hold by remember { mutableStateOf(false) }
    var priority by remember { mutableStateOf("normal") }
    var saveTemplate by remember { mutableStateOf(false) }

    val bytesCount = text.toByteArray(Charsets.UTF_8).size
    val queueFull = uiState.notifications.queue.size >= uiState.notifications.maxQueueSize
    val listState = rememberLazyListState()
    val topThresholdPx = with(LocalDensity.current) { 8.dp.roundToPx() }
    val isAtTop by remember(listState, topThresholdPx) {
        derivedStateOf {
            listState.firstVisibleItemIndex == 0 &&
                listState.firstVisibleItemScrollOffset <= topThresholdPx
        }
    }
    LaunchedEffect(isAtTop) {
        onScrollAtTopChanged(isAtTop)
    }
    var handledScrollToTop by remember { mutableIntStateOf(scrollToTopTrigger) }
    LaunchedEffect(scrollToTopTrigger) {
        if (scrollToTopTrigger != handledScrollToTop) {
            handledScrollToTop = scrollToTopTrigger
            if (listState.firstVisibleItemIndex > 6) {
                listState.scrollToItem(6)
            }
            listState.animateScrollToItem(0)
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 0.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(tokens.cardGap)
    ) {
        item {
            Spacer(modifier = Modifier.statusBarsPadding().height(48.dp))
        }
        if (!isOnline) {
            item {
                GlassInfoBanner(
                    text = "当前未连接时钟 · 浏览模式下可预览参数，连接后方可发送通知",
                    actionText = "连接设备",
                    onAction = onDevicePillClick
                )
            }
        }
        if (uiState.notifications.active != null) {
            val active = uiState.notifications.active
            item {
                GlassCard(title = "正在播报的通知", endpoint = "DELETE /notifications/active") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(active.text, style = MaterialTheme.typography.bodyLarge, color = tokens.label, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = "${active.name.ifBlank { "无标签" }} · ${active.priority} · ${active.durationMs / 1000}s",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.secondaryLabel
                            )
                        }
                        IosTonalButton(
                            text = "关闭",
                            enabled = isOnline,
                            textColor = tokens.red,
                            onClick = onCloseActiveNotification,
                            modifier = Modifier.testTag("notif_close_active_button")
                        )
                    }
                }
            }
        }

        item {
            GlassCard(title = "发送新通知") {
                if (queueFull) {
                    GlassWarnBox("待播队列已满（6/6 条），请先清空或等待播完后再发送。")
                    Spacer(modifier = Modifier.height(8.dp))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("通知文字", style = MaterialTheme.typography.bodySmall, color = tokens.secondaryLabel)
                    Text(
                        text = "$bytesCount / 160 字节",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (bytesCount > 160) tokens.red else tokens.tertiaryLabel
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                GlassTextField(
                    value = text,
                    onValueChange = { text = it },
                    placeholder = "输入要滚动显示的内容（1..160 字节）",
                    modifier = Modifier.testTag("notif_text_input")
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("通知文字颜色", style = MaterialTheme.typography.bodySmall, color = tokens.secondaryLabel)
                    if (colorHex.isNotBlank() && !colorHex.equals("#FFB000", ignoreCase = true)) {
                        Text(
                            text = "恢复默认",
                            style = MaterialTheme.typography.labelMedium,
                            color = tokens.secondaryLabel,
                            modifier = Modifier.clickable { colorHex = "#FFB000" }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                ColorSwatchPicker(
                    selectedHex = colorHex,
                    onSelectHex = { colorHex = it },
                    onOpenPalette = { showNotifPalette = true },
                    paletteButtonTag = "notif_color_palette_button"
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassTextField(
                        value = name,
                        onValueChange = { name = it },
                        placeholder = "名称标签（可选）",
                        modifier = Modifier.weight(1.3f)
                    )
                    GlassTextField(
                        value = colorHex,
                        onValueChange = { colorHex = it },
                        placeholder = "#FFB000",
                        modifier = Modifier.weight(0.7f)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("播报时长", style = MaterialTheme.typography.bodySmall, color = tokens.secondaryLabel)
                    Text("$durationSec 秒", style = MaterialTheme.typography.bodySmall, color = tokens.accent)
                }
                IosSlider(
                    value = durationSec.toFloat(),
                    valueRange = 2f..30f,
                    onValueChange = { durationSec = it.roundToInt() }
                )
                GlassRow(title = "持续驻留 (hold)") {
                    IosSwitch(checked = hold, onCheckedChange = { hold = it }, contentDesc = "持续驻留")
                }
                GlassRow(title = "高优先级 (high，插队立即显示)", showTopDivider = true) {
                    IosSwitch(
                        checked = priority == "high",
                        onCheckedChange = { priority = if (it) "high" else "normal" },
                        contentDesc = "高优先级"
                    )
                }
                GlassRow(title = "同时存为显示页快捷模板", showTopDivider = true) {
                    IosSwitch(checked = saveTemplate, onCheckedChange = { saveTemplate = it }, contentDesc = "保存快捷模板")
                }
                Spacer(modifier = Modifier.height(10.dp))
                IosPrimaryButton(
                    text = "发送通知到时钟",
                    enabled = isOnline && !queueFull && bytesCount in 1..160 && !uiState.isWriting,
                    loading = uiState.isWriting,
                    onClick = {
                        onSendNotification(
                            text,
                            name.trim(),
                            durationSec * 1000,
                            hold,
                            priority,
                            colorHex.trim().ifBlank { null },
                            saveTemplate
                        )
                        text = ""
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("notif_send_button")
                )
            }
        }

        item {
            GlassCard(title = "待播队列 (${uiState.notifications.queue.size}/6)") {
                if (uiState.notifications.queue.isEmpty()) {
                    GlassNoteBox("当前没有排队待播的通知。")
                } else {
                    uiState.notifications.queue.forEachIndexed { idx, item ->
                        GlassRow(
                            title = item.text,
                            subtitle = "${item.name.ifBlank { "无名" }} · ${item.priority} · ${item.durationMs / 1000}s",
                            showTopDivider = idx > 0
                        ) {
                            IconButton(
                                enabled = isOnline,
                                onClick = { onClearQueue(item.name.ifBlank { null }) }
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "删除排队通知",
                                    tint = tokens.red
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    IosTonalButton(
                        text = "清空全部待播队列",
                        enabled = isOnline,
                        textColor = tokens.red,
                        onClick = { onClearQueue(null) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }

    if (showNotifPalette) {
        ColorPaletteDialog(
            title = "通知文字调色板",
            initialHex = colorHex,
            onConfirmHex = { confirmed -> colorHex = confirmed.ifBlank { "#FFB000" } },
            onDismiss = { showNotifPalette = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WeatherSection(
    uiState: CuckooUiState,
    isOnline: Boolean,
    onSaveWeatherConfig: (Double, Double, Boolean, Int) -> Unit,
    onPushManualWeather: (Double?, Int?, String?) -> Unit,
    onRefreshWeatherAsync: () -> Unit,
    onSaveWeatherIcons: (Map<String, String?>) -> Unit
) {
    val tokens = LocalCuckooTokens.current
    val w = uiState.weather

    var latText by remember(w.lat) { mutableStateOf(w.lat.toString()) }
    var lonText by remember(w.lon) { mutableStateOf(w.lon.toString()) }
    var autoUpdate by remember(w.autoUpdate) { mutableStateOf(w.autoUpdate) }
    var intervalMinText by remember(w.intervalMin) { mutableStateOf(w.intervalMin.toString()) }

    var manualTemp by remember { mutableStateOf(w.temp?.toString() ?: "24.5") }
    var manualCode by remember { mutableStateOf(w.code?.toString() ?: "0") }
    var manualText by remember { mutableStateOf(w.text ?: "晴") }

    val weatherKeys = listOf("sunny", "cloudy", "rain", "storm", "snow", "fog", "night")
    val iconBindings = remember(w.weatherIcons) {
        mutableStateMapOf<String, String?>().apply {
            weatherKeys.forEach { k -> put(k, w.weatherIcons[k]) }
        }
    }

    val latVal = latText.toDoubleOrNull()
    val lonVal = lonText.toDoubleOrNull()
    val isZeroCoord = latVal == 0.0 && lonVal == 0.0

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(tokens.cardGap)
    ) {
        item {
            GlassCard(title = "实时天气诊断") {
                GlassKeyValue("数据来源", w.source)
                GlassKeyValue("当前温度 / 天气码", "${w.temp ?: "--"} °C · code=${w.code ?: "--"} (${w.text ?: "--"})")
                GlassKeyValue("更新距今", w.updatedAgoSec?.let { "${it} 秒前" } ?: "尚未拉取")
                GlassKeyValue(
                    "最近自动拉取",
                    when (w.lastFetchOk) {
                        true -> "成功"
                        false -> "失败：${w.lastError ?: "未知错误"}"
                        null -> "未记录"
                    },
                    valueColor = when (w.lastFetchOk) {
                        true -> tokens.green
                        false -> tokens.red
                        null -> tokens.secondaryLabel
                    }
                )
            }
        }

        item {
            GlassCard(title = "经纬度与自动更新") {
                if (isZeroCoord) {
                    GlassWarnBox("当前坐标为 (0, 0) 海上原点，Open-Meteo 将无法返回你所在城市的天气，请填写实测经纬度。")
                    Spacer(modifier = Modifier.height(8.dp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("纬度 lat (-90..90)", style = MaterialTheme.typography.bodySmall, color = tokens.secondaryLabel)
                        Spacer(modifier = Modifier.height(4.dp))
                        GlassTextField(value = latText, onValueChange = { latText = it }, placeholder = "31.23")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("经度 lon (-180..180)", style = MaterialTheme.typography.bodySmall, color = tokens.secondaryLabel)
                        Spacer(modifier = Modifier.height(4.dp))
                        GlassTextField(value = lonText, onValueChange = { lonText = it }, placeholder = "121.47")
                    }
                }
                GlassRow(title = "启用自动拉取 (Open-Meteo)") {
                    IosSwitch(checked = autoUpdate, onCheckedChange = { autoUpdate = it }, contentDesc = "天气自动拉取")
                }
                Text("拉取周期 (1..180 分钟)", style = MaterialTheme.typography.bodySmall, color = tokens.secondaryLabel)
                Spacer(modifier = Modifier.height(4.dp))
                GlassTextField(
                    value = intervalMinText,
                    onValueChange = { intervalMinText = it.filter { c -> c.isDigit() } },
                    placeholder = "10"
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IosPrimaryButton(
                        text = "保存数据源配置",
                        enabled = isOnline && latVal != null && lonVal != null && latVal in -90.0..90.0 && lonVal in -180.0..180.0,
                        onClick = {
                            onSaveWeatherConfig(latVal!!, lonVal!!, autoUpdate, intervalMinText.toIntOrNull() ?: 10)
                        },
                        modifier = Modifier.weight(1f)
                    )
                    IosTonalButton(
                        text = "立即刷新",
                        enabled = isOnline,
                        onClick = onRefreshWeatherAsync
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text("「立即刷新」为异步请求，设备将在后台请求 Open-Meteo 并在几秒后刷新结果。", style = MaterialTheme.typography.bodySmall, color = tokens.tertiaryLabel)
            }
        }

        item {
            GlassCard(title = "手动推送天气数据") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassTextField(
                        value = manualTemp,
                        onValueChange = { manualTemp = it },
                        placeholder = "温度 °C",
                        modifier = Modifier.weight(1f)
                    )
                    GlassTextField(
                        value = manualCode,
                        onValueChange = { manualCode = it.filter { c -> c.isDigit() } },
                        placeholder = "WMO 码",
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                val textBytes = manualText.toByteArray(Charsets.UTF_8).size
                GlassTextField(
                    value = manualText,
                    onValueChange = { manualText = it },
                    placeholder = "短文本（<= 48 字节）"
                )
                if (textBytes > 48) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("已超出 48 字节限制 ($textBytes B)", style = MaterialTheme.typography.bodySmall, color = tokens.red)
                }
                Spacer(modifier = Modifier.height(8.dp))
                IosTonalButton(
                    text = "手动推送并回读",
                    enabled = isOnline && textBytes <= 48,
                    onClick = {
                        onPushManualWeather(
                            manualTemp.toDoubleOrNull(),
                            manualCode.toIntOrNull(),
                            manualText.trim().ifBlank { null }
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item {
            GlassCard(title = "7 种天气现象图标绑定") {
                GlassNoteBox("注意：该接口逐项生效；点击每一项可在已安装图标与默认间切换。")
                Spacer(modifier = Modifier.height(8.dp))
                val choices = listOf<String?>(null) + uiState.icons.map { it.name }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    weatherKeys.forEach { key ->
                        val bound = iconBindings[key]
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (bound != null) tokens.accent else tokens.glassRecessed,
                            modifier = Modifier.clickable {
                                val next = choices[(choices.indexOf(bound) + 1) % choices.size]
                                iconBindings[key] = next
                            }
                        ) {
                            Text(
                                text = "$key: ${bound ?: "默认"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (bound != null) tokens.onAccent else tokens.label,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                IosTonalButton(
                    text = "保存天气图标绑定",
                    enabled = isOnline,
                    onClick = { onSaveWeatherIcons(iconBindings.toMap()) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
