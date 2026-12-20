package com.example.ui.screens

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.HourglassBottom
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Numbers
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppSlot
import com.example.data.DeviceConnectionState
import com.example.data.LametricTypeFilter
import com.example.data.NciRawFrame
import com.example.ui.CuckooUiState
import com.example.ui.components.ColorPaletteDialog
import com.example.ui.components.ColorSwatchPicker
import com.example.ui.components.CompactToolbar
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassErrorBanner
import com.example.ui.components.GlassInfoBanner
import com.example.ui.components.GlassKeyValue
import com.example.ui.components.GlassRow
import com.example.ui.components.GlassTextField
import com.example.ui.components.IosPrimaryButton
import com.example.ui.components.IosSwitch
import com.example.ui.components.IosTonalButton
import com.example.ui.components.LametricPickerDialog
import com.example.ui.components.parseHexToColorOrNull
import com.example.ui.theme.LocalCuckooTokens
import com.example.ui.theme.SplineSansMonoFontFamily

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppsListScreen(
    uiState: CuckooUiState,
    onDevicePillClick: () -> Unit,
    onGearClick: () -> Unit,
    onOpenAppDetail: (String) -> Unit,
    onActivateAppNow: (String) -> Unit,
    onSaveOrderAndEnabled: (List<AppSlot>) -> Unit,
    onOpenIconLibrary: () -> Unit = {},
    onOpenWeatherCenter: () -> Unit = {},
    onOpenDisplaySettings: () -> Unit = {},
    onSaveDetail: (
        name: String,
        durationMs: Int?,
        iconName: String?,
        settings: Map<String, Any?>,
        displayFields: Map<String, Any?>,
        onError: (String?) -> Unit
    ) -> Unit = { _, _, _, _, _, _ -> },
    onSaveWindIcons: (Map<String, String?>) -> Unit = {},
    onEnsureLametricLoaded: () -> Unit = {},
    onSearchLametric: (String, LametricTypeFilter, Int) -> Unit = { _, _, _ -> },
    loadLametricFrames: suspend (id: Int, w: Int, h: Int) -> List<NciRawFrame>? = { _, _, _ -> null },
    onUploadLametricIcon: (id: Int, name: String, w: Int, h: Int, onDone: (String) -> Unit) -> Unit = { _, _, _, _, _ -> },
    onOpenSortSheet: (() -> Unit)? = null,
    isScreenVisible: Boolean = true,
    persistedSelectedAppName: String? = null,
    onSelectedAppNameChange: ((String) -> Unit)? = null,
    scrollToTopTrigger: Int = 0,
    onScrollAtTopChanged: (Boolean) -> Unit = {}
) {
    val tokens = LocalCuckooTokens.current
    val isOnline = uiState.connectionState == DeviceConnectionState.CONNECTED

    val defaultAppName = uiState.apps.firstOrNull { it.isActive }?.name
        ?: uiState.apps.firstOrNull()?.name
        ?: "Time"
    var localSelectedAppName by rememberSaveable { mutableStateOf<String?>(null) }
    val isValidSelection: (String) -> Boolean = { name ->
        name == "Timer" || uiState.apps.isEmpty() || uiState.apps.any { it.name == name }
    }
    val validPersisted = persistedSelectedAppName?.takeIf(isValidSelection)
    val validLocal = localSelectedAppName?.takeIf(isValidSelection)
    val selectedAppName = validPersisted ?: validLocal ?: defaultAppName
    var scrollRequestNonce by remember { mutableIntStateOf(0) }
    val selectApp: (String) -> Unit = { name ->
        localSelectedAppName = name
        onSelectedAppNameChange?.invoke(name)
    }

    LaunchedEffect(isScreenVisible, uiState.apps.isNotEmpty(), validPersisted, validLocal, defaultAppName) {
        if (isScreenVisible && uiState.apps.isNotEmpty() && validPersisted == null && validLocal == null) {
            selectApp(defaultAppName)
        }
    }

    val currentSlot = remember(uiState.apps, selectedAppName) {
        if (selectedAppName == "Timer") {
            AppSlot(name = "Timer", description = "由设备物理按键触发", enabled = true)
        } else {
            uiState.apps.firstOrNull { it.name == selectedAppName }
                ?: AppSlot(name = selectedAppName, description = "独立外观配置", enabled = true)
        }
    }

    val slotIndex = remember(uiState.apps, selectedAppName) {
        uiState.apps.indexOfFirst { it.name == selectedAppName }
    }

    var durationDraft by remember(selectedAppName, currentSlot.durationMs) {
        mutableStateOf(currentSlot.durationMs)
    }
    var iconDraft by remember(selectedAppName, currentSlot.icon) {
        mutableStateOf(currentSlot.icon)
    }
    var textColor by remember(selectedAppName, currentSlot.settings["textColor"]) {
        mutableStateOf(currentSlot.settings["textColor"].orEmpty())
    }
    var tempColor by remember(selectedAppName, currentSlot.settings["tempColor"]) {
        mutableStateOf(currentSlot.settings["tempColor"].orEmpty())
    }
    var condColor by remember(selectedAppName, currentSlot.settings["conditionColor"]) {
        mutableStateOf(currentSlot.settings["conditionColor"].orEmpty())
    }
    var windUnit by remember(selectedAppName, currentSlot.settings["unit"]) {
        mutableStateOf(currentSlot.settings["unit"] ?: "ms")
    }
    var countdownTarget by remember(selectedAppName, currentSlot.settings["target"]) {
        mutableStateOf(currentSlot.settings["target"] ?: "2027-01-01 00:00:00")
    }
    var countdownMode by remember(selectedAppName, currentSlot.settings["mode"]) {
        mutableStateOf(currentSlot.settings["mode"] ?: "days")
    }
    var timeFormatDraft by remember(uiState.displayConfig.timeFormat) {
        mutableStateOf(uiState.displayConfig.timeFormat)
    }
    var dateFormatDraft by remember(uiState.displayConfig.dateFormat) {
        mutableStateOf(uiState.displayConfig.dateFormat)
    }
    var showWeekdayDraft by remember(uiState.displayConfig.showWeekday) {
        mutableStateOf(uiState.displayConfig.showWeekday)
    }
    var globalTextColorDraft by remember(uiState.displayConfig.textColor) {
        mutableStateOf(uiState.displayConfig.textColor.orEmpty())
    }

    var showCustomHexInput by remember(selectedAppName) { mutableStateOf(false) }
    var guardMessage by remember { mutableStateOf<String?>(null) }
    var showSortSheet by remember { mutableStateOf(false) }
    var showDurationDialog by remember { mutableStateOf(false) }
    var showIconPickerDialog by remember { mutableStateOf(false) }
    var showLametricPicker by remember { mutableStateOf(false) }
    var paletteTarget by remember(selectedAppName) { mutableStateOf<String?>(null) }

    val windDirections = listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
    val windIconDraft = remember(uiState.weather.windIcons) {
        mutableStateMapOf<String, String?>().apply {
            windDirections.forEach { dir -> put(dir, uiState.weather.windIcons[dir]) }
        }
    }

    val capsuleItems = remember(uiState.apps) {
        uiState.apps + AppSlot(name = "Timer", description = "独立模态页", enabled = true)
    }
    val capsuleScrollState = rememberLazyListState()
    val capsuleOrderKey = remember(capsuleItems) { capsuleItems.map { it.name } }
    var hasSyncedInitialScroll by remember { mutableStateOf(false) }
    var lastScrolledAppName by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(selectedAppName, capsuleOrderKey, isScreenVisible, scrollRequestNonce) {
        val targetIndex = capsuleItems.indexOfFirst { it.name == selectedAppName }
        if (targetIndex < 0) return@LaunchedEffect
        if (!isScreenVisible && hasSyncedInitialScroll) return@LaunchedEffect

        var attempts = 0
        while (capsuleScrollState.layoutInfo.viewportSize.width == 0 && attempts < 10) {
            withFrameNanos {}
            attempts++
        }
        val initialLayout = capsuleScrollState.layoutInfo
        val viewportWidth = (initialLayout.viewportSize.width -
            initialLayout.beforeContentPadding -
            initialLayout.afterContentPadding).coerceAtLeast(0)
        if (viewportWidth == 0) {
            if (isScreenVisible) {
                capsuleScrollState.scrollToItem(targetIndex)
                hasSyncedInitialScroll = true
                lastScrolledAppName = selectedAppName
            }
            return@LaunchedEffect
        }

        val selectionChanged = hasSyncedInitialScroll && lastScrolledAppName != selectedAppName
        val visibleItem = initialLayout.visibleItemsInfo.firstOrNull { it.index == targetIndex }
        val isFullyVisible = visibleItem != null &&
            visibleItem.offset >= 0 &&
            visibleItem.offset + visibleItem.size <= viewportWidth

        if (!isFullyVisible || selectionChanged) {
            val estimatedOffset = if (visibleItem != null) {
                -((viewportWidth - visibleItem.size) / 2).coerceAtLeast(0)
            } else {
                -(viewportWidth / 3)
            }
            if (!hasSyncedInitialScroll || !isScreenVisible) {
                capsuleScrollState.scrollToItem(targetIndex, estimatedOffset)
                if (visibleItem == null) {
                    withFrameNanos {}
                    val updatedLayout = capsuleScrollState.layoutInfo
                    val measured = updatedLayout.visibleItemsInfo.firstOrNull { it.index == targetIndex }
                    if (measured != null) {
                        val updatedWidth = (updatedLayout.viewportSize.width -
                            updatedLayout.beforeContentPadding -
                            updatedLayout.afterContentPadding).coerceAtLeast(0)
                        val centeredOffset = -((updatedWidth - measured.size) / 2).coerceAtLeast(0)
                        capsuleScrollState.scrollToItem(targetIndex, centeredOffset)
                    }
                }
            } else {
                capsuleScrollState.animateScrollToItem(targetIndex, estimatedOffset)
                if (visibleItem == null) {
                    withFrameNanos {}
                    val updatedLayout = capsuleScrollState.layoutInfo
                    val measured = updatedLayout.visibleItemsInfo.firstOrNull { it.index == targetIndex }
                    if (measured != null) {
                        val updatedWidth = (updatedLayout.viewportSize.width -
                            updatedLayout.beforeContentPadding -
                            updatedLayout.afterContentPadding).coerceAtLeast(0)
                        val nowFullyVisible = measured.offset >= 0 &&
                            measured.offset + measured.size <= updatedWidth
                        if (!nowFullyVisible) {
                            val centeredOffset = -((updatedWidth - measured.size) / 2).coerceAtLeast(0)
                            capsuleScrollState.animateScrollToItem(targetIndex, centeredOffset)
                        }
                    }
                }
            }
        }

        if (isScreenVisible) {
            hasSyncedInitialScroll = true
        }
        lastScrolledAppName = selectedAppName
    }

    val scrollState = rememberScrollState()
    val topThresholdPx = with(LocalDensity.current) { 8.dp.roundToPx() }
    val isAtTop by remember(scrollState, topThresholdPx) {
        derivedStateOf { scrollState.value <= topThresholdPx }
    }
    LaunchedEffect(isAtTop) {
        onScrollAtTopChanged(isAtTop)
    }
    var handledScrollToTop by remember { mutableIntStateOf(scrollToTopTrigger) }
    LaunchedEffect(scrollToTopTrigger) {
        if (scrollToTopTrigger != handledScrollToTop) {
            handledScrollToTop = scrollToTopTrigger
            scrollState.animateScrollTo(0)
        }
    }
    val enabledCount = remember(uiState.apps) { uiState.apps.count { it.enabled } }
    val customIconCount = remember(uiState.icons) { uiState.icons.count { !it.builtin } }
    val builtinIconCount = remember(uiState.icons) { uiState.icons.count { it.builtin } }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(start = 16.dp, end = 16.dp, bottom = 108.dp),
            verticalArrangement = Arrangement.spacedBy(tokens.cardGap)
        ) {
            Spacer(modifier = Modifier.statusBarsPadding().height(52.dp))
            if (!isOnline) {
                GlassInfoBanner(
                    text = "未连接时钟 · 当前为预览配置模式",
                    actionText = "连接设备",
                    onAction = onDevicePillClick
                )
            }

            if (!guardMessage.isNullOrBlank()) {
                GlassErrorBanner(text = guardMessage!!)
            }

            // Section 1: Top Horizontal App Switcher Capsule Strip
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "轮换槽位 ($enabledCount/${uiState.apps.size} 启用) · 点选即编辑",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = tokens.secondaryLabel
                    )
                    Text(
                        text = if (selectedAppName == "Timer") {
                            "独立模态页"
                        } else if (slotIndex >= 0) {
                            "第 ${slotIndex + 1} 位"
                        } else {
                            "—"
                        },
                        fontFamily = SplineSansMonoFontFamily,
                        fontSize = 12.sp,
                        color = tokens.secondaryLabel,
                        modifier = Modifier.testTag("apps_slot_pos_label")
                    )
                }

                LazyRow(
                    state = capsuleScrollState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("app_capsule_strip"),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    contentPadding = PaddingValues(vertical = 2.dp)
                ) {
                    itemsIndexed(capsuleItems, key = { _, item -> item.name }) { _, item ->
                        val isSelected = selectedAppName == item.name
                        val isTimer = item.name == "Timer"
                        val pillShape = RoundedCornerShape(999.dp)
                        val pillBg = when {
                            isSelected -> tokens.accent
                            !isTimer && item.enabled -> tokens.glassElevated
                            else -> tokens.glass.copy(alpha = 0.68f)
                        }
                        val contentColor = when {
                            isSelected -> tokens.onAccent
                            !isTimer && item.enabled -> tokens.label
                            else -> tokens.secondaryLabel
                        }
                        val iconTint = when {
                            isSelected -> tokens.onAccent
                            else -> tokens.secondaryLabel
                        }

                        Surface(
                            modifier = Modifier
                                .then(
                                    if (!tokens.opaqueCards && (isSelected || (!isTimer && item.enabled))) {
                                        Modifier.shadow(
                                            elevation = 1.5.dp,
                                            shape = pillShape,
                                            ambientColor = tokens.shadowTint.copy(alpha = 0.05f),
                                            spotColor = tokens.shadowTint.copy(alpha = 0.05f)
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                                .clip(pillShape)
                                .clickable {
                                    guardMessage = null
                                    selectApp(item.name)
                                    scrollRequestNonce++
                                }
                                .testTag("app_pill_${item.name}"),
                            shape = pillShape,
                            color = pillBg,
                            border = if (!isSelected && tokens.glassStroke.alpha > 0f) {
                                BorderStroke(1.dp, tokens.glassStroke)
                            } else {
                                null
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(
                                    horizontal = if (isSelected) 14.dp else 12.dp,
                                    vertical = 8.dp
                                ),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (!isTimer) {
                                    val dotColor = when {
                                        item.isActive -> tokens.orange
                                        item.enabled -> tokens.green
                                        else -> tokens.borderHairline
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(dotColor)
                                    )
                                }
                                Icon(
                                    imageVector = appIconFor(item.name),
                                    contentDescription = null,
                                    tint = iconTint,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = item.name,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = contentColor,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // Section 2: Selected App Header & Basics Card
            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(tokens.bgTop)
                                .border(0.8.dp, tokens.borderHairline, RoundedCornerShape(11.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = appIconFor(selectedAppName),
                                contentDescription = null,
                                tint = tokens.label,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "$selectedAppName · ${appShortTitleZh(selectedAppName)}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = tokens.label,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("apps_detail_title")
                            )
                            val subtitle = when {
                                selectedAppName == "Timer" -> "由设备物理按键触发"
                                currentSlot.isActive -> "正在主屏显示 · 参与轮换"
                                currentSlot.enabled -> "参与主屏轮换"
                                else -> "已停用轮换"
                            }
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (currentSlot.isActive && selectedAppName != "Timer") {
                                    tokens.green
                                } else {
                                    tokens.secondaryLabel
                                }
                            )
                        }
                    }

                    if (selectedAppName != "Timer") {
                        IosSwitch(
                            checked = currentSlot.enabled,
                            enabled = isOnline && !uiState.isWriting,
                            onCheckedChange = { wantEnable ->
                                if (!wantEnable && uiState.apps.count { it.enabled } <= 1) {
                                    guardMessage = "至少保留 1 个启用应用"
                                } else {
                                    guardMessage = null
                                    val updated = uiState.apps.map {
                                        if (it.name == selectedAppName) it.copy(enabled = wantEnable) else it
                                    }
                                    onSaveOrderAndEnabled(updated)
                                }
                            },
                            contentDesc = "参与轮换",
                            modifier = Modifier.testTag("apps_detail_rotate_toggle")
                        )
                    }
                }

                if (selectedAppName != "Timer") {
                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = tokens.separator, thickness = 0.8.dp)
                    Spacer(modifier = Modifier.height(12.dp))

                    // Row 1: Duration
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "独立停留时长",
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.label
                            )
                            Text(
                                text = "0 或 null = 跟随全局 (${formatDurSec(uiState.displayConfig.appDurationMs)})",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.secondaryLabel
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        val durLabel = durationDraft?.let {
                            if (it == 0) "0 (手动)" else formatDurSec(it)
                        } ?: "null (跟随)"
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(tokens.glassElevated)
                                .border(0.8.dp, tokens.borderHairline, RoundedCornerShape(10.dp))
                                .clickable { showDurationDialog = true }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("apps_duration_pill")
                        ) {
                            Text(
                                text = durLabel,
                                fontFamily = SplineSansMonoFontFamily,
                                fontSize = 12.sp,
                                color = tokens.label
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Row 2: Bound icon
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "绑定图标",
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.label
                        )
                        val boundLabel = iconDraft ?: when (selectedAppName) {
                            "Weather" -> "7 类天气图标"
                            "Wind" -> "8 方位图标表"
                            else -> currentSlot.defaultIcon ?: "内置默认"
                        }
                        Row(
                            modifier = Modifier
                                .height(28.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(tokens.glassElevated)
                                .border(0.8.dp, tokens.borderHairline, RoundedCornerShape(999.dp))
                                .clickable { showIconPickerDialog = true }
                                .padding(start = 11.dp, end = 7.dp)
                                .testTag("apps_bound_icon_pill"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = boundLabel,
                                fontFamily = SplineSansMonoFontFamily,
                                fontSize = 12.sp,
                                color = tokens.label,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(
                                imageVector = Icons.Outlined.ChevronRight,
                                contentDescription = "选择图标",
                                tint = tokens.secondaryLabel,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Row 3: Live switch to this app on screen
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "点阵主屏切屏",
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.label
                        )
                        if (currentSlot.isActive) {
                            Box(
                                modifier = Modifier
                                    .height(28.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(tokens.green.copy(alpha = 0.14f))
                                    .padding(horizontal = 11.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "当前显示中",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = tokens.green,
                                    maxLines = 1
                                )
                            }
                        } else {
                            CompactRowActionPill(
                                text = "立即显示",
                                enabled = isOnline && !uiState.isWriting,
                                onClick = { onActivateAppNow(selectedAppName) },
                                modifier = Modifier.testTag("apps_activate_now_button")
                            )
                        }
                    }
                }
            }

            // Section 3: App Specific Settings Card
            GlassCard {
                val (specTitle, specBadge) = when (selectedAppName) {
                    "Time" -> "时间与日期配置" to "$timeFormatDraft · $dateFormatDraft"
                    "Weather" -> "天气数据源" to (uiState.weather.source.takeIf { it != "none" && it.isNotBlank() } ?: "Open-Meteo")
                    "Cuckoo" -> "整点报时动画" to if (currentSlot.enabled) "已启用" else "已停用"
                    "Date" -> "日期与星期显示" to dateFormatDraft
                    "Countdown" -> "倒计时目标与模式" to formatCountdownBadge(currentSlot.settings["remainingSec"])
                    "Wind" -> "风速单位与图标" to formatWindUnitBadge(windUnit)
                    "Counter" -> "当前计数值" to (currentSlot.settings["value"] ?: currentSlot.settings["count"] ?: "0")
                    "Timer" -> "模态页说明" to "仅支持文字颜色"
                    else -> "专属参数" to selectedAppName
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = specTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = tokens.label
                    )
                    Text(
                        text = specBadge,
                        fontFamily = SplineSansMonoFontFamily,
                        fontSize = 12.sp,
                        color = tokens.secondaryLabel
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                when (selectedAppName) {
                    "Time" -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "时间格式",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = tokens.label
                            )
                            Text(
                                text = "${timeFormatSample(timeFormatDraft)} · ${timeFormatHint(timeFormatDraft)}",
                                fontFamily = SplineSansMonoFontFamily,
                                fontSize = 11.sp,
                                color = tokens.secondaryLabel
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            uiState.capabilities.timeFormats.forEach { fmt ->
                                FormatCapsulePill(
                                    label = fmt,
                                    selected = timeFormatDraft == fmt,
                                    onClick = { timeFormatDraft = fmt },
                                    modifier = Modifier.testTag("time_format_pill_$fmt")
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        HorizontalDivider(color = tokens.separator, thickness = 0.8.dp)
                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "日期格式",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = tokens.label
                            )
                            Text(
                                text = "${dateFormatSample(dateFormatDraft)} · ${dateFormatHint(dateFormatDraft)}",
                                fontFamily = SplineSansMonoFontFamily,
                                fontSize = 11.sp,
                                color = tokens.secondaryLabel
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            uiState.capabilities.dateFormats.forEach { fmt ->
                                FormatCapsulePill(
                                    label = fmt,
                                    selected = dateFormatDraft == fmt,
                                    onClick = { dateFormatDraft = fmt },
                                    modifier = Modifier.testTag("time_date_format_pill_$fmt")
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        GlassRow(title = "显示星期指示条", showTopDivider = true) {
                            IosSwitch(
                                checked = showWeekdayDraft,
                                enabled = isOnline && !uiState.isWriting,
                                onCheckedChange = { showWeekdayDraft = it },
                                contentDesc = "显示星期指示条",
                                modifier = Modifier.testTag("time_show_weekday_switch")
                            )
                        }

                        HorizontalDivider(color = tokens.separator, thickness = 0.8.dp)
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "全局文字颜色",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = tokens.label
                                )
                                ColorPreviewDot(hex = globalTextColorDraft, accentBorder = tokens.accent)
                                Text(
                                    text = globalTextColorDraft.trim().ifBlank { "默认白" },
                                    fontFamily = SplineSansMonoFontFamily,
                                    fontSize = 11.sp,
                                    color = tokens.secondaryLabel,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.testTag("global_color_label")
                                )
                            }
                            Text(
                                text = "清除",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Medium,
                                color = if (globalTextColorDraft.isNotBlank()) tokens.accent else tokens.tertiaryLabel,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(enabled = globalTextColorDraft.isNotBlank()) {
                                        globalTextColorDraft = ""
                                    }
                                    .padding(horizontal = 6.dp, vertical = 3.dp)
                                    .testTag("global_clear_color_button")
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        ColorSwatchPicker(
                            selectedHex = globalTextColorDraft,
                            onSelectHex = { globalTextColorDraft = it },
                            onOpenPalette = { paletteTarget = "global" },
                            paletteButtonTag = "global_color_palette_button"
                        )
                    }

                    "Weather" -> {
                        Text(
                            text = "支持自动定位、7 类天气图标映射与手动推送测试。",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.secondaryLabel
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        IosTonalButton(
                            text = "前往天气中心配置坐标与 7 种天气图标 ›",
                            onClick = onOpenWeatherCenter,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    "Cuckoo" -> {
                        Text(
                            text = "整点触发点阵鸟鸣动画，可在音量与免打扰时段内静音。",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.secondaryLabel
                        )
                    }

                    "Date" -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "日期格式",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = tokens.label
                            )
                            Text(
                                text = "${dateFormatSample(dateFormatDraft)} · ${dateFormatHint(dateFormatDraft)}",
                                fontFamily = SplineSansMonoFontFamily,
                                fontSize = 11.sp,
                                color = tokens.secondaryLabel
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            uiState.capabilities.dateFormats.forEach { fmt ->
                                FormatCapsulePill(
                                    label = fmt,
                                    selected = dateFormatDraft == fmt,
                                    onClick = { dateFormatDraft = fmt },
                                    modifier = Modifier.testTag("date_format_pill_$fmt")
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        GlassRow(title = "显示星期指示条", showTopDivider = true) {
                            IosSwitch(
                                checked = showWeekdayDraft,
                                enabled = isOnline && !uiState.isWriting,
                                onCheckedChange = { showWeekdayDraft = it },
                                contentDesc = "显示星期指示条"
                            )
                        }
                    }

                    "Countdown" -> {
                        Text(
                            text = "目标日期时间 (target)",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.secondaryLabel
                        )
                        Spacer(modifier = Modifier.height(5.dp))
                        GlassTextField(
                            value = countdownTarget,
                            onValueChange = { countdownTarget = it },
                            placeholder = "2027-01-01 00:00:00",
                            modifier = Modifier.testTag("countdown_target_input")
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "显示单位 (mode)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.label
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                CapsuleModePill(
                                    label = "days (天)",
                                    selected = countdownMode == "days",
                                    onClick = { countdownMode = "days" },
                                    modifier = Modifier.testTag("countdown_mode_days")
                                )
                                CapsuleModePill(
                                    label = "hours (小时)",
                                    selected = countdownMode == "hours",
                                    onClick = { countdownMode = "hours" },
                                    modifier = Modifier.testTag("countdown_mode_hours")
                                )
                            }
                        }
                    }

                    "Wind" -> {
                        Text(
                            text = "风速单位 (支持 m/s、km/h、mph、knots、bft)",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.secondaryLabel
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("ms", "kmh", "mph", "kn", "bft").forEach { unit ->
                                CapsuleModePill(
                                    label = formatWindUnitBadge(unit),
                                    selected = windUnit == unit,
                                    onClick = { windUnit = unit }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "8 方位风向图标映射（点击轮换绑定）",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.secondaryLabel
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val allIconNames = listOf<String?>(null) + uiState.icons.map { it.name }
                            windDirections.forEach { dir ->
                                val bound = windIconDraft[dir]
                                IconChoiceChip(
                                    label = "$dir: ${bound ?: "默认"}",
                                    selected = bound != null,
                                    onClick = {
                                        val curIdx = allIconNames.indexOf(bound)
                                        windIconDraft[dir] = allIconNames[(curIdx + 1) % allIconNames.size]
                                    }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        IosTonalButton(
                            text = "保存 8 风向图标绑定",
                            enabled = isOnline && !uiState.isWriting,
                            onClick = { onSaveWindIcons(windIconDraft.toMap()) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    "Counter" -> {
                        Text(
                            text = "可通过 API 或设备按键递增/清零，用于桌搭计数展示。",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.secondaryLabel
                        )
                    }

                    else -> {
                        Text(
                            text = "Timer 不参与 7 项主屏轮换，仅在此处配置文字颜色 (textColor)。",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.secondaryLabel
                        )
                    }
                }
            }

            // Section 4: Text Color Override & Save App Card
            GlassCard {
                if (selectedAppName == "Weather") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "天气颜色覆盖",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = tokens.label
                        )
                        val hasWeatherColor = tempColor.isNotBlank() || condColor.isNotBlank()
                        Text(
                            text = "清除",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium,
                            color = if (hasWeatherColor) tokens.accent else tokens.tertiaryLabel,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(enabled = hasWeatherColor) {
                                    tempColor = ""
                                    condColor = ""
                                }
                                .padding(horizontal = 6.dp, vertical = 3.dp)
                                .testTag("weather_clear_color_button")
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("温度文字颜色 (tempColor)", style = MaterialTheme.typography.bodySmall, color = tokens.secondaryLabel)
                    Spacer(modifier = Modifier.height(6.dp))
                    ColorSwatchPicker(
                        selectedHex = tempColor,
                        onSelectHex = { tempColor = it },
                        onOpenPalette = { paletteTarget = "tempColor" },
                        paletteButtonTag = "temp_color_palette_button"
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("天气文字颜色 (conditionColor)", style = MaterialTheme.typography.bodySmall, color = tokens.secondaryLabel)
                    Spacer(modifier = Modifier.height(6.dp))
                    ColorSwatchPicker(
                        selectedHex = condColor,
                        onSelectHex = { condColor = it },
                        onOpenPalette = { paletteTarget = "condColor" },
                        paletteButtonTag = "cond_color_palette_button"
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val weatherColorDesc = listOfNotNull(
                            tempColor.takeIf { it.isNotBlank() }?.let { "温度 $it" },
                            condColor.takeIf { it.isNotBlank() }?.let { "天气 $it" }
                        ).joinToString(" · ").ifBlank { "null · 跟随默认" }
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ColorPreviewDot(hex = tempColor.ifBlank { condColor }, accentBorder = tokens.accent)
                            Text(
                                text = weatherColorDesc,
                                fontFamily = SplineSansMonoFontFamily,
                                fontSize = 12.sp,
                                color = tokens.label,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        SaveAppPillButton(
                            enabled = isOnline && !uiState.isWriting,
                            loading = uiState.isWriting,
                            onClick = {
                                val dur = durationDraft
                                val payload = mapOf(
                                    "tempColor" to tempColor.trim().ifBlank { null },
                                    "conditionColor" to condColor.trim().ifBlank { null }
                                )
                                onSaveDetail(selectedAppName, dur, iconDraft, payload, emptyMap()) { err ->
                                    guardMessage = err
                                }
                            }
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "文字颜色 (textColor)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = tokens.label
                        )
                        Text(
                            text = "清除",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium,
                            color = if (textColor.isNotBlank()) tokens.accent else tokens.tertiaryLabel,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(enabled = textColor.isNotBlank()) { textColor = "" }
                                .padding(horizontal = 6.dp, vertical = 3.dp)
                                .testTag("apps_clear_color_button")
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    ColorSwatchPicker(
                        selectedHex = textColor,
                        onSelectHex = { textColor = it },
                        onOpenPalette = { paletteTarget = "textColor" },
                        paletteButtonTag = "app_color_palette_button"
                    )

                    if (showCustomHexInput) {
                        Spacer(modifier = Modifier.height(8.dp))
                        GlassTextField(
                            value = textColor,
                            onValueChange = { textColor = it },
                            placeholder = "#FFB020（留空使用全局回退）"
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { showCustomHexInput = !showCustomHexInput }
                                .padding(vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ColorPreviewDot(hex = textColor, accentBorder = tokens.accent)
                            val colorText = if (textColor.isBlank()) {
                                "null (跟随默认)"
                            } else {
                                "${textColor.trim().uppercase()} · 自定义覆盖"
                            }
                            Text(
                                text = colorText,
                                fontFamily = SplineSansMonoFontFamily,
                                fontSize = 12.sp,
                                color = tokens.label,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("apps_color_label")
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        SaveAppPillButton(
                            enabled = isOnline && !uiState.isWriting,
                            loading = uiState.isWriting,
                            onClick = {
                                val dur = if (selectedAppName == "Timer") null else durationDraft
                                val payload = when (selectedAppName) {
                                    "Wind" -> mapOf("unit" to windUnit)
                                    "Countdown" -> mapOf(
                                        "target" to countdownTarget.trim(),
                                        "mode" to countdownMode
                                    )
                                    else -> mapOf("textColor" to textColor.trim().ifBlank { null })
                                }
                                val displayFields = when (selectedAppName) {
                                    "Time" -> buildMap<String, Any?> {
                                        val cfg = uiState.displayConfig
                                        if (timeFormatDraft != cfg.timeFormat) put("timeFormat", timeFormatDraft)
                                        if (dateFormatDraft != cfg.dateFormat) put("dateFormat", dateFormatDraft)
                                        if (showWeekdayDraft != cfg.showWeekday) put("showWeekday", showWeekdayDraft)
                                        val normGlobal = globalTextColorDraft.trim().ifBlank { null }
                                        if (normGlobal != cfg.textColor) put("textColor", normGlobal)
                                    }
                                    "Date" -> buildMap<String, Any?> {
                                        val cfg = uiState.displayConfig
                                        if (dateFormatDraft != cfg.dateFormat) put("dateFormat", dateFormatDraft)
                                        if (showWeekdayDraft != cfg.showWeekday) put("showWeekday", showWeekdayDraft)
                                    }
                                    else -> emptyMap()
                                }
                                onSaveDetail(
                                    selectedAppName,
                                    dur,
                                    if (selectedAppName == "Timer") null else iconDraft,
                                    payload,
                                    displayFields
                                ) { err ->
                                    guardMessage = err
                                }
                            }
                        )
                    }
                }
            }

            // Section 5: Compact Icon Library Entry
            val entryShape = RoundedCornerShape(tokens.cardRadius)
            val entryElev = if (tokens.opaqueCards) 0.dp else 1.5.dp
            val entryShadowAlpha = if (tokens.isDark) 0.16f else 0.04f
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (entryElev > 0.dp) {
                            Modifier.shadow(
                                elevation = entryElev,
                                shape = entryShape,
                                ambientColor = tokens.shadowTint.copy(alpha = entryShadowAlpha),
                                spotColor = tokens.shadowTint.copy(alpha = entryShadowAlpha)
                            )
                        } else {
                            Modifier
                        }
                    )
                    .clip(entryShape)
                    .clickable(onClick = onOpenIconLibrary)
                    .testTag("apps_icon_library_card"),
                shape = entryShape,
                color = tokens.glass,
                border = if (tokens.glassStroke.alpha > 0f) BorderStroke(1.dp, tokens.glassStroke) else null
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 13.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Image,
                            contentDescription = null,
                            tint = tokens.label,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = "NCI2 图标库",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = tokens.label
                            )
                            Text(
                                text = "已上传 $customIconCount · 内置 $builtinIconCount",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.secondaryLabel
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.Outlined.ChevronRight,
                        contentDescription = "进入图标库",
                        tint = tokens.secondaryLabel,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        if (onOpenSortSheet == null) {
            CompactToolbar(
                isRootTab = true,
                deviceName = uiState.activeDevice?.displayName ?: uiState.activeDevice?.hostname,
                isOnline = isOnline,
                onDevicePillClick = onDevicePillClick,
                onGearClick = onGearClick,
                modifier = Modifier.align(Alignment.TopCenter),
                trailingContent = {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = tokens.tabBarBg,
                        shadowElevation = if (tokens.opaqueCards) 0.dp else 8.dp,
                        modifier = Modifier
                            .height(38.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .clickable {
                                guardMessage = null
                                showSortSheet = true
                            }
                            .testTag("apps_sort_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.SwapVert,
                                contentDescription = "排序",
                                tint = tokens.label,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "排序",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = tokens.label
                            )
                        }
                    }
                }
            )
        }
    }

    if (onOpenSortSheet == null) {
        AppsSortModalOverlay(
            visible = showSortSheet,
            apps = uiState.apps,
            globalDurationMs = uiState.displayConfig.appDurationMs,
            isOnline = isOnline,
            isWriting = uiState.isWriting,
            onDismiss = { showSortSheet = false },
            onSaveSort = { ordered -> onSaveOrderAndEnabled(ordered) }
        )
    }

    if (showDurationDialog) {
        DurationEditorDialog(
            appName = selectedAppName,
            globalDurationMs = uiState.displayConfig.appDurationMs,
            initialDurationMs = durationDraft,
            onDismiss = { showDurationDialog = false },
            onConfirm = { newDur ->
                durationDraft = newDur
                showDurationDialog = false
            }
        )
    }

    if (showIconPickerDialog) {
        BoundIconPickerDialog(
            appName = selectedAppName,
            selectedIcon = iconDraft,
            defaultIcon = currentSlot.defaultIcon,
            icons = uiState.icons,
            onSelectIcon = { iconDraft = it },
            onOpenLametricPicker = { showLametricPicker = true },
            onOpenIconLibrary = onOpenIconLibrary,
            onDismiss = { showIconPickerDialog = false }
        )
    }

    if (showLametricPicker) {
        LametricPickerDialog(
            lametric = uiState.lametric,
            isOnline = isOnline,
            isWriting = uiState.isWriting,
            onEnsureLoaded = onEnsureLametricLoaded,
            onSearch = onSearchLametric,
            loadFrames = loadLametricFrames,
            onUploadAndSelect = { id, name, w, h, onDone ->
                onUploadLametricIcon(id, name, w, h) { uploadedName ->
                    iconDraft = uploadedName
                    onDone()
                }
            },
            onDismiss = { showLametricPicker = false }
        )
    }

    if (paletteTarget != null) {
        val (dialogTitle, dialogInitialHex) = when (paletteTarget) {
            "global" -> "全局文字调色板" to globalTextColorDraft
            "tempColor" -> "温度文字调色板" to tempColor
            "condColor" -> "天气文字调色板" to condColor
            else -> "$selectedAppName 文字调色板" to textColor
        }
        ColorPaletteDialog(
            title = dialogTitle,
            initialHex = dialogInitialHex,
            onConfirmHex = { confirmed ->
                when (paletteTarget) {
                    "global" -> globalTextColorDraft = confirmed
                    "tempColor" -> tempColor = confirmed
                    "condColor" -> condColor = confirmed
                    else -> textColor = confirmed
                }
            },
            onDismiss = { paletteTarget = null }
        )
    }
}

@Composable
private fun FormatCapsulePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalCuckooTokens.current
    val shape = RoundedCornerShape(999.dp)
    Surface(
        shape = shape,
        color = if (selected) tokens.accent else tokens.glassElevated,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) tokens.accent else tokens.borderHairline
        ),
        modifier = modifier
            .height(34.dp)
            .clip(shape)
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 13.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                fontFamily = SplineSansMonoFontFamily,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) tokens.onAccent else tokens.label,
                maxLines = 1
            )
        }
    }
}

private fun timeFormatSample(fmt: String): String = when (fmt) {
    "HH:mm" -> "21:06"
    "HH:mm:ss" -> "21:06:30"
    "h:mmA" -> "9:06P"
    "h:mm" -> "9:06"
    "HH mm" -> "21 06"
    "24h" -> "21:06"
    "12h" -> "9:06 PM"
    else -> fmt
}

private fun timeFormatHint(fmt: String): String = when (fmt) {
    "HH:mm" -> "24 时制标准"
    "HH:mm:ss" -> "含秒数显示"
    "h:mmA" -> "12 时制 A/P"
    "h:mm" -> "12 时制简洁"
    "HH mm" -> "闪烁分隔"
    "24h" -> "24 小时模式"
    "12h" -> "12 小时模式"
    else -> "自定义"
}

private fun dateFormatSample(fmt: String): String = when (fmt) {
    "MM-DD" -> "12-15"
    "DD.MM" -> "15.12"
    "MM/DD" -> "12/15"
    "YYYY-MM-DD" -> "2026-12-15"
    else -> fmt
}

private fun dateFormatHint(fmt: String): String = when (fmt) {
    "MM-DD" -> "月-日"
    "DD.MM" -> "日.月 欧式"
    "MM/DD" -> "月/日 美式"
    "YYYY-MM-DD" -> "完整年月日"
    else -> "自定义"
}

@Composable
private fun CompactRowActionPill(
    text: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalCuckooTokens.current
    val shape = RoundedCornerShape(999.dp)
    Box(
        modifier = modifier
            .height(28.dp)
            .clip(shape)
            .background(if (enabled) tokens.glassElevated else tokens.glassRecessed)
            .border(0.8.dp, tokens.borderHairline, shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = if (enabled) tokens.label else tokens.tertiaryLabel,
            maxLines = 1
        )
    }
}

@Composable
private fun CapsuleModePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalCuckooTokens.current
    val shape = RoundedCornerShape(999.dp)
    Surface(
        shape = shape,
        color = if (selected) tokens.accent else tokens.glassElevated,
        border = if (!selected) BorderStroke(0.8.dp, tokens.borderHairline) else null,
        modifier = modifier
            .clip(shape)
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) tokens.onAccent else tokens.secondaryLabel,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun ColorPreviewDot(hex: String, accentBorder: Color) {
    val tokens = LocalCuckooTokens.current
    val parsed = remember(hex) { parseHexToColorOrNull(hex) }
    Box(
        modifier = Modifier
            .size(22.dp)
            .clip(CircleShape)
            .background(parsed ?: tokens.glassRecessed)
            .border(
                width = if (parsed != null) 2.dp else 1.dp,
                color = if (parsed != null) accentBorder else tokens.borderHairline,
                shape = CircleShape
            )
    )
}

@Composable
private fun SaveAppPillButton(
    enabled: Boolean,
    loading: Boolean,
    onClick: () -> Unit
) {
    val tokens = LocalCuckooTokens.current
    val shape = RoundedCornerShape(999.dp)
    Surface(
        shape = shape,
        color = if (enabled) tokens.accent else tokens.glassRecessed,
        modifier = Modifier
            .clip(shape)
            .clickable(enabled = enabled && !loading, onClick = onClick)
            .testTag("apps_save_button")
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 15.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(15.dp),
                    strokeWidth = 2.dp,
                    color = tokens.onAccent
                )
            } else {
                Text(
                    text = "保存应用",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (enabled) tokens.onAccent else tokens.tertiaryLabel
                )
            }
        }
    }
}

private fun formatCountdownBadge(remainingSecStr: String?): String {
    val sec = remainingSecStr?.toLongOrNull() ?: return "倒计时"
    if (sec <= 0L) return "已到达"
    val days = sec / 86_400L
    val hours = (sec % 86_400L) / 3_600L
    return if (days > 0L) "剩余 $days 天 ${hours}h" else "剩余 ${hours}h"
}

private fun formatWindUnitBadge(unit: String): String = when (unit) {
    "ms" -> "m/s"
    "kmh" -> "km/h"
    "kn" -> "knots"
    else -> unit
}

internal fun appShortTitleZh(name: String): String = when (name) {
    "Time" -> "时钟"
    "Weather" -> "天气"
    "Cuckoo" -> "报时鸟"
    "Date" -> "日期"
    "Counter" -> "计数器"
    "Countdown" -> "倒计时"
    "Wind" -> "风速"
    "Timer" -> "计时器"
    else -> name
}

internal fun formatDurSec(ms: Int): String {
    if (ms == 0) return "手动"
    return if (ms % 1000 == 0) "${ms / 1000}s" else "${ms / 1000.0}s"
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppDetailScreen(
    appName: String,
    uiState: CuckooUiState,
    onBackToApps: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenIconLibrary: () -> Unit,
    onOpenWeatherCenter: () -> Unit,
    onActivateNow: (String) -> Unit,
    onSaveDetail: (
        name: String,
        durationMs: Int?,
        iconName: String?,
        settings: Map<String, Any?>,
        displayFields: Map<String, Any?>,
        onError: (String?) -> Unit
    ) -> Unit,
    onSaveWindIcons: (Map<String, String?>) -> Unit,
    onEnsureLametricLoaded: () -> Unit = {},
    onSearchLametric: (String, LametricTypeFilter, Int) -> Unit = { _, _, _ -> },
    loadLametricFrames: suspend (id: Int, w: Int, h: Int) -> List<NciRawFrame>? = { _, _, _ -> null },
    onUploadLametricIcon: (id: Int, name: String, w: Int, h: Int, onDone: (String) -> Unit) -> Unit = { _, _, _, _, _ -> }
) {
    val tokens = LocalCuckooTokens.current
    val isOnline = uiState.connectionState == DeviceConnectionState.CONNECTED
    val app = uiState.apps.firstOrNull { it.name == appName }
        ?: AppSlot(name = appName, description = "独立外观配置", enabled = true)

    var followGlobal by remember(app) { mutableStateOf(app.durationMs == null) }
    var durationMsText by remember(app) { mutableStateOf((app.durationMs ?: 7000).toString()) }
    var selectedIcon by remember(app) { mutableStateOf(app.icon) }
    var textColor by remember(app) { mutableStateOf(app.settings["textColor"].orEmpty()) }
    var tempColor by remember(app) { mutableStateOf(app.settings["tempColor"].orEmpty()) }
    var condColor by remember(app) { mutableStateOf(app.settings["conditionColor"].orEmpty()) }
    var windUnit by remember(app) { mutableStateOf(app.settings["unit"] ?: "ms") }
    var countdownTarget by remember(app) { mutableStateOf(app.settings["target"] ?: "2026-12-31 23:59") }
    var countdownMode by remember(app) { mutableStateOf(app.settings["mode"] ?: "days") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var showLametricPicker by remember { mutableStateOf(false) }
    var detailPaletteTarget by remember(appName) { mutableStateOf<String?>(null) }

    val windDirections = listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
    val windIconDraft = remember(uiState.weather.windIcons) {
        mutableStateMapOf<String, String?>().apply {
            windDirections.forEach { dir -> put(dir, uiState.weather.windIcons[dir]) }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        CompactToolbar(
            isRootTab = false,
            pageTitle = "$appName 应用详情",
            showBack = true,
            showGear = false,
            onBackClick = onBackToApps,
            onGearClick = null
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(tokens.cardGap)
        ) {
            if (!errorMsg.isNullOrBlank()) {
                item { GlassErrorBanner(text = errorMsg!!) }
            }

            if (appName != "Timer") {
                item {
                    GlassCard(title = "当前操作") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(app.description, style = MaterialTheme.typography.bodyMedium, color = tokens.label)
                                Text(
                                    text = if (app.isActive) "正在点阵屏上显示" else "当前在轮换队列中",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.secondaryLabel
                                )
                            }
                            CompactRowActionPill(
                                text = "立即显示",
                                enabled = isOnline,
                                onClick = { onActivateNow(appName) },
                                modifier = Modifier.testTag("app_detail_activate_button")
                            )
                        }
                    }
                }

                item {
                    GlassCard(title = "停留时长") {
                        GlassRow(title = "跟随全局轮换时长") {
                            IosSwitch(
                                checked = followGlobal,
                                enabled = isOnline,
                                onCheckedChange = { followGlobal = it },
                                contentDesc = "跟随全局轮换时长"
                            )
                        }
                        if (!followGlobal) {
                            Spacer(modifier = Modifier.height(6.dp))
                            GlassTextField(
                                value = durationMsText,
                                onValueChange = { durationMsText = it.filter { c -> c.isDigit() } },
                                enabled = isOnline,
                                placeholder = "毫秒（例如 8000）"
                            )
                        }
                    }
                }

                item {
                    GlassCard(title = "应用图标") {
                        Text(
                            text = "当前：${selectedIcon ?: "内置默认 (${app.defaultIcon ?: "无"})"}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.label
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            IosTonalButton(
                                text = "在线像素库",
                                onClick = { showLametricPicker = true },
                                modifier = Modifier.testTag("app_detail_lametric_picker")
                            )
                            IosTonalButton(
                                text = "管理图标库 ›",
                                onClick = onOpenIconLibrary,
                                modifier = Modifier.testTag("app_detail_manage_icons")
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            IconChoiceChip(
                                label = "恢复默认",
                                selected = selectedIcon == null,
                                onClick = { selectedIcon = null }
                            )
                            uiState.icons.forEach { ic ->
                                IconChoiceChip(
                                    label = ic.name,
                                    selected = selectedIcon == ic.name,
                                    onClick = { selectedIcon = ic.name }
                                )
                            }
                        }
                    }
                }
            }

            item {
                GlassCard(title = "专属参数") {
                    when (appName) {
                        "Weather" -> {
                            Text("温度文字颜色", style = MaterialTheme.typography.bodySmall, color = tokens.secondaryLabel)
                            Spacer(modifier = Modifier.height(6.dp))
                            ColorSwatchPicker(
                                selectedHex = tempColor,
                                onSelectHex = { tempColor = it },
                                onOpenPalette = { detailPaletteTarget = "tempColor" },
                                paletteButtonTag = "detail_temp_color_palette_button"
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            GlassTextField(value = tempColor, onValueChange = { tempColor = it }, placeholder = "#FFFFFF")
                            Spacer(modifier = Modifier.height(10.dp))
                            Text("天气文字颜色", style = MaterialTheme.typography.bodySmall, color = tokens.secondaryLabel)
                            Spacer(modifier = Modifier.height(6.dp))
                            ColorSwatchPicker(
                                selectedHex = condColor,
                                onSelectHex = { condColor = it },
                                onOpenPalette = { detailPaletteTarget = "condColor" },
                                paletteButtonTag = "detail_cond_color_palette_button"
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            GlassTextField(value = condColor, onValueChange = { condColor = it }, placeholder = "#38BDF8")
                            Spacer(modifier = Modifier.height(10.dp))
                            IosTonalButton(
                                text = "前往天气中心配置坐标与 7 种天气图标 ›",
                                onClick = onOpenWeatherCenter,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        "Wind" -> {
                            Text("风速单位", style = MaterialTheme.typography.bodySmall, color = tokens.secondaryLabel)
                            Spacer(modifier = Modifier.height(6.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("ms", "kmh", "mph", "kn", "bft").forEach { u ->
                                    IconChoiceChip(
                                        label = u,
                                        selected = windUnit == u,
                                        onClick = { windUnit = u }
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text("8 风向图标映射", style = MaterialTheme.typography.bodySmall, color = tokens.secondaryLabel)
                            Spacer(modifier = Modifier.height(6.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                windDirections.forEach { dir ->
                                    val bound = windIconDraft[dir]
                                    val allIconNames = listOf<String?>(null) + uiState.icons.map { it.name }
                                    IconChoiceChip(
                                        label = "$dir: ${bound ?: "默认"}",
                                        selected = bound != null,
                                        onClick = {
                                            val curIdx = allIconNames.indexOf(bound)
                                            windIconDraft[dir] = allIconNames[(curIdx + 1) % allIconNames.size]
                                        }
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            IosTonalButton(
                                text = "保存 8 风向图标绑定",
                                enabled = isOnline,
                                onClick = { onSaveWindIcons(windIconDraft.toMap()) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        "Countdown" -> {
                            Text("目标时刻 (YYYY-MM-DD HH:mm)", style = MaterialTheme.typography.bodySmall, color = tokens.secondaryLabel)
                            Spacer(modifier = Modifier.height(4.dp))
                            GlassTextField(
                                value = countdownTarget,
                                onValueChange = { countdownTarget = it },
                                placeholder = "2026-12-31 23:59"
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("显示粒度", style = MaterialTheme.typography.bodySmall, color = tokens.secondaryLabel)
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                IconChoiceChip("天 (days)", countdownMode == "days") { countdownMode = "days" }
                                IconChoiceChip("小时 (hours)", countdownMode == "hours") { countdownMode = "hours" }
                            }
                            app.settings["remainingSec"]?.let { rem ->
                                Spacer(modifier = Modifier.height(8.dp))
                                GlassKeyValue("距离目标剩余", "$rem 秒")
                            }
                        }

                        else -> {
                            Text("文字颜色（点击色点或输入 #RRGGBB）", style = MaterialTheme.typography.bodySmall, color = tokens.secondaryLabel)
                            Spacer(modifier = Modifier.height(6.dp))
                            ColorSwatchPicker(
                                selectedHex = textColor,
                                onSelectHex = { textColor = it },
                                onOpenPalette = { detailPaletteTarget = "textColor" },
                                paletteButtonTag = "detail_app_color_palette_button"
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            GlassTextField(
                                value = textColor,
                                onValueChange = { textColor = it },
                                placeholder = "#FFB000"
                            )
                        }
                    }
                }
            }

            item {
                IosPrimaryButton(
                    text = if (isOnline) "保存 $appName 设置" else "需连接设备后保存",
                    enabled = isOnline && !uiState.isWriting,
                    loading = uiState.isWriting,
                    onClick = {
                        val dur = if (appName == "Timer" || followGlobal) null else durationMsText.toIntOrNull()
                        val settingsPayload = when (appName) {
                            "Weather" -> mapOf(
                                "tempColor" to tempColor.trim().ifBlank { null },
                                "conditionColor" to condColor.trim().ifBlank { null }
                            )
                            "Wind" -> mapOf("unit" to windUnit)
                            "Countdown" -> mapOf("target" to countdownTarget.trim(), "mode" to countdownMode)
                            else -> mapOf("textColor" to textColor.trim().ifBlank { null })
                        }
                        onSaveDetail(appName, dur, selectedIcon, settingsPayload, emptyMap()) { err ->
                            errorMsg = err
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("app_detail_save_button")
                )
            }
        }
    }

    if (showLametricPicker) {
        LametricPickerDialog(
            lametric = uiState.lametric,
            isOnline = isOnline,
            isWriting = uiState.isWriting,
            onEnsureLoaded = onEnsureLametricLoaded,
            onSearch = onSearchLametric,
            loadFrames = loadLametricFrames,
            onUploadAndSelect = { id, name, w, h, onDone ->
                onUploadLametricIcon(id, name, w, h) { uploadedName ->
                    selectedIcon = uploadedName
                    onDone()
                }
            },
            onDismiss = { showLametricPicker = false }
        )
    }

    if (detailPaletteTarget != null) {
        val (dialogTitle, dialogInitialHex) = when (detailPaletteTarget) {
            "tempColor" -> "温度文字调色板" to tempColor
            "condColor" -> "天气文字调色板" to condColor
            else -> "$appName 文字调色板" to textColor
        }
        ColorPaletteDialog(
            title = dialogTitle,
            initialHex = dialogInitialHex,
            onConfirmHex = { confirmed ->
                when (detailPaletteTarget) {
                    "tempColor" -> tempColor = confirmed
                    "condColor" -> condColor = confirmed
                    else -> textColor = confirmed
                }
            },
            onDismiss = { detailPaletteTarget = null }
        )
    }
}

@Composable
internal fun IconChoiceChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val tokens = LocalCuckooTokens.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) tokens.accent else tokens.glassRecessed,
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = if (selected) tokens.onAccent else tokens.label,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

internal fun appIconFor(name: String): ImageVector = when (name) {
    "Time" -> Icons.Outlined.AccessTime
    "Date" -> Icons.Outlined.CalendarToday
    "Cuckoo" -> Icons.Outlined.AutoAwesome
    "Counter" -> Icons.Outlined.Numbers
    "Weather" -> Icons.Outlined.WbSunny
    "Countdown" -> Icons.Outlined.HourglassBottom
    "Wind" -> Icons.Outlined.Air
    "Timer" -> Icons.Outlined.Timer
    else -> Icons.Outlined.Apps
}
