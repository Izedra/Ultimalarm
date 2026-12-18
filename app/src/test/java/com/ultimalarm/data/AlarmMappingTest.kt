package com.ultimalarm.data

import com.ultimalarm.core.Alarm
import com.ultimalarm.core.AlarmDate
import com.ultimalarm.core.AlarmSchedule
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.MonthDay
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
                setOf(
                    AlarmDate.Fixed(LocalDate.of(2027, 3, 10)),
                    AlarmDate.Yearly(MonthDay.of(8, 27)),
                    AlarmDate.Yearly(MonthDay.of(2, 29)),
                ),
            ),
        ),
    )

    @Test
    fun `fechas anuales se guardan sin ano`() {
        assertEquals("--08-27", formatAlarmDate(AlarmDate.Yearly(MonthDay.of(8, 27))))
        assertEquals(AlarmDate.Fixed(LocalDate.of(2027, 3, 10)), parseAlarmDate("2027-03-10"))
    }

    @Test
    fun `migracion de la version 1 quita el ano de las alarmas anuales`() {
        assertEquals("--03-10,--08-27", yearlyDatesFromVersion1("2026-08-27,2026-03-10,2027-03-10"))
    }

    @Test
    fun `mascara de dias de la semana`() {
        assertEquals(0b1000001, weekDaysToMask(setOf(DayOfWeek.MONDAY, DayOfWeek.SUNDAY)))
        assertEquals(DayOfWeek.entries.toSet(), weekDaysFromMask(0b1111111))
    }

    @Test
    fun `el sonido elegido se guarda y se recupera`() = roundTrip(
        Alarm(
            time = LocalTime.of(7, 0),
            schedule = AlarmSchedule.Once(LocalDate.of(2027, 1, 7)),
            ringtone = "content://media/internal/audio/media/42",
        ),
    )
}
