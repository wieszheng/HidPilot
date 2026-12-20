package com.example

import android.app.Application
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.data.DeviceConnectionState
import com.example.data.LametricCatalogItem
import com.example.data.LametricStats
import com.example.data.NciRawFrame
import com.example.ui.CuckooUiState
import com.example.ui.CuckooViewModel
import com.example.ui.LametricUiState
import com.example.ui.components.LametricDetailUploadDialog
import com.example.ui.screens.CommunityIconsScreen
import com.example.ui.theme.CuckooTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CommunityStreamAndNavBarRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    @Config(sdk = [35], qualifiers = "w360dp-h640dp")
    fun `community screen streams next batch near bottom and shows end footer without pagination controls`() {
        val page1 = (1..30).map { id ->
            LametricCatalogItem(id = id, title = "Icon $id", isGif = id % 2 == 0, category = "misc")
        }
        val page2 = (31..60).map { id ->
            LametricCatalogItem(id = id, title = "Icon $id", isGif = id % 2 == 0, category = "misc")
        }
        var loadMoreCalls = 0
        var uiState by mutableStateOf(
            CuckooUiState(
                connectionState = DeviceConnectionState.CONNECTED,
                lametric = LametricUiState(
                    ready = true,
                    stats = LametricStats(ready = true, totalIcons = 60, gifCount = 30, pngCount = 30),
                    page = 1,
                    pageSize = 30,
                    totalMatched = 60,
                    totalPages = 2,
                    items = page1
                )
            )
        )

        composeRule.setContent {
            CuckooTheme {
                CommunityIconsScreen(
                    uiState = uiState,
                    onDevicePillClick = {},
                    onGearClick = {},
                    onLoadMoreLametric = {
                        loadMoreCalls++
                        uiState = uiState.copy(
                            lametric = uiState.lametric.copy(
                                page = 2,
                                items = page1 + page2
                            )
                        )
                    }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("上一页").assertDoesNotExist()
        composeRule.onNodeWithText("下一页").assertDoesNotExist()
        composeRule.onNodeWithTag("community_loaded_count_badge").assertTextContains("30/60", substring = true)

        // Scroll near bottom of page 1 to trigger automatic streaming load
        composeRule.onNodeWithTag("community_lazy_list")
            .performScrollToNode(hasTestTag("lametric_item_28"))
        composeRule.waitForIdle()

        assertEquals(1, loadMoreCalls)

        // Scroll down to page 2 item and footer
        composeRule.onNodeWithTag("community_lazy_list")
            .performScrollToNode(hasTestTag("lametric_item_60"))
        composeRule.onNodeWithTag("lametric_item_60").assertExists()

        composeRule.onNodeWithTag("community_lazy_list")
            .performScrollToNode(hasTestTag("community_load_more_end"))
        composeRule.onNodeWithTag("community_load_more_end")
            .assertTextContains("已加载全部 60 枚像素图标", substring = true)
    }

    @Test
    fun `viewmodel loadMoreLametricIcons appends unique icons and resets on new query`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = CuckooViewModel(app)

        fun awaitCondition(timeoutMs: Long, predicate: () -> Boolean) {
            val deadline = System.currentTimeMillis() + timeoutMs
            while (System.currentTimeMillis() < deadline) {
                Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(30))
                if (predicate()) return
                Thread.sleep(25L)
            }
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            assertTrue("Condition timed out after ${timeoutMs}ms (state=${vm.uiState.value.lametric})", predicate())
        }

        vm.ensureLametricLoaded()
        awaitCondition(10_000L) {
            val lm = vm.uiState.value.lametric
            lm.ready && lm.items.size == 30 && lm.page == 1 && !lm.isLoading
        }
        assertTrue(vm.uiState.value.lametric.hasMore)

        vm.loadMoreLametricIcons()
        awaitCondition(5_000L) {
            val lm = vm.uiState.value.lametric
            lm.items.size == 60 && lm.page == 2 && !lm.isLoadingMore
        }
        val combinedIds = vm.uiState.value.lametric.items.map { it.id }
        assertEquals(60, combinedIds.toSet().size)

        vm.searchLametricIcons(query = "sun", page = 1)
        awaitCondition(5_000L) {
            val lm = vm.uiState.value.lametric
            lm.query == "sun" && lm.page == 1 && !lm.isLoading && !lm.isLoadingMore && lm.items.size <= 30
        }
        assertTrue(vm.uiState.value.lametric.items.isNotEmpty())
    }

    @Test
    @Config(sdk = [35], qualifiers = "w360dp-h640dp")
    fun `detail dialog keeps steady bounds and caches frames when toggling 8x8 and 32x8`() {
        val item = LametricCatalogItem(id = 82, title = "Clock", isGif = true, category = "time")
        val loadCounts = mutableMapOf<Int, Int>()

        composeRule.setContent {
            CuckooTheme {
                LametricDetailUploadDialog(
                    item = item,
                    isOnline = true,
                    isWriting = false,
                    loadFrames = { _, w, h ->
                        loadCounts[w] = (loadCounts[w] ?: 0) + 1
                        listOf(
                            NciRawFrame(IntArray(w * h) { 0xFFFFB000.toInt() }, delayMs = 120),
                            NciRawFrame(IntArray(w * h) { 0xFF38BDF8.toInt() }, delayMs = 180)
                        )
                    },
                    onUpload = { _, _, _, _ -> },
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()

        val dialogBounds8 = composeRule.onNodeWithTag("lametric_detail_dialog").fetchSemanticsNode().boundsInRoot
        val stageBounds8 = composeRule.onNodeWithTag("lametric_preview_stage").fetchSemanticsNode().boundsInRoot
        val confirmBounds8 = composeRule.onNodeWithTag("lametric_detail_confirm_button").fetchSemanticsNode().boundsInRoot
        composeRule.onNodeWithTag("lametric_detail_meta").assertTextContains("8×8", substring = true)

        // Toggle to 32x8
        composeRule.onNodeWithTag("seg_32×8 全屏").performClick()
        composeRule.waitForIdle()

        val dialogBounds32 = composeRule.onNodeWithTag("lametric_detail_dialog").fetchSemanticsNode().boundsInRoot
        val stageBounds32 = composeRule.onNodeWithTag("lametric_preview_stage").fetchSemanticsNode().boundsInRoot
        val confirmBounds32 = composeRule.onNodeWithTag("lametric_detail_confirm_button").fetchSemanticsNode().boundsInRoot
        composeRule.onNodeWithTag("lametric_detail_meta").assertTextContains("32×8", substring = true)

        assertEquals(dialogBounds8.top, dialogBounds32.top, 0.5f)
        assertEquals(dialogBounds8.height, dialogBounds32.height, 0.5f)
        assertEquals(stageBounds8.height, stageBounds32.height, 0.5f)
        assertEquals(confirmBounds8.top, confirmBounds32.top, 0.5f)

        // Toggle back to 8x8: cached frames should not re-fetch
        composeRule.onNodeWithTag("seg_8×8 图标").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("lametric_detail_meta").assertTextContains("8×8", substring = true)
        assertEquals(1, loadCounts[8])
        assertEquals(1, loadCounts[32])
    }
}
