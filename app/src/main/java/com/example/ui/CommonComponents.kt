package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.SimpleDate
import com.example.ui.theme.LocalScheduleColors

/**
 * Optical refractive Liquid Glass surface renderer:
 * translucent smoky core + top inner caustic refraction highlight + asymmetric specular bevel rim.
 */
fun Modifier.liquidGlassSurface(
    cornerRadius: Dp = 24.dp,
    tint: Color = Color(0x2E161E2C),
    highlightStrength: Float = 1f,
    accentRim: Color? = null,
): Modifier = this
    .clip(RoundedCornerShape(cornerRadius))
    .drawWithContent {
        val radiusPx = cornerRadius.toPx().coerceAtMost(size.minDimension / 2f)
        val cr = CornerRadius(radiusPx, radiusPx)
        val h = highlightStrength.coerceIn(0.35f, 1.3f)

        // 1. Base crystal translucent body
        drawRoundRect(
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to Color.White.copy(alpha = 0.11f * h),
                    0.22f to tint,
                    0.82f to tint.copy(alpha = (tint.alpha * 1.18f).coerceAtMost(0.58f)),
                    1.0f to Color.White.copy(alpha = 0.05f * h),
                ),
            ),
            cornerRadius = cr,
        )

        // 2. Curved top-edge caustic refraction sheen
        val causticHeight = (size.height * 0.24f).coerceIn(9.dp.toPx(), 24.dp.toPx())
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.22f * h),
                    Color.White.copy(alpha = 0.06f * h),
                    Color.Transparent,
                ),
                startY = 0f,
                endY = causticHeight,
            ),
            topLeft = Offset(1.dp.toPx(), 1.dp.toPx()),
            size = Size(
                width = (size.width - 2.dp.toPx()).coerceAtLeast(0f),
                height = causticHeight.coerceAtMost(size.height),
            ),
            cornerRadius = CornerRadius(
                (radiusPx - 1.dp.toPx()).coerceAtLeast(0f),
                (radiusPx - 1.dp.toPx()).coerceAtLeast(0f),
            ),
        )

        // 3. Subtle upper-right specular sheen
        val specularTint = accentRim ?: Color(0xFFE2E8F0)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    specularTint.copy(alpha = 0.13f * h),
                    Color.Transparent,
                ),
                center = Offset(size.width * 0.88f, size.height * 0.14f),
                radius = size.maxDimension * 0.36f,
            ),
            radius = size.maxDimension * 0.36f,
            center = Offset(size.width * 0.88f, size.height * 0.14f),
        )

        drawContent()

        // 4. Inner refracted glass thickness rim
        val innerInset = 1.5.dp.toPx()
        val innerRadius = (radiusPx - innerInset).coerceAtLeast(0f)
        drawRoundRect(
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to Color.White.copy(alpha = 0.26f * h),
                    0.35f to Color.White.copy(alpha = 0.04f * h),
                    0.75f to Color.Transparent,
                    1.0f to (accentRim ?: Color.White).copy(alpha = 0.14f * h),
                ),
            ),
            topLeft = Offset(innerInset, innerInset),
            size = Size(
                width = (size.width - innerInset * 2f).coerceAtLeast(0f),
                height = (size.height - innerInset * 2f).coerceAtLeast(0f),
            ),
            cornerRadius = CornerRadius(innerRadius, innerRadius),
            style = Stroke(width = 0.75.dp.toPx()),
        )

        // 5. Delicate architectural outer specular bevel border
        val strokePx = 1.dp.toPx()
        val halfStroke = strokePx / 2f
        val rimMid = (accentRim ?: Color(0xFFE5E7EB)).copy(alpha = 0.34f * h)
        drawRoundRect(
            brush = Brush.linearGradient(
                colorStops = arrayOf(
                    0.0f to Color.White.copy(alpha = 0.56f * h),
                    0.28f to rimMid,
                    0.54f to Color.White.copy(alpha = 0.10f * h),
                    0.82f to rimMid,
                    1.0f to Color.White.copy(alpha = 0.44f * h),
                ),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height),
            ),
            topLeft = Offset(halfStroke, halfStroke),
            size = Size(
                width = (size.width - strokePx).coerceAtLeast(0f),
                height = (size.height - strokePx).coerceAtLeast(0f),
            ),
            cornerRadius = CornerRadius(
                (radiusPx - halfStroke).coerceAtLeast(0f),
                (radiusPx - halfStroke).coerceAtLeast(0f),
            ),
            style = Stroke(width = strokePx),
        )
    }

/**
 * Colored stained-glass mosaic facet for buttons & calendar tiles in Liquid Glass:
 * diagonal jewel depth gradient, raised top specular bevel, subtle bottom thickness rim,
 * and press-in recession (depresses into the mosaic when pressed).
 */
fun Modifier.mosaicGlassTile(
    cornerRadius: Dp = 14.dp,
    fillTint: Color,
    rimColor: Color,
    pressProgress: Float = 0f,
    highlightStrength: Float = 1f,
): Modifier = this
    .clip(RoundedCornerShape(cornerRadius))
    .drawWithContent {
        val radiusPx = cornerRadius.toPx().coerceAtMost(size.minDimension / 2f)
        val cr = CornerRadius(radiusPx, radiusPx)
        val p = pressProgress.coerceIn(0f, 1f)
        val h = highlightStrength.coerceIn(0.35f, 1.3f) * (1f - 0.35f * p)

        // 1. Diagonal stained-glass depth body
        drawRoundRect(
            brush = Brush.linearGradient(
                colorStops = arrayOf(
                    0.0f to fillTint.copy(alpha = (fillTint.alpha * (1.20f - 0.15f * p)).coerceIn(0.10f, 0.92f)),
                    0.52f to fillTint.copy(alpha = (fillTint.alpha * 0.96f).coerceIn(0.08f, 0.88f)),
                    1.0f to Color.Black.copy(alpha = 0.18f + 0.14f * p),
                ),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height),
            ),
            cornerRadius = cr,
        )

        // 2. Subtle top glossy bevel facet (dims as tile depresses into mosaic)
        val bevelH = (size.height * 0.34f).coerceIn(8.dp.toPx(), 20.dp.toPx())
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.28f * h),
                    Color.White.copy(alpha = 0.05f * h),
                    Color.Transparent,
                ),
                startY = 0f,
                endY = bevelH,
            ),
            topLeft = Offset(1.dp.toPx(), 1.dp.toPx()),
            size = Size(
                width = (size.width - 2.dp.toPx()).coerceAtLeast(0f),
                height = bevelH.coerceAtMost(size.height),
            ),
            cornerRadius = CornerRadius(
                (radiusPx - 1.dp.toPx()).coerceAtLeast(0f),
                (radiusPx - 1.dp.toPx()).coerceAtLeast(0f),
            ),
        )

        // 3. Lower-edge colored glass volume refraction
        val bottomBand = (size.height * 0.22f).coerceIn(4.dp.toPx(), 10.dp.toPx())
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.Transparent,
                    rimColor.copy(alpha = (0.24f * (1f - 0.4f * p)).coerceAtLeast(0.06f)),
                ),
                startY = (size.height - bottomBand).coerceAtLeast(0f),
                endY = size.height,
            ),
            cornerRadius = cr,
        )

        // 4. Recessed inner shadow when pressed in
        if (p > 0.02f) {
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = 0.28f * p),
                        Color.Transparent,
                    ),
                    startY = 0f,
                    endY = size.height * 0.45f,
                ),
                cornerRadius = cr,
            )
        }

        drawContent()

        // 5. Crisp colored glass facet edge
        val strokePx = 1.dp.toPx()
        val halfStroke = strokePx / 2f
        drawRoundRect(
            brush = Brush.linearGradient(
                colorStops = arrayOf(
                    0.0f to Color.White.copy(alpha = 0.56f * h),
                    0.35f to rimColor.copy(alpha = 0.72f),
                    0.75f to rimColor.copy(alpha = 0.40f),
                    1.0f to Color.White.copy(alpha = 0.28f * h),
                ),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height),
            ),
            topLeft = Offset(halfStroke, halfStroke),
            size = Size(
                width = (size.width - strokePx).coerceAtLeast(0f),
                height = (size.height - strokePx).coerceAtLeast(0f),
            ),
            cornerRadius = CornerRadius(
                (radiusPx - halfStroke).coerceAtLeast(0f),
                (radiusPx - halfStroke).coerceAtLeast(0f),
            ),
            style = Stroke(width = strokePx),
        )
    }

/**
 * Adds tactile spring press feedback. In Liquid Glass mode, adds physical mosaic press-in
 * (slight inward scale + downward push) so pressing feels like pushing glass into a mosaic.
 */
fun Modifier.springScaleClickable(
    pressedScale: Float = 0.965f,
    onClick: () -> Unit,
): Modifier = composed {
    val colors = LocalScheduleColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val targetScale = if (pressed) {
        if (colors.isLiquidGlass) (pressedScale - 0.015f).coerceAtLeast(0.92f) else pressedScale
    } else 1f
    val scale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = spring(
            dampingRatio = 0.58f,
            stiffness = 540f,
        ),
        label = "press_scale",
    )
    val pressOffsetY by animateDpAsState(
        targetValue = if (pressed && colors.isLiquidGlass) 1.5.dp else 0.dp,
        animationSpec = spring(
            dampingRatio = 0.62f,
            stiffness = 560f,
        ),
        label = "press_depth_y",
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
            translationY = pressOffsetY.toPx()
        }
        .clickable(
            interactionSource = interactionSource,
            indication = androidx.compose.foundation.LocalIndication.current,
            onClick = onClick,
        )
}

@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = LocalScheduleColors.current
    if (colors.isLiquidGlass) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .animateContentSize(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow,
                    )
                )
                .liquidGlassSurface(
                    cornerRadius = 22.dp,
                    tint = Color(0x36151820),
                    highlightStrength = 0.82f,
                    accentRim = colors.primary.copy(alpha = 0.55f),
                ),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                content = content,
            )
        }
    } else {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .animateContentSize(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow,
                    )
                ),
            shape = RoundedCornerShape(18.dp),
            color = colors.card,
            shadowElevation = if (colors.isAmoled) 0.dp else if (colors.isDark) 2.dp else 1.5.dp,
            border = BorderStroke(1.dp, colors.border),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                content = content,
            )
        }
    }
}

/**
 * Reusable collapsible accordion card used in Settings & Analytics to keep screens scannable.
 */
@Composable
fun CollapsibleSectionCard(
    icon: ImageVector,
    title: String,
    summary: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    headerTestTag: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = LocalScheduleColors.current
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
        label = "accordion_chevron",
    )

    val containerModifier = if (colors.isLiquidGlass) {
        modifier
            .fillMaxWidth()
            .liquidGlassSurface(
                cornerRadius = 20.dp,
                tint = Color(0x36151820),
                highlightStrength = if (expanded) 0.90f else 0.76f,
                accentRim = colors.primary.copy(alpha = if (expanded) 0.65f else 0.35f),
            )
    } else {
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.card)
            .border(
                width = 1.dp,
                color = if (expanded) colors.primary.copy(alpha = 0.32f) else colors.border,
                shape = RoundedCornerShape(18.dp),
            )
    }

    Column(modifier = containerModifier) {
        val rowMod = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(onClick = onToggle)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .let { if (headerTestTag != null) it.testTag(headerTestTag) else it }

        Row(
            modifier = rowMod,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.primarySoft)
                    .border(
                        1.dp,
                        colors.primary.copy(alpha = 0.24f),
                        RoundedCornerShape(10.dp),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(18.dp),
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (summary.isNotBlank()) {
                    Text(
                        text = summary,
                        fontSize = 11.5.sp,
                        color = colors.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Icon(
                imageVector = Icons.Rounded.ExpandMore,
                contentDescription = if (expanded) "Свернуть раздел" else "Развернуть раздел",
                tint = if (expanded) colors.primary else colors.muted,
                modifier = Modifier
                    .size(22.dp)
                    .graphicsLayer { rotationZ = chevronRotation },
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                )
            ) + fadeIn(tween(170)),
            exit = shrinkVertically(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMedium,
                )
            ) + fadeOut(tween(130)),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
            ) {
                HorizontalDivider(
                    color = colors.border.copy(alpha = 0.65f),
                    modifier = Modifier.padding(bottom = 12.dp),
                )
                content()
            }
        }
    }
}

@Composable
fun ActionPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    isPrimary: Boolean = false,
    isDanger: Boolean = false,
    testTagName: String? = null,
) {
    val colors = LocalScheduleColors.current
    val corner = if (colors.isLiquidGlass) 15.dp else 13.dp
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressProgress by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 560f),
        label = "pill_press",
    )
    val scale by animateFloatAsState(
        targetValue = if (pressed) {
            if (colors.isLiquidGlass) 0.945f else 0.955f
        } else 1f,
        animationSpec = spring(dampingRatio = 0.58f, stiffness = 520f),
        label = "pill_scale",
    )
    val pressOffsetY by animateDpAsState(
        targetValue = if (pressed && colors.isLiquidGlass) 1.5.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 560f),
        label = "pill_depth",
    )

    val bgColor by animateColorAsState(
        targetValue = when {
            isPrimary && colors.isLiquidGlass -> colors.primary.copy(alpha = 0.86f)
            isPrimary -> colors.primary
            colors.isLiquidGlass -> Color(0x2E181C26)
            else -> colors.cardSub
        },
        animationSpec = tween(180),
        label = "pill_bg",
    )
    val contentColor = when {
        isPrimary -> colors.onPrimary
        isDanger -> colors.danger
        else -> colors.text
    }
    val borderColor = when {
        isPrimary -> if (colors.isLiquidGlass) Color.White.copy(alpha = 0.48f) else colors.primary
        isDanger -> colors.danger.copy(alpha = 0.48f)
        else -> colors.border
    }

    val surfaceMod = if (colors.isLiquidGlass) {
        val mosaicFill = when {
            isPrimary -> colors.primary.copy(alpha = 0.78f)
            isDanger -> colors.danger.copy(alpha = 0.24f)
            else -> colors.primary.copy(alpha = 0.14f)
        }
        val mosaicRim = when {
            isPrimary -> Color.White.copy(alpha = 0.65f)
            isDanger -> colors.danger.copy(alpha = 0.72f)
            else -> colors.primary.copy(alpha = 0.48f)
        }
        modifier
            .heightIn(min = 42.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                translationY = pressOffsetY.toPx()
            }
            .mosaicGlassTile(
                cornerRadius = corner,
                fillTint = mosaicFill,
                rimColor = mosaicRim,
                pressProgress = pressProgress,
                highlightStrength = if (isPrimary) 1.05f else 0.82f,
            )
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.foundation.LocalIndication.current,
                onClick = onClick,
            )
            .padding(horizontal = 13.dp, vertical = 8.dp)
    } else {
        modifier
            .heightIn(min = 42.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(corner))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(corner))
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.foundation.LocalIndication.current,
                onClick = onClick,
            )
            .padding(horizontal = 13.dp, vertical = 8.dp)
    }

    Row(
        modifier = if (testTagName != null) surfaceMod.testTag(testTagName) else surfaceMod,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(16.dp),
            )
            if (text.isNotEmpty()) {
                Spacer(modifier = Modifier.width(5.dp))
            }
        }
        if (text.isNotEmpty()) {
            Text(
                text = text,
                color = contentColor,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun SegmentedModeBar(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalScheduleColors.current
    if (options.isEmpty()) return

    val safeIndex = selectedIndex.coerceIn(0, options.lastIndex)
    val outerCorner = if (colors.isLiquidGlass) 16.dp else 13.dp
    val innerCorner = if (colors.isLiquidGlass) 13.dp else 10.dp

    val containerMod = if (colors.isLiquidGlass) {
        modifier
            .fillMaxWidth()
            .liquidGlassSurface(
                cornerRadius = outerCorner,
                tint = Color(0x3414171F),
                highlightStrength = 0.70f,
                accentRim = colors.primary.copy(alpha = 0.45f),
            )
            .padding(3.dp)
    } else {
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(outerCorner))
            .background(colors.cardSub)
            .border(1.dp, colors.border, RoundedCornerShape(outerCorner))
            .padding(3.dp)
    }

    BoxWithConstraints(modifier = containerMod.height(42.dp)) {
        val segmentWidth = maxWidth / options.size
        val indicatorOffset by animateDpAsState(
            targetValue = segmentWidth * safeIndex,
            animationSpec = spring(
                dampingRatio = 0.78f,
                stiffness = 440f,
            ),
            label = "segment_indicator_offset",
        )

        // Smooth sliding active pill indicator
        Box(
            modifier = Modifier
                .offset(x = indicatorOffset)
                .width(segmentWidth)
                .fillMaxHeight()
                .clip(RoundedCornerShape(innerCorner))
                .background(
                    if (colors.isLiquidGlass) {
                        Brush.verticalGradient(
                            colors = listOf(
                                colors.primary.copy(alpha = 0.90f),
                                colors.primary.copy(alpha = 0.74f),
                            )
                        )
                    } else {
                        Brush.verticalGradient(listOf(colors.primary, colors.primary))
                    }
                )
                .then(
                    if (colors.isLiquidGlass) {
                        Modifier.border(
                            width = 0.85.dp,
                            color = Color.White.copy(alpha = 0.46f),
                            shape = RoundedCornerShape(innerCorner),
                        )
                    } else Modifier
                ),
        )

        Row(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
            options.forEachIndexed { index, label ->
                val selected = index == safeIndex
                val textColor by animateColorAsState(
                    targetValue = if (selected) colors.onPrimary else colors.muted,
                    animationSpec = tween(180),
                    label = "segment_text_$index",
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(innerCorner))
                        .clickable { onSelect(index) }
                        .padding(horizontal = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        color = textColor,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatePickerFieldRow(
    label: String,
    date: SimpleDate,
    onDateSelected: (SimpleDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalScheduleColors.current
    var showPicker by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.muted,
            modifier = Modifier.padding(bottom = 6.dp),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(if (colors.isLiquidGlass) 16.dp else 10.dp))
                    .background(colors.cardSub)
                    .border(
                        1.dp,
                        colors.border,
                        RoundedCornerShape(if (colors.isLiquidGlass) 16.dp else 10.dp),
                    )
                    .springScaleClickable(pressedScale = 0.98f) { showPicker = true }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = date.toDisplayDate(),
                    color = colors.text,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Icon(
                    imageVector = Icons.Rounded.CalendarMonth,
                    contentDescription = "Выбрать дату",
                    tint = colors.primary,
                    modifier = Modifier.size(18.dp),
                )
            }
            ActionPillButton(
                text = "Сегодня",
                onClick = { onDateSelected(SimpleDate.today()) },
            )
        }
    }

    if (showPicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = date.toUtcMillis()
        )
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            onDateSelected(SimpleDate.fromUtcMillis(millis))
                        }
                        showPicker = false
                    }
                ) {
                    Text("Выбрать")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) {
                    Text("Отмена")
                }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
fun CompactNumberField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    suffix: String? = null,
    allowDecimal: Boolean = true,
) {
    val colors = LocalScheduleColors.current
    OutlinedTextField(
        value = value,
        onValueChange = { input ->
            val normalized = input.replace(',', '.')
            val valid = if (allowDecimal) {
                normalized.isEmpty() || normalized.matches(Regex("^\\d{0,7}(\\.\\d{0,2})?$"))
            } else {
                normalized.isEmpty() || normalized.matches(Regex("^\\d{0,7}$"))
            }
            if (valid) onValueChange(normalized)
        },
        label = { Text(label, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        suffix = if (suffix != null) {
            { Text(suffix, fontSize = 12.sp, color = colors.muted) }
        } else null,
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            keyboardType = if (allowDecimal) KeyboardType.Decimal else KeyboardType.Number
        ),
        shape = RoundedCornerShape(if (colors.isLiquidGlass) 14.dp else 10.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = colors.primary,
            unfocusedBorderColor = colors.border,
            focusedContainerColor = colors.cardSub,
            unfocusedContainerColor = colors.cardSub,
            focusedTextColor = colors.text,
            unfocusedTextColor = colors.text,
            focusedLabelColor = colors.primary,
            unfocusedLabelColor = colors.muted,
        ),
        modifier = modifier,
    )
}
