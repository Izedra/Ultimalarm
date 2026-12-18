package com.ultimalarm.core

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.MonthDay

/**
 * Cuándo suena una alarma. La hora del día va aparte, en [Alarm.time].
 */
sealed interface AlarmSchedule {

    /**
     * Modo por defecto: suena una sola vez, el día [date].
     *
     * Al crear la alarma, [defaultOnceDate] da el día que se propone:
     * hoy si la hora todavía no ha pasado, mañana si ya ha pasado.
     */
    data class Once(val date: LocalDate) : AlarmSchedule

    /**
     * Repetición semanal: suena cada semana los días marcados.
     */
    data class Weekly(val days: Set<DayOfWeek>) : AlarmSchedule {
        init {
            require(days.isNotEmpty()) { "Una alarma semanal necesita al menos un día" }
        }
    }

    /**
     * Repetición en días concretos, por ejemplo el 10 de marzo, el 27 de agosto
     * y el 3 de septiembre.
     *
     * Cada fecha decide por su cuenta si es de un año fijo ([AlarmDate.Fixed]) o si
     * se repite todos los años ([AlarmDate.Yearly]), así que una misma alarma puede
     * mezclar, por ejemplo, un cumpleaños anual con una cita de 2027.
     */
    data class SpecificDates(val dates: Set<AlarmDate>) : AlarmSchedule {
        init {
            require(dates.isNotEmpty()) { "Una alarma de días concretos necesita al menos una fecha" }
        }
    }
}

/** Una fecha de una alarma de [AlarmSchedule.SpecificDates]. */
sealed interface AlarmDate {

    /** Suena solo ese día de ese año. */
    data class Fixed(val date: LocalDate) : AlarmDate

    /** Suena ese día y mes todos los años. Un 29 de febrero suena solo en años bisiestos. */
    data class Yearly(val monthDay: MonthDay) : AlarmDate
}
