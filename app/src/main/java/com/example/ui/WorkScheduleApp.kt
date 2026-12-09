package com.example.ui

import android.content.Intent
import android.graphics.Bitmap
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
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.CalendarImageConfig
import com.example.data.CalendarImageExporter
import com.example.model.ThemeMode
import com.example.ui.theme.LocalScheduleColors
import com.example.viewmodel.AppTab
import com.example.viewmodel.WorkScheduleUiState
import com.example.viewmodel.WorkScheduleViewModel
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun WorkScheduleApp(
    uiState: WorkScheduleUiState,
    viewModel: WorkScheduleViewModel,
) {
    val colors = LocalScheduleColors.current
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var pendingSaveImageConfig by remember { mutableStateOf<CalendarImageConfig?>(null) }

    fun showMessage(msg: String) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Zero-permission SAF launchers for ICS, JSON backup/restore, and API < 29 PNG fallback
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

    val exportPngFallbackLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/png")
    ) { uri ->
        val cfg = pendingSaveImageConfig
        pendingSaveImageConfig = null
        if (uri != null && cfg != null) {
            scope.launch {
                val ok = withContext(Dispatchers.Default) {
                    val imgColors = CalendarImageExporter.resolveColorsForImage(
                        choice = cfg.themeChoice,
                        appColors = colors,
                        state = uiState.persisted,
                    )
                    val bmp = CalendarImageExporter.renderMonthBitmap(
                        year = uiState.displayYear,
                        month = uiState.displayMonth,
                        state = uiState.persisted,
                        today = uiState.today,
                        config = cfg,
                        colors = imgColors,
                        widthPx = 1080,
                    )
                    try {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
                        } == true
                    } catch (_: Exception) {
                        false
                    } finally {
                        if (!bmp.isRecycled) bmp.recycle()
                    }
                }
                showMessage(if (ok) "Картинка графика сохранена" else "Не удалось сохранить картинку")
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

    fun shareMonthImage(config: CalendarImageConfig) {
        scope.launch {
            val fileName = "grafik_%04d_%02d.png".format(uiState.displayYear, uiState.displayMonth)
            val bmp = withContext(Dispatchers.Default) {
                val imgColors = CalendarImageExporter.resolveColorsForImage(
                    choice = config.themeChoice,
                    appColors = colors,
                    state = uiState.persisted,
                )
                CalendarImageExporter.renderMonthBitmap(
                    year = uiState.displayYear,
                    month = uiState.displayMonth,
                    state = uiState.persisted,
                    today = uiState.today,
                    config = config,
                    colors = imgColors,
                    widthPx = 1080,
                )
            }
            val shared = CalendarImageExporter.shareBitmap(context, bmp, fileName)
            if (!bmp.isRecycled) bmp.recycle()
            if (shared) {
                viewModel.closeShareSheet()
            } else {
                showMessage("Не удалось отправить картинку")
            }
        }
    }

    fun saveMonthImage(config: CalendarImageConfig) {
        scope.launch {
            val fileName = "grafik_%04d_%02d.png".format(uiState.displayYear, uiState.displayMonth)
            val bmp = withContext(Dispatchers.Default) {
                val imgColors = CalendarImageExporter.resolveColorsForImage(
                    choice = config.themeChoice,
                    appColors = colors,
                    state = uiState.persisted,
                )
                CalendarImageExporter.renderMonthBitmap(
                    year = uiState.displayYear,
                    month = uiState.displayMonth,
                    state = uiState.persisted,
                    today = uiState.today,
                    config = config,
                    colors = imgColors,
                    widthPx = 1080,
                )
            }
            val savedResult = withContext(Dispatchers.IO) {
                CalendarImageExporter.saveBitmapToGalleryIfSupported(context, bmp, fileName)
            }
            if (!bmp.isRecycled) bmp.recycle()

            when (savedResult) {
                true -> {
                    viewModel.closeShareSheet()
                    showMessage("Картинка сохранена в галерею (Pictures/График работы)")
                }
                false -> showMessage("Не удалось сохранить картинку")
                null -> {
                    pendingSaveImageConfig = config
                    exportPngFallbackLauncher.launch(fileName)
                }
            }
        }
    }

    // Back button behavior for overlays and secondary tabs
    BackHandler(
        enabled = uiState.isShareSheetOpen ||
            uiState.isAppearanceSheetOpen ||
            uiState.isNormDialogOpen ||
            uiState.editingDay != null ||
            uiState.selectionMode ||
            uiState.activeTab != AppTab.CALENDAR
    ) {
        when {
            uiState.isShareSheetOpen -> viewModel.closeShareSheet()
            uiState.isAppearanceSheetOpen -> viewModel.closeAppearanceSheet()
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
            LiquidGlassBackdrop(
                accentTint = colors.primary,
                modifier = Modifier.fillMaxSize(),
            )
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
                        isHidden = uiState.isDockHidden,
                        onSelectTab = viewModel::selectTab,
                        onSetHidden = viewModel::setDockHidden,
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
                        // Signature Top Bar with cohesive squircle action tiles
                        TopAppHeader(
                            activeTab = uiState.activeTab,
                            themeMode = uiState.persisted.themeMode,
                            selectionMode = uiState.selectionMode,
                            onOpenAppearance = viewModel::openAppearanceSheet,
                            onToggleSelectionMode = viewModel::toggleSelectionMode,
                            onOpenShareSheet = viewModel::openShareSheet,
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
                                    onShareMonthText = viewModel::openShareSheet,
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
            accentPalette = uiState.persisted.accentPalette,
            defaultHours = uiState.persisted.defaultHours,
            shiftTimes = uiState.persisted.shiftTimes,
            secondScheduleName = uiState.persisted.secondSchedule.name,
            recentCustomDays = uiState.persisted.recentCustomDays,
            onDismiss = viewModel::closeDayEditor,
            onSave = { type, hours, note, customLabel, customColorKey ->
                viewModel.saveDayEdit(day.date, type, hours, note, customLabel, customColorKey)
            },
            onUpdateCustomPreset = { id, name, colorKey ->
                viewModel.updateCustomDayPreset(id, name, colorKey)
            },
            onDeleteCustomPreset = viewModel::deleteCustomDayPreset,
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

    // Quick Appearance (Themes + 6 Jewel Accents) Sheet
    if (uiState.isAppearanceSheetOpen) {
        AppearanceBottomSheet(
            currentTheme = uiState.persisted.themeMode,
            currentAccent = uiState.persisted.accentPalette,
            onSelectTheme = viewModel::setTheme,
            onSelectAccent = viewModel::setAccentPalette,
            onDismiss = viewModel::closeAppearanceSheet,
        )
    }

    // Calendar PNG Card Generator & Text Share Sheet
    if (uiState.isShareSheetOpen) {
        val monthTextPreview = remember(
            uiState.displayYear,
            uiState.displayMonth,
            uiState.persisted,
        ) {
            viewModel.buildShareMonthText()
        }
        ShareScheduleBottomSheet(
            year = uiState.displayYear,
            month = uiState.displayMonth,
            state = uiState.persisted,
            today = uiState.today,
            monthTextPreview = monthTextPreview,
            onShareBitmap = ::shareMonthImage,
            onSaveBitmap = ::saveMonthImage,
            onShareText = {
                viewModel.closeShareSheet()
                shareMonthText()
            },
            onDismiss = viewModel::closeShareSheet,
        )
    }
}

@Composable
private fun TopAppHeader(
    activeTab: AppTab,
    themeMode: ThemeMode,
    selectionMode: Boolean,
    onOpenAppearance: () -> Unit,
    onToggleSelectionMode: () -> Unit,
    onOpenShareSheet: () -> Unit,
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
            .padding(start = 16.dp, end = 12.dp, top = 8.dp, bottom = 4.dp),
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
                fontWeight = FontWeight.Bold,
                color = colors.text,
                modifier = Modifier.testTag("app_header_title"),
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            AnimatedVisibility(
                visible = activeTab == AppTab.CALENDAR,
                enter = fadeIn(tween(180)) + scaleIn(tween(200), initialScale = 0.85f),
                exit = fadeOut(tween(140)) + scaleOut(tween(150), targetScale = 0.85f),
            ) {
                HeaderActionTile(
                    icon = Icons.Rounded.CheckBox,
                    contentDescription = "Массовый выбор дней",
                    active = selectionMode,
                    onClick = onToggleSelectionMode,
                    testTagName = "header_multiselect_button",
                )
            }
            AnimatedVisibility(
                visible = activeTab == AppTab.CALENDAR || activeTab == AppTab.ANALYTICS,
                enter = fadeIn(tween(180)) + scaleIn(tween(200), initialScale = 0.85f),
                exit = fadeOut(tween(140)) + scaleOut(tween(150), targetScale = 0.85f),
            ) {
                HeaderActionTile(
                    icon = Icons.Rounded.Share,
                    contentDescription = "Поделиться графиком",
                    active = false,
                    onClick = onOpenShareSheet,
                    testTagName = "header_share_button",
                )
            }

            val themeIcon = when (themeMode) {
                ThemeMode.AUTO -> Icons.Rounded.BrightnessAuto
                ThemeMode.LIGHT -> Icons.Rounded.LightMode
                ThemeMode.DARK -> Icons.Rounded.DarkMode
                ThemeMode.AMOLED -> Icons.Rounded.Contrast
                ThemeMode.MATERIAL_YOU -> Icons.Rounded.Palette
                ThemeMode.LIQUID_GLASS -> Icons.Rounded.AutoAwesome
            }
            HeaderActionTile(
                icon = themeIcon,
                contentDescription = "Оформление (${themeMode.labelRu})",
                active = true,
                onClick = onOpenAppearance,
                testTagName = "theme_toggle_button",
            )
        }
    }
}

@Composable
private fun HeaderActionTile(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    onClick: () -> Unit,
    testTagName: String,
) {
    val colors = LocalScheduleColors.current
    val corner = if (colors.isLiquidGlass) 13.dp else 12.dp
    val baseMod = if (colors.isLiquidGlass) {
        Modifier
            .size(40.dp)
            .mosaicGlassTile(
                cornerRadius = corner,
                fillTint = if (active) colors.primary.copy(alpha = 0.28f) else Color(0x30171A21),
                rimColor = if (active) colors.primary.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.35f),
                highlightStrength = 0.80f,
            )
            .springScaleClickable(pressedScale = 0.90f, onClick = onClick)
            .testTag(testTagName)
    } else {
        Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(corner))
            .background(if (active) colors.primarySoft else colors.card)
            .border(
                width = 1.dp,
                color = if (active) colors.primary.copy(alpha = 0.45f) else colors.border,
                shape = RoundedCornerShape(corner),
            )
            .springScaleClickable(pressedScale = 0.90f, onClick = onClick)
            .testTag(testTagName)
    }

    Box(modifier = baseMod, contentAlignment = Alignment.Center) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (active) colors.primary else colors.muted,
            modifier = Modifier.size(20.dp),
        )
    }
}

private fun tabIcons(tab: AppTab): Pair<ImageVector, ImageVector> = when (tab) {
    AppTab.CALENDAR -> Icons.Rounded.CalendarMonth to Icons.Outlined.CalendarMonth
    AppTab.ANALYTICS -> Icons.Rounded.BarChart to Icons.Outlined.BarChart
    AppTab.NOTES -> Icons.Rounded.EditNote to Icons.Outlined.EditNote
    AppTab.SETTINGS -> Icons.Rounded.Settings to Icons.Outlined.Settings
}

/**
 * Cyclic Rotating-Accordion Floating Dockbar + Compact Pull-to-Hide Handle ("язычок").
 * - Horizontal swipe or tapping side tabs cyclically rotates the active tab into the wide center pill.
 * - Vertical pull down/up (or tap) on the compact bottom handle hides or reveals the dockbar.
 * - Uses navigationBarsPadding() so both gesture navigation and 3-button Android bars remain completely unobstructed.
 */
@Composable
private fun AppBottomNavBar(
    activeTab: AppTab,
    notesCount: Int,
    isHidden: Boolean,
    onSelectTab: (AppTab) -> Unit,
    onSetHidden: (Boolean) -> Unit,
) {
    val colors = LocalScheduleColors.current
    val haptics = LocalHapticFeedback.current
    val tabs = AppTab.entries
    val activeIdx = tabs.indexOf(activeTab).coerceAtLeast(0)
    val prevTab = tabs[(activeIdx - 1 + tabs.size) % tabs.size]
    val nextTab = tabs[(activeIdx + 1) % tabs.size]
    val oppositeTab = tabs[(activeIdx + 2) % tabs.size]

    var rotateDir by remember { mutableIntStateOf(1) }
    var horizDragAccum by remember { mutableFloatStateOf(0f) }
    var vertDragAccum by remember { mutableFloatStateOf(0f) }

    fun rotateTo(target: AppTab, direction: Int) {
        rotateDir = direction
        if (target != activeTab) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onSelectTab(target)
        }
    }

    val outerCorner = if (colors.isLiquidGlass) 26.dp else 22.dp
    val innerCorner = if (colors.isLiquidGlass) 20.dp else 16.dp

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp)
            .padding(bottom = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Compact Pull-to-Hide / Pull-to-Reveal Handle ("язычок")
        Box(
            modifier = Modifier
                .width(104.dp)
                .height(28.dp)
                .pointerInput(isHidden) {
                    detectVerticalDragGestures(
                        onDragStart = { vertDragAccum = 0f },
                        onVerticalDrag = { _, dragAmount ->
                            vertDragAccum += dragAmount
                        },
                        onDragEnd = {
                            if (!isHidden && vertDragAccum > 24f) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSetHidden(true)
                            } else if (isHidden && vertDragAccum < -20f) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSetHidden(false)
                            }
                            vertDragAccum = 0f
                        },
                        onDragCancel = { vertDragAccum = 0f },
                    )
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSetHidden(!isHidden)
                }
                .testTag("dock_visibility_handle"),
            contentAlignment = Alignment.Center,
        ) {
            val handleBg = when {
                colors.isLiquidGlass -> Color(0x52171B24)
                colors.isAmoled -> Color(0xFF0A0C10)
                else -> colors.card
            }
            val handleBorder = when {
                colors.isLiquidGlass -> colors.primary.copy(alpha = 0.45f)
                else -> colors.border
            }
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(99.dp))
                    .background(handleBg)
                    .border(1.dp, handleBorder, RoundedCornerShape(99.dp))
                    .padding(horizontal = 14.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Box(
                    modifier = Modifier
                        .width(18.dp)
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(colors.muted.copy(alpha = 0.65f)),
                )
                Icon(
                    imageVector = if (isHidden) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                    contentDescription = if (isHidden) "Показать нижнюю панель" else "Скрыть нижнюю панель",
                    tint = if (isHidden) colors.primary else colors.muted,
                    modifier = Modifier.size(16.dp),
                )
            }
        }

        // Collapsible Rotating-Accordion Dockbar
        AnimatedVisibility(
            visible = !isHidden,
            enter = expandVertically(
                animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f),
                expandFrom = Alignment.Bottom,
            ) + fadeIn(tween(170)),
            exit = shrinkVertically(
                animationSpec = spring(dampingRatio = 0.85f, stiffness = 460f),
                shrinkTowards = Alignment.Bottom,
            ) + fadeOut(tween(140)),
        ) {
            val dockBaseMod = when {
                colors.isLiquidGlass -> Modifier
                    .padding(top = 2.dp)
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .liquidGlassSurface(
                        cornerRadius = outerCorner,
                        tint = Color(0x46141720),
                        highlightStrength = 0.86f,
                        accentRim = colors.primary.copy(alpha = 0.55f),
                    )
                    .padding(horizontal = 6.dp, vertical = 6.dp)

                colors.isAmoled -> Modifier
                    .padding(top = 2.dp)
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .clip(RoundedCornerShape(outerCorner))
                    .background(Color(0xFF050608))
                    .border(1.dp, Color(0xFF232630), RoundedCornerShape(outerCorner))
                    .padding(horizontal = 6.dp, vertical = 6.dp)

                colors.isDark -> Modifier
                    .padding(top = 2.dp)
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .shadow(elevation = 6.dp, shape = RoundedCornerShape(outerCorner), clip = false)
                    .clip(RoundedCornerShape(outerCorner))
                    .background(colors.card)
                    .border(1.dp, colors.border, RoundedCornerShape(outerCorner))
                    .padding(horizontal = 6.dp, vertical = 6.dp)

                else -> Modifier
                    .padding(top = 2.dp)
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .shadow(
                        elevation = 8.dp,
                        shape = RoundedCornerShape(outerCorner),
                        ambientColor = Color.Black.copy(alpha = 0.10f),
                        spotColor = Color.Black.copy(alpha = 0.12f),
                        clip = false,
                    )
                    .clip(RoundedCornerShape(outerCorner))
                    .background(colors.card)
                    .border(1.dp, colors.border, RoundedCornerShape(outerCorner))
                    .padding(horizontal = 6.dp, vertical = 6.dp)
            }

            Column(
                modifier = dockBaseMod
                    .pointerInput(activeTab) {
                        detectHorizontalDragGestures(
                            onDragStart = { horizDragAccum = 0f },
                            onHorizontalDrag = { _, dragAmount ->
                                horizDragAccum += dragAmount
                            },
                            onDragEnd = {
                                when {
                                    horizDragAccum < -42f -> rotateTo(nextTab, direction = 1)
                                    horizDragAccum > 42f -> rotateTo(prevTab, direction = -1)
                                }
                                horizDragAccum = 0f
                            },
                            onDragCancel = { horizDragAccum = 0f },
                        )
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                AnimatedContent(
                    targetState = activeTab,
                    transitionSpec = {
                        val enterSlide: (Int) -> Int = { w -> (w * 0.18f).toInt() * rotateDir }
                        val exitSlide: (Int) -> Int = { w -> -(w * 0.16f).toInt() * rotateDir }
                        (fadeIn(tween(190, easing = FastOutSlowInEasing)) +
                            slideInHorizontally(tween(220, easing = FastOutSlowInEasing), enterSlide))
                            .togetherWith(
                                fadeOut(tween(130, easing = FastOutSlowInEasing)) +
                                    slideOutHorizontally(tween(170, easing = FastOutSlowInEasing), exitSlide)
                            )
                    },
                    label = "cyclic_dock_wheel",
                ) { centerTab ->
                    val cIdx = tabs.indexOf(centerTab).coerceAtLeast(0)
                    val leftTab = tabs[(cIdx - 1 + tabs.size) % tabs.size]
                    val rightTab = tabs[(cIdx + 1) % tabs.size]

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        // Left cyclic side tab
                        DockSideSlot(
                            tab = leftTab,
                            notesCount = notesCount,
                            corner = innerCorner,
                            onClick = { rotateTo(leftTab, direction = -1) },
                            modifier = Modifier.weight(1f),
                        )

                        // Wide expanded CENTER active accordion pill
                        DockCenterActiveSlot(
                            tab = centerTab,
                            notesCount = notesCount,
                            corner = innerCorner,
                            onClick = { /* already active in center */ },
                            modifier = Modifier.weight(1.95f),
                        )

                        // Right cyclic side tab
                        DockSideSlot(
                            tab = rightTab,
                            notesCount = notesCount,
                            corner = innerCorner,
                            onClick = { rotateTo(rightTab, direction = 1) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(5.dp))

                // Compact 4-dot cyclic position strip (tapping opposite dot jumps straight to 4th tab)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    tabs.forEach { tab ->
                        val isCurrent = tab == activeTab
                        val isOppositeWithUnread = tab == oppositeTab && tab == AppTab.NOTES && notesCount > 0
                        val dotWidth by animateDpAsState(
                            targetValue = if (isCurrent) 20.dp else 6.dp,
                            animationSpec = spring(dampingRatio = 0.72f, stiffness = 460f),
                            label = "dock_dot_w_${tab.name}",
                        )
                        val dotColor by animateColorAsState(
                            targetValue = when {
                                isCurrent -> colors.primary
                                isOppositeWithUnread -> colors.noteDot
                                else -> colors.muted.copy(alpha = 0.35f)
                            },
                            animationSpec = tween(180),
                            label = "dock_dot_c_${tab.name}",
                        )
                        Box(
                            modifier = Modifier
                                .width(dotWidth)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                ) {
                                    val dir = if (tab == prevTab) -1 else 1
                                    rotateTo(tab, direction = dir)
                                }
                                .testTag("dock_dot_${tab.name.lowercase()}"),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DockCenterActiveSlot(
    tab: AppTab,
    notesCount: Int,
    corner: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalScheduleColors.current
    val (filledIcon, _) = tabIcons(tab)
    val contentTint = when {
        colors.isLiquidGlass -> Color.White
        !colors.isDark -> colors.onPrimary
        else -> colors.primary
    }

    val pillMod = when {
        colors.isLiquidGlass -> modifier
            .fillMaxHeight()
            .mosaicGlassTile(
                cornerRadius = corner,
                fillTint = colors.primary.copy(alpha = 0.34f),
                rimColor = colors.primary.copy(alpha = 0.80f),
                highlightStrength = 0.95f,
            )

        colors.isAmoled -> modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(corner))
            .background(colors.primarySoft)
            .border(1.dp, colors.primary.copy(alpha = 0.48f), RoundedCornerShape(corner))

        colors.isDark -> modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(corner))
            .background(colors.primarySoft)
            .border(1.dp, colors.primary.copy(alpha = 0.28f), RoundedCornerShape(corner))

        else -> modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(corner))
            .background(colors.primary)
    }

    Row(
        modifier = pillMod
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .testTag("nav_tab_${tab.name.lowercase()}")
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        DockTabIcon(
            tab = tab,
            icon = filledIcon,
            tint = contentTint,
            notesCount = notesCount,
            sizeDp = 21,
        )
        Spacer(modifier = Modifier.width(7.dp))
        Text(
            text = tab.labelRu,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = contentTint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun DockSideSlot(
    tab: AppTab,
    notesCount: Int,
    corner: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalScheduleColors.current
    val (_, outlinedIcon) = tabIcons(tab)
    val tint = if (colors.isLiquidGlass) Color(0xFFBFC6D4) else colors.muted

    Column(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(corner))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .testTag("nav_tab_${tab.name.lowercase()}")
            .padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        DockTabIcon(
            tab = tab,
            icon = outlinedIcon,
            tint = tint,
            notesCount = notesCount,
            sizeDp = 19,
        )
        Spacer(modifier = Modifier.height(1.dp))
        Text(
            text = tab.labelRu,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Medium,
            color = tint.copy(alpha = 0.88f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun DockTabIcon(
    tab: AppTab,
    icon: ImageVector,
    tint: Color,
    notesCount: Int,
    sizeDp: Int,
) {
    val colors = LocalScheduleColors.current
    if (tab == AppTab.NOTES && notesCount > 0) {
        BadgedBox(
            badge = {
                Badge(
                    containerColor = colors.noteDot,
                    contentColor = Color.White,
                ) {
                    Text(notesCount.coerceAtMost(99).toString(), fontSize = 9.sp)
                }
            }
        ) {
            Icon(
                imageVector = icon,
                contentDescription = tab.labelRu,
                tint = tint,
                modifier = Modifier.size(sizeDp.dp),
            )
        }
    } else {
        Icon(
            imageVector = icon,
            contentDescription = tab.labelRu,
            tint = tint,
            modifier = Modifier.size(sizeDp.dp),
        )
    }
}

@Composable
private fun AppNavRail(
    activeTab: AppTab,
    notesCount: Int,
    onSelectTab: (AppTab) -> Unit,
) {
    val colors = LocalScheduleColors.current
    val railBg = when {
        colors.isLiquidGlass -> Color(0x4514171E)
        colors.isAmoled -> Color(0xFF050608)
        else -> colors.card
    }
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
                        DockTabIcon(
                            tab = tab,
                            icon = if (selected) filledIcon else outlinedIcon,
                            tint = if (selected) colors.primary else colors.muted,
                            notesCount = notesCount,
                            sizeDp = 22,
                        )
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
 * Calm, neutral smoky-titanium atmospheric backdrop for Liquid Glass:
 * deep anthracite-to-graphite gradient with gentle drifting silver-frost and subtle jewel-accent refraction.
 */
@Composable
private fun LiquidGlassBackdrop(
    accentTint: Color,
    modifier: Modifier = Modifier,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "liquid_glass_ambient")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "glass_caustic_phase",
    )

    Canvas(modifier = modifier) {
        val driftX = cos(phase) * size.width * 0.06f
        val driftY = sin(phase) * size.height * 0.03f

        // Base neutral smoky titanium-graphite canvas
        drawRect(
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to Color(0xFF1D2028),
                    0.24f to Color(0xFF151820),
                    0.58f to Color(0xFF101319),
                    1.0f to Color(0xFF0B0D11),
                ),
            )
        )

        // Soft silver-frost + subtle accent ambient highlight across upper edge
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    accentTint.copy(alpha = 0.13f),
                    Color(0x1494A3B8),
                    Color.Transparent,
                ),
                center = Offset(size.width * 0.50f + driftX, size.height * 0.06f),
                radius = size.maxDimension * 0.56f,
            ),
            radius = size.maxDimension * 0.56f,
            center = Offset(size.width * 0.50f + driftX, size.height * 0.06f),
        )

        // Subtle cool titanium sheen on right mid-band
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0x18CBD5E1),
                    accentTint.copy(alpha = 0.07f),
                    Color.Transparent,
                ),
                center = Offset(size.width * 0.86f - driftX * 0.7f, size.height * 0.40f + driftY),
                radius = size.maxDimension * 0.42f,
            ),
            radius = size.maxDimension * 0.42f,
            center = Offset(size.width * 0.86f - driftX * 0.7f, size.height * 0.40f + driftY),
        )

        // Subtle muted glow behind floating dockbar
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    accentTint.copy(alpha = 0.12f),
                    Color(0x0B334155),
                    Color.Transparent,
                ),
                center = Offset(size.width * 0.36f + driftX * 0.6f, size.height * 0.94f - driftY * 0.5f),
                radius = size.maxDimension * 0.44f,
            ),
            radius = size.maxDimension * 0.44f,
            center = Offset(size.width * 0.36f + driftX * 0.6f, size.height * 0.94f - driftY * 0.5f),
        )
    }
}
