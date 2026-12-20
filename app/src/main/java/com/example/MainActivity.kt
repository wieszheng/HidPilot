package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.VerticalAlignTop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.DeviceConnectionState
import com.example.ui.CuckooViewModel
import com.example.ui.components.CompactToolbar
import com.example.ui.components.CuckooBackground
import com.example.ui.components.CuckooTab
import com.example.ui.components.FloatingCapsuleTabBar
import com.example.ui.components.GlassTextField
import com.example.ui.navigation.CuckooRoutes
import com.example.ui.screens.AppDetailScreen
import com.example.ui.screens.AppsListScreen
import com.example.ui.screens.AppsSortModalOverlay
import com.example.ui.screens.CommunityIconsScreen
import com.example.ui.screens.DeviceNciIconsScreen
import com.example.ui.screens.DiscoveryScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.OverviewScreen
import com.example.ui.screens.ProvisioningWizardScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.WeatherCenterScreen
import com.example.ui.theme.CuckooTheme
import com.example.ui.theme.LocalCuckooTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CuckooApp()
        }
    }
}

@Composable
fun CuckooApp(viewModel: CuckooViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val themePreset by viewModel.themePreset.collectAsStateWithLifecycle()
    val opaqueCardsFallback by viewModel.opaqueCardsFallback.collectAsStateWithLifecycle()
    val templates by viewModel.templates.collectAsStateWithLifecycle()

    CuckooTheme(
        themePreset = themePreset,
        opaqueCardsFallback = opaqueCardsFallback
    ) {
        CuckooBackground {
            if (!uiState.initialized) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = LocalCuckooTokens.current.accent)
                }
            } else {
                CuckooNavShell(
                    viewModel = viewModel,
                    uiState = uiState,
                    themePreset = themePreset,
                    opaqueCardsFallback = opaqueCardsFallback,
                    templates = templates
                )
            }
        }
    }
}

@Composable
private fun CuckooNavShell(
    viewModel: CuckooViewModel,
    uiState: com.example.ui.CuckooUiState,
    themePreset: com.example.data.ThemePreset,
    opaqueCardsFallback: Boolean,
    templates: List<com.example.data.NotificationTemplate>
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    var showAppsSortSheet by remember { mutableStateOf(false) }
    var selectedAppsName by rememberSaveable { mutableStateOf<String?>(null) }

    val pagerState = rememberPagerState(initialPage = 0, pageCount = { CuckooTab.entries.size })
    val coroutineScope = rememberCoroutineScope()

    val startRoute = remember {
        if (uiState.initialStartAtDiscovery) CuckooRoutes.DISCOVERY else CuckooRoutes.OVERVIEW
    }

    val isAtRootPager = currentRoute == CuckooRoutes.OVERVIEW
    val selectedTab = if (isAtRootPager) {
        CuckooTab.entries[pagerState.currentPage]
    } else {
        null
    }

    val tabAtTop = remember { mutableStateMapOf<Int, Boolean>() }
    val scrollToTopTriggers = remember { mutableStateMapOf<Int, Int>() }
    var overviewUnsavedBarVisible by remember { mutableStateOf(false) }
    var isBottomBarHiddenByScroll by remember { mutableStateOf(false) }
    var pagerHeightPx by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val fallbackHideDepthPx = with(density) { 960.dp.toPx() }
    val hideDepthThresholdPx = if (pagerHeightPx > 0) pagerHeightPx * 1.4f else fallbackHideDepthPx
    val resumeHideSlopPx = with(density) { 16.dp.toPx() }
    val tabScrollDepthPx = remember { FloatArray(CuckooTab.entries.size) }
    val recentDownwardPx = remember { FloatArray(1) }
    val currentPageState = rememberUpdatedState(pagerState.currentPage)
    val hideDepthThresholdState = rememberUpdatedState(hideDepthThresholdPx)

    fun triggerScrollToTop(page: Int) {
        recentDownwardPx[0] = 0f
        scrollToTopTriggers[page] = (scrollToTopTriggers[page] ?: 0) + 1
    }

    fun handleTabAtTopChanged(page: Int, atTop: Boolean) {
        tabAtTop[page] = atTop
        if (atTop && page in tabScrollDepthPx.indices) {
            tabScrollDepthPx[page] = 0f
            if (page == currentPageState.value) {
                recentDownwardPx[0] = 0f
                isBottomBarHiddenByScroll = false
            }
        }
    }

    val bottomBarNestedScrollConnection = remember(resumeHideSlopPx) {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                val page = currentPageState.value.coerceIn(0, tabScrollDepthPx.lastIndex)
                if (consumed.y != 0f) {
                    tabScrollDepthPx[page] = (tabScrollDepthPx[page] - consumed.y).coerceAtLeast(0f)
                }
                if (consumed.y < -0.5f) {
                    recentDownwardPx[0] += -consumed.y
                    if (tabScrollDepthPx[page] >= hideDepthThresholdState.value &&
                        recentDownwardPx[0] >= resumeHideSlopPx
                    ) {
                        isBottomBarHiddenByScroll = true
                    }
                } else if (consumed.y > 0.5f) {
                    recentDownwardPx[0] = 0f
                }
                if (available.y > 0.5f && consumed.y >= 0f) {
                    tabScrollDepthPx[page] = 0f
                    recentDownwardPx[0] = 0f
                    isBottomBarHiddenByScroll = false
                }
                return Offset.Zero
            }
        }
    }

    LaunchedEffect(pagerState.currentPage, currentRoute) {
        recentDownwardPx[0] = 0f
        isBottomBarHiddenByScroll = false
    }

    val isBottomBarVisible = selectedTab != null && !isBottomBarHiddenByScroll
    val isCurrentTabAtTop = tabAtTop[pagerState.currentPage] ?: true
    val showScrollToTopButton = selectedTab != null &&
        !showAppsSortSheet &&
        !isCurrentTabAtTop &&
        isBottomBarHiddenByScroll

    fun navigateToRootTab(tab: CuckooTab) {
        coroutineScope.launch {
            if (currentRoute == CuckooRoutes.OVERVIEW && pagerState.currentPage == tab.ordinal) {
                triggerScrollToTop(tab.ordinal)
                return@launch
            }
            if (currentRoute != CuckooRoutes.OVERVIEW) {
                navController.popBackStack(CuckooRoutes.OVERVIEW, inclusive = false)
            }
            pagerState.animateScrollToPage(
                page = tab.ordinal,
                animationSpec = spring(
                    dampingRatio = 0.90f,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
    }

    LaunchedEffect(uiState.toastMessage) {
        if (uiState.toastMessage != null) {
            delay(2600L)
            viewModel.clearToast()
        }
    }

    fun isModalRoute(route: String?): Boolean =
        route == CuckooRoutes.DISCOVERY || route == CuckooRoutes.WIZARD

    val pearlEaseOut = remember { CubicBezierEasing(0.18f, 0.92f, 0.24f, 1f) }
    val pearlEaseIn = remember { CubicBezierEasing(0.32f, 0f, 0.88f, 1f) }

    Box(modifier = Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = startRoute,
            modifier = Modifier.fillMaxSize(),
            enterTransition = {
                if (isModalRoute(targetState.destination.route)) {
                    slideInVertically(tween(300, easing = pearlEaseOut)) { (it * 0.10f).roundToInt() } +
                        fadeIn(tween(220, easing = pearlEaseOut))
                } else {
                    slideInHorizontally(tween(300, easing = pearlEaseOut)) { (it * 0.24f).roundToInt() } +
                        fadeIn(tween(220, easing = pearlEaseOut))
                }
            },
            exitTransition = {
                if (isModalRoute(targetState.destination.route)) {
                    fadeOut(tween(180))
                } else {
                    slideOutHorizontally(tween(280, easing = pearlEaseOut)) { -(it * 0.08f).roundToInt() } +
                        fadeOut(tween(190))
                }
            },
            popEnterTransition = {
                if (isModalRoute(initialState.destination.route)) {
                    fadeIn(tween(220, easing = pearlEaseOut))
                } else {
                    slideInHorizontally(tween(280, easing = pearlEaseOut)) { -(it * 0.08f).roundToInt() } +
                        fadeIn(tween(220, easing = pearlEaseOut))
                }
            },
            popExitTransition = {
                if (isModalRoute(initialState.destination.route)) {
                    slideOutVertically(tween(260, easing = pearlEaseIn)) { (it * 0.10f).roundToInt() } +
                        fadeOut(tween(180))
                } else {
                    slideOutHorizontally(tween(280, easing = pearlEaseOut)) { (it * 0.24f).roundToInt() } +
                        fadeOut(tween(190))
                }
            }
        ) {
            composable(CuckooRoutes.DISCOVERY) {
                val canGoBack = navController.previousBackStackEntry != null
                DiscoveryScreen(
                    uiState = uiState,
                    canNavigateBack = canGoBack,
                    onBack = { navController.popBackStack() },
                    onOpenSettings = { navController.navigate(CuckooRoutes.SETTINGS) },
                    onRescan = { viewModel.discoverDevices() },
                    onSelectSavedDevice = { dev ->
                        viewModel.selectSavedDevice(dev) {
                            navController.navigate(CuckooRoutes.OVERVIEW) {
                                popUpTo(CuckooRoutes.DISCOVERY) { inclusive = true }
                                launchSingleTop = true
                            }
                        }
                    },
                    onRemoveSavedDevice = { host -> viewModel.removeSavedDevice(host) },
                    onSelectDiscoveredDevice = { dev ->
                        viewModel.selectDiscoveredDevice(dev) {
                            navController.navigate(CuckooRoutes.OVERVIEW) {
                                popUpTo(CuckooRoutes.DISCOVERY) { inclusive = true }
                                launchSingleTop = true
                            }
                        }
                    },
                    onManualConnect = { rawHost ->
                        viewModel.probeAndConnectManualHost(rawHost) {
                            navController.navigate(CuckooRoutes.OVERVIEW) {
                                popUpTo(CuckooRoutes.DISCOVERY) { inclusive = true }
                                launchSingleTop = true
                            }
                        }
                    },
                    onStartWizard = {
                        viewModel.startProvisioningWizard()
                        navController.navigate(CuckooRoutes.WIZARD)
                    },
                    onSkipToHome = {
                        navController.navigate(CuckooRoutes.OVERVIEW) {
                            popUpTo(CuckooRoutes.OVERVIEW) { inclusive = false }
                            launchSingleTop = true
                        }
                    }
                )
            }

            composable(CuckooRoutes.OVERVIEW) {
                HorizontalPager(
                    state = pagerState,
                    beyondViewportPageCount = 3,
                    userScrollEnabled = !showAppsSortSheet,
                    modifier = Modifier
                        .fillMaxSize()
                        .onSizeChanged { pagerHeightPx = it.height }
                        .nestedScroll(bottomBarNestedScrollConnection)
                ) { page ->
                    when (page) {
                        0 -> OverviewScreen(
                            uiState = uiState,
                            templates = templates,
                            isScreenVisible = isAtRootPager && pagerState.currentPage == 0,
                            isBottomBarVisible = isBottomBarVisible,
                            scrollToTopTrigger = scrollToTopTriggers[0] ?: 0,
                            onScrollAtTopChanged = { atTop -> handleTabAtTopChanged(0, atTop) },
                            onUnsavedBarVisibleChanged = { overviewUnsavedBarVisible = it },
                            onVisibleChanged = { viewModel.setOverviewVisible(it) },
                            onDevicePillClick = { navController.navigate(CuckooRoutes.DISCOVERY) },
                            onGearClick = { navController.navigate(CuckooRoutes.SETTINGS) },
                            onReconnect = { viewModel.reconnectActiveDevice() },
                            onOpenAuthDialog = {
                                viewModel.reconnectActiveDevice()
                            },
                            onTogglePower = { viewModel.togglePower(it) },
                            onCommitBrightness = { viewModel.commitBrightness(it) },
                            onPreviousApp = { viewModel.switchAppPrevious() },
                            onNextApp = { viewModel.switchAppNext() },
                            onActivateApp = { name -> viewModel.activateAppNow(name) },
                            onSendQuickText = { text ->
                                viewModel.sendNotification(
                                    text = text,
                                    name = "quick",
                                    durationMs = 6000,
                                    hold = false,
                                    priority = "normal",
                                    colorHex = "#FFB020",
                                    saveTemplate = false
                                )
                            },
                            onSendTemplate = { tpl ->
                                viewModel.sendNotification(
                                    text = tpl.text,
                                    name = tpl.name,
                                    durationMs = tpl.durationMs,
                                    hold = tpl.hold,
                                    priority = tpl.priority,
                                    colorHex = tpl.colorHex,
                                    saveTemplate = false
                                )
                            },
                            onOpenCustomNotification = {
                                navigateToRootTab(CuckooTab.CONTENT)
                            },
                            onPatchDisplay = { dirty, cb ->
                                viewModel.patchDisplayFields(dirty, cb)
                            }
                        )

                        1 -> CommunityIconsScreen(
                            uiState = uiState,
                            onDevicePillClick = { navController.navigate(CuckooRoutes.DISCOVERY) },
                            onGearClick = { navController.navigate(CuckooRoutes.SETTINGS) },
                            onEnsureLametricLoaded = { viewModel.ensureLametricLoaded() },
                            onSearchLametric = { q, filter, p ->
                                viewModel.searchLametricIcons(q, filter, p)
                            },
                            onLoadMoreLametric = { viewModel.loadMoreLametricIcons() },
                            loadLametricFrames = { id, w, h ->
                                viewModel.loadLametricPreviewFrames(id, w, h)
                            },
                            onUploadLametricIcon = { id, name, w, h, onDone ->
                                viewModel.uploadLametricIcon(id, name, w, h, onUploaded = onDone)
                            },
                            scrollToTopTrigger = scrollToTopTriggers[1] ?: 0,
                            onScrollAtTopChanged = { atTop -> handleTabAtTopChanged(1, atTop) }
                        )

                        2 -> AppsListScreen(
                            uiState = uiState,
                            isScreenVisible = isAtRootPager && pagerState.currentPage == 2,
                            persistedSelectedAppName = selectedAppsName,
                            onSelectedAppNameChange = { selectedAppsName = it },
                            scrollToTopTrigger = scrollToTopTriggers[2] ?: 0,
                            onScrollAtTopChanged = { atTop -> handleTabAtTopChanged(2, atTop) },
                            onDevicePillClick = { navController.navigate(CuckooRoutes.DISCOVERY) },
                            onGearClick = { navController.navigate(CuckooRoutes.SETTINGS) },
                            onOpenAppDetail = { appName ->
                                selectedAppsName = appName
                                navController.navigate(CuckooRoutes.appDetail(appName))
                            },
                            onActivateAppNow = { name -> viewModel.activateAppNow(name) },
                            onSaveOrderAndEnabled = { ordered -> viewModel.saveAppOrderAndEnabled(ordered) },
                            onOpenIconLibrary = {
                                navController.navigate(CuckooRoutes.DEVICE_ICONS)
                            },
                            onOpenWeatherCenter = {
                                navController.navigate(CuckooRoutes.WEATHER)
                            },
                            onOpenDisplaySettings = {
                                navigateToRootTab(CuckooTab.OVERVIEW)
                            },
                            onSaveDetail = { name, dur, icon, settings, displayFields, onErr ->
                                viewModel.saveAppDetail(name, dur, icon, settings, displayFields, onErr)
                            },
                            onSaveWindIcons = { icons -> viewModel.saveWindIcons(icons) },
                            onEnsureLametricLoaded = { viewModel.ensureLametricLoaded() },
                            onSearchLametric = { q, filter, p ->
                                viewModel.searchLametricIcons(q, filter, p)
                            },
                            loadLametricFrames = { id, w, h ->
                                viewModel.loadLametricPreviewFrames(id, w, h)
                            },
                            onUploadLametricIcon = { id, name, w, h, onDone ->
                                viewModel.uploadLametricIcon(id, name, w, h, onUploaded = onDone)
                            },
                            onOpenSortSheet = { showAppsSortSheet = true }
                        )

                        else -> NotificationsScreen(
                            uiState = uiState,
                            isScreenVisible = isAtRootPager && pagerState.currentPage == 3,
                            scrollToTopTrigger = scrollToTopTriggers[3] ?: 0,
                            onScrollAtTopChanged = { atTop -> handleTabAtTopChanged(3, atTop) },
                            onNotificationsVisibleChanged = { viewModel.setNotificationsVisible(it) },
                            onDevicePillClick = { navController.navigate(CuckooRoutes.DISCOVERY) },
                            onGearClick = { navController.navigate(CuckooRoutes.SETTINGS) },
                            onSendNotification = { text, name, dur, hold, prio, color, saveTpl ->
                                viewModel.sendNotification(text, name, dur, hold, prio, color, saveTpl)
                            },
                            onCloseActiveNotification = { viewModel.closeActiveNotification() },
                            onClearQueue = { name -> viewModel.clearNotificationQueue(name) }
                        )
                    }
                }
            }

            composable(
                route = CuckooRoutes.APP_DETAIL_PATTERN,
                arguments = listOf(navArgument("appName") { type = NavType.StringType })
            ) { entry ->
                val appName = entry.arguments?.getString("appName") ?: "Time"
                AppDetailScreen(
                    appName = appName,
                    uiState = uiState,
                    onBackToApps = { navController.popBackStack() },
                    onOpenSettings = { navController.navigate(CuckooRoutes.SETTINGS) },
                    onOpenIconLibrary = {
                        navController.navigate(CuckooRoutes.DEVICE_ICONS)
                    },
                    onOpenWeatherCenter = {
                        navController.navigate(CuckooRoutes.WEATHER)
                    },
                    onActivateNow = { name -> viewModel.activateAppNow(name) },
                    onSaveDetail = { name, dur, icon, settings, displayFields, onErr ->
                        viewModel.saveAppDetail(name, dur, icon, settings, displayFields, onErr)
                    },
                    onSaveWindIcons = { icons -> viewModel.saveWindIcons(icons) },
                    onEnsureLametricLoaded = { viewModel.ensureLametricLoaded() },
                    onSearchLametric = { q, filter, page ->
                        viewModel.searchLametricIcons(q, filter, page)
                    },
                    loadLametricFrames = { id, w, h ->
                        viewModel.loadLametricPreviewFrames(id, w, h)
                    },
                    onUploadLametricIcon = { id, name, w, h, onDone ->
                        viewModel.uploadLametricIcon(id, name, w, h, onUploaded = onDone)
                    }
                )
            }

            composable(CuckooRoutes.WEATHER) {
                WeatherCenterScreen(
                    uiState = uiState,
                    onBack = { navController.popBackStack() },
                    onDevicePillClick = { navController.navigate(CuckooRoutes.DISCOVERY) },
                    onSaveWeatherConfig = { lat, lon, auto, interval ->
                        viewModel.saveWeatherConfig(lat, lon, auto, interval)
                    },
                    onPushManualWeather = { temp, code, text ->
                        viewModel.pushManualWeather(temp, code, text)
                    },
                    onRefreshWeatherAsync = { viewModel.refreshWeatherAsync() },
                    onSaveWeatherIcons = { icons -> viewModel.saveWeatherIcons(icons) }
                )
            }

            composable(CuckooRoutes.DEVICE_ICONS) {
                DeviceNciIconsScreen(
                    uiState = uiState,
                    onBack = { navController.popBackStack() },
                    onDevicePillClick = { navController.navigate(CuckooRoutes.DISCOVERY) },
                    onUploadIcon = { name, bytes -> viewModel.uploadIcon(name, bytes) },
                    onDeleteIcon = { name -> viewModel.deleteIcon(name) },
                    findIconReferences = { name -> viewModel.findIconReferences(name) }
                )
            }

            composable(CuckooRoutes.SETTINGS) {
                SettingsScreen(
                    uiState = uiState,
                    themePreset = themePreset,
                    opaqueCardsFallback = opaqueCardsFallback,
                    onBack = { navController.popBackStack() },
                    onOpenDiscovery = { navController.navigate(CuckooRoutes.DISCOVERY) },
                    onSaveAuthSettings = { en, tok -> viewModel.saveAuthSettings(en, tok) },
                    onClearLocalToken = { viewModel.clearLocalToken() },
                    onStartReprovisioning = {
                        viewModel.startProvisioningWizard()
                        navController.navigate(CuckooRoutes.WIZARD)
                    },
                    onTriggerRestart = {
                        viewModel.triggerDeviceRestart {
                            navController.navigate(CuckooRoutes.WIZARD) {
                                launchSingleTop = true
                            }
                        }
                    },
                    onUploadOtaFirmware = { bytes ->
                        viewModel.uploadOtaFirmware(bytes) {
                            navController.navigate(CuckooRoutes.WIZARD) {
                                launchSingleTop = true
                            }
                        }
                    },
                    buildSnapshotJson = { viewModel.buildSnapshotJson() },
                    onRestoreSnapshotJson = { json -> viewModel.restoreSnapshotJson(json) },
                    onSelectThemePreset = { viewModel.setThemePreset(it) },
                    onSetOpaqueCardsFallback = { viewModel.setOpaqueCardsFallback(it) }
                )
            }

            composable(CuckooRoutes.WIZARD) {
                ProvisioningWizardScreen(
                    wizard = uiState.wizard,
                    canStepBack = viewModel.canWizardStepBack(),
                    onStepBackOrExit = {
                        val shouldExit = viewModel.wizardStepBack()
                        if (shouldExit) {
                            navController.popBackStack()
                        }
                    },
                    onMoveToW02 = { viewModel.scanHotspotsAndMoveToW02() },
                    onRefreshHotspots = { viewModel.refreshHotspotsInW02() },
                    onHotspotSsidChange = { viewModel.updateSelectedHotspotSsid(it) },
                    onConnectHotspot = { ssid -> viewModel.connectHotspotAndScanHomeWifi(ssid) },
                    onHomeWifiInput = { ssid, pwd -> viewModel.updateHomeWifiInput(ssid, pwd) },
                    onSubmitHomeWifi = { viewModel.submitHomeWifiAndStartRebootWait() },
                    onRetryMdnsFromW04 = {
                        viewModel.startRebootReconnectFlow(uiState.wizard.selectedHotspotSsid.ifBlank { null })
                    },
                    onManualIpFromW04 = {
                        navController.navigate(CuckooRoutes.DISCOVERY) {
                            popUpTo(CuckooRoutes.WIZARD) { inclusive = true }
                        }
                    },
                    onRestartWizardFromW04 = { viewModel.startProvisioningWizard() },
                    onFinishToOverview = {
                        navController.navigate(CuckooRoutes.OVERVIEW) {
                            popUpTo(0) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                )
            }
        }

        AnimatedVisibility(
            visible = selectedTab != null,
            enter = fadeIn(tween(180, easing = pearlEaseOut)),
            exit = fadeOut(tween(140)),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            val tokens = LocalCuckooTokens.current
            CompactToolbar(
                isRootTab = true,
                deviceName = uiState.activeDevice?.displayName ?: uiState.activeDevice?.hostname,
                isOnline = uiState.connectionState == DeviceConnectionState.CONNECTED,
                onDevicePillClick = { navController.navigate(CuckooRoutes.DISCOVERY) },
                onGearClick = { navController.navigate(CuckooRoutes.SETTINGS) },
                trailingContent = {
                    AnimatedVisibility(
                        visible = selectedTab == CuckooTab.APPS,
                        enter = expandHorizontally(tween(240, easing = pearlEaseOut)) +
                            fadeIn(tween(200)) +
                            scaleIn(initialScale = 0.90f, animationSpec = tween(220, easing = pearlEaseOut)),
                        exit = shrinkHorizontally(tween(200, easing = pearlEaseIn)) +
                            fadeOut(tween(150)) +
                            scaleOut(targetScale = 0.90f, animationSpec = tween(160))
                    ) {
                        val sortInteraction = remember { MutableInteractionSource() }
                        val sortPressed by sortInteraction.collectIsPressedAsState()
                        val sortScale by animateFloatAsState(
                            targetValue = if (sortPressed) 0.95f else 1f,
                            animationSpec = spring(stiffness = Spring.StiffnessMedium),
                            label = "sortFloatingBtnScale"
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = tokens.tabBarBg,
                            shadowElevation = if (tokens.opaqueCards) 0.dp else 8.dp,
                            modifier = Modifier
                                .height(38.dp)
                                .graphicsLayer {
                                    scaleX = sortScale
                                    scaleY = sortScale
                                }
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(
                                    interactionSource = sortInteraction,
                                    indication = null
                                ) { showAppsSortSheet = true }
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
                }
            )
        }

        AnimatedVisibility(
            visible = isBottomBarVisible,
            enter = slideInVertically(tween(260, easing = pearlEaseOut)) { it + it / 4 } + fadeIn(tween(200)),
            exit = slideOutVertically(tween(250, easing = pearlEaseIn)) { it + it / 4 } + fadeOut(tween(190)),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            FloatingCapsuleTabBar(
                selectedTab = selectedTab ?: CuckooTab.OVERVIEW,
                onSelectTab = ::navigateToRootTab,
                pagerPosition = pagerState.currentPage + pagerState.currentPageOffsetFraction,
                modifier = Modifier.testTag("floating_bottom_tab_bar")
            )
        }

        val scrollToTopBottomPadding by animateDpAsState(
            targetValue = if (selectedTab == CuckooTab.OVERVIEW && overviewUnsavedBarVisible) 76.dp else 14.dp,
            animationSpec = tween(220, easing = pearlEaseOut),
            label = "scrollToTopBottomPadding"
        )
        AnimatedVisibility(
            visible = showScrollToTopButton,
            enter = fadeIn(tween(200, easing = pearlEaseOut)) +
                scaleIn(initialScale = 0.80f, animationSpec = tween(220, easing = pearlEaseOut)) +
                slideInVertically(tween(220, easing = pearlEaseOut)) { it / 2 },
            exit = fadeOut(tween(150, easing = pearlEaseIn)) +
                scaleOut(targetScale = 0.80f, animationSpec = tween(180, easing = pearlEaseIn)) +
                slideOutVertically(tween(180, easing = pearlEaseIn)) { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 16.dp, bottom = scrollToTopBottomPadding)
        ) {
            val tokens = LocalCuckooTokens.current
            val topInteraction = remember { MutableInteractionSource() }
            val topPressed by topInteraction.collectIsPressedAsState()
            val topScale by animateFloatAsState(
                targetValue = if (topPressed) 0.92f else 1f,
                animationSpec = spring(stiffness = Spring.StiffnessMedium),
                label = "scrollToTopBtnScale"
            )
            Surface(
                shape = CircleShape,
                color = tokens.tabBarBg,
                shadowElevation = if (tokens.opaqueCards) 0.dp else 8.dp,
                modifier = Modifier
                    .size(48.dp)
                    .graphicsLayer {
                        scaleX = topScale
                        scaleY = topScale
                    }
                    .clip(CircleShape)
                    .clickable(
                        interactionSource = topInteraction,
                        indication = null
                    ) {
                        triggerScrollToTop(pagerState.currentPage)
                    }
                    .testTag("scroll_to_top_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.VerticalAlignTop,
                        contentDescription = "返回顶部",
                        tint = tokens.label,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
        }

        AppsSortModalOverlay(
            visible = showAppsSortSheet && selectedTab == CuckooTab.APPS,
            apps = uiState.apps,
            globalDurationMs = uiState.displayConfig.appDurationMs,
            isOnline = uiState.connectionState == DeviceConnectionState.CONNECTED,
            isWriting = uiState.isWriting,
            onDismiss = { showAppsSortSheet = false },
            onSaveSort = { ordered -> viewModel.saveAppOrderAndEnabled(ordered) }
        )

        val toastBottomPadding by animateDpAsState(
            targetValue = if (isBottomBarVisible || showScrollToTopButton) 74.dp else 20.dp,
            animationSpec = tween(220, easing = pearlEaseOut),
            label = "toastBottomPadding"
        )
        AnimatedVisibility(
            visible = uiState.toastMessage != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = toastBottomPadding, start = 24.dp, end = 24.dp)
        ) {
            val tokens = LocalCuckooTokens.current
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = tokens.label.copy(alpha = 0.92f),
                shadowElevation = 4.dp
            ) {
                Text(
                    text = uiState.toastMessage.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.bgTop,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                )
            }
        }

        if (uiState.showAuthDialog) {
            var tokenInput by remember { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = { viewModel.dismissAuthDialog() },
                title = { Text("需要设备访问令牌 (401)") },
                text = {
                    Column {
                        Text(
                            text = "设备 ${uiState.activeDevice?.hostname ?: ""} 开启了 API 鉴权，请输入 8..32 字符访问令牌（将加密保存在本机）。",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        GlassTextField(
                            value = tokenInput,
                            onValueChange = { tokenInput = it },
                            placeholder = "输入访问令牌 (8..32 字符)",
                            modifier = Modifier.testTag("auth_dialog_token_input")
                        )
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = { viewModel.submitAuthTokenAndRetry(tokenInput) },
                        modifier = Modifier.testTag("auth_dialog_submit_button")
                    ) {
                        Text("保存并重试")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { viewModel.dismissAuthDialog() }) {
                        Text("取消")
                    }
                }
            )
        }
    }
}
