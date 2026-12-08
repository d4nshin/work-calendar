package com.example.ui

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.ThemeMode
import com.example.ui.theme.LocalScheduleColors
import com.example.viewmodel.AppTab
import com.example.viewmodel.WorkScheduleUiState
import com.example.viewmodel.WorkScheduleViewModel
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.launch

@Composable
fun WorkScheduleApp(
    uiState: WorkScheduleUiState,
    viewModel: WorkScheduleViewModel,
) {
    val colors = LocalScheduleColors.current
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    fun showMessage(msg: String) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Zero-permission SAF launchers for ICS export and JSON backup/restore
    val exportIcsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/calendar")
    ) { uri ->
        if (uri != null) {
            try {
                val ics = viewModel.buildMonthIcs()
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(ics.toByteArray(Charsets.UTF_8))
                }
                showMessage("Календарь .ics успешно сохранён")
            } catch (_: Exception) {
                showMessage("Ошибка при сохранении .ics")
            }
        }
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            try {
                val json = viewModel.exportBackupJson()
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                }
                showMessage("Резервная копия JSON сохранена")
            } catch (_: Exception) {
                showMessage("Ошибка при сохранении резервной копии")
            }
        }
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                val ok = !text.isNullOrBlank() && viewModel.importBackupJson(text)
                showMessage(if (ok) "Данные восстановлены из резервной копии" else "Неверный формат файла JSON")
            } catch (_: Exception) {
                showMessage("Не удалось прочитать файл резервной копии")
            }
        }
    }

    fun shareMonthText() {
        val text = viewModel.buildShareMonthText()
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "График работы")
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, "Поделиться графиком"))
    }

    // Back button behavior for overlays and secondary tabs
    BackHandler(
        enabled = uiState.isNormDialogOpen || uiState.editingDay != null || uiState.selectionMode || uiState.activeTab != AppTab.CALENDAR
    ) {
        when {
            uiState.isNormDialogOpen -> viewModel.closeNormEditor()
            uiState.editingDay != null -> viewModel.closeDayEditor()
            uiState.selectionMode -> viewModel.clearSelection()
            uiState.activeTab != AppTab.CALENDAR -> viewModel.selectTab(AppTab.CALENDAR)
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg),
    ) {
        val useRail = maxWidth >= 600.dp

        AnimatedVisibility(
            visible = colors.isLiquidGlass,
            enter = fadeIn(tween(380, easing = FastOutSlowInEasing)),
            exit = fadeOut(tween(280, easing = FastOutSlowInEasing)),
        ) {
            LiquidGlassBackdrop(modifier = Modifier.fillMaxSize())
        }

        val unreadNotesCount = remember(uiState.notes) { uiState.notes.count { !it.isRead } }

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (!useRail) {
                    AppBottomNavBar(
                        activeTab = uiState.activeTab,
                        notesCount = unreadNotesCount,
                        onSelectTab = viewModel::selectTab,
                    )
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    AppNavRail(
                        activeTab = uiState.activeTab,
                        notesCount = unreadNotesCount,
                        onSelectTab = viewModel::selectTab,
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .statusBarsPadding(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 760.dp),
                    ) {
                        // Compact native Top Bar with smooth transitions
                        TopAppHeader(
                            activeTab = uiState.activeTab,
                            themeMode = uiState.persisted.themeMode,
                            selectionMode = uiState.selectionMode,
                            onCycleTheme = viewModel::cycleTheme,
                            onToggleSelectionMode = viewModel::toggleSelectionMode,
                            onShareMonth = ::shareMonthText,
                        )

                        // Smooth directional tab transitions across all themes
                        AnimatedContent(
                            targetState = uiState.activeTab,
                            transitionSpec = {
                                val forward = targetState.ordinal >= initialState.ordinal
                                val slideOffset: (Int) -> Int = { fullWidth ->
                                    val shift = (fullWidth * 0.08f).toInt()
                                    if (forward) shift else -shift
                                }
                                (fadeIn(tween(230, easing = FastOutSlowInEasing)) +
                                    slideInHorizontally(tween(250, easing = FastOutSlowInEasing), slideOffset) +
                                    scaleIn(tween(250, easing = FastOutSlowInEasing), initialScale = 0.985f))
                                    .togetherWith(
                                        fadeOut(tween(150, easing = FastOutSlowInEasing)) +
                                            slideOutHorizontally(tween(190, easing = FastOutSlowInEasing)) { fullWidth ->
                                                val shift = (fullWidth * 0.06f).toInt()
                                                if (forward) -shift else shift
                                            }
                                    )
                            },
                            label = "active_tab_transition",
                            modifier = Modifier.weight(1f),
                        ) { tab ->
                            when (tab) {
                                AppTab.CALENDAR -> CalendarTab(
                                    uiState = uiState,
                                    viewModel = viewModel,
                                )
                                AppTab.ANALYTICS -> AnalyticsTab(
                                    uiState = uiState,
                                    viewModel = viewModel,
                                )
                                AppTab.NOTES -> NotesTab(
                                    notes = uiState.notes,
                                    today = uiState.today,
                                    onOpenDay = viewModel::openDayEditor,
                                    onToggleRead = viewModel::toggleNoteRead,
                                    onMarkAllRead = viewModel::markAllNotesRead,
                                    onDeleteNote = viewModel::deleteNoteOnly,
                                )
                                AppTab.SETTINGS -> SettingsTab(
                                    uiState = uiState,
                                    viewModel = viewModel,
                                    onShareMonthText = ::shareMonthText,
                                    onExportIcs = {
                                        val name = "grafik_%04d_%02d.ics".format(uiState.displayYear, uiState.displayMonth)
                                        exportIcsLauncher.launch(name)
                                    },
                                    onExportJsonBackup = {
                                        val name = "grafik_backup_%s.json".format(uiState.today.toKey())
                                        exportJsonLauncher.launch(name)
                                    },
                                    onImportJsonBackup = {
                                        importJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                    },
                                    onShowMessage = ::showMessage,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Native Material 3 Bottom Sheet for Day Editing
    uiState.editingDay?.let { day ->
        DayEditBottomSheet(
            day = day,
            defaultHours = uiState.persisted.defaultHours,
            shiftTimes = uiState.persisted.shiftTimes,
            secondScheduleName = uiState.persisted.secondSchedule.name,
            onDismiss = viewModel::closeDayEditor,
            onSave = { type, hours, note ->
                viewModel.saveDayEdit(day.date, type, hours, note)
            },
            onReset = {
                viewModel.resetDayOverride(day.date)
            },
        )
    }

    // Per-Month & Weekly Hour Target Editor
    if (uiState.isNormDialogOpen) {
        HourTargetDialog(
            year = uiState.displayYear,
            month = uiState.displayMonth,
            stats = uiState.monthStats,
            onDismiss = viewModel::closeNormEditor,
            onSave = { customMonthTarget, weeklyTarget ->
                viewModel.saveHourTargets(
                    year = uiState.displayYear,
                    month = uiState.displayMonth,
                    customMonthTarget = customMonthTarget,
                    weeklyTarget = weeklyTarget,
                )
            },
        )
    }
}

@Composable
private fun TopAppHeader(
    activeTab: AppTab,
    themeMode: ThemeMode,
    selectionMode: Boolean,
    onCycleTheme: () -> Unit,
    onToggleSelectionMode: () -> Unit,
    onShareMonth: () -> Unit,
) {
    val colors = LocalScheduleColors.current
    val title = when (activeTab) {
        AppTab.CALENDAR -> stringResource(R.string.app_name)
        AppTab.ANALYTICS -> stringResource(R.string.tab_analytics)
        AppTab.NOTES -> stringResource(R.string.tab_notes)
        AppTab.SETTINGS -> stringResource(R.string.tab_settings)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AnimatedContent(
            targetState = title,
            transitionSpec = {
                (fadeIn(tween(200)) + slideInVertically(tween(220)) { it / 4 })
                    .togetherWith(fadeOut(tween(140)) + slideOutVertically(tween(160)) { -it / 4 })
            },
            label = "header_title",
        ) { animatedTitle ->
            Text(
                text = animatedTitle,
                style = MaterialTheme.typography.headlineSmall,
                color = colors.text,
                modifier = Modifier.testTag("app_header_title"),
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            AnimatedVisibility(
                visible = activeTab == AppTab.CALENDAR,
                enter = fadeIn(tween(180)) + scaleIn(tween(200), initialScale = 0.85f),
                exit = fadeOut(tween(140)) + scaleOut(tween(150), targetScale = 0.85f),
            ) {
                IconButton(
                    onClick = onToggleSelectionMode,
                    modifier = Modifier.testTag("header_multiselect_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckBox,
                        contentDescription = "Массовый выбор дней",
                        tint = if (selectionMode) colors.primary else colors.muted,
                    )
                }
            }
            AnimatedVisibility(
                visible = activeTab == AppTab.CALENDAR || activeTab == AppTab.ANALYTICS,
                enter = fadeIn(tween(180)) + scaleIn(tween(200), initialScale = 0.85f),
                exit = fadeOut(tween(140)) + scaleOut(tween(150), targetScale = 0.85f),
            ) {
                IconButton(
                    onClick = onShareMonth,
                    modifier = Modifier.testTag("header_share_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = "Поделиться графиком",
                        tint = colors.muted,
                    )
                }
            }
            IconButton(
                onClick = onCycleTheme,
                modifier = Modifier.testTag("theme_toggle_button"),
            ) {
                AnimatedContent(
                    targetState = themeMode,
                    transitionSpec = {
                        (fadeIn(tween(200)) + scaleIn(spring(dampingRatio = 0.6f, stiffness = 480f), initialScale = 0.65f))
                            .togetherWith(fadeOut(tween(140)) + scaleOut(tween(140), targetScale = 0.65f))
                    },
                    label = "theme_icon_anim",
                ) { mode ->
                    val themeIcon = when (mode) {
                        ThemeMode.AUTO -> Icons.Rounded.BrightnessAuto
                        ThemeMode.LIGHT -> Icons.Rounded.LightMode
                        ThemeMode.DARK -> Icons.Rounded.DarkMode
                        ThemeMode.MATERIAL_YOU -> Icons.Rounded.Palette
                        ThemeMode.LIQUID_GLASS -> Icons.Rounded.AutoAwesome
                    }
                    Icon(
                        imageVector = themeIcon,
                        contentDescription = "Сменить тему (${mode.labelRu})",
                        tint = colors.primary,
                    )
                }
            }
        }
    }
}

private fun tabIcons(tab: AppTab): Pair<ImageVector, ImageVector> = when (tab) {
    AppTab.CALENDAR -> Icons.Rounded.CalendarMonth to Icons.Outlined.CalendarMonth
    AppTab.ANALYTICS -> Icons.Rounded.BarChart to Icons.Outlined.BarChart
    AppTab.NOTES -> Icons.Rounded.EditNote to Icons.Outlined.EditNote
    AppTab.SETTINGS -> Icons.Rounded.Settings to Icons.Outlined.Settings
}

@Composable
private fun AppBottomNavBar(
    activeTab: AppTab,
    notesCount: Int,
    onSelectTab: (AppTab) -> Unit,
) {
    val colors = LocalScheduleColors.current
    val haptics = LocalHapticFeedback.current

    if (colors.isLiquidGlass) {
        // Floating refractive crystal-glass capsule dockbar (matching Hyprland / iOS 26 aesthetic)
        val tabs = AppTab.entries
        val selectedIndex = tabs.indexOf(activeTab).coerceAtLeast(0)

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .height(64.dp)
                    .liquidGlassSurface(
                        cornerRadius = 32.dp,
                        tint = Color(0x3A121926),
                        highlightStrength = 1.15f,
                    )
                    .padding(5.dp),
            ) {
                val slotWidth = maxWidth / tabs.size
                val indicatorX by animateDpAsState(
                    targetValue = slotWidth * selectedIndex,
                    animationSpec = spring(
                        dampingRatio = 0.72f,
                        stiffness = 410f,
                    ),
                    label = "glass_dock_indicator",
                )

                // Gliding frosted-glass active pill
                Box(
                    modifier = Modifier
                        .offset(x = indicatorX)
                        .width(slotWidth)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(27.dp))
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.24f),
                                    Color(0xFF38BDF8).copy(alpha = 0.22f),
                                )
                            )
                        )
                        .border(
                            width = 0.9.dp,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.65f),
                                    Color.White.copy(alpha = 0.16f),
                                )
                            ),
                            shape = RoundedCornerShape(27.dp),
                        ),
                )

                Row(modifier = Modifier.fillMaxSize()) {
                    tabs.forEach { tab ->
                        val selected = tab == activeTab
                        val (filledIcon, outlinedIcon) = tabIcons(tab)
                        val iconScale by animateFloatAsState(
                            targetValue = if (selected) 1.12f else 1f,
                            animationSpec = spring(dampingRatio = 0.52f, stiffness = 460f),
                            label = "glass_tab_scale_${tab.name}",
                        )
                        val tint by animateColorAsState(
                            targetValue = if (selected) Color.White else Color(0xFFD0DCEB),
                            animationSpec = tween(180),
                            label = "glass_tab_tint_${tab.name}",
                        )
                        val interaction = remember { MutableInteractionSource() }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(27.dp))
                                .clickable(
                                    interactionSource = interaction,
                                    indication = null,
                                ) {
                                    if (!selected) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    onSelectTab(tab)
                                }
                                .testTag("nav_tab_${tab.name.lowercase()}"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Box(
                                modifier = Modifier.graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                }
                            ) {
                                if (tab == AppTab.NOTES && notesCount > 0) {
                                    BadgedBox(
                                        badge = {
                                            Badge(
                                                containerColor = colors.noteDot,
                                                contentColor = Color.White,
                                            ) {
                                                Text(notesCount.coerceAtMost(99).toString(), fontSize = 10.sp)
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = if (selected) filledIcon else outlinedIcon,
                                            contentDescription = tab.labelRu,
                                            tint = tint,
                                            modifier = Modifier.size(21.dp),
                                        )
                                    }
                                } else {
                                    Icon(
                                        imageVector = if (selected) filledIcon else outlinedIcon,
                                        contentDescription = tab.labelRu,
                                        tint = tint,
                                        modifier = Modifier.size(21.dp),
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = tab.labelRu,
                                fontSize = 10.5.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = tint,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    } else {
        NavigationBar(
            containerColor = colors.card,
            contentColor = colors.text,
            windowInsets = WindowInsets.navigationBars,
            tonalElevation = 0.dp,
        ) {
            AppTab.entries.forEach { tab ->
                val selected = tab == activeTab
                val (filledIcon, outlinedIcon) = tabIcons(tab)
                val iconScale by animateFloatAsState(
                    targetValue = if (selected) 1.12f else 1f,
                    animationSpec = spring(dampingRatio = 0.52f, stiffness = 460f),
                    label = "m3_tab_scale_${tab.name}",
                )
                NavigationBarItem(
                    selected = selected,
                    onClick = {
                        if (!selected) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        onSelectTab(tab)
                    },
                    modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
                    icon = {
                        Box(
                            modifier = Modifier.graphicsLayer {
                                scaleX = iconScale
                                scaleY = iconScale
                            }
                        ) {
                            if (tab == AppTab.NOTES && notesCount > 0) {
                                BadgedBox(
                                    badge = {
                                        Badge(
                                            containerColor = colors.noteDot,
                                            contentColor = Color.White,
                                        ) {
                                            Text(notesCount.coerceAtMost(99).toString(), fontSize = 10.sp)
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = if (selected) filledIcon else outlinedIcon,
                                        contentDescription = tab.labelRu,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            } else {
                                Icon(
                                    imageVector = if (selected) filledIcon else outlinedIcon,
                                    contentDescription = tab.labelRu,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                    },
                    label = {
                        Text(
                            text = tab.labelRu,
                            fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = colors.primary,
                        selectedTextColor = colors.primary,
                        unselectedIconColor = colors.muted,
                        unselectedTextColor = colors.muted,
                        indicatorColor = colors.primarySoft,
                    ),
                )
            }
        }
    }
}

@Composable
private fun AppNavRail(
    activeTab: AppTab,
    notesCount: Int,
    onSelectTab: (AppTab) -> Unit,
) {
    val colors = LocalScheduleColors.current
    val railBg = if (colors.isLiquidGlass) Color(0x45121926) else colors.card
    NavigationRail(
        containerColor = railBg,
        contentColor = colors.text,
        modifier = Modifier.statusBarsPadding(),
    ) {
        AppTab.entries.forEach { tab ->
            val selected = tab == activeTab
            val (filledIcon, outlinedIcon) = tabIcons(tab)
            val iconScale by animateFloatAsState(
                targetValue = if (selected) 1.12f else 1f,
                animationSpec = spring(dampingRatio = 0.55f, stiffness = 460f),
                label = "rail_scale_${tab.name}",
            )
            NavigationRailItem(
                selected = selected,
                onClick = { onSelectTab(tab) },
                icon = {
                    Box(
                        modifier = Modifier.graphicsLayer {
                            scaleX = iconScale
                            scaleY = iconScale
                        }
                    ) {
                        if (tab == AppTab.NOTES && notesCount > 0) {
                            BadgedBox(
                                badge = {
                                    Badge(
                                        containerColor = colors.noteDot,
                                        contentColor = Color.White,
                                    ) {
                                        Text(notesCount.coerceAtMost(99).toString())
                                    }
                                }
                            ) {
                                Icon(if (selected) filledIcon else outlinedIcon, contentDescription = tab.labelRu)
                            }
                        } else {
                            Icon(if (selected) filledIcon else outlinedIcon, contentDescription = tab.labelRu)
                        }
                    }
                },
                label = { Text(tab.labelRu, fontSize = 11.sp) },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = colors.primary,
                    selectedTextColor = colors.primary,
                    unselectedIconColor = colors.muted,
                    unselectedTextColor = colors.muted,
                    indicatorColor = colors.primarySoft,
                ),
            )
        }
    }
}

/**
 * Refractive cyan-horizon & deep graphite atmospheric backdrop matching the Liquid Glass reference,
 * with ultra-smooth slow organic caustic light drift.
 */
@Composable
private fun LiquidGlassBackdrop(modifier: Modifier = Modifier) {
    val infiniteTransition = rememberInfiniteTransition(label = "liquid_glass_ambient")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "glass_caustic_phase",
    )

    Canvas(modifier = modifier) {
        val driftX = cos(phase) * size.width * 0.08f
        val driftY = sin(phase) * size.height * 0.04f

        // Base horizon: vivid glacial cyan-cerulean top band smoothly melting into deep velvet graphite
        drawRect(
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to Color(0xFF1A8EC2),
                    0.15f to Color(0xFF1474A8),
                    0.30f to Color(0xFF233246),
                    0.56f to Color(0xFF1C202B),
                    1.0f to Color(0xFF11141C),
                ),
            )
        )

        // Luminous cerulean sky caustic glow across upper edge (catches top glass bevels)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0x9938BDF8),
                    Color(0x440EA5E9),
                    Color.Transparent,
                ),
                center = Offset(size.width * 0.50f + driftX, size.height * 0.04f),
                radius = size.maxDimension * 0.62f,
            ),
            radius = size.maxDimension * 0.62f,
            center = Offset(size.width * 0.50f + driftX, size.height * 0.04f),
        )

        // Soft ice-aqua refraction bloom on right mid-band
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0x4022D3EE),
                    Color(0x1838BDF8),
                    Color.Transparent,
                ),
                center = Offset(size.width * 0.88f - driftX * 0.7f, size.height * 0.34f + driftY),
                radius = size.maxDimension * 0.44f,
            ),
            radius = size.maxDimension * 0.44f,
            center = Offset(size.width * 0.88f - driftX * 0.7f, size.height * 0.34f + driftY),
        )

        // Subtle cool steel-blue ambient bloom behind floating dockbar at bottom
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0x420EA5E9),
                    Color(0x1A1E293B),
                    Color.Transparent,
                ),
                center = Offset(size.width * 0.32f + driftX * 0.6f, size.height * 0.94f - driftY * 0.5f),
                radius = size.maxDimension * 0.46f,
            ),
            radius = size.maxDimension * 0.46f,
            center = Offset(size.width * 0.32f + driftX * 0.6f, size.height * 0.94f - driftY * 0.5f),
        )
    }
}
