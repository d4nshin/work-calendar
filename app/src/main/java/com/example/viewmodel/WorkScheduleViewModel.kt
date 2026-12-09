package com.example.viewmodel

import android.app.Application
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ScheduleExporter
import com.example.data.ScheduleStorage
import com.example.model.AccentPalette
import com.example.model.CustomDayColor
import com.example.model.CustomDayPreset
import com.example.model.CyclicPreset
import com.example.model.DayOverride
import com.example.model.MonthStats
import com.example.model.NoteEntry
import com.example.model.PersistedAppState
import com.example.model.ReminderConfig
import com.example.model.ResolvedDay
import com.example.model.SalaryBreakdown
import com.example.model.SalaryConfig
import com.example.model.ScheduleConfig
import com.example.model.ScheduleEngine
import com.example.model.ScheduleMode
import com.example.model.ShiftTimes
import com.example.model.ShiftType
import com.example.model.SimpleDate
import com.example.model.ThemeMode
import com.example.model.TodayStatusSummary
import com.example.model.WeekRow
import com.example.model.YearMonthSummary
import com.example.system.CompactScheduleWidgetProvider
import com.example.system.ShiftReminderScheduler
import com.example.system.WorkScheduleWidgetProvider
import kotlin.math.abs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppTab(val labelRu: String) {
    CALENDAR("Календарь"),
    ANALYTICS("Аналитика"),
    NOTES("Заметки"),
    SETTINGS("Настройки"),
}

@Immutable
data class WorkScheduleUiState(
    val isLoaded: Boolean = false,
    val activeTab: AppTab = AppTab.CALENDAR,
    val persisted: PersistedAppState = PersistedAppState(),
    val today: SimpleDate = SimpleDate.today(),
    val displayYear: Int = SimpleDate.today().year,
    val displayMonth: Int = SimpleDate.today().month,
    val highlightedWeekIndex: Int? = null,
    val editingDay: ResolvedDay? = null,
    val selectionMode: Boolean = false,
    val selectedDates: Set<SimpleDate> = emptySet(),
    val weeks: List<WeekRow> = emptyList(),
    val monthStats: MonthStats = ScheduleEngine.computeMonthStats(
        SimpleDate.today().year,
        SimpleDate.today().month,
        PersistedAppState(),
        SimpleDate.today(),
    ),
    val salaryBreakdown: SalaryBreakdown = ScheduleEngine.computeSalary(
        SimpleDate.today().year,
        SimpleDate.today().month,
        PersistedAppState(),
        SimpleDate.today(),
    ),
    val todayStatus: TodayStatusSummary = ScheduleEngine.computeTodayStatus(
        SimpleDate.today(),
        PersistedAppState(),
    ),
    val notes: List<NoteEntry> = emptyList(),
    val yearSummaries: List<YearMonthSummary> = emptyList(),
    val isSummaryExpanded: Boolean = false,
    val isNormDialogOpen: Boolean = false,
    val isAppearanceSheetOpen: Boolean = false,
    val isShareSheetOpen: Boolean = false,
    val isDockHidden: Boolean = false,
)

private data class NavState(
    val activeTab: AppTab = AppTab.CALENDAR,
    val displayYear: Int = SimpleDate.today().year,
    val displayMonth: Int = SimpleDate.today().month,
    val highlightedWeekIndex: Int? = null,
    val editingDate: SimpleDate? = null,
    val selectionMode: Boolean = false,
    val selectedDates: Set<SimpleDate> = emptySet(),
    val isSummaryExpanded: Boolean = false,
    val isNormDialogOpen: Boolean = false,
    val isAppearanceSheetOpen: Boolean = false,
    val isShareSheetOpen: Boolean = false,
    val isDockHidden: Boolean = false,
)

class WorkScheduleViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val storage = ScheduleStorage(appContext)

    private val persistedState = MutableStateFlow(PersistedAppState())
    private val isLoaded = MutableStateFlow(false)
    private val navState = MutableStateFlow(NavState())

    // Lightweight memoization caches to prevent recomputing adjacent pager pages & yearly chart
    private var cachedStateRef: PersistedAppState? = null
    private var cachedToday: SimpleDate = SimpleDate.today()
    private val monthWeeksCache = HashMap<Long, List<WeekRow>>(16)
    private var cachedYearKey: Int = -1
    private var cachedYearSummaries: List<YearMonthSummary> = emptyList()
    private var cachedNotes: List<NoteEntry> = emptyList()
    private var cachedTodayStatus: TodayStatusSummary? = null

    val uiState: StateFlow<WorkScheduleUiState> = combine(
        persistedState,
        navState,
        isLoaded,
    ) { persisted, nav, loaded ->
        val today = SimpleDate.today()
        ensureCacheValidity(persisted, today)

        val weeks = getCachedWeeks(nav.displayYear, nav.displayMonth, persisted, today)
        val stats = ScheduleEngine.computeMonthStats(nav.displayYear, nav.displayMonth, persisted, today)
        val salary = ScheduleEngine.computeSalary(nav.displayYear, nav.displayMonth, persisted, today)
        val editingResolved = nav.editingDate?.let { date ->
            ScheduleEngine.resolveDay(date, persisted, nav.displayMonth, today)
        }
        val clampedHighlight = nav.highlightedWeekIndex?.takeIf { it in weeks.indices }

        if (cachedYearKey != nav.displayYear) {
            cachedYearKey = nav.displayYear
            cachedYearSummaries = ScheduleEngine.computeYearSummaries(nav.displayYear, persisted, today)
        }

        val todayStatus = cachedTodayStatus ?: ScheduleEngine.computeTodayStatus(today, persisted).also {
            cachedTodayStatus = it
        }

        WorkScheduleUiState(
            isLoaded = loaded,
            activeTab = nav.activeTab,
            persisted = persisted,
            today = today,
            displayYear = nav.displayYear,
            displayMonth = nav.displayMonth,
            highlightedWeekIndex = clampedHighlight,
            editingDay = editingResolved,
            selectionMode = nav.selectionMode,
            selectedDates = nav.selectedDates,
            weeks = weeks,
            monthStats = stats,
            salaryBreakdown = salary,
            todayStatus = todayStatus,
            notes = cachedNotes,
            yearSummaries = cachedYearSummaries,
            isSummaryExpanded = nav.isSummaryExpanded,
            isNormDialogOpen = nav.isNormDialogOpen,
            isAppearanceSheetOpen = nav.isAppearanceSheetOpen,
            isShareSheetOpen = nav.isShareSheetOpen,
            isDockHidden = nav.isDockHidden,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = WorkScheduleUiState(),
    )

    init {
        viewModelScope.launch {
            val saved = storage.stateFlow.first()
            persistedState.value = saved
            isLoaded.value = true
            ShiftReminderScheduler.syncSchedule(appContext, saved.reminders)
        }
    }

    private fun ensureCacheValidity(persisted: PersistedAppState, today: SimpleDate) {
        if (cachedStateRef !== persisted || cachedToday != today) {
            cachedStateRef = persisted
            cachedToday = today
            monthWeeksCache.clear()
            cachedYearKey = -1
            cachedTodayStatus = ScheduleEngine.computeTodayStatus(today, persisted)
            cachedNotes = ScheduleEngine.collectAllNotes(persisted, today)
        }
    }

    fun getCachedWeeks(
        year: Int,
        month: Int,
        persisted: PersistedAppState = persistedState.value,
        today: SimpleDate = SimpleDate.today(),
    ): List<WeekRow> {
        ensureCacheValidity(persisted, today)
        val key = year.toLong() * 16L + month.toLong()
        return monthWeeksCache.getOrPut(key) {
            ScheduleEngine.buildMonthWeeks(year, month, persisted, today)
        }
    }

    private fun updatePersisted(
        syncReminders: Boolean = false,
        transform: (PersistedAppState) -> PersistedAppState,
    ) {
        val next = transform(persistedState.value)
        persistedState.value = next
        viewModelScope.launch {
            storage.saveState(next)
            WorkScheduleWidgetProvider.requestUpdate(appContext)
            CompactScheduleWidgetProvider.requestUpdate(appContext)
            if (syncReminders) {
                ShiftReminderScheduler.syncSchedule(appContext, next.reminders)
            }
        }
    }

    // --- Navigation & Tabs ---

    fun selectTab(tab: AppTab) {
        navState.update {
            it.copy(
                activeTab = tab,
                selectionMode = if (tab != AppTab.CALENDAR) false else it.selectionMode,
                selectedDates = if (tab != AppTab.CALENDAR) emptySet() else it.selectedDates,
            )
        }
    }

    fun setDockHidden(hidden: Boolean) {
        navState.update { it.copy(isDockHidden = hidden) }
    }

    fun toggleDockHidden() {
        navState.update { it.copy(isDockHidden = !it.isDockHidden) }
    }

    fun setDisplayMonth(year: Int, month: Int) {
        navState.update { nav ->
            if (nav.displayYear == year && nav.displayMonth == month) nav
            else nav.copy(
                displayYear = year,
                displayMonth = month,
                highlightedWeekIndex = null,
            )
        }
    }

    fun prevMonth() {
        val current = SimpleDate(navState.value.displayYear, navState.value.displayMonth, 1).plusMonths(-1)
        setDisplayMonth(current.year, current.month)
    }

    fun nextMonth() {
        val current = SimpleDate(navState.value.displayYear, navState.value.displayMonth, 1).plusMonths(1)
        setDisplayMonth(current.year, current.month)
    }

    fun goToToday() {
        val today = SimpleDate.today()
        setDisplayMonth(today.year, today.month)
    }

    fun toggleHighlightWeek(weekIndex: Int) {
        navState.update { nav ->
            nav.copy(
                highlightedWeekIndex = if (nav.highlightedWeekIndex == weekIndex) null else weekIndex
            )
        }
    }

    fun toggleCalendarSummaryExpanded() {
        navState.update { it.copy(isSummaryExpanded = !it.isSummaryExpanded) }
    }

    fun openNormEditor() {
        navState.update { it.copy(isNormDialogOpen = true) }
    }

    fun closeNormEditor() {
        navState.update { it.copy(isNormDialogOpen = false) }
    }

    fun saveHourTargets(year: Int, month: Int, customMonthTarget: Double?, weeklyTarget: Double) {
        val key = ScheduleEngine.monthKey(year, month)
        val clampedWeekly = weeklyTarget.coerceIn(0.0, 168.0)
        updatePersisted { state ->
            val nextTargets = state.customMonthlyTargets.toMutableMap()
            if (customMonthTarget == null) {
                nextTargets.remove(key)
            } else {
                nextTargets[key] = customMonthTarget.coerceIn(0.0, 744.0)
            }
            state.copy(
                customMonthlyTargets = nextTargets,
                weeklyTargetHours = clampedWeekly,
            )
        }
        closeNormEditor()
    }

    fun resetMonthTargetToRf(year: Int, month: Int) {
        val key = ScheduleEngine.monthKey(year, month)
        updatePersisted { state ->
            val nextTargets = state.customMonthlyTargets.toMutableMap()
            nextTargets.remove(key)
            state.copy(customMonthlyTargets = nextTargets)
        }
    }

    // --- Theme, Accent & Modals ---

    fun openAppearanceSheet() {
        navState.update { it.copy(isAppearanceSheetOpen = true) }
    }

    fun closeAppearanceSheet() {
        navState.update { it.copy(isAppearanceSheetOpen = false) }
    }

    fun openShareSheet() {
        navState.update { it.copy(isShareSheetOpen = true) }
    }

    fun closeShareSheet() {
        navState.update { it.copy(isShareSheetOpen = false) }
    }

    fun cycleTheme() {
        updatePersisted { it.copy(themeMode = it.themeMode.next()) }
    }

    fun setTheme(mode: ThemeMode) {
        updatePersisted { it.copy(themeMode = mode) }
    }

    fun setAccentPalette(accent: AccentPalette) {
        updatePersisted { it.copy(accentPalette = accent) }
    }

    fun setShowHolidays(enabled: Boolean) {
        updatePersisted { it.copy(showHolidays = enabled) }
    }

    // --- Single Day Modal Editor ---

    fun openDayEditor(date: SimpleDate) {
        navState.update { it.copy(editingDate = date) }
    }

    fun closeDayEditor() {
        navState.update { it.copy(editingDate = null) }
    }

    fun saveDayEdit(
        date: SimpleDate,
        selectedType: ShiftType,
        hours: Double,
        note: String,
        customLabel: String = "",
        customColorKey: String? = null,
    ) {
        val clampedHours = hours.coerceIn(0.0, 24.0)
        val cleanNote = note.trim()
        val cleanCustomLabel = if (selectedType == ShiftType.CUSTOM) customLabel.trim().take(20) else ""
        val resolvedColorKey = if (selectedType == ShiftType.CUSTOM) {
            CustomDayColor.fromKey(customColorKey).key
        } else null

        updatePersisted { state ->
            val baseType = ScheduleEngine.resolveBaseShift(date, state.schedule)
            val defaultForSelected = state.defaultHours.forType(selectedType)

            val overrideType = if (selectedType == ShiftType.CUSTOM || selectedType != baseType) selectedType else null
            val overrideHours = if (selectedType == ShiftType.CUSTOM) {
                clampedHours
            } else if (abs(clampedHours - defaultForSelected) > 0.001) {
                clampedHours
            } else {
                null
            }

            val existing = state.overrides[date.toKey()]
            val preserveRead = existing != null && existing.note.trim() == cleanNote && existing.noteRead && cleanNote.isNotEmpty()

            val override = DayOverride(
                type = overrideType,
                hours = overrideHours,
                note = cleanNote,
                noteRead = preserveRead,
                customLabel = cleanCustomLabel,
                customColorKey = resolvedColorKey,
            )
            val nextOverrides = state.overrides.toMutableMap()
            if (override.isEmpty()) {
                nextOverrides.remove(date.toKey())
            } else {
                nextOverrides[date.toKey()] = override
            }

            val nextRecents = if (selectedType == ShiftType.CUSTOM && cleanCustomLabel.isNotEmpty()) {
                upsertRecentCustomDay(
                    current = state.recentCustomDays,
                    name = cleanCustomLabel,
                    colorKey = resolvedColorKey ?: CustomDayColor.AMETHYST.key,
                    defaultHours = clampedHours,
                )
            } else {
                state.recentCustomDays
            }

            state.copy(
                overrides = nextOverrides,
                recentCustomDays = nextRecents,
            )
        }
        closeDayEditor()
    }

    fun updateCustomDayPreset(
        id: String,
        name: String,
        colorKey: String,
        defaultHours: Double? = null,
    ) {
        val cleanName = name.trim().take(20)
        if (cleanName.isEmpty()) return
        val validColor = CustomDayColor.fromKey(colorKey).key
        updatePersisted { state ->
            val next = state.recentCustomDays.map { preset ->
                if (preset.id == id) {
                    preset.copy(
                        name = cleanName,
                        colorKey = validColor,
                        defaultHours = defaultHours?.coerceIn(0.0, 24.0) ?: preset.defaultHours,
                    )
                } else {
                    preset
                }
            }
            state.copy(recentCustomDays = next)
        }
    }

    fun deleteCustomDayPreset(id: String) {
        updatePersisted { state ->
            state.copy(recentCustomDays = state.recentCustomDays.filterNot { it.id == id })
        }
    }

    private fun upsertRecentCustomDay(
        current: List<CustomDayPreset>,
        name: String,
        colorKey: String,
        defaultHours: Double,
    ): List<CustomDayPreset> {
        val existingMatch = current.firstOrNull { it.name.equals(name, ignoreCase = true) }
        val entry = CustomDayPreset(
            id = existingMatch?.id ?: "c_${System.currentTimeMillis()}",
            name = name,
            colorKey = colorKey,
            defaultHours = defaultHours,
        )
        val filtered = current.filterNot { it.id == entry.id || it.name.equals(name, ignoreCase = true) }
        return (listOf(entry) + filtered).take(10)
    }

    fun resetDayOverride(date: SimpleDate) {
        updatePersisted { state ->
            val nextOverrides = state.overrides.toMutableMap()
            nextOverrides.remove(date.toKey())
            state.copy(overrides = nextOverrides)
        }
        closeDayEditor()
    }

    fun deleteNoteOnly(date: SimpleDate) {
        updatePersisted { state ->
            val existing = state.overrides[date.toKey()] ?: return@updatePersisted state
            val updated = existing.copy(note = "", noteRead = false)
            val nextOverrides = state.overrides.toMutableMap()
            if (updated.isEmpty()) nextOverrides.remove(date.toKey())
            else nextOverrides[date.toKey()] = updated
            state.copy(overrides = nextOverrides)
        }
    }

    fun toggleNoteRead(date: SimpleDate) {
        updatePersisted { state ->
            val key = date.toKey()
            val existing = state.overrides[key] ?: return@updatePersisted state
            if (existing.note.isBlank()) return@updatePersisted state
            val nextOverrides = state.overrides.toMutableMap()
            nextOverrides[key] = existing.copy(noteRead = !existing.noteRead)
            state.copy(overrides = nextOverrides)
        }
    }

    fun markAllNotesRead() {
        updatePersisted { state ->
            val nextOverrides = state.overrides.mapValues { (_, ov) ->
                if (ov.note.isNotBlank() && !ov.noteRead) ov.copy(noteRead = true) else ov
            }
            state.copy(overrides = nextOverrides)
        }
    }

    // --- Batch Multi-Select Mode ---

    fun startSelectionWithDate(date: SimpleDate) {
        navState.update {
            it.copy(
                selectionMode = true,
                selectedDates = it.selectedDates + date,
                highlightedWeekIndex = null,
            )
        }
    }

    fun toggleSelectionMode() {
        navState.update {
            val nextMode = !it.selectionMode
            it.copy(
                selectionMode = nextMode,
                selectedDates = if (nextMode) it.selectedDates else emptySet(),
            )
        }
    }

    fun toggleDateInSelection(date: SimpleDate) {
        navState.update { nav ->
            val next = if (date in nav.selectedDates) {
                nav.selectedDates - date
            } else {
                nav.selectedDates + date
            }
            nav.copy(
                selectedDates = next,
                selectionMode = next.isNotEmpty() || nav.selectionMode,
            )
        }
    }

    fun fillRangeBetweenSelected() {
        val current = navState.value.selectedDates
        if (current.size < 2) return
        val minDate = current.min()
        val maxDate = current.max()
        val spanDays = minDate.daysUntil(maxDate).coerceAtMost(90L)
        val filled = (0L..spanDays).map { minDate.plusDays(it) }.toSet()
        navState.update { it.copy(selectedDates = filled) }
    }

    fun clearSelection() {
        navState.update { it.copy(selectionMode = false, selectedDates = emptySet()) }
    }

    fun applyShiftToSelected(
        type: ShiftType,
        customLabel: String = "",
        customColorKey: String? = null,
        customHours: Double? = null,
    ) {
        val dates = navState.value.selectedDates
        if (dates.isEmpty()) return

        val cleanLabel = if (type == ShiftType.CUSTOM) customLabel.trim().take(20) else ""
        val validColor = if (type == ShiftType.CUSTOM) CustomDayColor.fromKey(customColorKey).key else null

        updatePersisted { state ->
            val nextOverrides = state.overrides.toMutableMap()
            dates.forEach { date ->
                val key = date.toKey()
                val existing = nextOverrides[key]
                val existingNote = existing?.note.orEmpty()
                val existingRead = existing?.noteRead == true
                val baseType = ScheduleEngine.resolveBaseShift(date, state.schedule)
                val overrideType = if (type == ShiftType.CUSTOM || type != baseType) type else null
                val ov = DayOverride(
                    type = overrideType,
                    hours = if (type == ShiftType.CUSTOM) (customHours ?: 0.0).coerceIn(0.0, 24.0) else null,
                    note = existingNote,
                    noteRead = existingRead && existingNote.isNotBlank(),
                    customLabel = cleanLabel,
                    customColorKey = validColor,
                )
                if (ov.isEmpty()) nextOverrides.remove(key)
                else nextOverrides[key] = ov
            }
            val nextRecents = if (type == ShiftType.CUSTOM && cleanLabel.isNotEmpty()) {
                upsertRecentCustomDay(
                    current = state.recentCustomDays,
                    name = cleanLabel,
                    colorKey = validColor ?: CustomDayColor.AMETHYST.key,
                    defaultHours = (customHours ?: 0.0).coerceIn(0.0, 24.0),
                )
            } else {
                state.recentCustomDays
            }
            state.copy(
                overrides = nextOverrides,
                recentCustomDays = nextRecents,
            )
        }
        clearSelection()
    }

    fun resetSelectedOverrides() {
        val dates = navState.value.selectedDates
        if (dates.isEmpty()) return
        updatePersisted { state ->
            val nextOverrides = state.overrides.toMutableMap()
            dates.forEach { nextOverrides.remove(it.toKey()) }
            state.copy(overrides = nextOverrides)
        }
        clearSelection()
    }

    // --- Primary Schedule Configuration ---

    fun setScheduleMode(mode: ScheduleMode) {
        updatePersisted { state ->
            state.copy(schedule = state.schedule.copy(mode = mode))
        }
    }

    fun applyCyclicPreset(preset: CyclicPreset) {
        updatePersisted { state ->
            state.copy(
                schedule = state.schedule.copy(
                    mode = ScheduleMode.CYCLIC,
                    cycle = preset.cycle,
                )
            )
        }
    }

    fun applyCustomXY(workDays: Int, offDays: Int, workType: ShiftType) {
        val w = workDays.coerceIn(1, 31)
        val o = offDays.coerceIn(0, 31)
        val cycle = List(w) { workType } + List(o) { ShiftType.OFF }
        if (cycle.isEmpty()) return
        updatePersisted { state ->
            state.copy(
                schedule = state.schedule.copy(
                    mode = ScheduleMode.CYCLIC,
                    cycle = cycle,
                )
            )
        }
    }

    fun setCycleDayType(index: Int, type: ShiftType) {
        updatePersisted { state ->
            val current = state.schedule.cycle.toMutableList()
            if (index !in current.indices) return@updatePersisted state
            current[index] = type
            state.copy(schedule = state.schedule.copy(cycle = current))
        }
    }

    fun addCycleDay(type: ShiftType) {
        updatePersisted { state ->
            if (state.schedule.cycle.size >= 31) return@updatePersisted state
            state.copy(schedule = state.schedule.copy(cycle = state.schedule.cycle + type))
        }
    }

    fun removeCycleDay(index: Int) {
        updatePersisted { state ->
            val current = state.schedule.cycle
            if (current.size <= 1 || index !in current.indices) return@updatePersisted state
            val next = current.toMutableList().apply { removeAt(index) }
            state.copy(schedule = state.schedule.copy(cycle = next))
        }
    }

    fun setStartDate(date: SimpleDate) {
        updatePersisted { state ->
            state.copy(schedule = state.schedule.copy(startDate = date))
        }
    }

    fun setWeeklyDayType(dayIndex: Int, type: ShiftType) {
        updatePersisted { state ->
            val current = state.schedule.weeklyPattern.toMutableList()
            if (dayIndex !in 0..6) return@updatePersisted state
            current[dayIndex] = type
            state.copy(schedule = state.schedule.copy(weeklyPattern = current))
        }
    }

    fun applyWeeklyPreset(pattern: List<ShiftType>, defaultDayHours: Double? = null) {
        if (pattern.size != 7) return
        updatePersisted { state ->
            val nextHours = if (defaultDayHours != null) {
                state.defaultHours.copy(day = defaultDayHours)
            } else {
                state.defaultHours
            }
            state.copy(
                schedule = state.schedule.copy(
                    mode = ScheduleMode.WEEKLY,
                    weeklyPattern = pattern,
                ),
                defaultHours = nextHours,
            )
        }
    }

    fun updateDefaultHours(
        day: Double? = null,
        night: Double? = null,
        full: Double? = null,
        extra: Double? = null,
    ) {
        updatePersisted { state ->
            state.copy(
                defaultHours = state.defaultHours.copy(
                    day = day?.coerceIn(0.0, 24.0) ?: state.defaultHours.day,
                    night = night?.coerceIn(0.0, 24.0) ?: state.defaultHours.night,
                    full = full?.coerceIn(0.0, 24.0) ?: state.defaultHours.full,
                    extra = extra?.coerceIn(0.0, 24.0) ?: state.defaultHours.extra,
                )
            )
        }
    }

    fun updateShiftTimes(transform: (ShiftTimes) -> ShiftTimes) {
        updatePersisted { state ->
            state.copy(shiftTimes = transform(state.shiftTimes))
        }
    }

    // --- Salary Configuration ---

    fun updateSalary(transform: (SalaryConfig) -> SalaryConfig) {
        updatePersisted { state ->
            state.copy(salary = transform(state.salary))
        }
    }

    // --- Second Schedule ---

    fun setSecondScheduleEnabled(enabled: Boolean) {
        updatePersisted { state ->
            state.copy(secondSchedule = state.secondSchedule.copy(enabled = enabled))
        }
    }

    fun setSecondScheduleName(name: String) {
        updatePersisted { state ->
            state.copy(secondSchedule = state.secondSchedule.copy(name = name))
        }
    }

    fun updateSecondSchedule(transform: (ScheduleConfig) -> ScheduleConfig) {
        updatePersisted { state ->
            state.copy(
                secondSchedule = state.secondSchedule.copy(
                    schedule = transform(state.secondSchedule.schedule)
                )
            )
        }
    }

    fun applySecondCustomXY(workDays: Int, offDays: Int, workType: ShiftType) {
        val w = workDays.coerceIn(1, 31)
        val o = offDays.coerceIn(0, 31)
        val cycle = List(w) { workType } + List(o) { ShiftType.OFF }
        if (cycle.isEmpty()) return
        updateSecondSchedule {
            it.copy(mode = ScheduleMode.CYCLIC, cycle = cycle)
        }
    }

    // --- Reminders ---

    fun updateReminders(transform: (ReminderConfig) -> ReminderConfig) {
        updatePersisted(syncReminders = true) { state ->
            state.copy(reminders = transform(state.reminders))
        }
    }

    fun sendTestNotification(): Boolean {
        return ShiftReminderScheduler.postTomorrowNotification(
            context = appContext,
            state = persistedState.value,
            forceShow = true,
        )
    }

    // --- Export, Backup & Reset ---

    fun buildShareMonthText(): String {
        val nav = navState.value
        return ScheduleExporter.buildMonthShareText(
            year = nav.displayYear,
            month = nav.displayMonth,
            state = persistedState.value,
            today = SimpleDate.today(),
        )
    }

    fun buildMonthIcs(): String {
        val nav = navState.value
        return ScheduleExporter.buildMonthIcs(
            year = nav.displayYear,
            month = nav.displayMonth,
            state = persistedState.value,
            today = SimpleDate.today(),
        )
    }

    fun exportBackupJson(): String =
        ScheduleStorage.encodeState(persistedState.value, pretty = true)

    fun importBackupJson(raw: String): Boolean {
        val decoded = ScheduleStorage.decodeState(raw) ?: return false
        updatePersisted(syncReminders = true) { decoded }
        return true
    }

    fun clearCurrentMonthOverrides() {
        val year = navState.value.displayYear
        val month = navState.value.displayMonth
        val prefix = "%04d-%02d-".format(year, month)
        updatePersisted { state ->
            val nextOverrides = state.overrides.filterKeys { !it.startsWith(prefix) }
            state.copy(overrides = nextOverrides)
        }
    }

    fun resetAllData() {
        val preservedTheme = persistedState.value.themeMode
        val preservedAccent = persistedState.value.accentPalette
        updatePersisted(syncReminders = true) {
            PersistedAppState(
                themeMode = preservedTheme,
                accentPalette = preservedAccent,
            )
        }
        goToToday()
    }
}
