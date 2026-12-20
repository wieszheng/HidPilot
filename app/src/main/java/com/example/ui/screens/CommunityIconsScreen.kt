package com.example.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DeviceConnectionState
import com.example.data.IconItem
import com.example.data.LametricCatalogItem
import com.example.data.LametricTypeFilter
import com.example.data.NciRawFrame
import com.example.ui.CuckooUiState
import com.example.ui.components.CompactToolbar
import com.example.ui.components.EndpointChip
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassErrorBanner
import com.example.ui.components.GlassInfoBanner
import com.example.ui.components.GlassNoteBox
import com.example.ui.components.GlassPill
import com.example.ui.components.GlassTextField
import com.example.ui.components.GlassWarnBox
import com.example.ui.components.IosPrimaryButton
import com.example.ui.components.IosSegmentedControl
import com.example.ui.components.LametricDetailUploadDialog
import com.example.ui.components.LametricGridRow
import com.example.ui.components.LametricMatrixCanvas
import com.example.ui.components.MiniIconThumbnail
import com.example.ui.theme.LocalCuckooTokens
import com.example.ui.theme.MatrixAmber
import com.example.ui.theme.MatrixBg
import com.example.ui.theme.SplineSansMonoFontFamily

private data class CommunityTopicPreset(
    val label: String,
    val keyword: String
)

private val CommunityTopics = listOf(
    CommunityTopicPreset("时钟", "clock"),
    CommunityTopicPreset("天气", "sun"),
    CommunityTopicPreset("日历", "calendar"),
    CommunityTopicPreset("像素游戏", "pacman"),
    CommunityTopicPreset("爱心", "heart"),
    CommunityTopicPreset("猫咪", "cat")
)

private val FeaturedCommunityIcons = listOf(
    LametricCatalogItem(id = 50, title = "Sun", isGif = false, category = "weather"),
    LametricCatalogItem(id = 82, title = "Clock", isGif = true, category = "time"),
    LametricCatalogItem(id = 61, title = "Heart", isGif = true, category = "emoji"),
    LametricCatalogItem(id = 1060, title = "Pacman Eat", isGif = true, category = "game")
)

/**
 * 社区页 — 按 Pearl Satin 设计稿打造的像素图标库（LaMetric 社区像素图标浏览、检索、预览与一键上传）。
 */
@Composable
fun CommunityIconsScreen(
    uiState: CuckooUiState,
    onDevicePillClick: () -> Unit,
    onGearClick: () -> Unit,
    onEnsureLametricLoaded: () -> Unit = {},
    onSearchLametric: (String, LametricTypeFilter, Int) -> Unit = { _, _, _ -> },
    onLoadMoreLametric: () -> Unit = {},
    loadLametricFrames: suspend (id: Int, w: Int, h: Int) -> List<NciRawFrame>? = { _, _, _ -> null },
    onUploadLametricIcon: (id: Int, name: String, w: Int, h: Int, onDone: (String) -> Unit) -> Unit = { _, _, _, _, _ -> },
    scrollToTopTrigger: Int = 0,
    onScrollAtTopChanged: (Boolean) -> Unit = {}
) {
    val tokens = LocalCuckooTokens.current
    val isOnline = uiState.connectionState == DeviceConnectionState.CONNECTED
    var selectedLametricItem by remember { mutableStateOf<LametricCatalogItem?>(null) }
    val listState = rememberLazyListState()
    val topThresholdPx = with(LocalDensity.current) { 8.dp.roundToPx() }

    LaunchedEffect(Unit) {
        onEnsureLametricLoaded()
    }

    val lametric = uiState.lametric
    val chunkedRows = remember(lametric.items) {
        lametric.items.distinctBy { it.id }.chunked(3)
    }

    var lastQuery by remember { mutableStateOf(lametric.query) }
    var lastFilter by remember { mutableStateOf(lametric.typeFilter) }
    LaunchedEffect(lametric.query, lametric.typeFilter) {
        if (lametric.query != lastQuery || lametric.typeFilter != lastFilter) {
            lastQuery = lametric.query
            lastFilter = lametric.typeFilter
            if (listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0) {
                listState.scrollToItem(0)
            }
        }
    }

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
            if (listState.firstVisibleItemIndex > 8) {
                listState.scrollToItem(8)
            }
            listState.animateScrollToItem(0)
        }
    }

    val shouldLoadMore by remember(
        listState,
        lametric.hasMore,
        lametric.isLoading,
        lametric.isLoadingMore,
        lametric.error
    ) {
        derivedStateOf {
            if (!lametric.hasMore || lametric.isLoading || lametric.isLoadingMore || lametric.error != null) {
                false
            } else {
                val layoutInfo = listState.layoutInfo
                val totalItems = layoutInfo.totalItemsCount
                val lastVisibleIndex = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
                totalItems > 0 && lastVisibleIndex >= totalItems - 4
            }
        }
    }
    LaunchedEffect(shouldLoadMore, lametric.page, lametric.items.size) {
        if (shouldLoadMore) {
            onLoadMoreLametric()
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .testTag("community_lazy_list"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 0.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(tokens.cardGap)
    ) {
        item {
            Spacer(modifier = Modifier.statusBarsPadding().height(48.dp))
        }
        if (!isOnline) {
                item {
                    GlassInfoBanner(
                        text = "未连接时钟 · 可自由浏览与预览社区像素图标，连接后即可上传",
                        actionText = "连接设备",
                        onAction = onDevicePillClick
                    )
                }
            }

            // 1. Search & Category Filter Pills (Pearl Satin)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    PearlSearchBar(
                        query = lametric.query,
                        isLoading = lametric.isLoading,
                        onQueryChange = { onSearchLametric(it, lametric.typeFilter, 1) },
                        onRefresh = { onSearchLametric(lametric.query, lametric.typeFilter, 1) }
                    )

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        item {
                            val isAllSelected =
                                lametric.typeFilter == LametricTypeFilter.ALL && lametric.query.isBlank()
                            CommunityFilterPill(
                                label = "全部",
                                selected = isAllSelected,
                                onClick = { onSearchLametric("", LametricTypeFilter.ALL, 1) },
                                modifier = Modifier.testTag("community_filter_all")
                            )
                        }
                        item {
                            CommunityFilterPill(
                                label = "动态 GIF",
                                selected = lametric.typeFilter == LametricTypeFilter.GIF,
                                onClick = {
                                    val nextFilter = if (lametric.typeFilter == LametricTypeFilter.GIF) {
                                        LametricTypeFilter.ALL
                                    } else {
                                        LametricTypeFilter.GIF
                                    }
                                    onSearchLametric(lametric.query, nextFilter, 1)
                                },
                                modifier = Modifier.testTag("community_filter_gif")
                            )
                        }
                        item {
                            CommunityFilterPill(
                                label = "静态 PNG",
                                selected = lametric.typeFilter == LametricTypeFilter.PNG,
                                onClick = {
                                    val nextFilter = if (lametric.typeFilter == LametricTypeFilter.PNG) {
                                        LametricTypeFilter.ALL
                                    } else {
                                        LametricTypeFilter.PNG
                                    }
                                    onSearchLametric(lametric.query, nextFilter, 1)
                                },
                                modifier = Modifier.testTag("community_filter_png")
                            )
                        }
                        items(CommunityTopics, key = { it.keyword }) { topic ->
                            val selected = lametric.query.equals(topic.keyword, ignoreCase = true)
                            CommunityFilterPill(
                                label = topic.label,
                                selected = selected,
                                onClick = {
                                    val nextQuery = if (selected) "" else topic.keyword
                                    onSearchLametric(nextQuery, lametric.typeFilter, 1)
                                },
                                modifier = Modifier.testTag("community_topic_${topic.keyword}")
                            )
                        }
                    }
                }
            }

            if (!lametric.error.isNullOrBlank()) {
                item { GlassErrorBanner(text = lametric.error) }
            }

            // 2. Featured Community Pixel Pack Showcase (4-column dark LED preview card)
            if (lametric.query.isBlank() && lametric.typeFilter == LametricTypeFilter.ALL && lametric.ready) {
                item {
                    FeaturedPixelIconsCard(
                        totalIcons = lametric.stats.totalIcons,
                        gifCount = lametric.stats.gifCount,
                        pngCount = lametric.stats.pngCount,
                        loadFrames = loadLametricFrames,
                        onSelectItem = { selectedLametricItem = it },
                        onBrowseAnimated = { onSearchLametric("", LametricTypeFilter.GIF, 1) }
                    )
                }
            }

            // 3. Catalog Grid Header Strip
            if (lametric.ready) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "像素图标库",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = tokens.label,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "匹配 ${lametric.totalMatched} 项",
                                fontFamily = SplineSansMonoFontFamily,
                                fontSize = 11.sp,
                                color = tokens.secondaryLabel,
                                maxLines = 1,
                                softWrap = false
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(tokens.glassElevated)
                                    .border(0.8.dp, tokens.borderHairline, RoundedCornerShape(999.dp))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = if (lametric.totalMatched > 0) {
                                        "${lametric.items.size}/${lametric.totalMatched}"
                                    } else {
                                        "0"
                                    },
                                    fontFamily = SplineSansMonoFontFamily,
                                    fontSize = 11.sp,
                                    color = tokens.label,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.testTag("community_loaded_count_badge")
                                )
                            }
                        }
                    }
                }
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
                                text = "正在加载社区像素图标…",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.secondaryLabel
                            )
                        }
                    }
                }
            } else if (lametric.items.isEmpty()) {
                item {
                    GlassCard {
                        GlassNoteBox("未找到匹配的像素图标，可尝试其他关键词、清空筛选或输入数字 ID。")
                    }
                }
            } else {
                items(
                    items = chunkedRows,
                    key = { row -> "lm_row_" + row.joinToString("_") { it.id.toString() } }
                ) { rowItems ->
                    LametricGridRow(
                        items = rowItems,
                        loadFrames = loadLametricFrames,
                        onSelectItem = { selectedLametricItem = it }
                    )
                }

                item(key = "community_stream_footer") {
                    CommunityStreamFooter(
                        loadedCount = lametric.items.size,
                        hasMore = lametric.hasMore,
                        isLoadingMore = lametric.isLoadingMore || lametric.isLoading,
                        hasError = !lametric.error.isNullOrBlank(),
                        onRetry = onLoadMoreLametric
                    )
                }
            }
        }

    selectedLametricItem?.let { item ->
        LametricDetailUploadDialog(
            item = item,
            isOnline = isOnline,
            isWriting = uiState.isWriting,
            loadFrames = loadLametricFrames,
            onUpload = { id, name, w, h ->
                onUploadLametricIcon(id, name, w, h) {
                    selectedLametricItem = null
                }
            },
            onDismiss = { selectedLametricItem = null }
        )
    }
}

@Composable
private fun CommunityStreamFooter(
    loadedCount: Int,
    hasMore: Boolean,
    isLoadingMore: Boolean,
    hasError: Boolean,
    onRetry: () -> Unit
) {
    val tokens = LocalCuckooTokens.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        when {
            isLoadingMore -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.testTag("community_load_more_loading")
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(15.dp),
                        strokeWidth = 2.dp,
                        color = tokens.accent
                    )
                    Text(
                        text = "正在加载更多图标…",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.secondaryLabel
                    )
                }
            }

            hasError -> {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = tokens.glassElevated,
                    border = if (tokens.glassStroke.alpha > 0f) BorderStroke(1.dp, tokens.glassStroke) else null,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(onClick = onRetry)
                        .testTag("community_load_more_retry")
                ) {
                    Text(
                        text = "加载失败，点击重试",
                        style = MaterialTheme.typography.labelMedium,
                        color = tokens.label,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }
            }

            hasMore -> {
                Text(
                    text = "继续下滑加载更多",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.tertiaryLabel,
                    modifier = Modifier.testTag("community_load_more_hint")
                )
            }

            else -> {
                Text(
                    text = "已加载全部 $loadedCount 枚像素图标",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.tertiaryLabel,
                    modifier = Modifier.testTag("community_load_more_end")
                )
            }
        }
    }
}

@Composable
private fun PearlSearchBar(
    query: String,
    isLoading: Boolean,
    onQueryChange: (String) -> Unit,
    onRefresh: () -> Unit
) {
    val tokens = LocalCuckooTokens.current
    val shape = RoundedCornerShape(18.dp)
    val shadowAlpha = if (tokens.isDark) 0.14f else 0.04f
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 46.dp)
            .then(
                if (tokens.opaqueCards) Modifier else Modifier.shadow(
                    elevation = 1.5.dp,
                    shape = shape,
                    ambientColor = tokens.shadowTint.copy(alpha = shadowAlpha),
                    spotColor = tokens.shadowTint.copy(alpha = shadowAlpha)
                )
            )
            .clip(shape)
            .background(tokens.glassElevated)
            .border(1.dp, tokens.glassStroke, shape)
            .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.Outlined.Search,
            contentDescription = "搜索",
            tint = tokens.secondaryLabel,
            modifier = Modifier.size(18.dp)
        )
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterStart
        ) {
            if (query.isEmpty()) {
                Text(
                    text = "搜索像素图标名称、关键词或 ID…",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.tertiaryLabel,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = tokens.label),
                cursorBrush = SolidColor(tokens.accent),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("lametric_search_input")
            )
        }
        if (query.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(tokens.glassRecessed)
                    .clickable { onQueryChange("") },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = "清空搜索",
                    tint = tokens.secondaryLabel,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
        IconButton(
            onClick = onRefresh,
            enabled = !isLoading,
            modifier = Modifier.size(34.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Refresh,
                contentDescription = "刷新图标库",
                tint = tokens.secondaryLabel,
                modifier = Modifier.size(17.dp)
            )
        }
    }
}

@Composable
private fun CommunityFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalCuckooTokens.current
    val shape = RoundedCornerShape(999.dp)
    val shadowAlpha = if (tokens.isDark) 0.14f else 0.04f
    Surface(
        shape = shape,
        color = if (selected) tokens.accent else tokens.glassElevated,
        border = if (!selected && tokens.glassStroke.alpha > 0f) BorderStroke(1.dp, tokens.glassStroke) else null,
        modifier = modifier
            .then(
                if (!selected && !tokens.opaqueCards) Modifier.shadow(
                    elevation = 1.dp,
                    shape = shape,
                    ambientColor = tokens.shadowTint.copy(alpha = shadowAlpha),
                    spotColor = tokens.shadowTint.copy(alpha = shadowAlpha)
                ) else Modifier
            )
            .clip(shape)
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) tokens.onAccent else tokens.label,
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun FeaturedPixelIconsCard(
    totalIcons: Int,
    gifCount: Int,
    pngCount: Int,
    loadFrames: suspend (id: Int, w: Int, h: Int) -> List<NciRawFrame>?,
    onSelectItem: (LametricCatalogItem) -> Unit,
    onBrowseAnimated: () -> Unit
) {
    val tokens = LocalCuckooTokens.current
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
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(tokens.accent),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "L",
                        fontFamily = SplineSansMonoFontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = tokens.onAccent
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "精选社区像素图标 · ${totalIcons} 枚",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = tokens.label,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "动图 $gifCount · 静图 $pngCount · 离线秒搜",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.secondaryLabel
                    )
                }
            }
            EndpointChip("热门")
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FeaturedCommunityIcons.forEach { item ->
                var frames by remember(item.id) { mutableStateOf<List<NciRawFrame>?>(null) }
                LaunchedEffect(item.id) {
                    frames = loadFrames(item.id, 8, 8)
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelectItem(item) },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MatrixBg)
                            .padding(6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        LametricMatrixCanvas(
                            frames = frames,
                            width = 8,
                            height = 8,
                            animate = true,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.secondaryLabel,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "点击任意图标可 8×8 / 32×8 预览并上传",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.secondaryLabel,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = tokens.accent,
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .clickable(onClick = onBrowseAnimated)
            ) {
                Text(
                    text = "只看动图",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = tokens.onAccent,
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                )
            }
        }
    }
}

/**
 * 设备端 NCI2 图标库管理二级页（从「应用」页底部入口进入，负责本机 .nci 上传、已上传/内置列表及引用检查删除）。
 */
@Composable
fun DeviceNciIconsScreen(
    uiState: CuckooUiState,
    onBack: () -> Unit,
    onDevicePillClick: () -> Unit,
    onUploadIcon: (String, ByteArray) -> Unit,
    onDeleteIcon: (String) -> Unit,
    findIconReferences: (String) -> List<String>
) {
    val tokens = LocalCuckooTokens.current
    val context = LocalContext.current
    val isOnline = uiState.connectionState == DeviceConnectionState.CONNECTED

    var iconTab by remember { mutableIntStateOf(0) }
    var pendingUploadBytes by remember { mutableStateOf<ByteArray?>(null) }
    var pendingUploadName by remember { mutableStateOf("") }
    var uploadLocalError by remember { mutableStateOf<String?>(null) }
    var pendingDeleteIcon by remember { mutableStateOf<IconItem?>(null) }

    val pickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
        if (bytes == null) {
            uploadLocalError = "无法读取所选文件"
            return@rememberLauncherForActivityResult
        }
        if (bytes.size > 32 * 1024) {
            uploadLocalError = "所选图标超出 32 KB 上限（${bytes.size / 1024} KB）"
            return@rememberLauncherForActivityResult
        }
        if (bytes.size < 4 || String(bytes.copyOfRange(0, 4), Charsets.US_ASCII) != "NCI2") {
            uploadLocalError = "格式校验失败：文件头必须为 NCI2"
            return@rememberLauncherForActivityResult
        }
        var displayName = "custom_icon"
        context.contentResolver.query(uri, null, null, null, null)?.use { c ->
            val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (c.moveToFirst() && idx >= 0) {
                displayName = c.getString(idx).substringBeforeLast(".").take(31)
            }
        }
        uploadLocalError = null
        pendingUploadName = displayName
        pendingUploadBytes = bytes
    }

    val stored = remember(uiState.icons) { uiState.icons.filterNot { it.builtin } }
    val builtin = remember(uiState.icons) { uiState.icons.filter { it.builtin } }
    val shownList = if (iconTab == 1) builtin else stored

    Column(modifier = Modifier.fillMaxSize()) {
        CompactToolbar(
            isRootTab = false,
            pageTitle = "NCI2 图标库",
            showBack = true,
            showGear = false,
            onBackClick = onBack,
            onGearClick = null
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(tokens.cardGap)
        ) {
            if (!isOnline) {
                item {
                    GlassInfoBanner(
                        text = "未连接时钟 · 连接设备后可上传或删除本地 NCI2 图标",
                        actionText = "连接设备",
                        onAction = onDevicePillClick
                    )
                }
            }

            if (!uploadLocalError.isNullOrBlank()) {
                item { GlassErrorBanner(text = uploadLocalError!!) }
            }

            item {
                GlassCard(title = "设备图标存储") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "已上传 ${stored.size} / ${uiState.capabilities.maxIcons} · 内置 ${builtin.size}",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.secondaryLabel
                        )
                        IosPrimaryButton(
                            text = "上传 .nci",
                            enabled = isOnline,
                            onClick = { pickerLauncher.launch(arrayOf("*/*")) },
                            modifier = Modifier.testTag("icons_upload_button")
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    IosSegmentedControl(
                        options = listOf("已上传 (${stored.size})", "内置 (${builtin.size})"),
                        selectedIndex = iconTab,
                        onSelect = { iconTab = it }
                    )
                }
            }

            if (shownList.isEmpty()) {
                item {
                    GlassCard {
                        GlassNoteBox(
                            text = if (iconTab == 1) {
                                "当前未获取到内置图标列表。"
                            } else {
                                "暂无用户上传的 .nci 图标，可点击上方按钮上传（<= 32 KB，NCI2 文件头），或在「社区」挑选像素图标一键导入。"
                            }
                        )
                    }
                }
            } else {
                item {
                    GlassCard(title = if (iconTab == 1) "内置图标" else "已上传图标") {
                        shownList.forEachIndexed { idx, ic ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = if (idx > 0) 10.dp else 0.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                MiniIconThumbnail(
                                    width = ic.width,
                                    height = ic.height,
                                    accentHex = if (ic.builtin) tokens.accent else MatrixAmber
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(ic.name, style = MaterialTheme.typography.bodyLarge, color = tokens.label, fontWeight = FontWeight.Medium)
                                        if (ic.vartime) GlassPill(text = "vartime")
                                    }
                                    Text(
                                        text = "${ic.width}×${ic.height} · ${ic.frames} 帧 · ${ic.frameMs}ms · ${ic.format}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.secondaryLabel
                                    )
                                }
                                if (!ic.builtin) {
                                    IconButton(
                                        enabled = isOnline,
                                        onClick = { pendingDeleteIcon = ic },
                                        modifier = Modifier.testTag("delete_icon_${ic.name}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = "删除 ${ic.name}",
                                            tint = tokens.red
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (pendingUploadBytes != null) {
        AlertDialog(
            onDismissRequest = { pendingUploadBytes = null },
            title = { Text("确认上传图标") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "文件校验通过 (${pendingUploadBytes!!.size} 字节，NCI2)。请确认上传到设备的图标名称：",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.secondaryLabel
                    )
                    GlassTextField(
                        value = pendingUploadName,
                        onValueChange = { pendingUploadName = it.take(31) },
                        placeholder = "图标名称 (1..31 字符)"
                    )
                    if (pendingUploadName.trim() == "boot") {
                        GlassWarnBox("注意：名称为 boot 将替换设备的开机启动动画！（删除 boot 后可恢复内置开机动画）")
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val bytes = pendingUploadBytes!!
                        val n = pendingUploadName.trim()
                        pendingUploadBytes = null
                        onUploadIcon(n, bytes)
                    }
                ) { Text("上传") }
            },
            dismissButton = {
                TextButton(onClick = { pendingUploadBytes = null }) { Text("取消") }
            }
        )
    }

    if (pendingDeleteIcon != null) {
        val target = pendingDeleteIcon!!
        val refs = remember(target.name) { findIconReferences(target.name) }
        AlertDialog(
            onDismissRequest = { pendingDeleteIcon = null },
            title = { Text("删除图标 ${target.name}？") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (refs.isEmpty()) {
                        Text("未检测到当前应用或天气/风向引用此图标，删除后立即释放存储。", style = MaterialTheme.typography.bodySmall)
                    } else {
                        GlassWarnBox("以下配置正在引用该图标，删除后将自动回退或变为空：\n• ${refs.joinToString("\n• ")}")
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDeleteIcon = null
                        onDeleteIcon(target.name)
                    }
                ) { Text("确认删除", color = tokens.red) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteIcon = null }) { Text("取消") }
            }
        )
    }
}
