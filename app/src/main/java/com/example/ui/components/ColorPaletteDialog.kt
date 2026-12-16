package com.example.ui.components

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.LocalCuckooTokens
import com.example.ui.theme.MatrixBg
import com.example.ui.theme.SplineSansMonoFontFamily
import kotlin.math.roundToInt

private val CuratedLedPalette = listOf(
    "#FFB000", "#FF5A36", "#FF3B6B", "#FF8A00", "#FACC15", "#FFFFFF",
    "#2ED47A", "#10B981", "#38BDF8", "#3B82F6", "#8B5CF6", "#E879F9"
)

@Composable
fun ColorPaletteDialog(
    title: String = "全局文字调色板",
    initialHex: String,
    onConfirmHex: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalCuckooTokens.current
    val initialColor = remember(initialHex) {
        parseHexToColorOrNull(initialHex) ?: Color(0xFFFFB000)
    }
    val initialHsv = remember(initialColor) {
        FloatArray(3).also { AndroidColor.colorToHSV(initialColor.toArgb(), it) }
    }

    var hue by remember(initialHex) { mutableFloatStateOf(initialHsv[0]) }
    var sat by remember(initialHex) { mutableFloatStateOf(initialHsv[1]) }
    var value by remember(initialHex) { mutableFloatStateOf(initialHsv[2].coerceAtLeast(0.15f)) }
    var hexText by remember(initialHex) {
        mutableStateOf(
            if (initialHex.isBlank()) "" else formatColorToHex(initialColor)
        )
    }

    fun updateFromHsv(h: Float, s: Float, v: Float) {
        hue = h.coerceIn(0f, 360f)
        sat = s.coerceIn(0f, 1f)
        value = v.coerceIn(0.05f, 1f)
        val c = Color(AndroidColor.HSVToColor(floatArrayOf(hue, sat, value)))
        hexText = formatColorToHex(c)
    }

    fun updateFromHexString(raw: String) {
        val cleaned = raw.trim().uppercase()
        hexText = cleaned
        parseHexToColorOrNull(cleaned)?.let { c ->
            val hsv = FloatArray(3)
            AndroidColor.colorToHSV(c.toArgb(), hsv)
            hue = hsv[0]
            sat = hsv[1]
            value = hsv[2].coerceAtLeast(0.05f)
        }
    }

    val activeColor = remember(hue, sat, value, hexText) {
        if (hexText.isBlank()) Color.White
        else parseHexToColorOrNull(hexText) ?: Color(AndroidColor.HSVToColor(floatArrayOf(hue, sat, value)))
    }
    val activeHexDisplay = if (hexText.isBlank()) "默认白 (#FFFFFF)" else formatColorToHex(activeColor)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val bodyScrollState = rememberScrollState()
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .systemBarsPadding()
                .padding(horizontal = 18.dp, vertical = 12.dp)
                .widthIn(max = 400.dp),
            shape = RoundedCornerShape(24.dp),
            color = tokens.bgMid,
            border = if (tokens.glassStroke.alpha > 0f) BorderStroke(1.dp, tokens.glassStroke) else null,
            shadowElevation = 6.dp
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = tokens.label
                        )
                        Text(
                            text = "点按或拖动色域盘，实时预览点阵字色",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.secondaryLabel
                        )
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

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(bodyScrollState),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                // Pure-black LED Matrix live color preview
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MatrixBg)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "21:06  12/15",
                        fontFamily = SplineSansMonoFontFamily,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp,
                        color = activeColor
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(activeColor)
                                .border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape)
                        )
                        Text(
                            text = activeHexDisplay,
                            fontFamily = SplineSansMonoFontFamily,
                            fontSize = 11.sp,
                            color = Color.White.copy(alpha = 0.86f)
                        )
                    }
                }

                // 2D Hue x Saturation interactive color board
                val spectrumHueStops = remember {
                    listOf(
                        Color(0xFFFF0000),
                        Color(0xFFFFFF00),
                        Color(0xFF00FF00),
                        Color(0xFF00FFFF),
                        Color(0xFF0000FF),
                        Color(0xFFFF00FF),
                        Color(0xFFFF0000)
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(124.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.dp, tokens.borderHairline, RoundedCornerShape(16.dp))
                        .testTag("color_palette_board")
                        .pointerInput(value) {
                            detectTapGestures { offset ->
                                val h = (offset.x / size.width.toFloat()).coerceIn(0f, 1f) * 360f
                                val s = 1f - (offset.y / size.height.toFloat()).coerceIn(0f, 1f)
                                updateFromHsv(h, s, value)
                            }
                        }
                        .pointerInput(value) {
                            detectDragGestures { change, _ ->
                                change.consume()
                                val h = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f) * 360f
                                val s = 1f - (change.position.y / size.height.toFloat()).coerceIn(0f, 1f)
                                updateFromHsv(h, s, value)
                            }
                        }
                ) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        drawRoundRect(
                            brush = Brush.horizontalGradient(spectrumHueStops),
                            cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx())
                        )
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.96f))
                            ),
                            cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx())
                        )
                        val darkOverlay = (1f - value).coerceIn(0f, 0.85f)
                        if (darkOverlay > 0.01f) {
                            drawRoundRect(
                                color = Color.Black.copy(alpha = darkOverlay),
                                cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx())
                            )
                        }
                        val cx = (hue / 360f).coerceIn(0f, 1f) * size.width
                        val cy = (1f - sat).coerceIn(0f, 1f) * size.height
                        drawCircle(
                            color = Color.Black.copy(alpha = 0.4f),
                            radius = 9.dp.toPx(),
                            center = Offset(cx, cy),
                            style = Stroke(width = 3.dp.toPx())
                        )
                        drawCircle(
                            color = Color.White,
                            radius = 7.5.dp.toPx(),
                            center = Offset(cx, cy),
                            style = Stroke(width = 2.2.dp.toPx())
                        )
                    }
                }

                // Luminance / Value Slider
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "明度调节",
                            style = MaterialTheme.typography.labelMedium,
                            color = tokens.secondaryLabel
                        )
                        Text(
                            text = "${(value * 100).roundToInt()}%",
                            fontFamily = SplineSansMonoFontFamily,
                            fontSize = 11.sp,
                            color = tokens.label
                        )
                    }
                    IosSlider(
                        value = value,
                        valueRange = 0.15f..1f,
                        onValueChange = { updateFromHsv(hue, sat, it) }
                    )
                }

                // 12 Curated LED Swatches (6x2)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CuratedLedPalette.chunked(6).forEach { rowHexes ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            rowHexes.forEach { hex ->
                                val c = parseHexToColorOrNull(hex) ?: Color.White
                                val isSelected = hexText.equals(hex, ignoreCase = true)
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(c)
                                        .border(
                                            width = if (isSelected) 2.5.dp else 0.9.dp,
                                            color = if (isSelected) tokens.accent else tokens.borderHairline,
                                            shape = CircleShape
                                        )
                                        .clickable { updateFromHexString(hex) }
                                        .semantics { contentDescription = "调色板预设 $hex" }
                                        .testTag("palette_swatch_$hex")
                                )
                            }
                        }
                    }
                }

                // Hex Input Field
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "HEX",
                        fontFamily = SplineSansMonoFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = tokens.secondaryLabel
                    )
                    GlassTextField(
                        value = hexText,
                        onValueChange = { raw ->
                            val filtered = raw.filter { it == '#' || it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }
                                .take(7)
                            updateFromHexString(filtered)
                        },
                        placeholder = "#FFB000 (留空为默认白)",
                        modifier = Modifier
                            .weight(1f)
                            .testTag("color_palette_hex_input")
                    )
                }
                }

                // Footer Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IosTonalButton(
                        text = "恢复默认",
                        onClick = {
                            onConfirmHex("")
                            onDismiss()
                        },
                        modifier = Modifier.weight(0.95f)
                    )
                    IosPrimaryButton(
                        text = "使用此颜色",
                        onClick = {
                            val out = if (hexText.isBlank()) "" else formatColorToHex(activeColor)
                            onConfirmHex(out)
                            onDismiss()
                        },
                        modifier = Modifier
                            .weight(1.3f)
                            .testTag("color_palette_confirm_button")
                    )
                }
            }
        }
    }
}

internal fun parseHexToColorOrNull(raw: String): Color? {
    val clean = raw.trim().removePrefix("#")
    if (clean.length != 6) return null
    val rgb = clean.toLongOrNull(16) ?: return null
    return Color((0xFF000000L or rgb).toInt())
}

internal fun formatColorToHex(color: Color): String {
    val rgb = color.toArgb() and 0xFFFFFF
    return String.format("#%06X", rgb)
}
