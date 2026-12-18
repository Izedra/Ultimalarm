package com.ultimalarm.data

import com.ultimalarm.core.Alarm
import com.ultimalarm.core.AlarmSchedule
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals

class AlarmMappingTest {

    private fun roundTrip(alarm: Alarm) = assertEquals(alarm, alarm.toEntity().toAlarm())

    @Test
    fun `alarma unica se guarda y se recupera igual`() = roundTrip(
        Alarm(id = 3, time = LocalTime.of(7, 30), schedule = AlarmSchedule.Once(LocalDate.of(2027, 3, 10)), label = "Tren"),
    )

    @Test
    fun `alarma semanal se guarda y se recupera igual`() = roundTrip(
        Alarm(
            time = LocalTime.of(6, 45),
            schedule = AlarmSchedule.Weekly(setOf(DayOfWeek.MONDAY, DayOfWeek.THURSDAY, DayOfWeek.SUNDAY)),
            enabled = false,
        ),
    )

    @Test
    fun `alarma de dias concretos se guarda y se recupera igual`() = roundTrip(
        Alarm(
            time = LocalTime.of(9, 0),
            schedule = AlarmSchedule.SpecificDates(
                setOf(LocalDate.of(2027, 3, 10), LocalDate.of(2027, 8, 27), LocalDate.of(2027, 9, 3)),
                yearly = true,
            ),
        ),
    )

    @Test
    fun `mascara de dias de la semana`() {
        assertEquals(0b1000001, weekDaysToMask(setOf(DayOfWeek.MONDAY, DayOfWeek.SUNDAY)))
        assertEquals(DayOfWeek.entries.toSet(), weekDaysFromMask(0b1111111))
    }
}
