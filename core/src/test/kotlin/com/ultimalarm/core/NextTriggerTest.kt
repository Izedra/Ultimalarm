package com.ultimalarm.core

import java.time.DayOfWeek.FRIDAY
import java.time.DayOfWeek.MONDAY
import java.time.DayOfWeek.SATURDAY
import java.time.DayOfWeek.WEDNESDAY
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.MonthDay
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class NextTriggerTest {

    private val madrid = ZoneId.of("Europe/Madrid")

    // Viernes 18 de diciembre de 2026, 14:15.
    private val now = ZonedDateTime.of(2026, 12, 18, 14, 15, 0, 0, madrid)

    private fun at(y: Int, m: Int, d: Int, h: Int, min: Int) =
        ZonedDateTime.of(y, m, d, h, min, 0, 0, madrid)

    private fun fixed(vararg dates: LocalDate) =
        AlarmSchedule.SpecificDates(dates.map { AlarmDate.Fixed(it) }.toSet())

    private fun yearly(vararg days: MonthDay) =
        AlarmSchedule.SpecificDates(days.map { AlarmDate.Yearly(it) }.toSet())

    private fun alarm(time: String, schedule: AlarmSchedule, enabled: Boolean = true) =
        Alarm(time = LocalTime.parse(time), schedule = schedule, enabled = enabled)

    // --- Día por defecto de la alarma única ---

    @Test
    fun `alarma unica por defecto suena hoy si la hora no ha pasado`() {
        val date = defaultOnceDate(LocalTime.of(18, 0), now.toLocalDateTime())
        assertEquals(LocalDate.of(2026, 12, 18), date)
    }

    @Test
    fun `alarma unica por defecto suena manana si la hora ya ha pasado`() {
        val date = defaultOnceDate(LocalTime.of(7, 30), now.toLocalDateTime())
        assertEquals(LocalDate.of(2026, 12, 19), date)
    }

    @Test
    fun `alarma unica por defecto a la hora exacta actual pasa a manana`() {
        val date = defaultOnceDate(LocalTime.of(14, 15), now.toLocalDateTime())
        assertEquals(LocalDate.of(2026, 12, 19), date)
    }

    @Test
    fun `alarma unica por defecto en el minuto actual con segundos pasa a manana`() {
        val date = defaultOnceDate(LocalTime.of(14, 15), LocalDateTime.of(2026, 12, 18, 14, 15, 30))
        assertEquals(LocalDate.of(2026, 12, 19), date)
    }

    @Test
    fun `alarma unica por defecto a las 23 59 cruzando el fin de ano`() {
        val date = defaultOnceDate(LocalTime.of(0, 5), LocalDateTime.of(2026, 12, 31, 23, 59))
        assertEquals(LocalDate.of(2027, 1, 1), date)
    }

    // --- Alarma única ---

    @Test
    fun `alarma unica futura suena ese dia`() {
        val a = alarm("07:00", AlarmSchedule.Once(LocalDate.of(2027, 3, 10)))
        assertEquals(at(2027, 3, 10, 7, 0), nextTrigger(a, now))
    }

    @Test
    fun `alarma unica pasada no vuelve a sonar`() {
        val a = alarm("07:00", AlarmSchedule.Once(LocalDate.of(2026, 12, 18)))
        assertNull(nextTrigger(a, now))
    }

    @Test
    fun `alarma desactivada no suena`() {
        val a = alarm("18:00", AlarmSchedule.Once(LocalDate.of(2026, 12, 18)), enabled = false)
        assertNull(nextTrigger(a, now))
    }

    @Test
    fun `los segundos de la hora se ignoran`() {
        val a = Alarm(time = LocalTime.of(18, 0, 45), schedule = AlarmSchedule.Once(LocalDate.of(2026, 12, 18)))
        assertEquals(at(2026, 12, 18, 18, 0), nextTrigger(a, now))
    }

    // --- Semanal ---

    @Test
    fun `semanal hoy si la hora no ha pasado`() {
        val a = alarm("18:00", AlarmSchedule.Weekly(setOf(FRIDAY)))
        assertEquals(at(2026, 12, 18, 18, 0), nextTrigger(a, now))
    }

    @Test
    fun `semanal con solo hoy marcado y hora pasada salta una semana`() {
        val a = alarm("07:00", AlarmSchedule.Weekly(setOf(FRIDAY)))
        assertEquals(at(2026, 12, 25, 7, 0), nextTrigger(a, now))
    }

    @Test
    fun `semanal elige el siguiente dia marcado`() {
        val a = alarm("07:00", AlarmSchedule.Weekly(setOf(MONDAY, WEDNESDAY, FRIDAY)))
        assertEquals(at(2026, 12, 21, 7, 0), nextTrigger(a, now))
    }

    @Test
    fun `semanal manana sabado`() {
        val a = alarm("09:00", AlarmSchedule.Weekly(setOf(SATURDAY, MONDAY)))
        assertEquals(at(2026, 12, 19, 9, 0), nextTrigger(a, now))
    }

    @Test
    fun `semanal sin dias no se permite`() {
        assertFailsWith<IllegalArgumentException> { AlarmSchedule.Weekly(emptySet()) }
    }

    // --- Días concretos ---

    @Test
    fun `dias concretos elige la fecha futura mas proxima`() {
        val a = alarm(
            "08:00",
            fixed(LocalDate.of(2027, 9, 3), LocalDate.of(2027, 3, 10), LocalDate.of(2027, 8, 27)),
        )
        assertEquals(at(2027, 3, 10, 8, 0), nextTrigger(a, now))
    }

    @Test
    fun `dias concretos se salta las fechas pasadas`() {
        val a = alarm(
            "08:00",
            fixed(LocalDate.of(2026, 12, 18), LocalDate.of(2026, 12, 20)),
        )
        assertEquals(at(2026, 12, 20, 8, 0), nextTrigger(a, now))
    }

    @Test
    fun `dias concretos con todas las fechas pasadas no suena`() {
        val a = alarm("08:00", fixed(LocalDate.of(2026, 3, 10)))
        assertNull(nextTrigger(a, now))
    }

    @Test
    fun `dias concretos anuales pasan al ano siguiente`() {
        val a = alarm(
            "08:00",
            yearly(MonthDay.of(3, 10), MonthDay.of(8, 27), MonthDay.of(9, 3)),
        )
        assertEquals(at(2027, 3, 10, 8, 0), nextTrigger(a, now))
    }

    @Test
    fun `dias concretos anuales suenan hoy si la hora no ha pasado`() {
        val a = alarm("20:00", yearly(MonthDay.of(12, 18)))
        assertEquals(at(2026, 12, 18, 20, 0), nextTrigger(a, now))
    }

    @Test
    fun `29 de febrero anual espera al siguiente bisiesto`() {
        val a = alarm("08:00", yearly(MonthDay.of(2, 29)))
        assertEquals(at(2028, 2, 29, 8, 0), nextTrigger(a, now))
    }

    @Test
    fun `dias concretos mezcla fechas anuales y de ano fijo`() {
        val a = alarm(
            "08:00",
            AlarmSchedule.SpecificDates(
                setOf(AlarmDate.Fixed(LocalDate.of(2027, 5, 1)), AlarmDate.Yearly(MonthDay.of(2, 14))),
            ),
        )
        assertEquals(at(2027, 2, 14, 8, 0), nextTrigger(a, now))
        val later = at(2027, 2, 14, 9, 0)
        assertEquals(at(2027, 5, 1, 8, 0), nextTrigger(a, later))
        assertEquals(at(2028, 2, 14, 8, 0), nextTrigger(a, at(2027, 5, 1, 9, 0)))
    }

    @Test
    fun `dias concretos sin fechas no se permite`() {
        assertFailsWith<IllegalArgumentException> { AlarmSchedule.SpecificDates(emptySet()) }
    }

    // --- Cambio de hora ---

    @Test
    fun `hora inexistente por el cambio de horario suena tras el salto`() {
        // En Madrid, el 28 de marzo de 2027 se pasa de las 2:00 a las 3:00.
        val a = alarm("02:30", AlarmSchedule.Once(LocalDate.of(2027, 3, 28)))
        assertEquals(at(2027, 3, 28, 3, 30), nextTrigger(a, now))
    }

    @Test
    fun `atajo con LocalDateTime usa la zona indicada`() {
        val a = alarm("18:00", AlarmSchedule.Weekly(setOf(FRIDAY)))
        assertEquals(at(2026, 12, 18, 18, 0), nextTrigger(a, now.toLocalDateTime(), madrid))
    }
}

class AfterRingingTest {

    private fun fixed(vararg dates: LocalDate) =
        AlarmSchedule.SpecificDates(dates.map { AlarmDate.Fixed(it) }.toSet())
    private val madrid = ZoneId.of("Europe/Madrid")
    private val ringing = ZonedDateTime.of(2026, 12, 18, 7, 0, 0, 0, madrid)

    @Test
    fun `alarma unica se desactiva al sonar`() {
        val a = Alarm(time = LocalTime.of(7, 0), schedule = AlarmSchedule.Once(LocalDate.of(2026, 12, 18)))
        assertEquals(false, a.afterRinging(ringing).enabled)
    }

    @Test
    fun `alarma semanal sigue activa al sonar`() {
        val a = Alarm(time = LocalTime.of(7, 0), schedule = AlarmSchedule.Weekly(setOf(FRIDAY)))
        assertEquals(true, a.afterRinging(ringing).enabled)
    }

    @Test
    fun `dias concretos siguen activos si quedan fechas`() {
        val a = Alarm(
            time = LocalTime.of(7, 0),
            schedule = fixed(LocalDate.of(2026, 12, 18), LocalDate.of(2027, 1, 6)),
        )
        assertEquals(true, a.afterRinging(ringing).enabled)
    }

    @Test
    fun `dias concretos se desactivan al sonar la ultima fecha`() {
        val a = Alarm(time = LocalTime.of(7, 0), schedule = fixed(LocalDate.of(2026, 12, 18)))
        assertEquals(false, a.afterRinging(ringing).enabled)
    }
}

class WithEnabledTest {
    private val madrid = ZoneId.of("Europe/Madrid")
    private val now = ZonedDateTime.of(2026, 12, 18, 14, 15, 0, 0, madrid)

    @Test
    fun `reactivar una alarma unica pasada la mueve a hoy o manana`() {
        val a = Alarm(time = LocalTime.of(18, 0), schedule = AlarmSchedule.Once(LocalDate.of(2026, 12, 1)), enabled = false)
        assertEquals(AlarmSchedule.Once(LocalDate.of(2026, 12, 18)), a.withEnabled(true, now).schedule)
        val b = a.copy(time = LocalTime.of(7, 0))
        assertEquals(AlarmSchedule.Once(LocalDate.of(2026, 12, 19)), b.withEnabled(true, now).schedule)
    }

    @Test
    fun `reactivar una alarma unica futura no cambia su dia`() {
        val a = Alarm(time = LocalTime.of(7, 0), schedule = AlarmSchedule.Once(LocalDate.of(2027, 3, 10)), enabled = false)
        assertEquals(a.copy(enabled = true), a.withEnabled(true, now))
    }

    @Test
    fun `desactivar no cambia el dia`() {
        val a = Alarm(time = LocalTime.of(7, 0), schedule = AlarmSchedule.Once(LocalDate.of(2026, 12, 1)))
        assertEquals(a.copy(enabled = false), a.withEnabled(false, now))
    }
}
