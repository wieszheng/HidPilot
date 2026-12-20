package com.example

import android.content.Context
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.test.core.app.ApplicationProvider
import com.example.data.LametricRepository
import com.example.data.NciConverter
import com.example.data.NciRawFrame
import com.example.ui.CuckooViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.GZIPOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `read app name from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Cuckoo", appName)
    }

    @Test
    fun `wizard blocks step back after W03 reboot wait starts`() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val vm = CuckooViewModel(app)
        vm.startProvisioningWizard()
        assertTrue(vm.canWizardStepBack())

        vm.scanHotspotsAndMoveToW02()
        assertTrue(vm.canWizardStepBack())

        vm.startRebootReconnectFlow(expectedHostname = "NeoClock_test")
        assertFalse(vm.canWizardStepBack())
        assertFalse(vm.wizardStepBack())
    }

    @Test
    fun `lametric binary search index and gzip catalog parser match repo spec`() {
        val buf = ByteBuffer.allocate(3 * 16).order(ByteOrder.LITTLE_ENDIAN)
        // Entry 0: id=10, shard=0, mediaType=1 (png), offset=100, length=240
        buf.putInt(10).putShort(0).put(1.toByte()).put(0.toByte()).putInt(100).putInt(240)
        // Entry 1: id=230, shard=1, mediaType=2 (gif), offset=4096, length=1024
        buf.putInt(230).putShort(1).put(2.toByte()).put(0.toByte()).putInt(4096).putInt(1024)
        // Entry 2: id=999, shard=2, mediaType=1 (png), offset=8192, length=512
        buf.putInt(999).putShort(2).put(1.toByte()).put(0.toByte()).putInt(8192).putInt(512)

        val indexBytes = buf.array()
        val found = LametricRepository.binarySearchIndex(indexBytes, 230)
        assertNotNull(found)
        assertEquals(1, found!!.shard)
        assertEquals(2, found.mediaType)
        assertEquals(4096L, found.offset)
        assertEquals(1024, found.length)
        assertNull(LametricRepository.binarySearchIndex(indexBytes, 500))

        val json = """[{"id":230,"t":"Weather","y":1,"c":"weather"},{"id":10,"t":"Clock","y":0,"c":null}]"""
        val gzOut = ByteArrayOutputStream()
        GZIPOutputStream(gzOut).use { it.write(json.toByteArray(Charsets.UTF_8)) }
        val catalog = LametricRepository.parseCompactCatalogJson(gzOut.toByteArray())
        assertEquals(2, catalog.size)
        assertEquals(230, catalog[0].id)
        assertTrue(catalog[0].isGif)
        assertEquals("weather", catalog[0].category)
        assertFalse(catalog[1].isGif)
    }

    @Test
    fun `lametric repository loads bundled assets offline and fetches icon binary`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = LametricRepository(context)
        val (stats, catalog) = kotlinx.coroutines.runBlocking { repo.ensureLoaded() }
        assertTrue(stats.ready)
        assertTrue(catalog.size > 70_000)
        val page = kotlinx.coroutines.runBlocking {
            repo.search(query = "230", typeFilter = com.example.data.LametricTypeFilter.ALL, page = 1, pageSize = 10)
        }
        assertTrue(page.items.isNotEmpty())
        val firstId = page.items.first().id
        val bin = kotlinx.coroutines.runBlocking { repo.fetchIconBinary(firstId) }
        assertNotNull(bin)
        assertTrue(bin!!.bytes.isNotEmpty())
    }

    @Test
    fun `nci2 builder encodes vartime multi-frame icons accurately`() {
        val f1 = NciRawFrame(IntArray(64) { 0xFFFF0000.toInt() }, delayMs = 80)
        val f2 = NciRawFrame(IntArray(64) { 0x00000000 }, delayMs = 160)
        val built = NciConverter.buildNci2(listOf(f1, f2), width = 8, height = 8)

        assertEquals("NCI2", String(built.bytes.copyOfRange(0, 4), Charsets.US_ASCII))
        assertEquals(8, built.width)
        assertEquals(8, built.height)
        assertEquals(2, built.frameCount)
        assertTrue(built.hasVarTime)
        // 12 header + 2*2 delay table + 2*64*2 pixel bytes = 272 bytes
        assertEquals(272, built.bytes.size)
    }

    @Test
    fun `main activity launches into home overview and navigates to discovery and wizard`() {
        composeRule.waitUntil(timeoutMillis = 5_000) {
            runCatching {
                composeRule.onNodeWithTag("toolbar_device_pill").fetchSemanticsNode()
                true
            }.getOrDefault(false)
        }
        composeRule.onNodeWithTag("tab_overview").assertExists()
        composeRule.onNodeWithTag("tab_display").assertExists()
        composeRule.onNodeWithTag("tab_apps").assertExists()
        composeRule.onNodeWithTag("tab_content").assertExists()
        composeRule.onNodeWithText("显示").assertExists()
        composeRule.onNodeWithText("社区").assertExists()
        composeRule.onNodeWithText("应用").assertExists()
        composeRule.onNodeWithText("通知").assertExists()

        // 显示页 contains migrated 亮度与画质 / 轮换与过渡 / 夜间自动调光
        composeRule.onNodeWithTag("overview_lazy_list")
            .performScrollToNode(hasTestTag("ldr_calibrate_button"))
        composeRule.onNodeWithTag("ldr_calibrate_button").assertExists()
        composeRule.onNodeWithTag("overview_lazy_list")
            .performScrollToNode(hasTestTag("display_save_button"))
        composeRule.onNodeWithTag("display_save_button").assertExists()

        val pillBoundsBefore = composeRule.onNodeWithTag("toolbar_device_pill").fetchSemanticsNode().boundsInWindow
        val gearBoundsBefore = composeRule.onNodeWithTag("toolbar_gear_button").fetchSemanticsNode().boundsInWindow

        // Scroll back to top so bottom navigation bar reappears before switching tab
        composeRule.onNodeWithTag("overview_lazy_list").performScrollToIndex(0)
        composeRule.waitForIdle()

        // Navigate to 社区页 (Pearl Satin 像素图标库, without old NCI2 card or LaMetric copy)
        composeRule.onNodeWithTag("tab_display").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("lametric_search_input").assertExists()
        composeRule.onNodeWithTag("community_filter_all").assertExists()
        composeRule.onNodeWithTag("community_filter_gif").assertExists()
        composeRule.onNodeWithText("社区图标库 · NCI2").assertDoesNotExist()
        assertEquals(0, composeRule.onAllNodesWithText("LaMetric", substring = true).fetchSemanticsNodes().size)

        val pillBoundsCommunity = composeRule.onNodeWithTag("toolbar_device_pill").fetchSemanticsNode().boundsInWindow
        val gearBoundsCommunity = composeRule.onNodeWithTag("toolbar_gear_button").fetchSemanticsNode().boundsInWindow
        assertEquals(pillBoundsBefore, pillBoundsCommunity)
        assertEquals(gearBoundsBefore, gearBoundsCommunity)

        // Navigate to 通知页
        composeRule.onNodeWithTag("tab_content").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("notif_text_input").assertExists()

        // Navigate via device pill -> Discovery -> Wizard -> Back -> Skip to home
        composeRule.onNodeWithTag("toolbar_device_pill").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("设备发现").assertExists()
        composeRule.onNodeWithTag("start_provisioning_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("wizard_w01_next_button").assertExists()
        composeRule.onNodeWithTag("toolbar_back_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("skip_to_home_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("toolbar_device_pill").assertExists()
    }

    @Test
    @Config(sdk = [35], qualifiers = "w360dp-h640dp")
    fun `bottom navigation bar hides when scrolling down and reappears when scrolling back to top`() {
        composeRule.waitUntil(timeoutMillis = 5_000) {
            runCatching {
                composeRule.onNodeWithTag("floating_bottom_tab_bar").fetchSemanticsNode()
                true
            }.getOrDefault(false)
        }

        // Open community tab and wait for first streaming batch to populate
        composeRule.onNodeWithTag("tab_display").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            runCatching {
                composeRule.onNodeWithTag("community_loaded_count_badge").fetchSemanticsNode()
                true
            }.getOrDefault(false)
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("floating_bottom_tab_bar").assertExists()
        composeRule.onNodeWithTag("scroll_to_top_button").assertDoesNotExist()

        // Scrolling less than ~1 screen keeps the bottom bar visible
        composeRule.onNodeWithTag("community_lazy_list").performTouchInput {
            swipeUp(startY = bottom * 0.72f, endY = bottom * 0.28f, durationMillis = 450)
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("floating_bottom_tab_bar").assertExists()
        composeRule.onNodeWithTag("scroll_to_top_button").assertDoesNotExist()

        // Scroll past 1.4+ screens -> bottom bar smoothly hides, scroll-to-top appears
        repeat(4) {
            composeRule.onNodeWithTag("community_lazy_list").performTouchInput {
                swipeUp(startY = bottom * 0.85f, endY = bottom * 0.15f, durationMillis = 150)
            }
            composeRule.waitForIdle()
        }
        composeRule.onNodeWithTag("floating_bottom_tab_bar").assertDoesNotExist()
        composeRule.onNodeWithTag("scroll_to_top_button").assertExists()

        // Slight upward scroll while still deep in the list -> remains hidden until reaching top
        composeRule.onNodeWithTag("community_lazy_list").performTouchInput {
            swipeDown(startY = bottom * 0.45f, endY = bottom * 0.55f, durationMillis = 400)
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("floating_bottom_tab_bar").assertDoesNotExist()
        composeRule.onNodeWithTag("scroll_to_top_button").assertExists()

        // Tap scroll-to-top button -> returns to top, hides itself, and restores bottom bar
        composeRule.onNodeWithTag("scroll_to_top_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("lametric_search_input").assertExists()
        composeRule.onNodeWithTag("scroll_to_top_button").assertDoesNotExist()
        composeRule.onNodeWithTag("floating_bottom_tab_bar").assertExists()

        // Scroll past 1.4+ screens again, then manually swipe back to top -> bottom bar reappears
        repeat(4) {
            composeRule.onNodeWithTag("community_lazy_list").performTouchInput {
                swipeUp(startY = bottom * 0.85f, endY = bottom * 0.15f, durationMillis = 150)
            }
            composeRule.waitForIdle()
        }
        composeRule.onNodeWithTag("floating_bottom_tab_bar").assertDoesNotExist()
        repeat(10) {
            composeRule.onNodeWithTag("community_lazy_list").performTouchInput {
                swipeDown(startY = bottom * 0.15f, endY = bottom * 0.90f, durationMillis = 140)
            }
            composeRule.waitForIdle()
        }
        composeRule.onNodeWithTag("floating_bottom_tab_bar").assertExists()
        composeRule.onNodeWithTag("scroll_to_top_button").assertDoesNotExist()
    }
}
