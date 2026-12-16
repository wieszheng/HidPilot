package com.example.ui.navigation

object CuckooRoutes {
    const val DISCOVERY = "s01_discovery"
    const val OVERVIEW = "s02_overview"
    const val DISPLAY = "s03_display"
    const val APPS = "s04_apps"
    const val APP_DETAIL_PATTERN = "s05_app_detail/{appName}"
    const val CONTENT = "s06_08_content"
    const val WEATHER = "s08_weather"
    const val DEVICE_ICONS = "s07_device_icons"
    const val SETTINGS = "s09_settings"
    const val WIZARD = "w01_05_wizard"

    fun appDetail(appName: String): String = "s05_app_detail/$appName"

    val rootTabRoutes = setOf(OVERVIEW, DISPLAY, APPS, CONTENT)
}
