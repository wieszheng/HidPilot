package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.LametricCatalogItem
import com.example.data.LametricTypeFilter
import com.example.data.NciConverter
import com.example.data.NciRawFrame
import com.example.ui.LametricUiState
import com.example.ui.theme.LocalCuckooTokens
import com.example.ui.theme.MatrixBg
import com.example.ui.theme.MatrixIdlePixel
import com.example.ui.theme.MatrixShellTop
import com.example.ui.theme.SplineSansMonoFontFamily
import kotlinx.coroutines.delay

@Composable
fun LametricMatrixCanvas(
    frames: List<NciRawFrame>?,
    width: Int = 8,
    height: Int = 8,
    animate: Boolean = true,
    modifier: Modifier = Modifier
) {
    var frameIndex by remember(frames) { mutableIntStateOf(0) }

    LaunchedEffect(frames, animate) {
        frameIndex = 0
        if (animate && frames != null && frames.size > 1) {
            while (true) {
                val cur = frames.getOrNull(frameIndex)
                val waitMs = (cur?.delayMs ?: 200).coerceIn(30, 5000).toLong()
                delay(waitMs)
                frameIndex = (frameIndex + 1) % frames.size
            }
        }
    }

    val activeFrame = frames?.getOrNull(frameIndex)
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(
                Brush.verticalGradient(colors = listOf(MatrixShellTop, MatrixBg))
            )
            .padding(5.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .aspectRatio(width.toFloat() / height.toFloat())
        ) {
            val cw = size.width / width
            val ch = size.height / height
            val gap = (cw * 0.14f).coerceAtLeast(1.dp.toPx())
            val dotW = (cw - gap).coerceAtLeast(1f)
            val dotH = (ch - gap).coerceAtLeast(1f)
            val corner = 1.5.dp.toPx()

            for (y in 0 until height) {
                for (x in 0 until width) {
                    val idx = y * width + x
                    val argb = activeFrame?.pixels?.getOrNull(idx) ?: 0
                    val alpha = (argb ushr 24) and 0xFF
                    val color = if (alpha >= 64) {
                        Color(
                            red = ((argb ushr 16) and 0xFF) / 255f,
                            green = ((argb ushr 8) and 0xFF) / 255f,
                            blue = (argb and 0xFF) / 255f,
                            alpha = 1f
                        )
                    } else {
                        MatrixIdlePixel
                    }
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(x * cw + gap * 0.5f, y * ch + gap * 0.5f),
                        size = Size(dotW, dotH),
                        cornerRadius = CornerRadius(corner, corner)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LametricSearchHeaderCard(
    lametric: LametricUiState,
    onQueryChange: (String) -> Unit,
    onTypeFilterChange: (LametricTypeFilter) -> Unit,
    onRefresh: () -> Unit
) {
    val tokens = LocalCuckooTokens.current
    GlassCard(title = "像素图标库") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = when {
                    lametric.ready -> "内置 ${lametric.stats.totalIcons} 图标（动图 ${lametric.stats.gifCount} · 静图 ${lametric.stats.pngCount}）"
                    lametric.isLoading -> "正在加载图标列表…"
                    else -> "内置像素图标库，随时预览并上传至时钟"
                },
                style = MaterialTheme.typography.bodySmall,
                color = tokens.secondaryLabel,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onRefresh,
                enabled = !lametric.isLoading,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Refresh,
                    contentDescription = "刷新图标库",
                    tint = tokens.accent,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        GlassTextField(
            value = lametric.query,
            onValueChange = onQueryChange,
            placeholder = "搜索英文名、分类或 ID（如 sun / clock / 230）",
            modifier = Modifier.testTag("lametric_search_input")
        )

        Spacer(modifier = Modifier.height(8.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            LametricTypeFilter.entries.forEach { filter ->
                val selected = lametric.typeFilter == filter
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (selected) tokens.accent else tokens.glassRecessed,
                    modifier = Modifier.clickable { onTypeFilterChange(filter) }
                ) {
                    Text(
                        text = filter.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) tokens.onAccent else tokens.secondaryLabel,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
            if (lametric.ready) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(tokens.glassRecessed)
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "匹配 ${lametric.totalMatched} 项",
                        style = MaterialTheme.typography.labelMedium,
                        color = tokens.tertiaryLabel
                    )
                }
            }
        }
    }
}

@Composable
fun LametricGridRow(
    items: List<LametricCatalogItem>,
    loadFrames: suspend (id: Int, w: Int, h: Int) -> List<NciRawFrame>?,
    onSelectItem: (LametricCatalogItem) -> Unit
) {
    val tokens = LocalCuckooTokens.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        for (col in 0 until 3) {
            val item = items.getOrNull(col)
            if (item == null) {
                Spacer(modifier = Modifier.weight(1f))
            } else {
                var frames by remember(item.id) { mutableStateOf<List<NciRawFrame>?>(null) }
                LaunchedEffect(item.id) {
                    frames = loadFrames(item.id, 8, 8)
                }

                val shape = RoundedCornerShape(18.dp)
                val shadowAlpha = if (tokens.isDark) 0.14f else 0.04f
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .then(
                            if (tokens.opaqueCards) Modifier else Modifier.shadow(
                                elevation = 1.5.dp,
                                shape = shape,
                                ambientColor = tokens.shadowTint.copy(alpha = shadowAlpha),
                                spotColor = tokens.shadowTint.copy(alpha = shadowAlpha)
                            )
                        )
                        .clickable { onSelectItem(item) }
                        .testTag("lametric_item_${item.id}"),
                    shape = shape,
                    color = tokens.glass,
                    border = if (tokens.glassStroke.alpha > 0f) BorderStroke(1.dp, tokens.glassStroke) else null,
                    shadowElevation = 0.dp
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier.size(56.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            LametricMatrixCanvas(
                                frames = frames,
                                width = 8,
                                height = 8,
                                animate = true,
                                modifier = Modifier.fillMaxSize()
                            )
                            if (frames == null) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    strokeWidth = 1.5.dp,
                                    color = tokens.accent.copy(alpha = 0.7f)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(7.dp))

                        Text(
                            text = item.title.ifBlank { "#${item.id}" },
                            style = MaterialTheme.typography.labelMedium,
                            color = tokens.label,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(modifier = Modifier.height(3.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "#${item.id}",
                                fontFamily = SplineSansMonoFontFamily,
                                fontSize = 10.sp,
                                color = tokens.tertiaryLabel
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(
                                        if (item.isGif) tokens.accent.copy(alpha = 0.12f) else tokens.glassRecessed
                                    )
                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = if (item.isGif) "GIF" else "PNG",
                                    fontFamily = SplineSansMonoFontFamily,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (item.isGif) tokens.label else tokens.tertiaryLabel
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LametricPaginationCard(
    page: Int,
    totalPages: Int,
    onPrev: () -> Unit,
    onNext: () -> Unit
) {
    val tokens = LocalCuckooTokens.current
    val shape = RoundedCornerShape(18.dp)
    val shadowAlpha = if (tokens.isDark) 0.14f else 0.04f
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (tokens.opaqueCards) Modifier else Modifier.shadow(
                    elevation = 1.5.dp,
                    shape = shape,
                    ambientColor = tokens.shadowTint.copy(alpha = shadowAlpha),
                    spotColor = tokens.shadowTint.copy(alpha = shadowAlpha)
                )
            ),
        shape = shape,
        color = tokens.glass,
        border = if (tokens.glassStroke.alpha > 0f) BorderStroke(1.dp, tokens.glassStroke) else null,
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IosTonalButton(
                text = "上一页",
                enabled = page > 1,
                leadingIcon = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                onClick = onPrev
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(tokens.glassRecessed)
                    .padding(horizontal = 12.dp, vertical = 5.dp)
            ) {
                Text(
                    text = "$page / $totalPages",
                    fontFamily = SplineSansMonoFontFamily,
                    fontSize = 12.sp,
                    color = tokens.secondaryLabel,
                    fontWeight = FontWeight.SemiBold
                )
            }
            IosTonalButton(
                text = "下一页",
                enabled = page < totalPages,
                trailingIcon = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                onClick = onNext
            )
        }
    }
}

@Composable
fun LametricDetailUploadDialog(
    item: LametricCatalogItem,
    isOnline: Boolean,
    isWriting: Boolean,
    confirmText: String = "上传到时钟",
    loadFrames: suspend (id: Int, w: Int, h: Int) -> List<NciRawFrame>?,
    onUpload: (id: Int, name: String, width: Int, height: Int) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalCuckooTokens.current
    var targetWidth by remember(item.id) { mutableIntStateOf(8) }
    val framesByWidth = remember(item.id) { mutableStateMapOf<Int, List<NciRawFrame>>() }
    val failedWidths = remember(item.id) { mutableStateMapOf<Int, Boolean>() }
    var isPlaying by remember(item.id) { mutableStateOf(true) }
    var iconName by remember(item.id) { mutableStateOf(suggestIconName(item)) }

    LaunchedEffect(item.id, targetWidth) {
        if (framesByWidth[targetWidth] == null) {
            failedWidths.remove(targetWidth)
            val loaded = loadFrames(item.id, targetWidth, 8)
            if (loaded != null) {
                framesByWidth[targetWidth] = loaded
            } else {
                failedWidths[targetWidth] = true
            }
        }
        val otherWidth = if (targetWidth == 8) 32 else 8
        if (framesByWidth[otherWidth] == null && failedWidths[otherWidth] != true) {
            val prefetched = loadFrames(item.id, otherWidth, 8)
            if (prefetched != null) {
                framesByWidth[otherWidth] = prefetched
            }
        }
    }

    val frames = framesByWidth[targetWidth]
    val build8 = remember(framesByWidth[8]) {
        framesByWidth[8]?.let {
            runCatching { NciConverter.buildNci2(it, width = 8, height = 8) }.getOrNull()
        }
    }
    val build32 = remember(framesByWidth[32]) {
        framesByWidth[32]?.let {
            runCatching { NciConverter.buildNci2(it, width = 32, height = 8) }.getOrNull()
        }
    }
    val previewBuild = if (targetWidth == 32) build32 else build8

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .widthIn(max = 420.dp)
                .testTag("lametric_detail_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = tokens.bgMid,
            border = if (tokens.glassStroke.alpha > 0f) BorderStroke(1.dp, tokens.glassStroke) else null,
            shadowElevation = 4.dp
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = item.title.ifBlank { "像素图标" },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = tokens.label,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            GlassPill(text = "#${item.id}")
                            GlassPill(
                                text = if (item.isGif) "动态 GIF" else "静态 PNG",
                                textColor = if (item.isGif) tokens.accent else tokens.secondaryLabel
                            )
                            if (!item.category.isNullOrBlank()) {
                                GlassPill(text = item.category)
                            }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(tokens.glassRecessed)
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "关闭",
                            tint = tokens.secondaryLabel,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                // Pure-Black LED Dot-Matrix Preview Stage (fixed height to prevent dialog jump)
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(136.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MatrixBg)
                        .testTag("lametric_preview_stage"),
                    contentAlignment = Alignment.Center
                ) {
                    val morphSpec = remember {
                        spring<Dp>(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    }
                    val squareSize = 116.dp
                    val maxWideWidth = (maxWidth - 28.dp).coerceAtLeast(160.dp)
                    val wideHeight = ((maxWideWidth - 10.dp) / 4f + 10.dp).coerceIn(56.dp, 68.dp)
                    val wideWidth = ((wideHeight - 10.dp) * 4f + 10.dp).coerceAtMost(maxWideWidth)
                    val animatedWidth by animateDpAsState(
                        targetValue = if (targetWidth == 32) wideWidth else squareSize,
                        animationSpec = morphSpec,
                        label = "previewMatrixWidth"
                    )
                    val animatedHeight by animateDpAsState(
                        targetValue = if (targetWidth == 32) wideHeight else squareSize,
                        animationSpec = morphSpec,
                        label = "previewMatrixHeight"
                    )

                    Box(
                        modifier = Modifier.size(width = animatedWidth, height = animatedHeight),
                        contentAlignment = Alignment.Center
                    ) {
                        Crossfade(
                            targetState = targetWidth,
                            animationSpec = tween(180),
                            label = "previewMatrixCrossfade"
                        ) { w ->
                            LametricMatrixCanvas(
                                frames = framesByWidth[w],
                                width = w,
                                height = 8,
                                animate = isPlaying,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        if (frames == null && failedWidths[targetWidth] != true) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = tokens.accent
                            )
                        }
                    }

                    val isAnimatedIcon = (frames?.size ?: framesByWidth.values.firstOrNull()?.size ?: 0) > 1
                    androidx.compose.animation.AnimatedVisibility(
                        visible = isAnimatedIcon,
                        enter = fadeIn(tween(150)),
                        exit = fadeOut(tween(150)),
                        modifier = Modifier.align(Alignment.BottomEnd)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable { isPlaying = !isPlaying }
                                .padding(end = 8.dp, bottom = 6.dp),
                            contentAlignment = Alignment.BottomEnd
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                                    contentDescription = if (isPlaying) "暂停动画" else "播放动画",
                                    tint = Color.White,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }

                // Target Dimensions & Metadata Strip
                IosSegmentedControl(
                    options = listOf("8×8 图标", "32×8 全屏"),
                    selectedIndex = if (targetWidth == 32) 1 else 0,
                    onSelect = { idx -> targetWidth = if (idx == 1) 32 else 8 }
                )

                val metaLine = when {
                    previewBuild != null -> {
                        val sizeText = if (previewBuild.bytes.size >= 1024) {
                            String.format("%.1f KB", previewBuild.bytes.size / 1024f)
                        } else {
                            "${previewBuild.bytes.size} B"
                        }
                        val frameText = if (previewBuild.frameCount > 1) {
                            val ms = if (previewBuild.hasVarTime) "动态帧率" else "${if (previewBuild.headerFrameMs == 0) 200 else previewBuild.headerFrameMs}ms/帧"
                            "${previewBuild.frameCount} 帧 · $ms"
                        } else {
                            "单帧静图"
                        }
                        "${previewBuild.width}×${previewBuild.height} 点阵 · $frameText · 约 $sizeText"
                    }
                    failedWidths[targetWidth] == true -> "${targetWidth}×8 点阵 · 预览加载失败"
                    else -> "${targetWidth}×8 点阵 · 正在生成预览…"
                }

                Text(
                    text = metaLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.secondaryLabel,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("lametric_detail_meta")
                )

                // Icon Name Input
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "保存名称（上传至时钟图标库）",
                        style = MaterialTheme.typography.labelMedium,
                        color = tokens.secondaryLabel
                    )
                    GlassTextField(
                        value = iconName,
                        onValueChange = { raw ->
                            iconName = raw.replace(Regex("[^A-Za-z0-9_-]"), "_").take(31)
                        },
                        placeholder = "支持字母、数字、下划线（1..31 位）"
                    )
                }

                if (iconName.trim() == "boot") {
                    GlassWarnBox("名称为 boot 将替换时钟的开机启动动画。")
                }

                if (!isOnline) {
                    Text(
                        text = "当前未连接设备，连接时钟后即可上传。",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.orange
                    )
                }

                // Footer Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IosTonalButton(
                        text = "关闭",
                        onClick = onDismiss,
                        modifier = Modifier.weight(0.9f)
                    )
                    IosPrimaryButton(
                        text = confirmText,
                        enabled = isOnline && !isWriting && frames != null && iconName.trim().isNotBlank(),
                        loading = isWriting,
                        onClick = { onUpload(item.id, iconName.trim(), targetWidth, 8) },
                        modifier = Modifier
                            .weight(1.4f)
                            .testTag("lametric_detail_confirm_button")
                    )
                }
            }
        }
    }
}

@Composable
fun LametricPickerDialog(
    lametric: LametricUiState,
    isOnline: Boolean,
    isWriting: Boolean,
    onEnsureLoaded: () -> Unit,
    onSearch: (String, LametricTypeFilter, Int) -> Unit,
    loadFrames: suspend (id: Int, w: Int, h: Int) -> List<NciRawFrame>?,
    onUploadAndSelect: (id: Int, name: String, width: Int, height: Int, onDone: () -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalCuckooTokens.current
    var selectedItem by remember { mutableStateOf<LametricCatalogItem?>(null) }

    LaunchedEffect(Unit) {
        onEnsureLoaded()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 24.dp)
                .heightIn(min = 420.dp, max = 680.dp),
            shape = RoundedCornerShape(22.dp),
            color = tokens.bgMid,
            border = if (tokens.glassStroke.alpha > 0f) BorderStroke(1.dp, tokens.glassStroke) else null,
            shadowElevation = 4.dp
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "选择像素图标",
                            style = MaterialTheme.typography.titleMedium,
                            color = tokens.label,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "上传后自动绑定到当前应用",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.secondaryLabel
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "关闭",
                            tint = tokens.secondaryLabel
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        LametricSearchHeaderCard(
                            lametric = lametric,
                            onQueryChange = { onSearch(it, lametric.typeFilter, 1) },
                            onTypeFilterChange = { onSearch(lametric.query, it, 1) },
                            onRefresh = { onSearch(lametric.query, lametric.typeFilter, lametric.page) }
                        )
                    }

                    if (!lametric.error.isNullOrBlank()) {
                        item { GlassErrorBanner(text = lametric.error) }
                    }

                    if (lametric.isLoading && lametric.items.isEmpty()) {
                        item {
                            GlassCard {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 18.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = tokens.accent
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = "正在加载像素图标…",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.secondaryLabel
                                    )
                                }
                            }
                        }
                    } else if (lametric.items.isEmpty()) {
                        item {
                            GlassCard {
                                GlassNoteBox("未找到匹配的像素图标，可尝试其他关键词或数字 ID。")
                            }
                        }
                    } else {
                        items(lametric.items.chunked(3), key = { row -> row.joinToString("_") { it.id.toString() } }) { rowItems ->
                            LametricGridRow(
                                items = rowItems,
                                loadFrames = loadFrames,
                                onSelectItem = { selectedItem = it }
                            )
                        }

                        item {
                            LametricPaginationCard(
                                page = lametric.page,
                                totalPages = lametric.totalPages,
                                onPrev = { onSearch(lametric.query, lametric.typeFilter, lametric.page - 1) },
                                onNext = { onSearch(lametric.query, lametric.typeFilter, lametric.page + 1) }
                            )
                        }
                    }
                }
            }
        }
    }

    selectedItem?.let { item ->
        LametricDetailUploadDialog(
            item = item,
            isOnline = isOnline,
            isWriting = isWriting,
            confirmText = "上传并绑定",
            loadFrames = loadFrames,
            onUpload = { id, name, w, h ->
                onUploadAndSelect(id, name, w, h) {
                    selectedItem = null
                    onDismiss()
                }
            },
            onDismiss = { selectedItem = null }
        )
    }
}

private fun suggestIconName(item: LametricCatalogItem): String {
    val slug = item.title
        .lowercase()
        .replace(Regex("[^a-z0-9]+"), "_")
        .trim('_')
        .take(20)
    return if (slug.isNotBlank()) "lm_${slug}_${item.id}".take(31) else "lm_${item.id}"
}
