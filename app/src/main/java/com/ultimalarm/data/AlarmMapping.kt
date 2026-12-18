package com.ultimalarm.data

import com.ultimalarm.core.Alarm
import com.ultimalarm.core.AlarmDate
import com.ultimalarm.core.AlarmSchedule
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.MonthDay

fun AlarmEntity.toAlarm(): Alarm = Alarm(
    id = id,
    time = LocalTime.of(hour, minute),
    label = label,
    ringtone = ringtone,
    enabled = enabled,
    schedule = when (mode) {
        AlarmMode.ONCE -> AlarmSchedule.Once(LocalDate.parse(requireNotNull(onceDate)))
        AlarmMode.WEEKLY -> AlarmSchedule.Weekly(weekDaysFromMask(weekDays))
        AlarmMode.SPECIFIC_DATES -> AlarmSchedule.SpecificDates(
            dates = requireNotNull(specificDates).split(',').map(::parseAlarmDate).toSet(),
        )
    },
)

fun Alarm.toEntity(): AlarmEntity {
    val base = AlarmEntity(
        id = id,
        hour = time.hour,
        minute = time.minute,
        label = label,
        ringtone = ringtone,
        enabled = enabled,
        mode = AlarmMode.ONCE,
    )
    return when (val s = schedule) {
        is AlarmSchedule.Once -> base.copy(mode = AlarmMode.ONCE, onceDate = s.date.toString())
        is AlarmSchedule.Weekly -> base.copy(mode = AlarmMode.WEEKLY, weekDays = weekDaysToMask(s.days))
        is AlarmSchedule.SpecificDates -> base.copy(
            mode = AlarmMode.SPECIFIC_DATES,
            specificDates = s.dates.map(::formatAlarmDate).sorted().joinToString(","),
        )
    }
}

internal fun weekDaysToMask(days: Set<DayOfWeek>): Int =
    days.fold(0) { mask, day -> mask or (1 shl (day.value - 1)) }

internal fun weekDaysFromMask(mask: Int): Set<DayOfWeek> =
    DayOfWeek.entries.filter { mask and (1 shl (it.value - 1)) != 0 }.toSet()

/**
 * Una fecha de año fijo se guarda en ISO (2027-03-10) y una anual como día y
 * mes ISO sin año (--03-10).
 */
internal fun formatAlarmDate(date: AlarmDate): String = when (date) {
    is AlarmDate.Fixed -> date.date.toString()
    is AlarmDate.Yearly -> date.monthDay.toString()
}

internal fun parseAlarmDate(text: String): AlarmDate =
    if (text.startsWith("--")) AlarmDate.Yearly(MonthDay.parse(text)) else AlarmDate.Fixed(LocalDate.parse(text))

/**
 * Para la migración 1 → 2: en la versión 1 la marca "cada año" valía para todas
 * las fechas de la alarma; ahora va en cada fecha.
 */
internal fun yearlyDatesFromVersion1(csv: String): String =
    csv.split(',').map { MonthDay.from(LocalDate.parse(it)).toString() }.distinct().sorted().joinToString(",")
