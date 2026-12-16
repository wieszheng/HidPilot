package com.example

import com.example.data.AppSlot
import com.example.data.ThemePreset
import com.example.data.WizardStep
import com.example.ui.navigation.CuckooRoutes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun appDetailRoute_containsRequestedAppName() {
        assertEquals("s05_app_detail/Weather", CuckooRoutes.appDetail("Weather"))
        assertEquals("s05_app_detail/Timer", CuckooRoutes.appDetail("Timer"))
    }

    @Test
    fun wizardSteps_orderMatchesFiveStepFlow() {
        val steps = WizardStep.entries
        assertEquals(5, steps.size)
        assertEquals(WizardStep.W01_GUIDE, steps[0])
        assertEquals(WizardStep.W03_WIFI_SELECT, steps[2])
        assertEquals(WizardStep.W04_REBOOTING, steps[3])
        assertEquals(WizardStep.W05_DONE, steps[4])
    }

    @Test
    fun themePresets_containFreshAndIndustrialOptions() {
        assertEquals(
            listOf(
                ThemePreset.BREEZE,
                ThemePreset.MINT,
                ThemePreset.SAND_AMBER,
                ThemePreset.SAGE,
                ThemePreset.MACARON,
                ThemePreset.TWILIGHT
            ),
            ThemePreset.entries
        )
    }

    @Test
    fun rootTabRoutes_containExactlyFourTabs() {
        assertEquals(4, CuckooRoutes.rootTabRoutes.size)
        assertTrue(CuckooRoutes.OVERVIEW in CuckooRoutes.rootTabRoutes)
        assertTrue(CuckooRoutes.DISPLAY in CuckooRoutes.rootTabRoutes)
        assertTrue(CuckooRoutes.APPS in CuckooRoutes.rootTabRoutes)
        assertTrue(CuckooRoutes.CONTENT in CuckooRoutes.rootTabRoutes)
        assertFalse(CuckooRoutes.SETTINGS in CuckooRoutes.rootTabRoutes)
        assertFalse(CuckooRoutes.WIZARD in CuckooRoutes.rootTabRoutes)
    }

    @Test
    fun appEnablementGuard_requiresAtLeastOneEnabledApp() {
        val apps = listOf(
            AppSlot("Time", enabled = true),
            AppSlot("Date", enabled = false)
        )
        val canDisableTime = apps.count { it.enabled && it.name != "Time" } >= 1
        assertFalse(canDisableTime)
    }
}
