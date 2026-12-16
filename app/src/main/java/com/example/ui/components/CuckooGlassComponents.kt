package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalCuckooTokens
import com.example.ui.theme.MatrixAmber
import com.example.ui.theme.MatrixBg
import com.example.ui.theme.MatrixBorder
import com.example.ui.theme.MatrixIdlePixel
import com.example.ui.theme.MatrixShellTop
import com.example.ui.theme.SplineSansMonoFontFamily

@Composable
fun CuckooBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val tokens = LocalCuckooTokens.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(tokens.bgTop, tokens.bgMid, tokens.bgBottom)
                )
            )
            .drawBehind {
                // Warm Pearl & Silver Ambient Orbs behind Frosted White Glass
                val r1 = size.width * 0.56f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(tokens.orbTopRight.copy(alpha = 0.92f), Color.Transparent),
                        center = Offset(size.width * 0.92f, size.height * 0.08f),
                        radius = r1
                    ),
                    radius = r1,
                    center = Offset(size.width * 0.92f, size.height * 0.08f)
                )
                val r2 = size.width * 0.60f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(tokens.orbMidLeft.copy(alpha = 0.90f), Color.Transparent),
                        center = Offset(size.width * 0.05f, size.height * 0.44f),
                        radius = r2
                    ),
                    radius = r2,
                    center = Offset(size.width * 0.05f, size.height * 0.44f)
                )
                val r3 = size.width * 0.52f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(tokens.orbBottomRight.copy(alpha = 0.82f), Color.Transparent),
                        center = Offset(size.width * 0.90f, size.height * 0.84f),
                        radius = r3
                    ),
                    radius = r3,
                    center = Offset(size.width * 0.90f, size.height * 0.84f)
                )
            },
        content = content
    )
}

@Composable
fun GlassCard(
    title: String? = null,
    endpoint: String? = null,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val tokens = LocalCuckooTokens.current
    val shape = RoundedCornerShape(tokens.cardRadius)
    val cardElevation = if (tokens.opaqueCards) 0.dp else 1.5.dp
    val shadowAlpha = if (tokens.isDark) 0.16f else 0.04f
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (cardElevation > 0.dp) {
                    Modifier.shadow(
                        elevation = cardElevation,
                        shape = shape,
                        ambientColor = tokens.shadowTint.copy(alpha = shadowAlpha),
                        spotColor = tokens.shadowTint.copy(alpha = shadowAlpha)
                    )
                } else {
                    Modifier
                }
            ),
        shape = shape,
        color = tokens.glass,
        border = if (tokens.glassStroke.alpha > 0f) BorderStroke(1.dp, tokens.glassStroke) else null
    ) {
        Column(modifier = Modifier.padding(tokens.cardPadding)) {
            if (!title.isNullOrBlank() || !endpoint.isNullOrBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = title.orEmpty(),
                        style = MaterialTheme.typography.titleMedium,
                        color = tokens.label,
                        modifier = Modifier.weight(1f)
                    )
                    if (!endpoint.isNullOrBlank()) {
                        Spacer(modifier = Modifier.width(8.dp))
                        EndpointChip(endpoint)
                    }
                }
            }
            content()
        }
    }
}

@Composable
fun EndpointChip(text: String, modifier: Modifier = Modifier) {
    val tokens = LocalCuckooTokens.current
    Box(
        modifier = modifier
            .background(tokens.glassRecessed, RoundedCornerShape(8.dp))
            .border(0.8.dp, tokens.borderHairline, RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = tokens.tertiaryLabel,
            maxLines = 1
        )
    }
}

@Composable
fun GlassPill(
    text: String,
    dotColor: Color? = null,
    textColor: Color? = null,
    bgColor: Color? = null,
    modifier: Modifier = Modifier
) {
    val tokens = LocalCuckooTokens.current
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bgColor ?: tokens.glassElevated)
            .border(0.8.dp, tokens.borderHairline, RoundedCornerShape(999.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (dotColor != null) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .background(dotColor, CircleShape)
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = textColor ?: tokens.secondaryLabel
        )
    }
}

@Composable
fun GlassRow(
    title: String,
    subtitle: String? = null,
    showTopDivider: Boolean = false,
    onClick: (() -> Unit)? = null,
    trailing: @Composable RowScope.() -> Unit
) {
    val tokens = LocalCuckooTokens.current
    if (showTopDivider) {
        HorizontalDivider(color = tokens.separator, thickness = 0.8.dp)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 46.dp)
            .then(
                if (onClick != null) {
                    Modifier.clickable(onClick = onClick)
                } else {
                    Modifier
                }
            )
            .padding(vertical = tokens.rowPaddingV),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = tokens.label
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.secondaryLabel
                )
            }
        }
        trailing()
    }
}

@Composable
fun GlassKeyValue(
    label: String,
    value: String,
    valueColor: Color? = null
) {
    val tokens = LocalCuckooTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = tokens.secondaryLabel
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = valueColor ?: tokens.label,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
fun IosSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
    contentDesc: String = "开关",
    modifier: Modifier = Modifier
) {
    val tokens = LocalCuckooTokens.current
    val trackColor by animateColorAsState(
        targetValue = if (checked) tokens.accent else tokens.switchOffTrack,
        animationSpec = tween(180),
        label = "switchTrack"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 18.dp else 2.dp,
        animationSpec = tween(180),
        label = "switchThumb"
    )

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clickable(enabled = enabled, role = Role.Switch) { onCheckedChange(!checked) }
            .semantics { contentDescription = contentDesc },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(38.dp)
                .height(22.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(trackColor.copy(alpha = if (enabled) trackColor.alpha else 0.4f)),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .size(18.dp)
                    .shadow(1.5.dp, CircleShape)
                    .background(Color.White, CircleShape)
            )
        }
    }
}

@Composable
fun IosSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalCuckooTokens.current
    val safeCount = options.size.coerceAtLeast(1)
    val clampedIndex = selectedIndex.coerceIn(0, safeCount - 1)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(999.dp))
            .background(tokens.segTrack)
            .border(1.dp, tokens.glassStroke, RoundedCornerShape(999.dp))
            .padding(3.dp)
    ) {
        val segmentWidth = (maxWidth / safeCount)
        val indicatorOffset by animateDpAsState(
            targetValue = segmentWidth * clampedIndex,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow
            ),
            label = "segIndicatorOffset"
        )

        Box(
            modifier = Modifier
                .offset(x = indicatorOffset)
                .width(segmentWidth)
                .height(34.dp)
                .shadow(
                    elevation = if (tokens.opaqueCards) 0.dp else 1.5.dp,
                    shape = RoundedCornerShape(999.dp),
                    ambientColor = tokens.shadowTint.copy(alpha = 0.06f),
                    spotColor = tokens.shadowTint.copy(alpha = 0.06f)
                )
                .clip(RoundedCornerShape(999.dp))
                .background(if (tokens.isDark) tokens.glassElevated else Color.White)
        )

        Row(modifier = Modifier.fillMaxWidth()) {
            options.forEachIndexed { index, label ->
                val selected = index == clampedIndex
                val textColor by animateColorAsState(
                    targetValue = if (selected) tokens.label else tokens.secondaryLabel,
                    animationSpec = tween(180),
                    label = "segText_$index"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { onSelect(index) }
                        .testTag("seg_$label"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun IosSlider(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: (() -> Unit)? = null,
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val tokens = LocalCuckooTokens.current
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(36.dp)
            .pointerInput(enabled, valueRange) {
                if (!enabled) return@pointerInput
                detectTapGestures { offset ->
                    val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                    onValueChange(valueRange.start + frac * span)
                    onValueChangeFinished?.invoke()
                }
            }
            .pointerInput(enabled, valueRange) {
                if (!enabled) return@pointerInput
                detectHorizontalDragGestures(
                    onDragEnd = { onValueChangeFinished?.invoke() },
                    onDragCancel = { onValueChangeFinished?.invoke() }
                ) { change, _ ->
                    change.consume()
                    val frac = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                    onValueChange(valueRange.start + frac * span)
                }
            },
        contentAlignment = Alignment.CenterStart
    ) {
        val trackWidth = maxWidth - 22.dp
        val thumbX = trackWidth * fraction

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(tokens.glassElevated)
                .border(0.7.dp, tokens.borderHairline, RoundedCornerShape(999.dp))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .fillMaxHeight()
                    .background(if (enabled) tokens.accent else tokens.tertiaryLabel)
            )
        }
        Box(
            modifier = Modifier
                .offset(x = thumbX)
                .size(22.dp)
                .shadow(
                    elevation = 2.dp,
                    shape = CircleShape,
                    ambientColor = tokens.shadowTint.copy(alpha = 0.14f),
                    spotColor = tokens.shadowTint.copy(alpha = 0.14f)
                )
                .background(Color.White, CircleShape)
                .border(0.8.dp, tokens.borderHairline, CircleShape)
        )
    }
}

@Composable
fun IosPrimaryButton(
    text: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    loading: Boolean = false,
    color: Color? = null,
    leadingIcon: ImageVector? = null,
    modifier: Modifier = Modifier
) {
    val tokens = LocalCuckooTokens.current
    val base = color ?: tokens.accent
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled && !loading) 0.975f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "primaryBtnScale"
    )
    val shape = RoundedCornerShape(999.dp)
    val bgBrush = if (enabled) {
        Brush.verticalGradient(
            colors = listOf(lerp(base, Color.White, 0.10f), base)
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(tokens.glassRecessed, tokens.glassRecessed)
        )
    }
    val fgColor = if (enabled) tokens.onAccent else tokens.tertiaryLabel

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .defaultMinSize(minHeight = 42.dp)
            .then(
                if (enabled && !tokens.opaqueCards) {
                    Modifier.shadow(
                        elevation = 2.5.dp,
                        shape = shape,
                        ambientColor = base.copy(alpha = 0.18f),
                        spotColor = base.copy(alpha = 0.18f)
                    )
                } else {
                    Modifier
                }
            )
            .clip(shape)
            .background(bgBrush)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled && !loading,
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 18.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        if (loading) {
            CircularProgressIndicator(
                color = tokens.onAccent,
                strokeWidth = 2.dp,
                modifier = Modifier.size(17.dp)
            )
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (leadingIcon != null) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = fgColor,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = fgColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun IosTonalButton(
    text: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    textColor: Color? = null,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    modifier: Modifier = Modifier
) {
    val tokens = LocalCuckooTokens.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.975f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "tonalBtnScale"
    )
    val shape = RoundedCornerShape(999.dp)
    val bgColor = if (enabled) tokens.glassElevated else tokens.glassRecessed
    val fgColor = if (enabled) {
        textColor ?: tokens.label
    } else {
        tokens.tertiaryLabel
    }

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .defaultMinSize(minHeight = 38.dp)
            .clip(shape)
            .background(bgColor)
            .border(1.dp, tokens.borderHairline, shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 15.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = fgColor,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Medium,
                color = fgColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (trailingIcon != null) {
                Icon(
                    imageVector = trailingIcon,
                    contentDescription = null,
                    tint = fgColor,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
fun IosGhostButton(
    text: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    textColor: Color? = null,
    modifier: Modifier = Modifier
) {
    val tokens = LocalCuckooTokens.current
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 38.dp)
            .clip(RoundedCornerShape(999.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = (textColor ?: tokens.secondaryLabel).copy(alpha = if (enabled) 1f else 0.45f),
            maxLines = 1
        )
    }
}

@Composable
fun GlassTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    enabled: Boolean = true,
    singleLine: Boolean = true,
    modifier: Modifier = Modifier
) {
    val tokens = LocalCuckooTokens.current
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 42.dp)
            .clip(shape)
            .background(tokens.glassElevated)
            .border(1.dp, tokens.borderHairline, shape)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        if (value.isEmpty()) {
            Text(
                text = placeholder,
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.tertiaryLabel,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            singleLine = singleLine,
            textStyle = MaterialTheme.typography.bodyMedium.copy(color = tokens.label),
            cursorBrush = SolidColor(tokens.accent),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun GlassNoteBox(text: String, modifier: Modifier = Modifier) {
    val tokens = LocalCuckooTokens.current
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(tokens.glassElevated)
            .border(0.8.dp, tokens.borderHairline, shape)
            .padding(horizontal = 11.dp, vertical = 9.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = tokens.secondaryLabel
        )
    }
}

@Composable
fun GlassWarnBox(text: String, modifier: Modifier = Modifier) {
    val tokens = LocalCuckooTokens.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(tokens.warnBg, RoundedCornerShape(12.dp))
            .padding(horizontal = 11.dp, vertical = 9.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = tokens.warnText
        )
    }
}

@Composable
fun GlassInfoBanner(
    text: String,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val tokens = LocalCuckooTokens.current
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(tokens.infoBg)
            .then(
                if (tokens.infoBorder.alpha > 0f) Modifier.border(1.dp, tokens.infoBorder, shape) else Modifier
            )
            .padding(horizontal = 13.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = tokens.label,
            modifier = Modifier.weight(1f)
        )
        if (!actionText.isNullOrBlank() && onAction != null) {
            Spacer(modifier = Modifier.width(10.dp))
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = tokens.accent,
                modifier = Modifier.clickable(onClick = onAction)
            ) {
                Text(
                    text = actionText,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = tokens.onAccent,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColorSwatchPicker(
    selectedHex: String,
    onSelectHex: (String) -> Unit,
    onOpenPalette: (() -> Unit)? = null,
    paletteButtonTag: String = "color_palette_trigger",
    modifier: Modifier = Modifier
) {
    val tokens = LocalCuckooTokens.current
    val presets = listOf(
        "#FFB000" to Color(0xFFFFB000),
        "#FF5A36" to Color(0xFFFF5A36),
        "#2ED47A" to Color(0xFF2ED47A),
        "#38BDF8" to Color(0xFF38BDF8),
        "#C084FC" to Color(0xFFC084FC),
        "#FFFFFF" to Color(0xFFFFFFFF)
    )
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        presets.forEach { (hex, swatchColor) ->
            val selected = selectedHex.equals(hex, ignoreCase = true)
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(swatchColor)
                    .border(
                        width = if (selected) 2.5.dp else 0.8.dp,
                        color = if (selected) tokens.accent else tokens.borderHairline,
                        shape = CircleShape
                    )
                    .clickable { onSelectHex(hex) }
                    .semantics { contentDescription = "选择颜色 $hex" }
            )
        }
        if (onOpenPalette != null) {
            val rainbowBrush = remember {
                Brush.sweepGradient(
                    listOf(
                        Color(0xFFFF5A36),
                        Color(0xFFFFB000),
                        Color(0xFF2ED47A),
                        Color(0xFF38BDF8),
                        Color(0xFFC084FC),
                        Color(0xFFFF5A36)
                    )
                )
            }
            val isCustomColor = selectedHex.isNotBlank() && presets.none { it.first.equals(selectedHex, ignoreCase = true) }
            val parsedCustom = remember(selectedHex) { parseHexToColorOrNull(selectedHex) }
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (isCustomColor) tokens.accent else tokens.glassElevated,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isCustomColor) tokens.accent else tokens.borderHairline
                ),
                modifier = Modifier
                    .height(28.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .clickable(onClick = onOpenPalette)
                    .testTag(paletteButtonTag)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(rainbowBrush)
                            .padding(2.5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .background(parsedCustom ?: Color.White)
                        )
                    }
                    Text(
                        text = "颜色板",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isCustomColor) tokens.onAccent else tokens.label
                    )
                }
            }
        }
    }
}

@Composable
fun GlassErrorBanner(
    text: String,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val tokens = LocalCuckooTokens.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(tokens.errorBg, RoundedCornerShape(14.dp))
            .padding(horizontal = 13.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = tokens.red,
            modifier = Modifier.weight(1f)
        )
        if (!actionText.isNullOrBlank() && onAction != null) {
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = actionText,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = tokens.accent,
                modifier = Modifier
                    .clickable(onClick = onAction)
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            )
        }
    }
}

/**
 * Pearl Satin Top Toolbar:
 * - Root tab: Frosted white device pill (green dot + mono name + status + expand_more) + circular gear button.
 * - Secondary page: Back chevron + centered title + optional gear.
 */
@Composable
fun CompactToolbar(
    isRootTab: Boolean,
    pageTitle: String? = null,
    deviceName: String? = null,
    isOnline: Boolean = false,
    showBack: Boolean = !isRootTab,
    showGear: Boolean = isRootTab,
    onDevicePillClick: (() -> Unit)? = null,
    onBackClick: (() -> Unit)? = null,
    onGearClick: (() -> Unit)? = null,
    trailingContent: (@Composable RowScope.() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val tokens = LocalCuckooTokens.current
    val floatingElevation = if (tokens.opaqueCards) 0.dp else 8.dp
    Column(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
        ) {
            if (isRootTab) {
                val pillLabel = deviceName ?: "未连接设备"
                val dotColor = when {
                    isOnline -> tokens.green
                    deviceName != null -> tokens.orange
                    else -> tokens.tertiaryLabel
                }
                val statusLabel = when {
                    isOnline -> "在线"
                    deviceName != null -> "离线"
                    else -> null
                }
                val pillInteraction = remember { MutableInteractionSource() }
                val pillPressed by pillInteraction.collectIsPressedAsState()
                val pillScale by animateFloatAsState(
                    targetValue = if (pillPressed) 0.96f else 1f,
                    animationSpec = spring(stiffness = Spring.StiffnessMedium),
                    label = "devicePillScale"
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = tokens.tabBarBg,
                    shadowElevation = floatingElevation,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .height(38.dp)
                        .graphicsLayer {
                            scaleX = pillScale
                            scaleY = pillScale
                        }
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(
                            interactionSource = pillInteraction,
                            indication = null,
                            enabled = onDevicePillClick != null
                        ) { onDevicePillClick?.invoke() }
                        .testTag("toolbar_device_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(dotColor, CircleShape)
                        )
                        Text(
                            text = pillLabel,
                            fontFamily = SplineSansMonoFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp,
                            color = tokens.label,
                            maxLines = 1
                        )
                        if (statusLabel != null) {
                            Text(
                                text = statusLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = dotColor
                            )
                        }
                        Icon(
                            imageVector = Icons.Outlined.KeyboardArrowDown,
                            contentDescription = "切换设备",
                            tint = tokens.secondaryLabel,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            } else {
                if (showBack && onBackClick != null) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .defaultMinSize(minHeight = 36.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .clickable(onClick = onBackClick)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .testTag("toolbar_back_button"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "‹",
                            fontSize = 19.sp,
                            color = tokens.accent,
                            fontWeight = FontWeight.Normal
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "返回",
                            style = MaterialTheme.typography.bodyLarge,
                            color = tokens.accent
                        )
                    }
                }
                if (!pageTitle.isNullOrBlank()) {
                    Text(
                        text = pageTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = tokens.label,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = if (showBack) 68.dp else 16.dp)
                    )
                }
            }

            if (trailingContent != null || (showGear && onGearClick != null)) {
                Row(
                    modifier = Modifier.align(Alignment.CenterEnd),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    trailingContent?.invoke(this)
                    if (showGear && onGearClick != null) {
                        val gearInteraction = remember { MutableInteractionSource() }
                        val gearPressed by gearInteraction.collectIsPressedAsState()
                        val gearScale by animateFloatAsState(
                            targetValue = if (gearPressed) 0.94f else 1f,
                            animationSpec = spring(stiffness = Spring.StiffnessMedium),
                            label = "gearBtnScale"
                        )
                        Surface(
                            shape = CircleShape,
                            color = tokens.tabBarBg,
                            shadowElevation = floatingElevation,
                            modifier = Modifier
                                .size(38.dp)
                                .graphicsLayer {
                                    scaleX = gearScale
                                    scaleY = gearScale
                                }
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = gearInteraction,
                                    indication = null,
                                    onClick = onGearClick
                                )
                                .semantics { contentDescription = "系统与维护设置" }
                                .testTag("toolbar_gear_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.Settings,
                                    contentDescription = "系统与维护设置",
                                    tint = tokens.label,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

enum class CuckooTab(
    val label: String,
    val icon: ImageVector,
    val activeIcon: ImageVector,
    val tag: String
) {
    OVERVIEW("显示", Icons.Outlined.Tune, Icons.Filled.Tune, "tab_overview"),
    DISPLAY("社区", Icons.Outlined.Explore, Icons.Filled.Explore, "tab_display"),
    APPS("应用", Icons.Outlined.Apps, Icons.Filled.Apps, "tab_apps"),
    CONTENT("通知", Icons.Outlined.Notifications, Icons.Filled.Notifications, "tab_content"),
}

@Composable
fun FloatingCapsuleTabBar(
    selectedTab: CuckooTab,
    onSelectTab: (CuckooTab) -> Unit,
    pagerPosition: Float? = null,
    modifier: Modifier = Modifier
) {
    val tokens = LocalCuckooTokens.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp)
            .padding(bottom = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        val barShadowAlpha = if (tokens.isDark) 0.28f else 0.11f
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 372.dp)
                .height(54.dp)
                .shadow(
                    elevation = 8.dp,
                    shape = RoundedCornerShape(999.dp),
                    ambientColor = tokens.shadowTint.copy(alpha = barShadowAlpha),
                    spotColor = tokens.shadowTint.copy(alpha = barShadowAlpha)
                ),
            shape = RoundedCornerShape(999.dp),
            color = tokens.tabBarBg
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(5.dp)
            ) {
                val tabCount = CuckooTab.entries.size
                val tabWidth = maxWidth / tabCount
                val animatedOffset by animateDpAsState(
                    targetValue = tabWidth * selectedTab.ordinal,
                    animationSpec = spring(
                        dampingRatio = 0.88f,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "tabCapsuleOffset"
                )
                val indicatorOffset = if (pagerPosition != null) {
                    tabWidth * pagerPosition.coerceIn(0f, (tabCount - 1).toFloat())
                } else {
                    animatedOffset
                }

                Box(
                    modifier = Modifier
                        .offset(x = indicatorOffset)
                        .width(tabWidth)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(999.dp))
                        .background(tokens.tabActiveBg)
                )

                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CuckooTab.entries.forEach { tab ->
                        val isSelected = tab == selectedTab
                        val contentTint by animateColorAsState(
                            targetValue = if (isSelected) tokens.tabActiveTint else tokens.secondaryLabel,
                            animationSpec = tween(200),
                            label = "tabTint_${tab.name}"
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { onSelectTab(tab) }
                                .testTag(tab.tag),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = if (isSelected) tab.activeIcon else tab.icon,
                                    contentDescription = tab.label,
                                    tint = contentTint,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.height(1.dp))
                                Text(
                                    text = tab.label,
                                    fontSize = 11.sp,
                                    lineHeight = 13.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = contentTint
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Pure black 32x8 LED Dot-Matrix Preview per Pearl Satin design.
 */
@Composable
fun DotMatrixPreview(
    pixels: List<Int>,
    powerOn: Boolean,
    isConnecting: Boolean,
    brightness: Int,
    statusLabel: String,
    isStale: Boolean,
    descriptionText: String,
    showFooterRow: Boolean = true,
    modifier: Modifier = Modifier
) {
    val tokens = LocalCuckooTokens.current
    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(
                    Brush.verticalGradient(colors = listOf(MatrixShellTop, MatrixBg))
                )
                .border(1.dp, MatrixBorder, RoundedCornerShape(14.dp))
                .padding(11.dp)
                .semantics { contentDescription = descriptionText },
            contentAlignment = Alignment.Center
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f)
                    .background(MatrixBg)
            ) {
                if (!powerOn) return@Canvas
                val cols = 32
                val rows = 8
                val cellW = size.width / cols
                val cellH = size.height / rows
                val gap = (cellW * 0.16f).coerceAtLeast(1.dp.toPx())
                val dotW = (cellW - gap).coerceAtLeast(1f)
                val dotH = (cellH - gap).coerceAtLeast(1f)
                val corner = 1.5.dp.toPx()
                val alphaScale = (brightness.toFloat() / 255f).coerceIn(0.24f, 1f)

                for (y in 0 until rows) {
                    for (x in 0 until cols) {
                        val idx = y * cols + x
                        val rawRgb = pixels.getOrNull(idx) ?: 0
                        val color = if (rawRgb == 0) {
                            MatrixIdlePixel
                        } else {
                            Color(
                                red = ((rawRgb shr 16) and 0xFF) / 255f,
                                green = ((rawRgb shr 8) and 0xFF) / 255f,
                                blue = (rawRgb and 0xFF) / 255f,
                                alpha = alphaScale
                            )
                        }
                        drawRoundRect(
                            color = color,
                            topLeft = Offset(x * cellW + gap * 0.5f, y * cellH + gap * 0.5f),
                            size = Size(dotW, dotH),
                            cornerRadius = CornerRadius(corner, corner)
                        )
                    }
                }
            }

            if (isConnecting) {
                Text(
                    text = "连接中…",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFB8C4D4)
                )
            } else if (!powerOn) {
                Text(
                    text = "屏幕已关闭",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFB8C4D4)
                )
            }
        }

        if (showFooterRow) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isStale) tokens.tertiaryLabel else tokens.secondaryLabel
                )
                GlassPill(text = "32 × 8")
            }
        }
    }
}

@Composable
fun MiniIconThumbnail(
    width: Int = 8,
    height: Int = 8,
    accentHex: Color = MatrixAmber,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(width = if (width > 8) 64.dp else 38.dp, height = 38.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(MatrixBg)
            .padding(3.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cols = width.coerceIn(8, 32)
            val rows = height.coerceIn(8, 8)
            val cw = size.width / cols
            val ch = size.height / rows
            for (r in 0 until rows) {
                for (c in 0 until cols) {
                    val lit = ((r == 1 || r == rows - 2) && c in 2 until cols - 2) ||
                        ((c == 1 || c == cols - 2) && r in 2 until rows - 2) ||
                        (r == rows / 2 && c == cols / 2)
                    drawRoundRect(
                        color = if (lit) accentHex else MatrixIdlePixel,
                        topLeft = Offset(c * cw + 0.5f, r * ch + 0.5f),
                        size = Size((cw - 1f).coerceAtLeast(1f), (ch - 1f).coerceAtLeast(1f)),
                        cornerRadius = CornerRadius(1f, 1f)
                    )
                }
            }
        }
    }
}
