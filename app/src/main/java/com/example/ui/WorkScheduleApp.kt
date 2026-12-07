package com.example.ui

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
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
        enabled = uiState.editingDay != null || uiState.selectionMode || uiState.activeTab != AppTab.CALENDAR
    ) {
        when {
            uiState.editingDay != null -> viewModel.closeDayEditor()
            uiState.selectionMode -> viewModel.clearSelection()
            uiState.activeTab != AppTab.CALENDAR -> viewModel.selectTab(AppTab.CALENDAR)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        if (colors.isLiquidGlass) {
            LiquidGlassBackdrop(modifier = Modifier.fillMaxSize())
        }

        val unreadNotesCount = remember(uiState.notes) { uiState.notes.count { !it.isRead } }

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = if (colors.isLiquidGlass) Color.Transparent else colors.bg,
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
                    .background(if (colors.isLiquidGlass) Color.Transparent else colors.bg)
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
                        // Compact native Top Bar
                        TopAppHeader(
                            activeTab = uiState.activeTab,
                            themeMode = uiState.persisted.themeMode,
                            selectionMode = uiState.selectionMode,
                            onCycleTheme = viewModel::cycleTheme,
                            onToggleSelectionMode = viewModel::toggleSelectionMode,
                            onShareMonth = ::shareMonthText,
                        )

                        // Active Tab Content
                        Box(modifier = Modifier.weight(1f)) {
                            when (uiState.activeTab) {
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
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = colors.text,
            modifier = Modifier.testTag("app_header_title"),
        )

        Row(verticalAlignment = Alignment.CenterVertically) {
            if (activeTab == AppTab.CALENDAR) {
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
            if (activeTab == AppTab.CALENDAR || activeTab == AppTab.ANALYTICS) {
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
            val themeIcon = when (themeMode) {
                ThemeMode.AUTO -> Icons.Rounded.BrightnessAuto
                ThemeMode.LIGHT -> Icons.Rounded.LightMode
                ThemeMode.DARK -> Icons.Rounded.DarkMode
                ThemeMode.MATERIAL_YOU -> Icons.Rounded.Palette
                ThemeMode.LIQUID_GLASS -> Icons.Rounded.AutoAwesome
            }
            IconButton(
                onClick = onCycleTheme,
                modifier = Modifier.testTag("theme_toggle_button"),
            ) {
                Icon(
                    imageVector = themeIcon,
                    contentDescription = "Сменить тему (${themeMode.labelRu})",
                    tint = colors.primary,
                )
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
    val navBg = if (colors.isLiquidGlass) Color(0xCC0D1730) else colors.card
    NavigationBar(
        containerColor = navBg,
        contentColor = colors.text,
        windowInsets = WindowInsets.navigationBars,
        tonalElevation = 0.dp,
        modifier = if (colors.isLiquidGlass) {
            Modifier.border(0.5.dp, Color.White.copy(alpha = 0.22f))
        } else Modifier,
    ) {
        AppTab.entries.forEach { tab ->
            val selected = tab == activeTab
            val (filledIcon, outlinedIcon) = tabIcons(tab)
            NavigationBarItem(
                selected = selected,
                onClick = { onSelectTab(tab) },
                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
                icon = {
                    if (tab == AppTab.NOTES && notesCount > 0) {
                        BadgedBox(
                            badge = {
                                Badge(
                                    containerColor = colors.noteDot,
                                    contentColor = androidx.compose.ui.graphics.Color.White,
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

@Composable
private fun AppNavRail(
    activeTab: AppTab,
    notesCount: Int,
    onSelectTab: (AppTab) -> Unit,
) {
    val colors = LocalScheduleColors.current
    val railBg = if (colors.isLiquidGlass) Color(0xCC0D1730) else colors.card
    NavigationRail(
        containerColor = railBg,
        contentColor = colors.text,
        modifier = Modifier.statusBarsPadding(),
    ) {
        AppTab.entries.forEach { tab ->
            val selected = tab == activeTab
            val (filledIcon, outlinedIcon) = tabIcons(tab)
            NavigationRailItem(
                selected = selected,
                onClick = { onSelectTab(tab) },
                icon = {
                    if (tab == AppTab.NOTES && notesCount > 0) {
                        BadgedBox(badge = { Badge { Text(notesCount.coerceAtMost(99).toString()) } }) {
                            Icon(if (selected) filledIcon else outlinedIcon, contentDescription = tab.labelRu)
                        }
                    } else {
                        Icon(if (selected) filledIcon else outlinedIcon, contentDescription = tab.labelRu)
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

@Composable
private fun LiquidGlassBackdrop(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        // Deep sapphire-midnight linear base
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color(0xFF070D1F),
                    Color(0xFF0F1B3D),
                    Color(0xFF161336),
                    Color(0xFF091B2C),
                ),
                start = Offset.Zero,
                end = Offset(size.width, size.height),
            )
        )
        // Soft glowing cobalt orb top-left
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0x662563EB),
                    Color(0x223B82F6),
                    Color.Transparent,
                ),
                center = Offset(size.width * 0.16f, size.height * 0.14f),
                radius = size.maxDimension * 0.55f,
            ),
            radius = size.maxDimension * 0.55f,
            center = Offset(size.width * 0.16f, size.height * 0.14f),
        )
        // Soft glowing violet orb mid-right
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0x558B5CF6),
                    Color(0x1E7C3AED),
                    Color.Transparent,
                ),
                center = Offset(size.width * 0.88f, size.height * 0.44f),
                radius = size.maxDimension * 0.50f,
            ),
            radius = size.maxDimension * 0.50f,
            center = Offset(size.width * 0.88f, size.height * 0.44f),
        )
        // Soft glowing cyan orb bottom-left
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0x4D06B6D4),
                    Color(0x1A10B981),
                    Color.Transparent,
                ),
                center = Offset(size.width * 0.25f, size.height * 0.86f),
                radius = size.maxDimension * 0.48f,
            ),
            radius = size.maxDimension * 0.48f,
            center = Offset(size.width * 0.25f, size.height * 0.86f),
        )
    }
}
