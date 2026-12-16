package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DragIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.zIndex
import com.example.data.AppSlot
import com.example.data.IconItem
import com.example.ui.components.GlassErrorBanner
import com.example.ui.components.GlassRow
import com.example.ui.components.GlassTextField
import com.example.ui.components.IosPrimaryButton
import com.example.ui.components.IosSwitch
import com.example.ui.components.IosTonalButton
import com.example.ui.theme.LocalCuckooTokens
import kotlin.math.roundToInt

@Composable
fun AppsSortModalOverlay(
    visible: Boolean,
    apps: List<AppSlot>,
    globalDurationMs: Int,
    isOnline: Boolean,
    isWriting: Boolean,
    onDismiss: () -> Unit,
    onSaveSort: (List<AppSlot>) -> Unit
) {
    BackHandler(enabled = visible, onBack = onDismiss)

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(180)),
        exit = fadeOut(tween(160))
    ) {
        val tokens = LocalCuckooTokens.current
        val haptic = LocalHapticFeedback.current
        val density = LocalDensity.current
        val gapPx = with(density) { 6.dp.toPx() }

        val draftAppsState = remember(apps, visible) { mutableStateOf(apps) }
        var draftApps by draftAppsState
        val latestOnSave by rememberUpdatedState(onSaveSort)

        var draggingAppName by remember { mutableStateOf<String?>(null) }
        var dragDeltaY by remember { mutableFloatStateOf(0f) }
        var rowHeightPx by remember { mutableFloatStateOf(with(density) { 54.dp.toPx() }) }
        val itemHeights = remember { mutableStateMapOf<String, Float>() }
        var guardMessage by remember(visible) { mutableStateOf<String?>(null) }

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.BottomCenter
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(tokens.label.copy(alpha = 0.28f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss
                    )
            )
            val sheetShape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .statusBarsPadding()
                    .padding(top = 36.dp)
                    .animateEnterExit(
                        enter = slideInVertically(tween(240, easing = FastOutSlowInEasing)) { (it * 0.35f).roundToInt() },
                        exit = slideOutVertically(tween(180, easing = FastOutSlowInEasing)) { (it * 0.35f).roundToInt() }
                    )
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent()
                                event.changes.forEach { change ->
                                    if (!change.isConsumed) {
                                        change.consume()
                                    }
                                }
                            }
                        }
                    },
                shape = sheetShape,
                color = if (tokens.isDark) tokens.bgMid.copy(alpha = 0.98f) else tokens.bgTop.copy(alpha = 0.97f),
                border = if (tokens.glassStroke.alpha > 0f) BorderStroke(1.dp, tokens.glassStroke) else null,
                shadowElevation = 14.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp)
                        .padding(top = 10.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Sheet handle
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .width(40.dp)
                                .height(4.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(tokens.borderHairline)
                        )
                    }

                    // Header row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "调整轮换顺序",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = tokens.label
                            )
                            Spacer(modifier = Modifier.height(1.dp))
                            Text(
                                text = "长按拖拽调整顺序 · 至少保留 1 个启用",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.secondaryLabel
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(tokens.glassElevated)
                                .border(1.dp, tokens.glassStroke, CircleShape)
                                .clickable(onClick = onDismiss)
                                .semantics { contentDescription = "关闭排序" }
                                .testTag("apps_sort_close_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "关闭排序",
                                tint = tokens.secondaryLabel,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    if (!guardMessage.isNullOrBlank()) {
                        GlassErrorBanner(text = guardMessage!!)
                    }

                    // Reorderable list inside stationary gesture container
                    val scrollState = rememberScrollState()
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(state = scrollState, enabled = draggingAppName == null)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sort_list")
                                .pointerInput(Unit) {
                                    detectDragGesturesAfterLongPress(
                                        onDragStart = { startOffset ->
                                            var yCursor = 0f
                                            var hitApp: AppSlot? = null
                                            for (slot in draftAppsState.value) {
                                                val h = itemHeights[slot.name] ?: rowHeightPx
                                                if (startOffset.y >= yCursor && startOffset.y <= yCursor + h) {
                                                    hitApp = slot
                                                    break
                                                }
                                                yCursor += h + gapPx
                                            }
                                            if (hitApp != null) {
                                                guardMessage = null
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                draggingAppName = hitApp.name
                                                dragDeltaY = 0f
                                            }
                                        },
                                        onDrag = { change, dragAmount ->
                                            val activeName = draggingAppName ?: return@detectDragGesturesAfterLongPress
                                            change.consume()
                                            dragDeltaY += dragAmount.y
                                            val list = draftAppsState.value.toMutableList()
                                            var curIdx = list.indexOfFirst { it.name == activeName }
                                            if (curIdx >= 0) {
                                                var swapped = true
                                                while (swapped) {
                                                    swapped = false
                                                    if (dragDeltaY > 0f && curIdx < list.lastIndex) {
                                                        val nextH = itemHeights[list[curIdx + 1].name] ?: rowHeightPx
                                                        val stepPx = (nextH + gapPx).coerceAtLeast(44f)
                                                        if (dragDeltaY > stepPx * 0.5f) {
                                                            val moved = list.removeAt(curIdx)
                                                            list.add(curIdx + 1, moved)
                                                            curIdx += 1
                                                            dragDeltaY -= stepPx
                                                            swapped = true
                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        }
                                                    } else if (dragDeltaY < 0f && curIdx > 0) {
                                                        val prevH = itemHeights[list[curIdx - 1].name] ?: rowHeightPx
                                                        val stepPx = (prevH + gapPx).coerceAtLeast(44f)
                                                        if (dragDeltaY < -stepPx * 0.5f) {
                                                            val moved = list.removeAt(curIdx)
                                                            list.add(curIdx - 1, moved)
                                                            curIdx -= 1
                                                            dragDeltaY += stepPx
                                                            swapped = true
                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        }
                                                    }
                                                }
                                                if (curIdx == 0 && dragDeltaY < -rowHeightPx * 0.35f) {
                                                    dragDeltaY = -rowHeightPx * 0.35f
                                                } else if (curIdx == list.lastIndex && dragDeltaY > rowHeightPx * 0.35f) {
                                                    dragDeltaY = rowHeightPx * 0.35f
                                                }
                                                if (list != draftAppsState.value) {
                                                    draftAppsState.value = list
                                                }
                                            }
                                        },
                                        onDragEnd = {
                                            draggingAppName = null
                                            dragDeltaY = 0f
                                        },
                                        onDragCancel = {
                                            draggingAppName = null
                                            dragDeltaY = 0f
                                        }
                                    )
                                },
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            draftApps.forEach { app ->
                                key(app.name) {
                                    val isDragging = draggingAppName == app.name
                                    val itemShape = RoundedCornerShape(15.dp)
                                    val itemElev = if (isDragging) 6.dp else if (tokens.opaqueCards) 0.dp else 1.dp
                                    val itemShadowAlpha = if (isDragging) 0.14f else 0.04f

                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .zIndex(if (isDragging) 1f else 0f)
                                            .onSizeChanged { size ->
                                                if (size.height > 0) {
                                                    itemHeights[app.name] = size.height.toFloat()
                                                    if (!isDragging) {
                                                        rowHeightPx = size.height.toFloat()
                                                    }
                                                }
                                            }
                                            .graphicsLayer {
                                                if (isDragging) {
                                                    translationY = dragDeltaY
                                                    scaleX = 1.015f
                                                    scaleY = 1.015f
                                                }
                                            }
                                            .then(
                                                if (itemElev > 0.dp) {
                                                    Modifier.shadow(
                                                        elevation = itemElev,
                                                        shape = itemShape,
                                                        ambientColor = tokens.shadowTint.copy(alpha = itemShadowAlpha),
                                                        spotColor = tokens.shadowTint.copy(alpha = itemShadowAlpha)
                                                    )
                                                } else {
                                                    Modifier
                                                }
                                            )
                                            .testTag("sort_item_${app.name}"),
                                        shape = itemShape,
                                        color = if (app.enabled) tokens.glassElevated else tokens.glass.copy(alpha = 0.72f),
                                        border = if (tokens.glassStroke.alpha > 0f) {
                                            BorderStroke(
                                                width = 1.dp,
                                                color = if (isDragging) tokens.accent.copy(alpha = 0.4f) else tokens.glassStroke
                                            )
                                        } else {
                                            null
                                        }
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 10.dp, vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.DragIndicator,
                                                contentDescription = "长按拖动 ${app.name}",
                                                tint = if (isDragging) tokens.accent else tokens.secondaryLabel.copy(alpha = 0.65f),
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Box(
                                                modifier = Modifier
                                                    .size(30.dp)
                                                    .clip(RoundedCornerShape(9.dp))
                                                    .background(tokens.bgTop)
                                                    .border(0.8.dp, tokens.borderHairline, RoundedCornerShape(9.dp)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = appIconFor(app.name),
                                                    contentDescription = null,
                                                    tint = if (app.enabled) tokens.label else tokens.tertiaryLabel,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(9.dp))
                                            Column(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .alpha(if (app.enabled) 1f else 0.62f)
                                            ) {
                                                Text(
                                                    text = "${app.name} · ${appShortTitleZh(app.name)}",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = tokens.label,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                val sub = if (!app.enabled) {
                                                    "已停用"
                                                } else if (app.durationMs != null) {
                                                    "独立时长 ${formatDurSec(app.durationMs)}"
                                                } else {
                                                    "跟随全局 ${formatDurSec(globalDurationMs)}"
                                                }
                                                Text(
                                                    text = sub,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = tokens.secondaryLabel,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(6.dp))
                                            IosSwitch(
                                                checked = app.enabled,
                                                enabled = true,
                                                onCheckedChange = { wantEnable ->
                                                    if (!wantEnable && draftAppsState.value.count { it.enabled } <= 1) {
                                                        guardMessage = "至少保留 1 个启用应用"
                                                    } else {
                                                        guardMessage = null
                                                        draftAppsState.value = draftAppsState.value.map {
                                                            if (it.name == app.name) it.copy(enabled = wantEnable) else it
                                                        }
                                                    }
                                                },
                                                contentDesc = "启用 ${app.name}",
                                                modifier = Modifier.testTag("sort_switch_${app.name}")
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Bottom action buttons
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IosTonalButton(
                            text = "取消",
                            onClick = onDismiss,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 44.dp)
                                .testTag("apps_sort_cancel_button")
                        )
                        IosPrimaryButton(
                            text = if (isOnline) "保存排序" else "未连接设备",
                            enabled = isOnline && !isWriting,
                            loading = isWriting,
                            onClick = {
                                latestOnSave(draftAppsState.value)
                                onDismiss()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 44.dp)
                                .testTag("apps_sort_save_button")
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DurationEditorDialog(
    appName: String,
    globalDurationMs: Int,
    initialDurationMs: Int?,
    onDismiss: () -> Unit,
    onConfirm: (Int?) -> Unit
) {
    val tokens = LocalCuckooTokens.current
    var followGlobal by remember { mutableStateOf(initialDurationMs == null) }
    var msText by remember { mutableStateOf((initialDurationMs ?: globalDurationMs).toString()) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = if (tokens.isDark) tokens.bgMid else tokens.bgTop,
            border = if (tokens.glassStroke.alpha > 0f) BorderStroke(1.dp, tokens.glassStroke) else null
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "$appName · 独立停留时长",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = tokens.label
                )
                GlassRow(
                    title = "跟随全局轮换时长",
                    subtitle = "当前全局为 ${formatDurSec(globalDurationMs)}"
                ) {
                    IosSwitch(
                        checked = followGlobal,
                        onCheckedChange = { followGlobal = it },
                        contentDesc = "跟随全局轮换时长"
                    )
                }
                if (!followGlobal) {
                    GlassTextField(
                        value = msText,
                        onValueChange = { msText = it.filter { c -> c.isDigit() } },
                        placeholder = "毫秒（0 = 手动，如 10000）"
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            0 to "手动 (0)",
                            5000 to "5s",
                            10000 to "10s",
                            15000 to "15s",
                            30000 to "30s"
                        ).forEach { (ms, label) ->
                            IconChoiceChip(
                                label = label,
                                selected = msText.toIntOrNull() == ms,
                                onClick = { msText = ms.toString() }
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IosTonalButton(
                        text = "取消",
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    )
                    IosPrimaryButton(
                        text = "确定",
                        onClick = {
                            val result = if (followGlobal) null else (msText.toIntOrNull() ?: globalDurationMs)
                            onConfirm(result)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun BoundIconPickerDialog(
    appName: String,
    selectedIcon: String?,
    defaultIcon: String?,
    icons: List<IconItem>,
    onSelectIcon: (String?) -> Unit,
    onOpenLametricPicker: () -> Unit,
    onOpenIconLibrary: () -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalCuckooTokens.current
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = if (tokens.isDark) tokens.bgMid else tokens.bgTop,
            border = if (tokens.glassStroke.alpha > 0f) BorderStroke(1.dp, tokens.glassStroke) else null
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "$appName · 绑定图标",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = tokens.label
                )
                Text(
                    text = "当前：${selectedIcon ?: "内置默认 (${defaultIcon ?: "无"})"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.secondaryLabel
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IosTonalButton(
                        text = "在线像素库",
                        onClick = {
                            onDismiss()
                            onOpenLametricPicker()
                        },
                        modifier = Modifier.weight(1f)
                    )
                    IosTonalButton(
                        text = "管理图标库 ›",
                        onClick = {
                            onDismiss()
                            onOpenIconLibrary()
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 220.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        IconChoiceChip(
                            label = "恢复默认",
                            selected = selectedIcon == null,
                            onClick = {
                                onSelectIcon(null)
                                onDismiss()
                            }
                        )
                        icons.forEach { ic ->
                            IconChoiceChip(
                                label = ic.name,
                                selected = selectedIcon == ic.name,
                                onClick = {
                                    onSelectIcon(ic.name)
                                    onDismiss()
                                }
                            )
                        }
                    }
                }
                IosTonalButton(
                    text = "关闭",
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
