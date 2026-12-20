package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.BrightnessHigh
import androidx.compose.material.icons.outlined.BrightnessLow
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.PowerSettingsNew
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DeviceConnectionState
import com.example.data.NotificationTemplate
import com.example.ui.CuckooUiState
import com.example.ui.components.CompactToolbar
import com.example.ui.components.DotMatrixPreview
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassErrorBanner
import com.example.ui.components.GlassInfoBanner
import com.example.ui.components.GlassKeyValue
import com.example.ui.components.GlassTextField
import com.example.ui.components.IosPrimaryButton
import com.example.ui.components.IosSlider
import com.example.ui.components.IosSwitch
import com.example.ui.components.IosTonalButton
import com.example.ui.theme.LocalCuckooTokens
import com.example.ui.theme.SplineSansMonoFontFamily
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OverviewScreen(
    uiState: CuckooUiState,
    templates: List<NotificationTemplate>,
    onVisibleChanged: (Boolean) -> Unit,
    onDevicePillClick: () -> Unit,
    onGearClick: () -> Unit,
    onReconnect: () -> Unit,
    onOpenAuthDialog: () -> Unit,
    onTogglePower: (Boolean) -> Unit,
    onCommitBrightness: (Int) -> Unit,
    onPreviousApp: () -> Unit,
    onNextApp: () -> Unit,
    onActivateApp: (String) -> Unit,
    onSendQuickText: (String) -> Unit,
    onSendTemplate: (NotificationTemplate) -> Unit,
    onOpenCustomNotification: () -> Unit,
    onPatchDisplay: (Map<String, Any?>, (Boolean, String?) -> Unit) -> Unit = { _, cb -> cb(true, null) },
    isScreenVisible: Boolean = true,
    isBottomBarVisible: Boolean = true,
    scrollToTopTrigger: Int = 0,
    onScrollAtTopChanged: (Boolean) -> Unit = {},
    onUnsavedBarVisibleChanged: (Boolean) -> Unit = {}
) {
    val tokens = LocalCuckooTokens.current
    val isOnline = uiState.connectionState == DeviceConnectionState.CONNECTED
    val cfg = uiState.displayConfig

    LaunchedEffect(isScreenVisible) {
        onVisibleChanged(isScreenVisible)
    }
    DisposableEffect(Unit) {
        onDispose { onVisibleChanged(false) }
    }

    var sliderBrightness by remember(cfg.brightness) { mutableFloatStateOf(cfg.brightness.toFloat()) }
    var userDraggedSlider by remember { mutableStateOf(false) }
    var quickNotifText by remember { mutableStateOf("") }

    var autoBrightness by remember(cfg.autoBrightness) { mutableStateOf(cfg.autoBrightness) }
    var ldrAdcDark by remember(cfg.ldrAdcDark) { mutableIntStateOf(cfg.ldrAdcDark) }
    var ldrAdcBright by remember(cfg.ldrAdcBright) { mutableIntStateOf(cfg.ldrAdcBright) }
    var gamma by remember(cfg.gamma) { mutableFloatStateOf(cfg.gamma) }

    var appDurationMs by remember(cfg.appDurationMs) { mutableIntStateOf(cfg.appDurationMs) }
    var transition by remember(cfg.transition) { mutableStateOf(cfg.transition) }
    var transitionMs by remember(cfg.transitionMs) { mutableIntStateOf(cfg.transitionMs) }

    var nightMode by remember(cfg.nightMode) { mutableStateOf(cfg.nightMode) }
    var nightBrightness by remember(cfg.nightBrightness) { mutableIntStateOf(cfg.nightBrightness) }
    var nightStartHour by remember(cfg.nightStartHour) { mutableIntStateOf(cfg.nightStartHour) }
    var nightEndHour by remember(cfg.nightEndHour) { mutableIntStateOf(cfg.nightEndHour) }

    var showCalibrateDialog by remember { mutableStateOf(false) }
    var partialError by remember { mutableStateOf<String?>(null) }

    val dirtyMap = remember(
        cfg,
        autoBrightness,
        ldrAdcDark,
        ldrAdcBright,
        gamma,
        appDurationMs,
        transition,
        transitionMs,
        nightMode,
        nightBrightness,
        nightStartHour,
        nightEndHour
    ) {
        buildMap<String, Any?> {
            if (autoBrightness != cfg.autoBrightness) put("autoBrightness", autoBrightness)
            if (ldrAdcDark != cfg.ldrAdcDark) put("ldrAdcDark", ldrAdcDark)
            if (ldrAdcBright != cfg.ldrAdcBright) put("ldrAdcBright", ldrAdcBright)
            if (abs(gamma - cfg.gamma) > 0.04f) put("gamma", ((gamma * 10f).roundToInt() / 10.0))
            if (appDurationMs != cfg.appDurationMs) put("appDurationMs", appDurationMs)
            if (transition != cfg.transition) put("transition", transition)
            if (transitionMs != cfg.transitionMs) put("transitionMs", transitionMs)
            if (nightMode != cfg.nightMode) put("nightMode", nightMode)
            if (nightBrightness != cfg.nightBrightness) put("nightBrightness", nightBrightness)
            if (nightStartHour != cfg.nightStartHour) put("nightStartHour", nightStartHour)
            if (nightEndHour != cfg.nightEndHour) put("nightEndHour", nightEndHour)
        }
    }

    LaunchedEffect(sliderBrightness, userDraggedSlider) {
        if (userDraggedSlider) {
            delay(300L)
            onCommitBrightness(sliderBrightness.roundToInt())
            userDraggedSlider = false
        }
    }

    val activeApp = uiState.apps.firstOrNull { it.isActive } ?: uiState.apps.firstOrNull()
    val previewTimestamp = remember(
        uiState.connectionState,
        uiState.screenStale,
        uiState.screenUpdatedAtMillis,
        uiState.activeDevice
    ) {
        val timeStr = uiState.screenUpdatedAtMillis?.let {
            SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(it))
        }
        when {
            uiState.activeDevice == null -> "浏览预览"
            uiState.connectionState == DeviceConnectionState.DISCOVERING -> "同步中…"
            uiState.connectionState == DeviceConnectionState.OFFLINE ->
                if (timeStr != null) "离线快照 $timeStr" else "设备离线"
            uiState.screenStale -> if (timeStr != null) "上次更新 $timeStr" else "刷新暂停"
            timeStr != null -> "同步于 $timeStr"
            else -> "等待首帧"
        }
    }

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

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .testTag("overview_lazy_list"),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 0.dp,
                bottom = if (isOnline && dirtyMap.isNotEmpty()) 172.dp else 108.dp
            ),
            verticalArrangement = Arrangement.spacedBy(tokens.cardGap)
        ) {
            item {
                Spacer(modifier = Modifier.statusBarsPadding().height(48.dp))
            }
            if (uiState.activeDevice == null) {
                    item {
                        GlassInfoBanner(
                            text = "未连接时钟 · 当前为预览模式",
                            actionText = "连接设备",
                            onAction = onDevicePillClick
                        )
                    }
                } else if (uiState.connectionState == DeviceConnectionState.UNAUTHORIZED_401) {
                    item {
                        GlassErrorBanner(
                            text = uiState.bannerError ?: "设备已开启鉴权，需要输入访问令牌 (401)",
                            actionText = "输入令牌",
                            onAction = onOpenAuthDialog
                        )
                    }
                } else if (uiState.connectionState == DeviceConnectionState.OFFLINE) {
                    item {
                        GlassErrorBanner(
                            text = uiState.bannerError ?: "设备不可达 · 展示上次缓存快照",
                            actionText = "重新发现",
                            onAction = onReconnect
                        )
                    }
                } else if (!uiState.bannerError.isNullOrBlank()) {
                    item {
                        GlassErrorBanner(text = uiState.bannerError)
                    }
                }

                if (!partialError.isNullOrBlank()) {
                    item {
                        GlassErrorBanner(text = partialError!!)
                    }
                }

                // Card 1: 点阵屏实时预览 + 当前应用切换
                item {
                    GlassCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.GridOn,
                                    contentDescription = null,
                                    tint = tokens.accent,
                                    modifier = Modifier.size(17.dp)
                                )
                                Text(
                                    text = "点阵屏实时预览",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = tokens.label
                                )
                            }
                            Text(
                                text = previewTimestamp,
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.secondaryLabel
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        DotMatrixPreview(
                            pixels = uiState.screenPixels,
                            powerOn = cfg.power,
                            isConnecting = uiState.activeDevice != null && uiState.connectionState == DeviceConnectionState.DISCOVERING,
                            brightness = cfg.actualBrightness,
                            statusLabel = previewTimestamp,
                            isStale = uiState.screenStale || !isOnline,
                            descriptionText = "NeoClock 32x8 点阵实时画面预览，当前应用 ${activeApp?.name ?: "未知"}",
                            showFooterRow = false
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        val switchEnabled = isOnline && !uiState.isWriting
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "当前应用",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.secondaryLabel
                                )
                                Text(
                                    text = activeApp?.let { slot ->
                                        val shortDesc = slot.description.substringBefore(" · ").ifBlank { slot.description }
                                        if (shortDesc.isNotBlank()) "${slot.name} · $shortDesc" else slot.name
                                    } ?: "--",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = tokens.label,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircleIconButton(
                                    icon = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                                    contentDescription = "上一个应用",
                                    enabled = switchEnabled,
                                    onClick = onPreviousApp,
                                    modifier = Modifier.testTag("overview_prev_app_button")
                                )
                                CircleIconButton(
                                    icon = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                    contentDescription = "下一个应用",
                                    enabled = switchEnabled,
                                    onClick = onNextApp,
                                    modifier = Modifier.testTag("overview_next_app_button")
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        val chipApps = remember(uiState.apps) {
                            uiState.apps.filter { it.enabled }.ifEmpty { uiState.apps }
                        }
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            items(chipApps, key = { it.name }) { slot ->
                                val selected = slot.isActive
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(if (selected) tokens.accent else tokens.glassElevated)
                                        .then(
                                            if (selected) {
                                                Modifier
                                            } else {
                                                Modifier.border(1.dp, tokens.borderHairline, RoundedCornerShape(999.dp))
                                            }
                                        )
                                        .clickable(enabled = switchEnabled) { onActivateApp(slot.name) }
                                        .padding(horizontal = 13.dp, vertical = 6.dp)
                                        .testTag("overview_app_chip_${slot.name}")
                                ) {
                                    Text(
                                        text = slot.name,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (selected) tokens.onAccent else tokens.secondaryLabel
                                    )
                                }
                            }
                        }
                    }
                }

                // Card 2: 点阵屏电源 & 亮度与画质 (含 LDR 自动亮度校准 & Gamma)
                item {
                    GlassCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.PowerSettingsNew,
                                    contentDescription = null,
                                    tint = tokens.accent,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column {
                                    Text(
                                        text = "点阵屏电源",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = tokens.label
                                    )
                                    Text(
                                        text = if (cfg.power) "已开启 · 正常显示中" else "已熄灭 · 仅关显示，API 在线",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.secondaryLabel
                                    )
                                }
                            }
                            IosSwitch(
                                checked = cfg.power,
                                enabled = isOnline && !uiState.isWriting,
                                onCheckedChange = onTogglePower,
                                contentDesc = "点阵屏电源开关",
                                modifier = Modifier.testTag("overview_power_switch")
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(color = tokens.separator, thickness = 0.8.dp)
                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "亮度与画质",
                                style = MaterialTheme.typography.titleMedium,
                                color = tokens.label
                            )
                            Text(
                                text = "实际输出 ${cfg.actualBrightness}",
                                fontFamily = SplineSansMonoFontFamily,
                                fontSize = 12.sp,
                                color = tokens.secondaryLabel
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "目标亮度 (0..255)",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.secondaryLabel
                            )
                            Text(
                                text = "${sliderBrightness.roundToInt()} / 255",
                                fontFamily = SplineSansMonoFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = tokens.accent
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.BrightnessLow,
                                contentDescription = "调暗",
                                tint = tokens.secondaryLabel,
                                modifier = Modifier.size(17.dp)
                            )
                            IosSlider(
                                value = sliderBrightness,
                                valueRange = 0f..255f,
                                enabled = isOnline,
                                onValueChange = {
                                    sliderBrightness = it
                                    userDraggedSlider = true
                                },
                                onValueChangeFinished = {
                                    userDraggedSlider = false
                                    onCommitBrightness(sliderBrightness.roundToInt())
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("overview_brightness_slider")
                            )
                            Icon(
                                imageVector = Icons.Outlined.BrightnessHigh,
                                contentDescription = "调亮",
                                tint = tokens.secondaryLabel,
                                modifier = Modifier.size(17.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(color = tokens.separator, thickness = 0.8.dp)
                        Spacer(modifier = Modifier.height(10.dp))

                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "自动亮度 (LDR)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = tokens.label,
                                    modifier = Modifier.weight(1f)
                                )
                                IosSwitch(
                                    checked = autoBrightness,
                                    enabled = isOnline,
                                    onCheckedChange = { autoBrightness = it },
                                    contentDesc = "自动亮度开关"
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "ldrRaw ${cfg.ldrRaw} · 暗 $ldrAdcDark / 亮 $ldrAdcBright",
                                    fontFamily = SplineSansMonoFontFamily,
                                    fontSize = 11.sp,
                                    color = tokens.secondaryLabel,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp)
                                )
                                Row(
                                    modifier = Modifier
                                        .height(28.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(if (isOnline) tokens.glassElevated else tokens.glassRecessed)
                                        .border(0.8.dp, tokens.borderHairline, RoundedCornerShape(999.dp))
                                        .clickable(enabled = isOnline) { showCalibrateDialog = true }
                                        .padding(start = 11.dp, end = 7.dp)
                                        .testTag("ldr_calibrate_button"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "两点校准",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = if (isOnline) tokens.label else tokens.tertiaryLabel,
                                        maxLines = 1
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                        contentDescription = "打开两点校准",
                                        tint = if (isOnline) tokens.secondaryLabel else tokens.tertiaryLabel,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(color = tokens.separator, thickness = 0.8.dp)
                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Gamma 校正",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = tokens.label
                                )
                                Text(
                                    text = "1.0 = 关闭曲线 (0.5..4.0)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.secondaryLabel
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(tokens.glassElevated)
                                    .border(0.8.dp, tokens.borderHairline, RoundedCornerShape(8.dp))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = String.format(Locale.US, "%.1f", gamma),
                                    fontFamily = SplineSansMonoFontFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = tokens.label
                                )
                            }
                        }
                        IosSlider(
                            value = gamma,
                            valueRange = 0.5f..4.0f,
                            enabled = isOnline,
                            onValueChange = { gamma = it }
                        )
                    }
                }

                // Card 3: 轮换与过渡
                item {
                    GlassCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "轮换与过渡",
                                style = MaterialTheme.typography.titleMedium,
                                color = tokens.label
                            )
                            Text(
                                text = "capabilities 动态枚举",
                                fontFamily = SplineSansMonoFontFamily,
                                fontSize = 11.sp,
                                color = tokens.secondaryLabel
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            RuntimeStatTile(
                                label = "单页停留时长",
                                value = if (appDurationMs == 0) "手动 (0 ms)" else "$appDurationMs ms",
                                modifier = Modifier.weight(1f)
                            )
                            RuntimeStatTile(
                                label = "过渡效果",
                                value = "$transition · ${transitionMs}ms",
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("应用停留时长", style = MaterialTheme.typography.bodySmall, color = tokens.secondaryLabel)
                            Text(
                                text = if (appDurationMs == 0) "0 ms（不自动轮换）" else "${appDurationMs / 1000.0} 秒",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.accent
                            )
                        }
                        IosSlider(
                            value = appDurationMs.toFloat(),
                            valueRange = 0f..30000f,
                            enabled = isOnline,
                            onValueChange = { appDurationMs = (it.roundToInt() / 500) * 500 }
                        )

                        Spacer(modifier = Modifier.height(6.dp))
                        Text("过渡动画", style = MaterialTheme.typography.bodySmall, color = tokens.secondaryLabel)
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            uiState.capabilities.transitions.forEach { tr ->
                                DisplaySelectPill(
                                    label = tr,
                                    selected = transition == tr,
                                    enabled = isOnline,
                                    onClick = { transition = tr }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("过渡时长", style = MaterialTheme.typography.bodySmall, color = tokens.secondaryLabel)
                            Text(
                                text = "$transitionMs ms",
                                fontFamily = SplineSansMonoFontFamily,
                                fontSize = 12.sp,
                                color = tokens.accent
                            )
                        }
                        IosSlider(
                            value = transitionMs.toFloat(),
                            valueRange = 100f..1500f,
                            enabled = isOnline,
                            onValueChange = { transitionMs = (it.roundToInt() / 50) * 50 }
                        )
                    }
                }

                // Card 4: 夜间自动调光 & 保存显示设置
                item {
                    GlassCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "夜间自动调光",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = tokens.label
                                )
                                Text(
                                    text = "支持跨零点时段 · 亮度 $nightBrightness",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.secondaryLabel
                                )
                            }
                            IosSwitch(
                                checked = nightMode,
                                enabled = isOnline,
                                onCheckedChange = { nightMode = it },
                                contentDesc = "夜间调光开关"
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("夜间亮度", style = MaterialTheme.typography.bodySmall, color = tokens.secondaryLabel)
                            Text(
                                text = "$nightBrightness / 255",
                                fontFamily = SplineSansMonoFontFamily,
                                fontSize = 12.sp,
                                color = tokens.accent
                            )
                        }
                        IosSlider(
                            value = nightBrightness.toFloat(),
                            valueRange = 1f..100f,
                            enabled = isOnline && nightMode,
                            onValueChange = { nightBrightness = it.roundToInt() }
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = tokens.glassElevated,
                            border = if (tokens.glassStroke.alpha > 0f) BorderStroke(1.dp, tokens.glassStroke) else null
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable(enabled = isOnline && nightMode) {
                                            nightStartHour = (nightStartHour + 1) % 24
                                        }
                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                ) {
                                    Text("开始时间 (点按+1h)", style = MaterialTheme.typography.labelSmall, color = tokens.secondaryLabel)
                                    Text(
                                        text = String.format(Locale.US, "%02d:00", nightStartHour),
                                        fontFamily = SplineSansMonoFontFamily,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = tokens.label
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                                    contentDescription = null,
                                    tint = tokens.secondaryLabel,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column(
                                    horizontalAlignment = Alignment.End,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable(enabled = isOnline && nightMode) {
                                            nightEndHour = (nightEndHour + 1) % 24
                                        }
                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                ) {
                                    Text("结束时间 (次日 · 点按+1h)", style = MaterialTheme.typography.labelSmall, color = tokens.secondaryLabel)
                                    Text(
                                        text = String.format(Locale.US, "%02d:00", nightEndHour),
                                        fontFamily = SplineSansMonoFontFamily,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = tokens.label
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        OvernightBar(startHour = nightStartHour, endHour = nightEndHour)

                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (dirtyMap.isNotEmpty()) {
                                    "有 ${dirtyMap.size} 项显示参数待保存"
                                } else {
                                    "增量 PATCH · 逐字段串行生效"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (dirtyMap.isNotEmpty()) tokens.accent else tokens.secondaryLabel,
                                modifier = Modifier.weight(1f)
                            )
                            IosPrimaryButton(
                                text = if (dirtyMap.isNotEmpty()) "保存显示设置 (${dirtyMap.size})" else "保存显示设置",
                                enabled = isOnline && dirtyMap.isNotEmpty() && !uiState.isWriting,
                                loading = uiState.isWriting,
                                onClick = {
                                    onPatchDisplay(dirtyMap) { ok, err ->
                                        partialError = if (ok) null else err
                                    }
                                },
                                modifier = Modifier.testTag("display_save_button")
                            )
                        }
                    }
                }

                // Card 5: 一键发送通知
                item {
                    GlassCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Campaign,
                                    contentDescription = null,
                                    tint = tokens.accent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "一键发送通知",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = tokens.label
                                )
                            }
                            Text(
                                text = "队列 ${uiState.notifications.queue.size} / ${uiState.notifications.maxQueueSize}",
                                fontFamily = SplineSansMonoFontFamily,
                                fontSize = 12.sp,
                                color = tokens.secondaryLabel
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            GlassTextField(
                                value = quickNotifText,
                                onValueChange = { quickNotifText = it },
                                placeholder = "输入推送到点阵屏的文字…",
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("overview_quick_notif_input")
                            )
                            IosPrimaryButton(
                                text = "发送",
                                enabled = isOnline && quickNotifText.trim().isNotEmpty() && !uiState.isWriting,
                                onClick = {
                                    val text = quickNotifText.trim()
                                    if (text.isNotEmpty()) {
                                        onSendQuickText(text)
                                        quickNotifText = ""
                                    }
                                },
                                modifier = Modifier.testTag("overview_quick_notif_send")
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 5.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Text(
                                    text = "常用模板：",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.secondaryLabel
                                )
                            }
                            templates.forEach { tpl ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(tokens.glassElevated)
                                        .border(1.dp, tokens.borderHairline, RoundedCornerShape(999.dp))
                                        .clickable(enabled = isOnline && !uiState.isWriting) { onSendTemplate(tpl) }
                                        .padding(horizontal = 11.dp, vertical = 5.dp)
                                        .testTag("template_chip_${tpl.name}")
                                ) {
                                    Text(
                                        text = tpl.text,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isOnline) tokens.label else tokens.tertiaryLabel
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(tokens.accent.copy(alpha = 0.09f))
                                    .border(1.dp, tokens.accent.copy(alpha = 0.20f), RoundedCornerShape(999.dp))
                                    .clickable(onClick = onOpenCustomNotification)
                                    .padding(horizontal = 11.dp, vertical = 5.dp)
                                    .testTag("template_custom_chip")
                            ) {
                                Text(
                                    text = "更多参数…",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = tokens.accent
                                )
                            }
                        }
                    }
                }

                // Card 6: 运行状态 (2x2 Grid)
                item {
                    val info = uiState.deviceInfo
                    val tzText = info.ntpTz.ifBlank { "CST-8" }
                    val fwText = info.firmwareVersion.ifBlank { uiState.activeDevice?.firmwareVersion.orEmpty() }
                        .let { if (it.isBlank()) "--" else "cuckoo $it" }
                    val ipText = info.ip.ifBlank { uiState.activeDevice?.lastIp.orEmpty() }.ifBlank { "--" }
                    val rssiText = if (isOnline && info.rssi != 0) {
                        "${info.rssi} dBm · ${rssiQualityLabel(info.rssi)}"
                    } else {
                        "--"
                    }
                    val uptimeText = if (isOnline && info.uptimeSec > 0L) {
                        formatDurationZh(info.uptimeSec)
                    } else {
                        "--"
                    }

                    GlassCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "运行状态",
                                style = MaterialTheme.typography.titleMedium,
                                color = tokens.label
                            )
                            Text(
                                text = tzText,
                                fontFamily = SplineSansMonoFontFamily,
                                fontSize = 12.sp,
                                color = tokens.secondaryLabel
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                RuntimeStatTile(
                                    label = "固件版本",
                                    value = fwText,
                                    modifier = Modifier.weight(1f)
                                )
                                RuntimeStatTile(
                                    label = "局域网 IP",
                                    value = ipText,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                RuntimeStatTile(
                                    label = "Wi-Fi 信号",
                                    value = rssiText,
                                    modifier = Modifier.weight(1f)
                                )
                                RuntimeStatTile(
                                    label = "运行时长",
                                    value = uptimeText,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

        val hasUnsavedBar = isOnline && dirtyMap.isNotEmpty()
        LaunchedEffect(hasUnsavedBar) {
            onUnsavedBarVisibleChanged(hasUnsavedBar)
        }
        val saveBarBottomPadding by animateDpAsState(
            targetValue = if (isBottomBarVisible) 72.dp else 14.dp,
            animationSpec = tween(220),
            label = "overviewSaveBarBottomPadding"
        )
        AnimatedVisibility(
            visible = hasUnsavedBar,
            enter = slideInVertically(tween(240)) { it / 2 } + fadeIn(tween(200)),
            exit = slideOutVertically(tween(200)) { it / 2 } + fadeOut(tween(160)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = saveBarBottomPadding)
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = tokens.glassElevated,
                border = if (tokens.glassStroke.alpha > 0f) BorderStroke(1.dp, tokens.glassStroke) else null,
                shadowElevation = 4.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "有 ${dirtyMap.size} 项显示参数未保存",
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.label,
                        fontWeight = FontWeight.Medium
                    )
                    IosPrimaryButton(
                        text = "保存 ${dirtyMap.size} 项",
                        enabled = isOnline && !uiState.isWriting,
                        loading = uiState.isWriting,
                        onClick = {
                            onPatchDisplay(dirtyMap) { ok, err ->
                                partialError = if (ok) null else err
                            }
                        }
                    )
                }
            }
        }
    }

    if (showCalibrateDialog) {
        AlertDialog(
            onDismissRequest = { showCalibrateDialog = false },
            title = { Text("光敏传感器校准") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "当前设备实时光敏读数：ldrRaw = ${cfg.ldrRaw}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "1. 遮住时钟顶部传感器后点「记录暗点」；\n2. 置于桌面正常照明下点「记录亮点」。",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.secondaryLabel
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        IosTonalButton(
                            text = "记录暗点 ($ldrAdcDark)",
                            onClick = { ldrAdcDark = cfg.ldrRaw },
                            modifier = Modifier.weight(1f)
                        )
                        IosTonalButton(
                            text = "记录亮点 ($ldrAdcBright)",
                            onClick = { ldrAdcBright = cfg.ldrRaw.coerceAtLeast(ldrAdcDark + 50) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    GlassKeyValue("暗点 / 亮点阈值", "$ldrAdcDark / $ldrAdcBright")
                }
            },
            confirmButton = {
                TextButton(onClick = { showCalibrateDialog = false }) { Text("完成") }
            }
        )
    }
}

@Composable
private fun DisplaySelectPill(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val tokens = LocalCuckooTokens.current
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (selected) tokens.accent else tokens.glassElevated,
        border = if (!selected) BorderStroke(0.8.dp, tokens.borderHairline) else null,
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Text(
            text = label,
            fontFamily = SplineSansMonoFontFamily,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) tokens.onAccent else tokens.secondaryLabel,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun OvernightBar(startHour: Int, endHour: Int) {
    val tokens = LocalCuckooTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(10.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(tokens.glassRecessed)
    ) {
        for (h in 0 until 24) {
            val inNight = if (startHour <= endHour) {
                h in startHour until endHour
            } else {
                h >= startHour || h < endHour
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .background(if (inNight) tokens.accent.copy(alpha = 0.65f) else Color.Transparent)
            )
        }
    }
}

@Composable
private fun CircleIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalCuckooTokens.current
    Box(
        modifier = modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(if (enabled) tokens.glassElevated else tokens.glassRecessed)
            .border(1.dp, tokens.borderHairline, CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (enabled) tokens.label else tokens.tertiaryLabel,
            modifier = Modifier.size(19.dp)
        )
    }
}

@Composable
private fun RuntimeStatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val tokens = LocalCuckooTokens.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = tokens.glassElevated,
        border = if (tokens.glassStroke.alpha > 0f) BorderStroke(1.dp, tokens.glassStroke) else null
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = tokens.secondaryLabel
            )
            Text(
                text = value,
                fontFamily = SplineSansMonoFontFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = tokens.label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun rssiQualityLabel(rssi: Int): String = when {
    rssi >= -55 -> "极佳"
    rssi >= -68 -> "良好"
    rssi >= -80 -> "一般"
    else -> "较弱"
}

private fun formatDurationZh(uptimeSec: Long): String {
    val days = uptimeSec / 86_400
    val hours = (uptimeSec % 86_400) / 3_600
    val mins = (uptimeSec % 3_600) / 60
    return when {
        days > 0 -> "${days}天 ${hours}小时"
        hours > 0 -> "${hours}小时 ${mins}分"
        else -> "${mins}分 ${uptimeSec % 60}秒"
    }
}
