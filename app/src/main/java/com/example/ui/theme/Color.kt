package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// 1. PEARL SATIN ("珍珠白磨砂" - Default, Preset key: BREEZE)
val PearlBg = Color(0xFFF6F5F2)
val PearlOrbWarm = Color(0xFFEAE7E0)
val PearlOrbSilver = Color(0xFFE4E4E7)
val PearlGlass = Color(0xADFFFFFF)           // ~68% frosted white glass
val PearlGlassElevated = Color(0xCCFFFFFF)   // ~80% elevated frosted glass
val PearlGlassRecessed = Color(0xC8F4F4F5)   // recessed frosted pill/input
val PearlStroke = Color(0xFFFFFFFF)          // pure white satin highlight border
val PearlBorder = Color(0xFFD4D4D8)          // zinc-300 hairline
val PearlInkPrimary = Color(0xFF18181B)      // obsidian zinc-900
val PearlInkSecondary = Color(0xFF52525B)    // zinc-600
val PearlInkTertiary = Color(0xFF71717A)     // zinc-500
val PearlPrimary = Color(0xFF27272A)         // satin charcoal CTA
val PearlSuccess = Color(0xFF15803D)         // botanical green

// Compatibility aliases for ThemePreset.BREEZE preview swatches
val BreezeBgMid = PearlBg
val BreezeCard = Color.White
val BreezeAccent = PearlPrimary

// 2. MINT ("薄荷森氧"): Fresh mint mist & botanical teal
val MintBgTop = Color(0xFFF3FAF7)
val MintBgMid = Color(0xFFECF5F2)
val MintBgBottom = Color(0xFFE5F0EC)
val MintOrb1 = Color(0xFFD7EDE4)
val MintOrb2 = Color(0xFFE0ECEA)
val MintCard = Color(0xB3FFFFFF)
val MintCardElevated = Color(0xD4FFFFFF)
val MintRecessed = Color(0xCCEDF5F2)
val MintSeparator = Color(0x88C6DDD4)
val MintInkPrimary = Color(0xFF162621)
val MintInkSecondary = Color(0xFF4F665E)
val MintInkTertiary = Color(0xFF7C928A)
val MintAccent = Color(0xFF129A78)

// 3. SAND_AMBER ("暖砂琥珀"): Minimalist industrial warm alabaster & caramel amber
val SandBgTop = Color(0xFFF7F4EE)
val SandBgMid = Color(0xFFF1ECE3)
val SandBgBottom = Color(0xFFEAE3D8)
val SandOrb1 = Color(0xFFECE2D0)
val SandOrb2 = Color(0xFFE8E2D8)
val SandCard = Color(0xB3FFFDF9)
val SandCardElevated = Color(0xD4FFFFFF)
val SandRecessed = Color(0xCCEFEAE0)
val SandSeparator = Color(0x88D8CEC0)
val SandInkPrimary = Color(0xFF211E19)
val SandInkSecondary = Color(0xFF5F584E)
val SandInkTertiary = Color(0xFF8C8478)
val SandAccent = Color(0xFFD46B08)

// 4. SAGE ("鼠尾草灰"): Mineral warm stone & muted sage green
val SageBgTop = Color(0xFFF3F4F0)
val SageBgMid = Color(0xFFECEDE8)
val SageBgBottom = Color(0xFFE4E6E0)
val SageOrb1 = Color(0xFFE0E5DC)
val SageOrb2 = Color(0xFFE2E4E0)
val SageCard = Color(0xB3FCFDFB)
val SageCardElevated = Color(0xD4FFFFFF)
val SageRecessed = Color(0xCCE9ECE6)
val SageSeparator = Color(0x88CBD2C8)
val SageInkPrimary = Color(0xFF1E2320)
val SageInkSecondary = Color(0xFF565F5A)
val SageInkTertiary = Color(0xFF828B86)
val SageAccent = Color(0xFF4D7C68)

// 5. MACARON ("马卡龙"): Pistachio green (#CFE4C6), oat milk (#F2EBDD), soft mist gray (#DDD9D2)
val MacaronBgTop = Color(0xFFF6F1E7)
val MacaronBgMid = Color(0xFFF2EBDD)
val MacaronBgBottom = Color(0xFFEBE5DA)
val MacaronPistachio = Color(0xFFCFE4C6)
val MacaronMist = Color(0xFFDDD9D2)
val MacaronCard = Color(0xC2FFFFFF)
val MacaronCardElevated = Color(0xE0FFFFFF)
val MacaronRecessed = Color(0xCCE9E3D7)
val MacaronSeparator = Color(0x99DDD9D2)
val MacaronInkPrimary = Color(0xFF232922)
val MacaronInkSecondary = Color(0xFF565D54)
val MacaronInkTertiary = Color(0xFF7D837A)
val MacaronAccent = Color(0xFF4D7B52)

// 6. TWILIGHT ("静谧深海"): Soft misty midnight slate & sky azure
val TwilightBgTop = Color(0xFF0E151F)
val TwilightBgMid = Color(0xFF121B27)
val TwilightBgBottom = Color(0xFF162130)
val TwilightOrb1 = Color(0xFF1C2C42)
val TwilightOrb2 = Color(0xFF1B263B)
val TwilightCard = Color(0xCC1B2534)
val TwilightCardElevated = Color(0xE0212D3E)
val TwilightRecessed = Color(0xCC141D2A)
val TwilightSeparator = Color(0x22FFFFFF)
val TwilightInkPrimary = Color(0xFFF2F6FC)
val TwilightInkSecondary = Color(0xFFA4B3C7)
val TwilightInkTertiary = Color(0xFF728399)
val TwilightAccent = Color(0xFF4CA3FF)

// Signal / Hardware Status Colors
val StatusGreenLight = Color(0xFF15803D)
val StatusOrangeLight = Color(0xFFD97706)
val StatusRedLight = Color(0xFFDC2626)

val StatusGreenDark = Color(0xFF34D399)
val StatusOrangeDark = Color(0xFFFBBF24)
val StatusRedDark = Color(0xFFF87171)

// LED Dot-Matrix Frame (always pure dark #050609 across all themes)
val MatrixBg = Color(0xFF050609)
val MatrixShellTop = Color(0xFF080A0F)
val MatrixBorder = Color(0x99FFFFFF)
val MatrixIdlePixel = Color(0xFF19191B)
val MatrixAmber = Color(0xFFFFB020)
