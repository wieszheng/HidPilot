package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.ThemePreset

@Immutable
data class CuckooTokens(
    val preset: ThemePreset,
    val isDark: Boolean,
    val opaqueCards: Boolean,
    val accent: Color,
    val onAccent: Color,
    val accentHighlight: Color,
    val green: Color,
    val orange: Color,
    val red: Color,
    val label: Color,
    val secondaryLabel: Color,
    val tertiaryLabel: Color,
    val bgTop: Color,
    val bgMid: Color,
    val bgBottom: Color,
    val orbTopRight: Color,
    val orbMidLeft: Color,
    val orbBottomRight: Color,
    val glass: Color,
    val glassElevated: Color,
    val glassRecessed: Color,
    val glassStroke: Color,
    val borderHairline: Color,
    val separator: Color,
    val segTrack: Color,
    val switchOffTrack: Color,
    val tabBarBg: Color,
    val tabBarStroke: Color,
    val tabActiveBg: Color,
    val tabActiveTint: Color,
    val shadowTint: Color,
    val infoBg: Color,
    val infoBorder: Color,
    val warnBg: Color,
    val warnBorder: Color,
    val warnText: Color,
    val errorBg: Color,
    val errorBorder: Color,
    val cardPadding: Dp,
    val cardGap: Dp,
    val rowPaddingV: Dp,
    val cardRadius: Dp,
)

val LocalCuckooTokens = staticCompositionLocalOf {
    pearlSatinTokens(relaxedSpacing = false, opaqueCards = false)
}

private fun pearlSatinTokens(relaxedSpacing: Boolean, opaqueCards: Boolean) = CuckooTokens(
    preset = ThemePreset.BREEZE,
    isDark = false,
    opaqueCards = opaqueCards,
    accent = PearlPrimary,
    onAccent = Color.White,
    accentHighlight = Color(0xFF3F3F46),
    green = PearlSuccess,
    orange = StatusOrangeLight,
    red = StatusRedLight,
    label = PearlInkPrimary,
    secondaryLabel = PearlInkSecondary,
    tertiaryLabel = PearlInkTertiary,
    bgTop = PearlBg,
    bgMid = PearlBg,
    bgBottom = PearlBg,
    orbTopRight = PearlOrbWarm,
    orbMidLeft = PearlOrbSilver,
    orbBottomRight = PearlOrbWarm,
    glass = if (opaqueCards) Color.White else PearlGlass,
    glassElevated = if (opaqueCards) Color.White else PearlGlassElevated,
    glassRecessed = PearlGlassRecessed,
    glassStroke = PearlStroke,
    borderHairline = Color(0x99D4D4D8),
    separator = Color(0x99D4D4D8),
    segTrack = Color(0x99E4E4E7),
    switchOffTrack = PearlBorder,
    tabBarBg = Color(0xF5FFFFFF),
    tabBarStroke = Color(0xCCD4D4D8),
    tabActiveBg = Color(0xFFE4E4E7),
    tabActiveTint = PearlInkPrimary,
    shadowTint = PearlInkPrimary,
    infoBg = Color(0xCCFFFFFF),
    infoBorder = PearlStroke,
    warnBg = Color(0xFFFFF6E6),
    warnBorder = Color.Transparent,
    warnText = Color(0xFF9A5800),
    errorBg = Color(0xFFFDECEC),
    errorBorder = Color.Transparent,
    cardPadding = if (relaxedSpacing) 18.dp else 16.dp,
    cardGap = if (relaxedSpacing) 14.dp else 12.dp,
    rowPaddingV = if (relaxedSpacing) 11.dp else 8.dp,
    cardRadius = 18.dp,
)

private fun mintTokens(relaxedSpacing: Boolean, opaqueCards: Boolean) = CuckooTokens(
    preset = ThemePreset.MINT,
    isDark = false,
    opaqueCards = opaqueCards,
    accent = MintAccent,
    onAccent = Color.White,
    accentHighlight = Color(0xFF2CB592),
    green = StatusGreenLight,
    orange = StatusOrangeLight,
    red = StatusRedLight,
    label = MintInkPrimary,
    secondaryLabel = MintInkSecondary,
    tertiaryLabel = MintInkTertiary,
    bgTop = MintBgTop,
    bgMid = MintBgMid,
    bgBottom = MintBgBottom,
    orbTopRight = MintOrb1,
    orbMidLeft = MintOrb2,
    orbBottomRight = MintOrb1,
    glass = if (opaqueCards) Color.White else MintCard,
    glassElevated = if (opaqueCards) Color.White else MintCardElevated,
    glassRecessed = MintRecessed,
    glassStroke = Color.White,
    borderHairline = MintSeparator,
    separator = MintSeparator,
    segTrack = Color(0x99D9EAE3),
    switchOffTrack = Color(0xFFC8DDD5),
    tabBarBg = Color(0xF5F8FCFA),
    tabBarStroke = Color(0xCCC6DDD4),
    tabActiveBg = Color(0x40129A78),
    tabActiveTint = MintInkPrimary,
    shadowTint = Color(0xFF143D32),
    infoBg = Color(0xCCE6F5F0),
    infoBorder = Color.White,
    warnBg = Color(0xFFFFF6E6),
    warnBorder = Color.Transparent,
    warnText = Color(0xFF9A5800),
    errorBg = Color(0xFFFDECEC),
    errorBorder = Color.Transparent,
    cardPadding = if (relaxedSpacing) 18.dp else 16.dp,
    cardGap = if (relaxedSpacing) 14.dp else 12.dp,
    rowPaddingV = if (relaxedSpacing) 11.dp else 8.dp,
    cardRadius = 18.dp,
)

private fun sandAmberTokens(relaxedSpacing: Boolean, opaqueCards: Boolean) = CuckooTokens(
    preset = ThemePreset.SAND_AMBER,
    isDark = false,
    opaqueCards = opaqueCards,
    accent = SandAccent,
    onAccent = Color.White,
    accentHighlight = Color(0xFFE88928),
    green = StatusGreenLight,
    orange = StatusOrangeLight,
    red = StatusRedLight,
    label = SandInkPrimary,
    secondaryLabel = SandInkSecondary,
    tertiaryLabel = SandInkTertiary,
    bgTop = SandBgTop,
    bgMid = SandBgMid,
    bgBottom = SandBgBottom,
    orbTopRight = SandOrb1,
    orbMidLeft = SandOrb2,
    orbBottomRight = SandOrb1,
    glass = if (opaqueCards) Color(0xFFFFFDF9) else SandCard,
    glassElevated = if (opaqueCards) Color.White else SandCardElevated,
    glassRecessed = SandRecessed,
    glassStroke = Color.White,
    borderHairline = SandSeparator,
    separator = SandSeparator,
    segTrack = Color(0x99E5DDD0),
    switchOffTrack = Color(0xFFD8CFC0),
    tabBarBg = Color(0xF5FCF9F4),
    tabBarStroke = Color(0xCCD8CEC0),
    tabActiveBg = Color(0x38D46B08),
    tabActiveTint = SandInkPrimary,
    shadowTint = Color(0xFF3A2C18),
    infoBg = Color(0xCCFAF0E1),
    infoBorder = Color.White,
    warnBg = Color(0xFFFFF5E4),
    warnBorder = Color.Transparent,
    warnText = Color(0xFF9A5800),
    errorBg = Color(0xFFFDECEC),
    errorBorder = Color.Transparent,
    cardPadding = if (relaxedSpacing) 18.dp else 16.dp,
    cardGap = if (relaxedSpacing) 14.dp else 12.dp,
    rowPaddingV = if (relaxedSpacing) 11.dp else 8.dp,
    cardRadius = 18.dp,
)

private fun sageTokens(relaxedSpacing: Boolean, opaqueCards: Boolean) = CuckooTokens(
    preset = ThemePreset.SAGE,
    isDark = false,
    opaqueCards = opaqueCards,
    accent = SageAccent,
    onAccent = Color.White,
    accentHighlight = Color(0xFF669983),
    green = StatusGreenLight,
    orange = StatusOrangeLight,
    red = StatusRedLight,
    label = SageInkPrimary,
    secondaryLabel = SageInkSecondary,
    tertiaryLabel = SageInkTertiary,
    bgTop = SageBgTop,
    bgMid = SageBgMid,
    bgBottom = SageBgBottom,
    orbTopRight = SageOrb1,
    orbMidLeft = SageOrb2,
    orbBottomRight = SageOrb1,
    glass = if (opaqueCards) Color(0xFFFCFDFB) else SageCard,
    glassElevated = if (opaqueCards) Color.White else SageCardElevated,
    glassRecessed = SageRecessed,
    glassStroke = Color.White,
    borderHairline = SageSeparator,
    separator = SageSeparator,
    segTrack = Color(0x99DDE2DA),
    switchOffTrack = Color(0xFFCED4CA),
    tabBarBg = Color(0xF5F9FAF7),
    tabBarStroke = Color(0xCCCBD2C8),
    tabActiveBg = Color(0x384D7C68),
    tabActiveTint = SageInkPrimary,
    shadowTint = Color(0xFF222E28),
    infoBg = Color(0xCCE7EFEA),
    infoBorder = Color.White,
    warnBg = Color(0xFFFFF5E4),
    warnBorder = Color.Transparent,
    warnText = Color(0xFF9A5800),
    errorBg = Color(0xFFFDECEC),
    errorBorder = Color.Transparent,
    cardPadding = if (relaxedSpacing) 18.dp else 16.dp,
    cardGap = if (relaxedSpacing) 14.dp else 12.dp,
    rowPaddingV = if (relaxedSpacing) 11.dp else 8.dp,
    cardRadius = 18.dp,
)

private fun macaronTokens(relaxedSpacing: Boolean, opaqueCards: Boolean) = CuckooTokens(
    preset = ThemePreset.MACARON,
    isDark = false,
    opaqueCards = opaqueCards,
    accent = MacaronAccent,
    onAccent = Color.White,
    accentHighlight = Color(0xFF65996B),
    green = StatusGreenLight,
    orange = StatusOrangeLight,
    red = StatusRedLight,
    label = MacaronInkPrimary,
    secondaryLabel = MacaronInkSecondary,
    tertiaryLabel = MacaronInkTertiary,
    bgTop = MacaronBgTop,
    bgMid = MacaronBgMid,
    bgBottom = MacaronBgBottom,
    orbTopRight = MacaronPistachio,
    orbMidLeft = MacaronMist,
    orbBottomRight = MacaronPistachio,
    glass = if (opaqueCards) Color(0xFFFCFBF8) else MacaronCard,
    glassElevated = if (opaqueCards) Color.White else MacaronCardElevated,
    glassRecessed = MacaronRecessed,
    glassStroke = Color.White,
    borderHairline = Color(0xCCDDD9D2),
    separator = MacaronSeparator,
    segTrack = Color(0xB8DDD9D2),
    switchOffTrack = MacaronMist,
    tabBarBg = Color(0xF5FBF8F2),
    tabBarStroke = Color(0xCCDDD9D2),
    tabActiveBg = MacaronPistachio,
    tabActiveTint = MacaronInkPrimary,
    shadowTint = Color(0xFF333830),
    infoBg = Color(0xFFE5EFE0),
    infoBorder = Color.White,
    warnBg = Color(0xFFFFF5E4),
    warnBorder = Color.Transparent,
    warnText = Color(0xFF9A5800),
    errorBg = Color(0xFFFDECEC),
    errorBorder = Color.Transparent,
    cardPadding = if (relaxedSpacing) 18.dp else 16.dp,
    cardGap = if (relaxedSpacing) 14.dp else 12.dp,
    rowPaddingV = if (relaxedSpacing) 11.dp else 8.dp,
    cardRadius = 18.dp,
)

private fun twilightTokens(relaxedSpacing: Boolean, opaqueCards: Boolean) = CuckooTokens(
    preset = ThemePreset.TWILIGHT,
    isDark = true,
    opaqueCards = opaqueCards,
    accent = TwilightAccent,
    onAccent = Color.White,
    accentHighlight = Color(0xFF74B8FF),
    green = StatusGreenDark,
    orange = StatusOrangeDark,
    red = StatusRedDark,
    label = TwilightInkPrimary,
    secondaryLabel = TwilightInkSecondary,
    tertiaryLabel = TwilightInkTertiary,
    bgTop = TwilightBgTop,
    bgMid = TwilightBgMid,
    bgBottom = TwilightBgBottom,
    orbTopRight = TwilightOrb1,
    orbMidLeft = TwilightOrb2,
    orbBottomRight = TwilightOrb1,
    glass = if (opaqueCards) Color(0xFF1B2534) else TwilightCard,
    glassElevated = if (opaqueCards) Color(0xFF212D3E) else TwilightCardElevated,
    glassRecessed = TwilightRecessed,
    glassStroke = Color(0x1EFFFFFF),
    borderHairline = Color(0x26FFFFFF),
    separator = TwilightSeparator,
    segTrack = Color(0xFF192230),
    switchOffTrack = Color(0xFF2D3A4E),
    tabBarBg = Color(0xF51E2939),
    tabBarStroke = Color(0x38FFFFFF),
    tabActiveBg = Color(0x424CA3FF),
    tabActiveTint = TwilightInkPrimary,
    shadowTint = Color(0xFF04080F),
    infoBg = Color(0xFF1C2C42),
    infoBorder = Color(0x1EFFFFFF),
    warnBg = Color(0xFF2C2314),
    warnBorder = Color.Transparent,
    warnText = Color(0xFFFBBF24),
    errorBg = Color(0xFF2F1B20),
    errorBorder = Color.Transparent,
    cardPadding = if (relaxedSpacing) 18.dp else 16.dp,
    cardGap = if (relaxedSpacing) 14.dp else 12.dp,
    rowPaddingV = if (relaxedSpacing) 11.dp else 8.dp,
    cardRadius = 18.dp,
)

@Composable
fun CuckooTheme(
    themePreset: ThemePreset = ThemePreset.BREEZE,
    opaqueCardsFallback: Boolean = false,
    content: @Composable () -> Unit
) {
    val fontScale = LocalDensity.current.fontScale
    val relaxedSpacing = fontScale >= 1.3f

    val rawTokens = when (themePreset) {
        ThemePreset.BREEZE -> pearlSatinTokens(relaxedSpacing = relaxedSpacing, opaqueCards = opaqueCardsFallback)
        ThemePreset.MINT -> mintTokens(relaxedSpacing = relaxedSpacing, opaqueCards = opaqueCardsFallback)
        ThemePreset.SAND_AMBER -> sandAmberTokens(relaxedSpacing = relaxedSpacing, opaqueCards = opaqueCardsFallback)
        ThemePreset.SAGE -> sageTokens(relaxedSpacing = relaxedSpacing, opaqueCards = opaqueCardsFallback)
        ThemePreset.MACARON -> macaronTokens(relaxedSpacing = relaxedSpacing, opaqueCards = opaqueCardsFallback)
        ThemePreset.TWILIGHT -> twilightTokens(relaxedSpacing = relaxedSpacing, opaqueCards = opaqueCardsFallback)
    }

    val spec = tween<Color>(durationMillis = 320)
    val accent by animateColorAsState(rawTokens.accent, spec, label = "themeAccent")
    val bgTop by animateColorAsState(rawTokens.bgTop, spec, label = "themeBgTop")
    val bgMid by animateColorAsState(rawTokens.bgMid, spec, label = "themeBgMid")
    val bgBottom by animateColorAsState(rawTokens.bgBottom, spec, label = "themeBgBottom")
    val orbTopRight by animateColorAsState(rawTokens.orbTopRight, spec, label = "themeOrbTR")
    val orbMidLeft by animateColorAsState(rawTokens.orbMidLeft, spec, label = "themeOrbML")
    val orbBottomRight by animateColorAsState(rawTokens.orbBottomRight, spec, label = "themeOrbBR")
    val glass by animateColorAsState(rawTokens.glass, spec, label = "themeGlass")
    val glassElevated by animateColorAsState(rawTokens.glassElevated, spec, label = "themeGlassElev")
    val glassRecessed by animateColorAsState(rawTokens.glassRecessed, spec, label = "themeGlassRec")
    val glassStroke by animateColorAsState(rawTokens.glassStroke, spec, label = "themeGlassStroke")
    val borderHairline by animateColorAsState(rawTokens.borderHairline, spec, label = "themeBorder")
    val label by animateColorAsState(rawTokens.label, spec, label = "themeLabel")
    val secondaryLabel by animateColorAsState(rawTokens.secondaryLabel, spec, label = "themeSecLabel")
    val segTrack by animateColorAsState(rawTokens.segTrack, spec, label = "themeSegTrack")
    val tabBarBg by animateColorAsState(rawTokens.tabBarBg, spec, label = "themeTabBarBg")
    val tabBarStroke by animateColorAsState(rawTokens.tabBarStroke, spec, label = "themeTabBarStroke")
    val tabActiveBg by animateColorAsState(rawTokens.tabActiveBg, spec, label = "themeTabActiveBg")
    val tabActiveTint by animateColorAsState(rawTokens.tabActiveTint, spec, label = "themeTabActiveTint")
    val infoBg by animateColorAsState(rawTokens.infoBg, spec, label = "themeInfoBg")

    val tokens = rawTokens.copy(
        accent = accent,
        bgTop = bgTop,
        bgMid = bgMid,
        bgBottom = bgBottom,
        orbTopRight = orbTopRight,
        orbMidLeft = orbMidLeft,
        orbBottomRight = orbBottomRight,
        glass = glass,
        glassElevated = glassElevated,
        glassRecessed = glassRecessed,
        glassStroke = glassStroke,
        borderHairline = borderHairline,
        label = label,
        secondaryLabel = secondaryLabel,
        segTrack = segTrack,
        tabBarBg = tabBarBg,
        tabBarStroke = tabBarStroke,
        tabActiveBg = tabActiveBg,
        tabActiveTint = tabActiveTint,
        infoBg = infoBg
    )

    val colorScheme = if (tokens.isDark) {
        darkColorScheme(
            primary = tokens.accent,
            onPrimary = tokens.onAccent,
            background = tokens.bgMid,
            onBackground = tokens.label,
            surface = tokens.glass,
            onSurface = tokens.label,
            onSurfaceVariant = tokens.secondaryLabel,
            error = tokens.red,
            outline = tokens.separator
        )
    } else {
        lightColorScheme(
            primary = tokens.accent,
            onPrimary = tokens.onAccent,
            background = tokens.bgMid,
            onBackground = tokens.label,
            surface = tokens.glass,
            onSurface = tokens.label,
            onSurfaceVariant = tokens.secondaryLabel,
            error = tokens.red,
            outline = tokens.separator
        )
    }

    CompositionLocalProvider(LocalCuckooTokens provides tokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = CuckooTypography,
            content = content
        )
    }
}
