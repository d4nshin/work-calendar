package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AccentPalette
import com.example.model.ThemeMode
import com.example.ui.theme.LocalScheduleColors
import com.example.ui.theme.accentSpecFor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppearanceBottomSheet(
    currentTheme: ThemeMode,
    currentAccent: AccentPalette,
    onSelectTheme: (ThemeMode) -> Unit,
    onSelectAccent: (AccentPalette) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LocalScheduleColors.current
    val haptics = LocalHapticFeedback.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val sheetBg = when {
        colors.isAmoled -> Color(0xFF060709)
        colors.isLiquidGlass -> Color(0xFF151820)
        colors.isDark -> Color(0xFF16181E)
        else -> Color(0xFFFFFFFF)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetBg,
        contentColor = colors.text,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 20.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "Оформление",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.text,
                    )
                    Text(
                        text = "Тема и фирменный акцент интерфейса",
                        fontSize = 12.sp,
                        color = colors.muted,
                    )
                }
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.cardSub)
                        .border(1.dp, colors.border, RoundedCornerShape(12.dp))
                        .clickable(onClick = onDismiss)
                        .testTag("appearance_sheet_close"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Закрыть",
                        tint = colors.muted,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "ТЕМА",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = colors.muted,
                modifier = Modifier.padding(bottom = 8.dp),
            )

            // 2 columns x 3 rows grid of 6 themes
            val themeRows = ThemeMode.entries.chunked(2)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                themeRows.forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        rowItems.forEach { mode ->
                            val selected = mode == currentTheme
                            val icon = when (mode) {
                                ThemeMode.AUTO -> Icons.Rounded.BrightnessAuto
                                ThemeMode.LIGHT -> Icons.Rounded.LightMode
                                ThemeMode.DARK -> Icons.Rounded.DarkMode
                                ThemeMode.AMOLED -> Icons.Rounded.Contrast
                                ThemeMode.MATERIAL_YOU -> Icons.Rounded.Palette
                                ThemeMode.LIQUID_GLASS -> Icons.Rounded.AutoAwesome
                            }
                            val previewFill = when (mode) {
                                ThemeMode.AUTO -> Color(0xFF6B7280)
                                ThemeMode.LIGHT -> Color(0xFFF6F5F1)
                                ThemeMode.DARK -> Color(0xFF181A1F)
                                ThemeMode.AMOLED -> Color(0xFF000000)
                                ThemeMode.MATERIAL_YOU -> Color(0xFF5B7CA6)
                                ThemeMode.LIQUID_GLASS -> Color(0xFF2B313D)
                            }
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(if (selected) colors.primarySoft else colors.cardSub)
                                    .border(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) colors.primary else colors.border,
                                        shape = RoundedCornerShape(13.dp),
                                    )
                                    .springScaleClickable(pressedScale = 0.96f) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSelectTheme(mode)
                                    }
                                    .testTag("appearance_theme_${mode.key}")
                                    .padding(horizontal = 11.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(previewFill)
                                        .border(
                                            width = 1.dp,
                                            color = if (selected) colors.primary else colors.border,
                                            shape = RoundedCornerShape(8.dp),
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = if (mode == ThemeMode.LIGHT) Color(0xFF1C1D22) else Color(0xFFE5E7EB),
                                        modifier = Modifier.size(15.dp),
                                    )
                                }
                                Text(
                                    text = mode.labelRu,
                                    fontSize = 13.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                    color = if (selected) colors.primary else colors.text,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "АКЦЕНТНЫЙ ЦВЕТ",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.muted,
                )
                if (currentTheme == ThemeMode.MATERIAL_YOU) {
                    Text(
                        text = "Из обоев Android",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.muted,
                    )
                }
            }

            val accentRows = AccentPalette.entries.chunked(3)
            val isDynamic = currentTheme == ThemeMode.MATERIAL_YOU
            Column(
                modifier = Modifier.alpha(if (isDynamic) 0.55f else 1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                accentRows.forEach { rowAccents ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        rowAccents.forEach { accent ->
                            val selected = accent == currentAccent
                            val spec = accentSpecFor(accent)
                            val dotColor = when {
                                colors.isLiquidGlass -> spec.glassPrimary
                                colors.isDark -> spec.darkPrimary
                                else -> spec.lightPrimary
                            }
                            val checkTint = when {
                                colors.isLiquidGlass -> spec.glassOnPrimary
                                colors.isDark -> spec.darkOnPrimary
                                else -> spec.lightOnPrimary
                            }

                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 46.dp)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(if (selected && !isDynamic) colors.primarySoft else colors.cardSub)
                                    .border(
                                        width = if (selected && !isDynamic) 1.5.dp else 1.dp,
                                        color = if (selected && !isDynamic) colors.primary else colors.border,
                                        shape = RoundedCornerShape(13.dp),
                                    )
                                    .springScaleClickable(pressedScale = 0.96f) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSelectAccent(accent)
                                    }
                                    .testTag("appearance_accent_${accent.key}")
                                    .padding(horizontal = 9.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(dotColor)
                                        .border(1.dp, colors.border, CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = checkTint,
                                            modifier = Modifier.size(12.dp),
                                        )
                                    }
                                }
                                Text(
                                    text = accent.labelRu,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = colors.text,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
