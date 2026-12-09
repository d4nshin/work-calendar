package com.example.model

import androidx.compose.runtime.Immutable
import com.example.ui.theme.ScheduleColors
import com.example.ui.theme.ShiftPalette
import com.example.ui.theme.customDayPalette

enum class ThemeMode(val key: String, val labelRu: String) {
    AUTO("auto", "Авто"),
    LIGHT("light", "Светлая"),
    DARK("dark", "Тёмная"),
    AMOLED("amoled", "AMOLED"),
    MATERIAL_YOU("material_you", "Material You"),
    LIQUID_GLASS("liquid_glass", "Liquid Glass");

    fun next(): ThemeMode = when (this) {
        AUTO -> LIGHT
        LIGHT -> DARK
        DARK -> AMOLED
        AMOLED -> MATERIAL_YOU
        MATERIAL_YOU -> LIQUID_GLASS
        LIQUID_GLASS -> AUTO
    }

    companion object {
        fun fromKey(key: String?): ThemeMode =
            entries.firstOrNull { it.key == key } ?: AUTO
    }
}

enum class AccentPalette(val key: String, val labelRu: String) {
    GRAPHITE("graphite", "Графит"),
    EMERALD("emerald", "Малахит"),
    AMBER("amber", "Янтарь"),
    INDIGO("indigo", "Сапфир"),
    AMETHYST("amethyst", "Аметист"),
    CORAL("coral", "Рубин");

    companion object {
        fun fromKey(key: String?): AccentPalette {
            if (key == "teal") return AMETHYST
            return entries.firstOrNull { it.key == key } ?: GRAPHITE
        }
    }
}

enum class CustomDayColor(val key: String, val labelRu: String) {
    RUBY("ruby", "Рубин"),
    AMBER("amber", "Янтарь"),
    GOLD("gold", "Золото"),
    MALACHITE("malachite", "Малахит"),
    TEAL("teal", "Бирюза"),
    SAPPHIRE("sapphire", "Сапфир"),
    AMETHYST("amethyst", "Аметист"),
    GRAPHITE("graphite", "Графит");

    companion object {
        fun fromKey(key: String?): CustomDayColor =
            entries.firstOrNull { it.key == key } ?: AMETHYST
    }
}

@Immutable
data class CustomDayPreset(
    val id: String,
    val name: String,
    val colorKey: String,
    val defaultHours: Double = 0.0,
)

enum class ShiftType(
    val key: String,
    val labelRu: String,
    val shortRu: String,
    val defaultHours: Double,
    val isWorking: Boolean,
) {
    DAY("day", "День", "День", 12.0, true),
    NIGHT("night", "Ночь", "Ночь", 12.0, true),
    FULL("full", "Сутки", "Сут", 24.0, true),
    EXTRA("extra", "Подработка", "Подр", 12.0, true),
    SLEEP("sleep", "Отсыпной", "Отс", 0.0, false),
    OFF("off", "Выходной", "Вых", 0.0, false),
    VACATION("vacation", "Отпуск", "Отп", 0.0, false),
    SICK("sick", "Больничный", "Бол", 0.0, false),
    HOLIDAY("holiday", "Праздник", "Празд", 0.0, false),
    CUSTOM("custom", "Свой", "Свой", 0.0, false);

    companion object {
        fun fromKey(key: String?): ShiftType? =
            entries.firstOrNull { it.key == key }

        val cycleOptions: List<ShiftType> = listOf(DAY, NIGHT, FULL, SLEEP, OFF)
        val gridOptions: List<ShiftType> = listOf(DAY, NIGHT, FULL, EXTRA, SLEEP, OFF, VACATION, SICK)
    }
}

fun ScheduleColors.paletteFor(type: ShiftType, customColorKey: String? = null): ShiftPalette = when (type) {
    ShiftType.DAY -> day
    ShiftType.NIGHT -> night
    ShiftType.FULL -> full
    ShiftType.EXTRA -> extra
    ShiftType.SLEEP -> sleep
    ShiftType.OFF -> off
    ShiftType.VACATION -> vacation
    ShiftType.SICK -> sick
    ShiftType.HOLIDAY -> holiday
    ShiftType.CUSTOM -> customDayPalette(CustomDayColor.fromKey(customColorKey), this)
}

fun ScheduleColors.paletteFor(day: ResolvedDay): ShiftPalette =
    paletteFor(day.type, day.customColorKey)

enum class ScheduleMode(val key: String, val labelRu: String) {
    CYCLIC("cyclic", "Цикличный"),
    WEEKLY("weekly", "По дням (5/2)");

    companion object {
        fun fromKey(key: String?): ScheduleMode =
            entries.firstOrNull { it.key == key } ?: CYCLIC
    }
}

@Immutable
data class ScheduleConfig(
    val mode: ScheduleMode = ScheduleMode.CYCLIC,
    val startDate: SimpleDate = SimpleDate.today(),
    val cycle: List<ShiftType> = listOf(
        ShiftType.DAY,
        ShiftType.DAY,
        ShiftType.OFF,
        ShiftType.OFF,
    ),
    val weeklyPattern: List<ShiftType> = listOf(
        ShiftType.DAY,
        ShiftType.DAY,
        ShiftType.DAY,
        ShiftType.DAY,
        ShiftType.DAY,
        ShiftType.OFF,
        ShiftType.OFF,
    ),
)

@Immutable
data class DefaultHours(
    val day: Double = 12.0,
    val night: Double = 12.0,
    val full: Double = 24.0,
    val extra: Double = 12.0,
) {
    fun forType(type: ShiftType): Double = when (type) {
        ShiftType.DAY -> day
        ShiftType.NIGHT -> night
        ShiftType.FULL -> full
        ShiftType.EXTRA -> extra
        ShiftType.SLEEP,
        ShiftType.OFF,
        ShiftType.VACATION,
        ShiftType.SICK,
        ShiftType.HOLIDAY,
        ShiftType.CUSTOM,
        -> 0.0
    }
}

@Immutable
data class ShiftTimes(
    val dayRange: String = "08:00–20:00",
    val nightRange: String = "20:00–08:00",
    val fullRange: String = "08:00–08:00",
    val extraRange: String = "09:00–18:00",
) {
    fun forType(type: ShiftType): String? = when (type) {
        ShiftType.DAY -> dayRange.takeIf { it.isNotBlank() }
        ShiftType.NIGHT -> nightRange.takeIf { it.isNotBlank() }
        ShiftType.FULL -> fullRange.takeIf { it.isNotBlank() }
        ShiftType.EXTRA -> extraRange.takeIf { it.isNotBlank() }
        else -> null
    }
}

@Immutable
data class DayOverride(
    val type: ShiftType? = null,
    val hours: Double? = null,
    val note: String = "",
    val noteRead: Boolean = false,
    val customLabel: String = "",
    val customColorKey: String? = null,
) {
    fun isEmpty(): Boolean =
        type == null && hours == null && note.isBlank() && customLabel.isBlank() && customColorKey == null
}

enum class PayMode(val key: String, val labelRu: String) {
    HOURLY("hourly", "Почасовая"),
    PER_SHIFT("shift", "За смену"),
    FIXED_SALARY("salary", "Оклад");

    companion object {
        fun fromKey(key: String?): PayMode =
            entries.firstOrNull { it.key == key } ?: HOURLY
    }
}

@Immutable
data class SalaryConfig(
    val payMode: PayMode = PayMode.HOURLY,
    val rate: Double = 0.0,
    val nightBonusPercent: Double = 20.0,
    val extraMultiplier: Double = 1.5,
    val bonusAmount: Double = 0.0,
    val deductNdfl: Boolean = false,
    val doubleHolidayPay: Boolean = true,
)

@Immutable
data class SecondScheduleConfig(
    val enabled: Boolean = false,
    val name: String = "Партнёр",
    val schedule: ScheduleConfig = ScheduleConfig(
        mode = ScheduleMode.WEEKLY,
        startDate = SimpleDate.today(),
        cycle = listOf(ShiftType.DAY, ShiftType.DAY, ShiftType.OFF, ShiftType.OFF),
        weeklyPattern = listOf(
            ShiftType.DAY,
            ShiftType.DAY,
            ShiftType.DAY,
            ShiftType.DAY,
            ShiftType.DAY,
            ShiftType.OFF,
            ShiftType.OFF,
        ),
    ),
)

@Immutable
data class ReminderConfig(
    val enabled: Boolean = false,
    val hour: Int = 20,
    val minute: Int = 0,
    val workDaysOnly: Boolean = true,
) {
    fun formattedTime(): String = "%02d:%02d".format(hour.coerceIn(0, 23), minute.coerceIn(0, 59))
}

@Immutable
data class PersistedAppState(
    val themeMode: ThemeMode = ThemeMode.AUTO,
    val accentPalette: AccentPalette = AccentPalette.GRAPHITE,
    val schedule: ScheduleConfig = ScheduleConfig(),
    val defaultHours: DefaultHours = DefaultHours(),
    val shiftTimes: ShiftTimes = ShiftTimes(),
    val overrides: Map<String, DayOverride> = emptyMap(),
    val salary: SalaryConfig = SalaryConfig(),
    val secondSchedule: SecondScheduleConfig = SecondScheduleConfig(),
    val reminders: ReminderConfig = ReminderConfig(),
    val showHolidays: Boolean = true,
    val customMonthlyTargets: Map<String, Double> = emptyMap(),
    val weeklyTargetHours: Double = 40.0,
    val recentCustomDays: List<CustomDayPreset> = emptyList(),
)

data class CyclicPreset(
    val id: String,
    val title: String,
    val cycle: List<ShiftType>,
)

object SchedulePresets {
    val cyclicPresets: List<CyclicPreset> = listOf(
        CyclicPreset(
            id = "2_2_day",
            title = "2/2 (День)",
            cycle = listOf(ShiftType.DAY, ShiftType.DAY, ShiftType.OFF, ShiftType.OFF),
        ),
        CyclicPreset(
            id = "2_2_night",
            title = "2/2 (Ночь)",
            cycle = listOf(ShiftType.NIGHT, ShiftType.NIGHT, ShiftType.OFF, ShiftType.OFF),
        ),
        CyclicPreset(
            id = "3_3",
            title = "3/3",
            cycle = listOf(
                ShiftType.DAY, ShiftType.DAY, ShiftType.DAY,
                ShiftType.OFF, ShiftType.OFF, ShiftType.OFF,
            ),
        ),
        CyclicPreset(
            id = "1_3_full",
            title = "1/3 (Сутки)",
            cycle = listOf(ShiftType.FULL, ShiftType.SLEEP, ShiftType.OFF, ShiftType.OFF),
        ),
        CyclicPreset(
            id = "dnso",
            title = "Д/Н/Отс/Вых",
            cycle = listOf(ShiftType.DAY, ShiftType.NIGHT, ShiftType.SLEEP, ShiftType.OFF),
        ),
        CyclicPreset(
            id = "4_2",
            title = "4/2",
            cycle = listOf(
                ShiftType.DAY, ShiftType.DAY, ShiftType.DAY, ShiftType.DAY,
                ShiftType.OFF, ShiftType.OFF,
            ),
        ),
    )

    val weekly52: List<ShiftType> = listOf(
        ShiftType.DAY, ShiftType.DAY, ShiftType.DAY, ShiftType.DAY, ShiftType.DAY,
        ShiftType.OFF, ShiftType.OFF,
    )

    val weekly61: List<ShiftType> = listOf(
        ShiftType.DAY, ShiftType.DAY, ShiftType.DAY, ShiftType.DAY, ShiftType.DAY,
        ShiftType.DAY, ShiftType.OFF,
    )
}
