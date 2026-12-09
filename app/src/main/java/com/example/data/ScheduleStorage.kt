package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AccentPalette
import com.example.model.CustomDayColor
import com.example.model.CustomDayPreset
import com.example.model.DayOverride
import com.example.model.DefaultHours
import com.example.model.PayMode
import com.example.model.PersistedAppState
import com.example.model.ReminderConfig
import com.example.model.SalaryConfig
import com.example.model.ScheduleConfig
import com.example.model.ScheduleMode
import com.example.model.SecondScheduleConfig
import com.example.model.ShiftTimes
import com.example.model.ShiftType
import com.example.model.SimpleDate
import com.example.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.workScheduleDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "work_schedule_local_storage"
)

class ScheduleStorage(private val context: Context) {

    private val stateKey = stringPreferencesKey("work_schedule_state_v1")

    val stateFlow: Flow<PersistedAppState> = context.workScheduleDataStore.data.map { prefs ->
        val raw = prefs[stateKey]
        if (raw.isNullOrBlank()) {
            PersistedAppState()
        } else {
            decodeState(raw) ?: PersistedAppState()
        }
    }

    suspend fun saveState(state: PersistedAppState) {
        val json = encodeState(state)
        context.workScheduleDataStore.edit { prefs ->
            prefs[stateKey] = json
        }
    }

    companion object {
        fun encodeState(state: PersistedAppState, pretty: Boolean = false): String {
            val root = JSONObject()
            root.put("version", 4)
            root.put("themeMode", state.themeMode.key)
            root.put("accentPalette", state.accentPalette.key)
            root.put("showHolidays", state.showHolidays)
            root.put("schedule", encodeSchedule(state.schedule))
            root.put(
                "defaultHours",
                JSONObject().apply {
                    put("day", state.defaultHours.day)
                    put("night", state.defaultHours.night)
                    put("full", state.defaultHours.full)
                    put("extra", state.defaultHours.extra)
                }
            )
            root.put(
                "shiftTimes",
                JSONObject().apply {
                    put("dayRange", state.shiftTimes.dayRange)
                    put("nightRange", state.shiftTimes.nightRange)
                    put("fullRange", state.shiftTimes.fullRange)
                    put("extraRange", state.shiftTimes.extraRange)
                }
            )
            root.put(
                "overrides",
                JSONObject().apply {
                    state.overrides.forEach { (dateKey, ov) ->
                        if (!ov.isEmpty()) {
                            put(
                                dateKey,
                                JSONObject().apply {
                                    if (ov.type != null) put("type", ov.type.key)
                                    if (ov.hours != null) put("hours", ov.hours)
                                    if (ov.note.isNotBlank()) {
                                        put("note", ov.note)
                                        if (ov.noteRead) put("noteRead", true)
                                    }
                                    if (ov.customLabel.isNotBlank()) {
                                        put("customLabel", ov.customLabel)
                                    }
                                    if (ov.customColorKey != null) {
                                        put("customColorKey", ov.customColorKey)
                                    }
                                }
                            )
                        }
                    }
                }
            )
            root.put(
                "recentCustomDays",
                JSONArray().apply {
                    state.recentCustomDays.forEach { preset ->
                        put(
                            JSONObject().apply {
                                put("id", preset.id)
                                put("name", preset.name)
                                put("colorKey", preset.colorKey)
                                put("defaultHours", preset.defaultHours)
                            }
                        )
                    }
                }
            )
            root.put(
                "salary",
                JSONObject().apply {
                    put("payMode", state.salary.payMode.key)
                    put("rate", state.salary.rate)
                    put("nightBonusPercent", state.salary.nightBonusPercent)
                    put("extraMultiplier", state.salary.extraMultiplier)
                    put("bonusAmount", state.salary.bonusAmount)
                    put("deductNdfl", state.salary.deductNdfl)
                    put("doubleHolidayPay", state.salary.doubleHolidayPay)
                }
            )
            root.put(
                "secondSchedule",
                JSONObject().apply {
                    put("enabled", state.secondSchedule.enabled)
                    put("name", state.secondSchedule.name)
                    put("schedule", encodeSchedule(state.secondSchedule.schedule))
                }
            )
            root.put(
                "reminders",
                JSONObject().apply {
                    put("enabled", state.reminders.enabled)
                    put("hour", state.reminders.hour)
                    put("minute", state.reminders.minute)
                    put("workDaysOnly", state.reminders.workDaysOnly)
                }
            )
            root.put("weeklyTargetHours", state.weeklyTargetHours)
            root.put(
                "customMonthlyTargets",
                JSONObject().apply {
                    state.customMonthlyTargets.forEach { (monthKey, hours) ->
                        put(monthKey, hours)
                    }
                }
            )
            return if (pretty) root.toString(2) else root.toString()
        }

        private fun encodeSchedule(config: ScheduleConfig): JSONObject = JSONObject().apply {
            put("mode", config.mode.key)
            put("startDate", config.startDate.toKey())
            put("cycle", JSONArray().apply { config.cycle.forEach { put(it.key) } })
            put("weeklyPattern", JSONArray().apply { config.weeklyPattern.forEach { put(it.key) } })
        }

        fun decodeState(raw: String): PersistedAppState? {
            return try {
                val root = JSONObject(raw)
                val defaults = PersistedAppState()

                val themeMode = ThemeMode.fromKey(root.optString("themeMode", defaults.themeMode.key))
                val accentPalette = AccentPalette.fromKey(root.optString("accentPalette", defaults.accentPalette.key))
                val showHolidays = root.optBoolean("showHolidays", true)
                val schedule = root.optJSONObject("schedule")?.let(::decodeSchedule) ?: defaults.schedule

                val dhObj = root.optJSONObject("defaultHours")
                val defaultHours = if (dhObj != null) {
                    DefaultHours(
                        day = dhObj.optDouble("day", 12.0).coerceIn(0.0, 24.0),
                        night = dhObj.optDouble("night", 12.0).coerceIn(0.0, 24.0),
                        full = dhObj.optDouble("full", 24.0).coerceIn(0.0, 24.0),
                        extra = dhObj.optDouble("extra", 12.0).coerceIn(0.0, 24.0),
                    )
                } else {
                    defaults.defaultHours
                }

                val stObj = root.optJSONObject("shiftTimes")
                val shiftTimes = if (stObj != null) {
                    ShiftTimes(
                        dayRange = stObj.optString("dayRange", defaults.shiftTimes.dayRange),
                        nightRange = stObj.optString("nightRange", defaults.shiftTimes.nightRange),
                        fullRange = stObj.optString("fullRange", defaults.shiftTimes.fullRange),
                        extraRange = stObj.optString("extraRange", defaults.shiftTimes.extraRange),
                    )
                } else {
                    defaults.shiftTimes
                }

                val overrides = mutableMapOf<String, DayOverride>()
                val ovObj = root.optJSONObject("overrides")
                if (ovObj != null) {
                    val keys = ovObj.keys()
                    while (keys.hasNext()) {
                        val dateKey = keys.next()
                        val item = ovObj.optJSONObject(dateKey) ?: continue
                        val type = if (item.has("type") && !item.isNull("type")) {
                            ShiftType.fromKey(item.optString("type"))
                        } else null
                        val hours = if (item.has("hours") && !item.isNull("hours")) {
                            item.optDouble("hours", Double.NaN).takeIf { !it.isNaN() }?.coerceIn(0.0, 24.0)
                        } else null
                        val note = item.optString("note", "")
                        val noteRead = item.optBoolean("noteRead", false) && note.isNotBlank()
                        val customLabel = item.optString("customLabel", "").trim().take(20)
                        val customColorKey = if (item.has("customColorKey") && !item.isNull("customColorKey")) {
                            CustomDayColor.fromKey(item.optString("customColorKey")).key
                        } else null
                        val ov = DayOverride(
                            type = type,
                            hours = hours,
                            note = note,
                            noteRead = noteRead,
                            customLabel = customLabel,
                            customColorKey = customColorKey,
                        )
                        if (!ov.isEmpty()) {
                            overrides[dateKey] = ov
                        }
                    }
                }

                val recentCustomDays = mutableListOf<CustomDayPreset>()
                val recentArr = root.optJSONArray("recentCustomDays")
                if (recentArr != null) {
                    for (i in 0 until recentArr.length()) {
                        val item = recentArr.optJSONObject(i) ?: continue
                        val name = item.optString("name", "").trim().take(20)
                        if (name.isEmpty()) continue
                        val id = item.optString("id", "").ifBlank { "custom_$i" }
                        val colorKey = CustomDayColor.fromKey(item.optString("colorKey")).key
                        val defaultHrs = item.optDouble("defaultHours", 0.0)
                            .takeIf { !it.isNaN() }
                            ?.coerceIn(0.0, 24.0)
                            ?: 0.0
                        recentCustomDays.add(
                            CustomDayPreset(
                                id = id,
                                name = name,
                                colorKey = colorKey,
                                defaultHours = defaultHrs,
                            )
                        )
                    }
                }

                val salObj = root.optJSONObject("salary")
                val salary = if (salObj != null) {
                    SalaryConfig(
                        payMode = PayMode.fromKey(salObj.optString("payMode", PayMode.HOURLY.key)),
                        rate = salObj.optDouble("rate", 0.0).coerceAtLeast(0.0),
                        nightBonusPercent = salObj.optDouble("nightBonusPercent", 20.0).coerceIn(0.0, 300.0),
                        extraMultiplier = salObj.optDouble("extraMultiplier", 1.5).coerceIn(0.1, 10.0),
                        bonusAmount = salObj.optDouble("bonusAmount", 0.0).coerceAtLeast(0.0),
                        deductNdfl = salObj.optBoolean("deductNdfl", false),
                        doubleHolidayPay = salObj.optBoolean("doubleHolidayPay", true),
                    )
                } else {
                    defaults.salary
                }

                val secObj = root.optJSONObject("secondSchedule")
                val secondSchedule = if (secObj != null) {
                    SecondScheduleConfig(
                        enabled = secObj.optBoolean("enabled", false),
                        name = secObj.optString("name", "Партнёр").ifBlank { "Партнёр" },
                        schedule = secObj.optJSONObject("schedule")?.let(::decodeSchedule)
                            ?: defaults.secondSchedule.schedule,
                    )
                } else {
                    defaults.secondSchedule
                }

                val remObj = root.optJSONObject("reminders")
                val reminders = if (remObj != null) {
                    ReminderConfig(
                        enabled = remObj.optBoolean("enabled", false),
                        hour = remObj.optInt("hour", 20).coerceIn(0, 23),
                        minute = remObj.optInt("minute", 0).coerceIn(0, 59),
                        workDaysOnly = remObj.optBoolean("workDaysOnly", true),
                    )
                } else {
                    defaults.reminders
                }

                val weeklyTargetHours = root.optDouble("weeklyTargetHours", defaults.weeklyTargetHours)
                    .takeIf { !it.isNaN() }
                    ?.coerceIn(0.0, 168.0)
                    ?: defaults.weeklyTargetHours

                val customMonthlyTargets = mutableMapOf<String, Double>()
                val mtObj = root.optJSONObject("customMonthlyTargets")
                if (mtObj != null) {
                    val keys = mtObj.keys()
                    while (keys.hasNext()) {
                        val key = keys.next()
                        val value = mtObj.optDouble(key, Double.NaN)
                        if (!value.isNaN() && key.matches(Regex("^\\d{4}-\\d{2}$"))) {
                            customMonthlyTargets[key] = value.coerceIn(0.0, 744.0)
                        }
                    }
                }

                PersistedAppState(
                    themeMode = themeMode,
                    accentPalette = accentPalette,
                    schedule = schedule,
                    defaultHours = defaultHours,
                    shiftTimes = shiftTimes,
                    overrides = overrides,
                    salary = salary,
                    secondSchedule = secondSchedule,
                    reminders = reminders,
                    showHolidays = showHolidays,
                    customMonthlyTargets = customMonthlyTargets,
                    weeklyTargetHours = weeklyTargetHours,
                    recentCustomDays = recentCustomDays,
                )
            } catch (_: Exception) {
                null
            }
        }

        private fun decodeSchedule(obj: JSONObject): ScheduleConfig {
            val defaults = ScheduleConfig()
            val mode = ScheduleMode.fromKey(obj.optString("mode", defaults.mode.key))
            val startDate = SimpleDate.fromKey(obj.optString("startDate", "")) ?: defaults.startDate

            val cycleArr = obj.optJSONArray("cycle")
            val cycle = if (cycleArr != null && cycleArr.length() > 0) {
                (0 until cycleArr.length()).mapNotNull { ShiftType.fromKey(cycleArr.optString(it)) }
                    .ifEmpty { defaults.cycle }
            } else {
                defaults.cycle
            }

            val weeklyArr = obj.optJSONArray("weeklyPattern")
            val weekly = if (weeklyArr != null && weeklyArr.length() == 7) {
                (0 until 7).map { ShiftType.fromKey(weeklyArr.optString(it)) ?: ShiftType.OFF }
            } else {
                defaults.weeklyPattern
            }

            return ScheduleConfig(
                mode = mode,
                startDate = startDate,
                cycle = cycle,
                weeklyPattern = weekly,
            )
        }
    }
}
