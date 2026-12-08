package com.example.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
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
 * Optical refractive Liquid Glass surface renderer inspired by iOS 26 / Hyprland crystal pills:
 * translucent smoky core + top inner caustic refraction highlight + asymmetric specular bevel rim.
 */
fun Modifier.liquidGlassSurface(
    cornerRadius: Dp = 24.dp,
    tint: Color = Color(0x2E161E2C),
    highlightStrength: Float = 1f,
): Modifier = this
    .clip(RoundedCornerShape(cornerRadius))
    .drawWithContent {
        val radiusPx = cornerRadius.toPx().coerceAtMost(size.minDimension / 2f)
        val cr = CornerRadius(radiusPx, radiusPx)
        val h = highlightStrength.coerceIn(0.4f, 1.3f)

        // 1. Base crystal translucent body
        drawRoundRect(
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to Color.White.copy(alpha = 0.10f * h),
                    0.20f to tint,
                    0.84f to tint.copy(alpha = (tint.alpha * 1.15f).coerceAtMost(0.56f)),
                    1.0f to Color.White.copy(alpha = 0.05f * h),
                ),
            ),
            cornerRadius = cr,
        )

        // 2. Curved top-edge caustic refraction sheen (calm silver-frost ribbon)
        val causticHeight = (size.height * 0.22f).coerceIn(10.dp.toPx(), 24.dp.toPx())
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

        // 3. Subtle upper-right silver architectural specular sheen
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFE2E8F0).copy(alpha = 0.11f * h),
                    Color.Transparent,
                ),
                center = Offset(size.width * 0.88f, size.height * 0.12f),
                radius = size.maxDimension * 0.36f,
            ),
            radius = size.maxDimension * 0.36f,
            center = Offset(size.width * 0.88f, size.height * 0.12f),
        )

        drawContent()

        // 4. Inner refracted glass thickness rim
        val innerInset = 1.5.dp.toPx()
        val innerRadius = (radiusPx - innerInset).coerceAtLeast(0f)
        drawRoundRect(
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to Color.White.copy(alpha = 0.24f * h),
                    0.35f to Color.White.copy(alpha = 0.03f * h),
                    0.75f to Color.Transparent,
                    1.0f to Color.White.copy(alpha = 0.12f * h),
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
        drawRoundRect(
            brush = Brush.linearGradient(
                colorStops = arrayOf(
                    0.0f to Color.White.copy(alpha = 0.56f * h),
                    0.28f to Color(0xFFE5E7EB).copy(alpha = 0.28f * h),
                    0.54f to Color.White.copy(alpha = 0.10f * h),
                    0.82f to Color.White.copy(alpha = 0.24f * h),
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
 * Adds tactile spring press scale feedback to any interactive element.
 */
fun Modifier.springScaleClickable(
    pressedScale: Float = 0.965f,
    onClick: () -> Unit,
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = 0.58f,
            stiffness = 520f,
        ),
        label = "press_scale",
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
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
                    tint = Color(0x3416181F),
                    highlightStrength = 0.80f,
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
    val corner = if (colors.isLiquidGlass) 16.dp else 13.dp
    val bgColor by animateColorAsState(
        targetValue = when {
            isPrimary && colors.isLiquidGlass -> colors.primary.copy(alpha = 0.86f)
            isPrimary -> colors.primary
            colors.isLiquidGlass -> Color(0x28181C24)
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
        isPrimary -> if (colors.isLiquidGlass) Color.White.copy(alpha = 0.42f) else colors.primary
        isDanger -> colors.danger.copy(alpha = 0.48f)
        else -> colors.border
    }

    val surfaceMod = if (colors.isLiquidGlass && !isPrimary) {
        modifier
            .heightIn(min = 42.dp)
            .liquidGlassSurface(
                cornerRadius = corner,
                tint = if (isDanger) Color(0x2E3F131E) else Color(0x2E181B22),
                highlightStrength = 0.72f,
            )
            .springScaleClickable(pressedScale = 0.95f, onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 8.dp)
    } else {
        modifier
            .heightIn(min = 42.dp)
            .clip(RoundedCornerShape(corner))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(corner))
            .springScaleClickable(pressedScale = 0.95f, onClick = onClick)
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
                tint = Color(0x3214171E),
                highlightStrength = 0.70f,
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
                                colors.primary.copy(alpha = 0.76f),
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
                            color = Color.White.copy(alpha = 0.42f),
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
