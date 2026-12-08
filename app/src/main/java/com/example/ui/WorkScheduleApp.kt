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
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.EditNote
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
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

    // Quick Appearance (Themes + 6 Accents) Sheet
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
            .liquidGlassSurface(
                cornerRadius = corner,
                tint = if (active) colors.primary.copy(alpha = 0.24f) else Color(0x30171A21),
                highlightStrength = 0.72f,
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
 * Unified floating island dockbar across ALL themes (Light, Dark, AMOLED, Material You, Liquid Glass)
 * with spring-animated gliding active indicator and explicit navigationBarsPadding().
 */
@Composable
private fun AppBottomNavBar(
    activeTab: AppTab,
    notesCount: Int,
    onSelectTab: (AppTab) -> Unit,
) {
    val colors = LocalScheduleColors.current
    val haptics = LocalHapticFeedback.current
    val tabs = AppTab.entries
    val selectedIndex = tabs.indexOf(activeTab).coerceAtLeast(0)

    val outerCorner = if (colors.isLiquidGlass) 28.dp else 22.dp
    val innerCorner = if (colors.isLiquidGlass) 23.dp else 17.dp

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        val dockBaseMod = when {
            colors.isLiquidGlass -> Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .height(64.dp)
                .liquidGlassSurface(
                    cornerRadius = outerCorner,
                    tint = Color(0x4214171E),
                    highlightStrength = 0.85f,
                )
                .padding(5.dp)

            colors.isAmoled -> Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .height(64.dp)
                .clip(RoundedCornerShape(outerCorner))
                .background(Color(0xFF050608))
                .border(1.dp, Color(0xFF232630), RoundedCornerShape(outerCorner))
                .padding(5.dp)

            colors.isDark -> Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .height(64.dp)
                .shadow(elevation = 6.dp, shape = RoundedCornerShape(outerCorner), clip = false)
                .clip(RoundedCornerShape(outerCorner))
                .background(colors.card)
                .border(1.dp, colors.border, RoundedCornerShape(outerCorner))
                .padding(5.dp)

            else -> Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .height(64.dp)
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
                .padding(5.dp)
        }

        BoxWithConstraints(modifier = dockBaseMod) {
            val slotWidth = maxWidth / tabs.size
            val indicatorX by animateDpAsState(
                targetValue = slotWidth * selectedIndex,
                animationSpec = spring(
                    dampingRatio = 0.74f,
                    stiffness = 410f,
                ),
                label = "floating_dock_indicator",
            )

            // Gliding active tab capsule tailored per theme
            val indicatorMod = when {
                colors.isLiquidGlass -> Modifier
                    .offset(x = indicatorX)
                    .width(slotWidth)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(innerCorner))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.18f),
                                colors.primary.copy(alpha = 0.24f),
                            )
                        )
                    )
                    .border(
                        width = 0.85.dp,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.48f),
                                colors.primary.copy(alpha = 0.28f),
                            )
                        ),
                        shape = RoundedCornerShape(innerCorner),
                    )

                colors.isAmoled -> Modifier
                    .offset(x = indicatorX)
                    .width(slotWidth)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(innerCorner))
                    .background(colors.primarySoft)
                    .border(
                        width = 1.dp,
                        color = colors.primary.copy(alpha = 0.42f),
                        shape = RoundedCornerShape(innerCorner),
                    )

                colors.isDark -> Modifier
                    .offset(x = indicatorX)
                    .width(slotWidth)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(innerCorner))
                    .background(colors.primarySoft)

                else -> Modifier
                    .offset(x = indicatorX)
                    .width(slotWidth)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(innerCorner))
                    .background(colors.primary)
            }

            Box(modifier = indicatorMod)

            Row(modifier = Modifier.fillMaxSize()) {
                tabs.forEach { tab ->
                    val selected = tab == activeTab
                    val (filledIcon, outlinedIcon) = tabIcons(tab)
                    val iconScale by animateFloatAsState(
                        targetValue = if (selected) 1.10f else 1f,
                        animationSpec = spring(dampingRatio = 0.54f, stiffness = 460f),
                        label = "dock_tab_scale_${tab.name}",
                    )
                    val targetTint = when {
                        colors.isLiquidGlass -> if (selected) Color.White else Color(0xFFBDC4D2)
                        !colors.isDark -> if (selected) colors.onPrimary else colors.muted
                        else -> if (selected) colors.primary else colors.muted
                    }
                    val tint by animateColorAsState(
                        targetValue = targetTint,
                        animationSpec = tween(180),
                        label = "dock_tab_tint_${tab.name}",
                    )
                    val interaction = remember { MutableInteractionSource() }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(innerCorner))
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
 * Calm, neutral smoky-titanium atmospheric backdrop for Liquid Glass (Variant A):
 * deep anthracite-to-graphite gradient with gentle drifting silver-frost ambient light
 * so shift colors remain the crisp focal point.
 */
@Composable
private fun LiquidGlassBackdrop(modifier: Modifier = Modifier) {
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
                    0.0f to Color(0xFF1F232B),
                    0.22f to Color(0xFF171A21),
                    0.56f to Color(0xFF12141A),
                    1.0f to Color(0xFF0C0E12),
                ),
            )
        )

        // Soft silver-frost ambient highlight across upper edge
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0x2AE2E8F0),
                    Color(0x1294A3B8),
                    Color.Transparent,
                ),
                center = Offset(size.width * 0.50f + driftX, size.height * 0.05f),
                radius = size.maxDimension * 0.58f,
            ),
            radius = size.maxDimension * 0.58f,
            center = Offset(size.width * 0.50f + driftX, size.height * 0.05f),
        )

        // Subtle cool titanium sheen on right mid-band
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0x1CCBD5E1),
                    Color(0x0A64748B),
                    Color.Transparent,
                ),
                center = Offset(size.width * 0.86f - driftX * 0.7f, size.height * 0.38f + driftY),
                radius = size.maxDimension * 0.42f,
            ),
            radius = size.maxDimension * 0.42f,
            center = Offset(size.width * 0.86f - driftX * 0.7f, size.height * 0.38f + driftY),
        )

        // Subtle muted graphite-silver glow behind floating dockbar
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0x1EE2E8F0),
                    Color(0x0B334155),
                    Color.Transparent,
                ),
                center = Offset(size.width * 0.34f + driftX * 0.6f, size.height * 0.94f - driftY * 0.5f),
                radius = size.maxDimension * 0.44f,
            ),
            radius = size.maxDimension * 0.44f,
            center = Offset(size.width * 0.34f + driftX * 0.6f, size.height * 0.94f - driftY * 0.5f),
        )
    }
}
