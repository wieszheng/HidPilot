package com.example

import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import com.example.data.AppSlot
import com.example.data.DeviceConnectionState
import com.example.data.SavedDevice
import com.example.ui.CuckooUiState
import com.example.ui.screens.AppsListScreen
import com.example.ui.theme.CuckooTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AppsReorderRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `capsule switcher updates inline detail and hides slot fields for Timer`() {
        val initialApps = listOf(
            AppSlot(name = "Time", description = "Clock", enabled = true, isActive = true),
            AppSlot(name = "Countdown", description = "Countdown", enabled = true),
            AppSlot(name = "Weather", description = "Weather", enabled = true)
        )
        val uiState = CuckooUiState(
            connectionState = DeviceConnectionState.CONNECTED,
            activeDevice = SavedDevice(
                hostname = "NeoClock_test",
                displayName = "NeoClock_test",
                lastIp = "192.168.1.50",
                firmwareVersion = "1.0.0",
                lastSeenAtMillis = 1L
            ),
            apps = initialApps
        )

        composeRule.setContent {
            CuckooTheme {
                AppsListScreen(
                    uiState = uiState,
                    onDevicePillClick = {},
                    onGearClick = {},
                    onOpenAppDetail = {},
                    onActivateAppNow = {},
                    onSaveOrderAndEnabled = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("apps_slot_pos_label").assertTextContains("第 1 位", substring = true)
        composeRule.onNodeWithTag("apps_duration_pill").assertExists()

        // Switch to Countdown capsule
        composeRule.onNodeWithTag("app_pill_Countdown").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("apps_slot_pos_label").assertTextContains("第 2 位", substring = true)
        composeRule.onNodeWithTag("apps_detail_title").assertTextContains("Countdown", substring = true)
        composeRule.onNodeWithTag("countdown_mode_days").assertExists()
        val boundIconHeight = composeRule.onNodeWithTag("apps_bound_icon_pill").fetchSemanticsNode().boundsInRoot.height
        val activateBtnHeight = composeRule.onNodeWithTag("apps_activate_now_button").fetchSemanticsNode().boundsInRoot.height
        assertEquals(boundIconHeight, activateBtnHeight, 1f)

        // Switch to Timer capsule (modal page: hides duration/icon slot fields)
        composeRule.onNodeWithTag("app_pill_Timer").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("apps_slot_pos_label").assertTextContains("独立模态页", substring = true)
        composeRule.onNodeWithTag("apps_detail_title").assertTextContains("Timer", substring = true)
        composeRule.onNodeWithTag("apps_duration_pill").assertDoesNotExist()
    }

    @Test
    fun `sort modal sheet supports consecutive long press drags and arrow reorder then saves`() {
        val initialApps = listOf(
            AppSlot(name = "Time", description = "Clock", enabled = true, isActive = true),
            AppSlot(name = "Weather", description = "Weather", enabled = true),
            AppSlot(name = "Cuckoo", description = "Cuckoo", enabled = true)
        )
        var uiState by mutableStateOf(
            CuckooUiState(
                connectionState = DeviceConnectionState.CONNECTED,
                activeDevice = SavedDevice(
                    hostname = "NeoClock_test",
                    displayName = "NeoClock_test",
                    lastIp = "192.168.1.50",
                    firmwareVersion = "1.0.0",
                    lastSeenAtMillis = 1L
                ),
                apps = initialApps
            )
        )
        val savedOrders = mutableListOf<List<String>>()

        composeRule.setContent {
            CuckooTheme {
                AppsListScreen(
                    uiState = uiState,
                    onDevicePillClick = {},
                    onGearClick = {},
                    onOpenAppDetail = {},
                    onActivateAppNow = {},
                    onSaveOrderAndEnabled = { ordered ->
                        savedOrders += ordered.map { it.name }
                        uiState = uiState.copy(isWriting = false, apps = ordered)
                    }
                )
            }
        }
        composeRule.waitForIdle()

        // Open sort modal sheet
        composeRule.onNodeWithTag("apps_sort_button").performClick()
        composeRule.waitForIdle()

        val timeBounds1 = composeRule.onNodeWithTag("sort_item_Time").fetchSemanticsNode().boundsInRoot
        val weatherBounds1 = composeRule.onNodeWithTag("sort_item_Weather").fetchSemanticsNode().boundsInRoot
        val dy1 = weatherBounds1.center.y - timeBounds1.center.y

        // First long-press drag: Time down past Weather
        composeRule.onNodeWithTag("sort_item_Time").performTouchInput {
            down(center)
            advanceEventTime(600L)
            moveBy(Offset(0f, dy1))
            up()
        }
        composeRule.waitForIdle()

        // Second long-press drag: Time down past Cuckoo
        val timeBounds2 = composeRule.onNodeWithTag("sort_item_Time").fetchSemanticsNode().boundsInRoot
        val cuckooBounds2 = composeRule.onNodeWithTag("sort_item_Cuckoo").fetchSemanticsNode().boundsInRoot
        val dy2 = cuckooBounds2.center.y - timeBounds2.center.y

        composeRule.onNodeWithTag("sort_item_Time").performTouchInput {
            down(center)
            advanceEventTime(600L)
            moveBy(Offset(0f, dy2))
            up()
        }
        composeRule.waitForIdle()

        // Assert bottom buttons are fully displayed
        composeRule.onNodeWithTag("apps_sort_cancel_button").assertExists()
        composeRule.onNodeWithTag("apps_sort_save_button").assertExists()

        // Save sort order
        composeRule.onNodeWithTag("apps_sort_save_button").performClick()
        composeRule.waitForIdle()

        assertEquals(1, savedOrders.size)
        assertEquals(listOf("Weather", "Cuckoo", "Time"), savedOrders[0])
    }

    @Test
    @Config(sdk = [35], qualifiers = "w360dp-h640dp")
    fun `sort modal bottom buttons remain unclipped with seven apps on compact screen`() {
        val sevenApps = listOf(
            AppSlot("Time", enabled = true, isActive = true),
            AppSlot("Weather", enabled = true),
            AppSlot("Cuckoo", enabled = true),
            AppSlot("Date", enabled = true),
            AppSlot("Countdown", enabled = true),
            AppSlot("Wind", enabled = true),
            AppSlot("Counter", enabled = false)
        )
        val uiState = CuckooUiState(
            connectionState = DeviceConnectionState.OFFLINE,
            apps = sevenApps
        )

        composeRule.setContent {
            CuckooTheme {
                AppsListScreen(
                    uiState = uiState,
                    onDevicePillClick = {},
                    onGearClick = {},
                    onOpenAppDetail = {},
                    onActivateAppNow = {},
                    onSaveOrderAndEnabled = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("apps_sort_button").performClick()
        composeRule.waitForIdle()

        val cancelBounds = composeRule.onNodeWithTag("apps_sort_cancel_button").fetchSemanticsNode().boundsInWindow
        val saveBounds = composeRule.onNodeWithTag("apps_sort_save_button").fetchSemanticsNode().boundsInWindow
        org.junit.Assert.assertTrue("Cancel button height should be >= 40px, was ${cancelBounds.height}", cancelBounds.height >= 40f)
        org.junit.Assert.assertTrue("Save button height should be >= 40px, was ${saveBounds.height}", saveBounds.height >= 40f)
        org.junit.Assert.assertTrue("Save button width should be >= 100px, was ${saveBounds.width}", saveBounds.width >= 100f)
    }

    @Test
    fun `time app hosts migrated time and date config and saves displayFields`() {
        val initialApps = listOf(
            AppSlot(name = "Time", description = "Clock", enabled = true, isActive = true),
            AppSlot(name = "Date", description = "Date", enabled = true)
        )
        val uiState = CuckooUiState(
            connectionState = DeviceConnectionState.CONNECTED,
            activeDevice = SavedDevice(
                hostname = "NeoClock_test",
                displayName = "NeoClock_test",
                lastIp = "192.168.1.50",
                firmwareVersion = "1.0.0",
                lastSeenAtMillis = 1L
            ),
            apps = initialApps
        )
        var capturedDisplayFields: Map<String, Any?>? = null

        composeRule.setContent {
            CuckooTheme {
                AppsListScreen(
                    uiState = uiState,
                    onDevicePillClick = {},
                    onGearClick = {},
                    onOpenAppDetail = {},
                    onActivateAppNow = {},
                    onSaveOrderAndEnabled = {},
                    onSaveDetail = { _, _, _, _, displayFields, onErr ->
                        capturedDisplayFields = displayFields
                        onErr(null)
                    }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("time_format_pill_24h").performScrollTo().performClick()
        composeRule.onNodeWithTag("time_date_format_pill_MM/DD").performScrollTo().performClick()
        composeRule.onNodeWithTag("apps_save_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertEquals("24h", capturedDisplayFields?.get("timeFormat"))
        assertEquals("MM/DD", capturedDisplayFields?.get("dateFormat"))
    }

    @Test
    fun `redesigned time date cards and global color palette picker save custom color and formats`() {
        val initialApps = listOf(
            AppSlot(name = "Time", description = "Clock", enabled = true, isActive = true),
            AppSlot(name = "Date", description = "Date", enabled = true)
        )
        val uiState = CuckooUiState(
            connectionState = DeviceConnectionState.CONNECTED,
            activeDevice = SavedDevice(
                hostname = "NeoClock_test",
                displayName = "NeoClock_test",
                lastIp = "192.168.1.50",
                firmwareVersion = "1.0.0",
                lastSeenAtMillis = 1L
            ),
            apps = initialApps
        )
        var capturedDisplayFields: Map<String, Any?>? = null

        composeRule.setContent {
            CuckooTheme {
                AppsListScreen(
                    uiState = uiState,
                    onDevicePillClick = {},
                    onGearClick = {},
                    onOpenAppDetail = {},
                    onActivateAppNow = {},
                    onSaveOrderAndEnabled = {},
                    onSaveDetail = { _, _, _, _, displayFields, onErr ->
                        capturedDisplayFields = displayFields
                        onErr(null)
                    }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("time_format_pill_HH:mm:ss").performScrollTo().performClick()
        composeRule.onNodeWithTag("time_date_format_pill_YYYY-MM-DD").performScrollTo().performClick()
        composeRule.onNodeWithTag("global_color_palette_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("color_palette_board").assertExists()
        composeRule.onNodeWithText("21:06  12/15", substring = true).assertDoesNotExist()
        composeRule.onNodeWithTag("palette_swatch_#38BDF8").assertDoesNotExist()
        val hexFieldMatcher = hasSetTextAction() and hasAnyAncestor(hasTestTag("color_palette_hex_input"))
        composeRule.onNode(hexFieldMatcher).performTextReplacement("#38BDF8")
        composeRule.onNodeWithTag("color_palette_confirm_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("global_color_label").assertTextContains("#38BDF8", substring = true)

        // Palette trigger button height should match the 28.dp swatch height cleanly
        val paletteBounds = composeRule.onNodeWithTag("global_color_palette_button").fetchSemanticsNode().boundsInRoot
        org.junit.Assert.assertTrue(
            "Palette button height should be compact (<= 44px on mdpi, was ${paletteBounds.height})",
            paletteBounds.height <= 44f
        )

        // Header clear button resets custom color back to default white, then re-pick #38BDF8 before saving
        composeRule.onNodeWithTag("global_clear_color_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("global_color_label").assertTextContains("默认白", substring = true)

        composeRule.onNodeWithTag("global_color_palette_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNode(hexFieldMatcher).performTextReplacement("#38BDF8")
        composeRule.onNodeWithTag("color_palette_confirm_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("apps_save_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertEquals("HH:mm:ss", capturedDisplayFields?.get("timeFormat"))
        assertEquals("YYYY-MM-DD", capturedDisplayFields?.get("dateFormat"))
        assertEquals("#38BDF8", capturedDisplayFields?.get("textColor"))
    }

    @Test
    @Config(sdk = [35], qualifiers = "w360dp-h640dp")
    fun `returning from subscreen preserves selected offscreen app and scrolls capsule into view`() {
        val sevenApps = listOf(
            AppSlot("Time", enabled = true, isActive = true),
            AppSlot("Date", enabled = true),
            AppSlot("Cuckoo", enabled = true),
            AppSlot("Counter", enabled = true),
            AppSlot("Countdown", enabled = true),
            AppSlot("Wind", enabled = true),
            AppSlot("Weather", enabled = true)
        )
        val uiState = CuckooUiState(
            connectionState = DeviceConnectionState.CONNECTED,
            activeDevice = SavedDevice(
                hostname = "NeoClock_test",
                displayName = "NeoClock_test",
                lastIp = "192.168.1.50",
                firmwareVersion = "1.0.0",
                lastSeenAtMillis = 1L
            ),
            apps = sevenApps
        )
        var showSubScreen by mutableStateOf(false)
        var persistedSelectedApp by mutableStateOf<String?>(null)

        composeRule.setContent {
            CuckooTheme {
                if (showSubScreen) {
                    Text("Weather Center")
                } else {
                    AppsListScreen(
                        uiState = uiState,
                        persistedSelectedAppName = persistedSelectedApp,
                        onSelectedAppNameChange = { persistedSelectedApp = it },
                        onDevicePillClick = {},
                        onGearClick = {},
                        onOpenAppDetail = {},
                        onOpenWeatherCenter = { showSubScreen = true },
                        onActivateAppNow = {},
                        onSaveOrderAndEnabled = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()

        // Scroll horizontal strip to off-screen Weather app and select it
        composeRule.onNodeWithTag("app_capsule_strip")
            .performScrollToNode(hasTestTag("app_pill_Weather"))
        composeRule.onNodeWithTag("app_pill_Weather").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("apps_detail_title").assertTextContains("Weather", substring = true)

        // Navigate away to Weather Center (disposes AppsListScreen composition completely)
        composeRule.onNodeWithText("前往天气中心", substring = true).performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("apps_detail_title").assertDoesNotExist()

        // Return to AppsListScreen: Weather stays selected and capsule strip scrolls it into view
        showSubScreen = false
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("apps_detail_title").assertTextContains("Weather", substring = true)
        composeRule.onNodeWithTag("apps_slot_pos_label").assertTextContains("第 7 位", substring = true)

        val stripBounds = composeRule.onNodeWithTag("app_capsule_strip").fetchSemanticsNode().boundsInRoot
        val pillBounds = composeRule.onNodeWithTag("app_pill_Weather").fetchSemanticsNode().boundsInRoot
        org.junit.Assert.assertTrue(
            "Weather pill left (${pillBounds.left}) should be >= strip left (${stripBounds.left})",
            pillBounds.left >= stripBounds.left - 1f
        )
        org.junit.Assert.assertTrue(
            "Weather pill right (${pillBounds.right}) should be <= strip right (${stripBounds.right})",
            pillBounds.right <= stripBounds.right + 1f
        )
    }

    @Test
    @Config(sdk = [35], qualifiers = "w360dp-h640dp")
    fun `standalone saveable state restores selected app and scrolls back when pill was left offscreen`() {
        val sevenApps = listOf(
            AppSlot("Time", enabled = true, isActive = true),
            AppSlot("Date", enabled = true),
            AppSlot("Cuckoo", enabled = true),
            AppSlot("Counter", enabled = true),
            AppSlot("Countdown", enabled = true),
            AppSlot("Wind", enabled = true),
            AppSlot("Weather", enabled = true)
        )
        val uiState = CuckooUiState(
            connectionState = DeviceConnectionState.CONNECTED,
            apps = sevenApps
        )
        var showSubScreen by mutableStateOf(false)

        composeRule.setContent {
            CuckooTheme {
                val stateHolder = rememberSaveableStateHolder()
                if (showSubScreen) {
                    Text("SubScreen")
                } else {
                    stateHolder.SaveableStateProvider("apps_tab") {
                        AppsListScreen(
                            uiState = uiState,
                            onDevicePillClick = {},
                            onGearClick = {},
                            onOpenAppDetail = {},
                            onActivateAppNow = {},
                            onSaveOrderAndEnabled = {}
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()

        // Select Wind, then scroll strip back to Time so Wind is off-screen
        composeRule.onNodeWithTag("app_capsule_strip")
            .performScrollToNode(hasTestTag("app_pill_Wind"))
        composeRule.onNodeWithTag("app_pill_Wind").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("app_capsule_strip")
            .performScrollToNode(hasTestTag("app_pill_Time"))
        composeRule.waitForIdle()

        // Leave and return via SaveableStateHolder
        showSubScreen = true
        composeRule.waitForIdle()
        showSubScreen = false
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("apps_detail_title").assertTextContains("Wind", substring = true)
        val stripBounds = composeRule.onNodeWithTag("app_capsule_strip").fetchSemanticsNode().boundsInRoot
        val pillBounds = composeRule.onNodeWithTag("app_pill_Wind").fetchSemanticsNode().boundsInRoot
        org.junit.Assert.assertTrue(
            "Wind pill left (${pillBounds.left}) should be >= strip left (${stripBounds.left})",
            pillBounds.left >= stripBounds.left - 1f
        )
        org.junit.Assert.assertTrue(
            "Wind pill right (${pillBounds.right}) should be <= strip right (${stripBounds.right})",
            pillBounds.right <= stripBounds.right + 1f
        )
    }
}
