package com.ultimalarm.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import com.ultimalarm.R
import com.ultimalarm.core.AlarmDate
import com.ultimalarm.core.AlarmSchedule
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.MonthDay
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** La app está en español, así que las fechas también. */
val AppLocale: Locale = Locale.forLanguageTag("es-ES")

val TimeFormat: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm", AppLocale)
private val ShortDate = DateTimeFormatter.ofPattern("EEE d MMM yyyy", AppLocale)
private val DayMonth = DateTimeFormatter.ofPattern("d MMM", AppLocale)
private val LongDayMonth = DateTimeFormatter.ofPattern("d 'de' MMMM", AppLocale)
private val LongDate = DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy", AppLocale)
private val NextRing = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM, HH:mm", AppLocale)
private val NextRingWithYear = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM 'de' yyyy, HH:mm", AppLocale)

private val Weekdays = setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY)
private val Weekend = setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)

/** Inicial de cada día de la semana (L M X J V S D), de lunes a domingo. */
@Composable
fun weekdayInitials(): List<String> = stringArrayResource(R.array.weekday_initials).toList()

@Composable
fun modeName(schedule: AlarmSchedule): String = stringResource(
    when (schedule) {
        is AlarmSchedule.Once -> R.string.mode_once
        is AlarmSchedule.Weekly -> R.string.mode_weekly
        is AlarmSchedule.SpecificDates -> R.string.mode_dates
    },
)

/** Resumen de una línea de qué días suena, para la lista. */
@Composable
fun scheduleSummary(schedule: AlarmSchedule): String = when (schedule) {
    is AlarmSchedule.Once -> ShortDate.format(schedule.date)
    is AlarmSchedule.Weekly -> when (schedule.days) {
        DayOfWeek.entries.toSet() -> stringResource(R.string.every_day)
        Weekdays -> stringResource(R.string.weekdays)
        Weekend -> stringResource(R.string.weekend)
        else -> {
            val initials = weekdayInitials()
            schedule.days.sorted().joinToString(" ") { initials[it.value - 1] }
        }
    }
    is AlarmSchedule.SpecificDates -> {
        val sorted = sortedDates(schedule.dates)
        val shown = sorted.take(3).map { shortDate(it) }
        val rest = sorted.size - shown.size
        if (rest > 0) shown.joinToString(", ") + " " + pluralStringResource(R.plurals.more_dates, rest, rest)
        else shown.joinToString(", ")
    }
}

/** Fecha corta: «10 mar 2027», o «10 mar ↻» si se repite cada año. */
@Composable
fun shortDate(date: AlarmDate): String = when (date) {
    is AlarmDate.Fixed -> DayMonth.format(date.date) + " " + date.date.year
    is AlarmDate.Yearly -> stringResource(R.string.date_yearly_short, DayMonth.format(date.monthDay.atYear(2000)))
}

/** Fecha larga: «10 de marzo de 2027», o «10 de marzo» si se repite cada año. */
fun longDate(date: AlarmDate): String = when (date) {
    is AlarmDate.Fixed -> LongDate.format(date.date)
    // 2000 fue bisiesto, así que vale también para el 29 de febrero.
    is AlarmDate.Yearly -> LongDayMonth.format(date.monthDay.atYear(2000))
}

fun longDate(date: LocalDate): String = LongDate.format(date)

/** Ordena las fechas por la próxima vez que caen, contando desde [today]. */
fun sortedDates(dates: Set<AlarmDate>, today: LocalDate = LocalDate.now()): List<AlarmDate> =
    dates.sortedBy { nextDay(it, today) }

/** Próximo día (hoy incluido) en que cae [date], o el propio día si ya pasó. */
fun nextDay(date: AlarmDate, today: LocalDate): LocalDate = when (date) {
    is AlarmDate.Fixed -> date.date
    is AlarmDate.Yearly -> nextOccurrence(date.monthDay, today)
}

/** Próximo día, hoy incluido, que es [monthDay]. El 29 de febrero espera a un año bisiesto. */
fun nextOccurrence(monthDay: MonthDay, today: LocalDate): LocalDate {
    var year = today.year
    while (true) {
        if (monthDay.isValidYear(year)) {
            val candidate = monthDay.atYear(year)
            if (!candidate.isBefore(today)) return candidate
        }
        year++
    }
}

/** «Suena en 5 h 20 min» si falta menos de un día; si no, el día y la hora. */
@Composable
fun nextRingText(next: ZonedDateTime?, now: ZonedDateTime): String {
    if (next == null) return stringResource(R.string.will_not_ring)
    val until = Duration.between(now, next)
    return if (until < Duration.ofDays(1)) {
        val hours = until.toHours()
        val minutes = until.toMinutesPart() + if (until.toSecondsPart() > 0) 1 else 0
        when {
            hours == 0L -> stringResource(R.string.rings_in_minutes, minutes.coerceAtLeast(1))
            minutes == 60 -> stringResource(R.string.rings_in_hours, hours + 1, 0)
            else -> stringResource(R.string.rings_in_hours, hours, minutes)
        }
    } else {
        val format = if (next.year == now.year) NextRing else NextRingWithYear
        stringResource(R.string.next_ring, format.format(next))
    }
}
