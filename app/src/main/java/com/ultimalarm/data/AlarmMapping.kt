package com.ultimalarm.data

import com.ultimalarm.core.Alarm
import com.ultimalarm.core.AlarmSchedule
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

fun AlarmEntity.toAlarm(): Alarm = Alarm(
    id = id,
    time = LocalTime.of(hour, minute),
    label = label,
    enabled = enabled,
    schedule = when (mode) {
        AlarmMode.ONCE -> AlarmSchedule.Once(LocalDate.parse(requireNotNull(onceDate)))
        AlarmMode.WEEKLY -> AlarmSchedule.Weekly(weekDaysFromMask(weekDays))
        AlarmMode.SPECIFIC_DATES -> AlarmSchedule.SpecificDates(
            dates = requireNotNull(specificDates).split(',').map(LocalDate::parse).toSet(),
            yearly = yearly,
        )
    },
)

fun Alarm.toEntity(): AlarmEntity {
    val base = AlarmEntity(
        id = id,
        hour = time.hour,
        minute = time.minute,
        label = label,
        enabled = enabled,
        mode = AlarmMode.ONCE,
    )
    return when (val s = schedule) {
        is AlarmSchedule.Once -> base.copy(mode = AlarmMode.ONCE, onceDate = s.date.toString())
        is AlarmSchedule.Weekly -> base.copy(mode = AlarmMode.WEEKLY, weekDays = weekDaysToMask(s.days))
        is AlarmSchedule.SpecificDates -> base.copy(
            mode = AlarmMode.SPECIFIC_DATES,
            specificDates = s.dates.sorted().joinToString(","),
            yearly = s.yearly,
        )
    }
}

internal fun weekDaysToMask(days: Set<DayOfWeek>): Int =
    days.fold(0) { mask, day -> mask or (1 shl (day.value - 1)) }

internal fun weekDaysFromMask(mask: Int): Set<DayOfWeek> =
    DayOfWeek.entries.filter { mask and (1 shl (it.value - 1)) != 0 }.toSet()
