package com.ultimalarm.core

import java.time.DayOfWeek
import java.time.LocalDate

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
     * Si [yearly] es true, solo cuentan el día y el mes de cada fecha y la alarma
     * se repite todos los años. Un 29 de febrero anual suena solo en años bisiestos.
     */
    data class SpecificDates(
        val dates: Set<LocalDate>,
        val yearly: Boolean = false,
    ) : AlarmSchedule {
        init {
            require(dates.isNotEmpty()) { "Una alarma de días concretos necesita al menos una fecha" }
        }
    }
}
