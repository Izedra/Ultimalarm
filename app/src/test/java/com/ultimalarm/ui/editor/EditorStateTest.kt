package com.ultimalarm.ui.editor

import com.ultimalarm.core.Alarm
import com.ultimalarm.core.AlarmDate
import com.ultimalarm.core.AlarmSchedule
import com.ultimalarm.ui.nextOccurrence
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.MonthDay
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class EditorStateTest {

    @Test
    fun `alarma nueva suena a la siguiente hora en punto, hoy`() {
        val state = AlarmEditorViewModel.newAlarmState(LocalDateTime.of(2026, 12, 18, 14, 36))
        assertEquals(LocalTime.of(15, 0), state.time)
        assertEquals(EditorMode.ONCE, state.mode)
        assertEquals(LocalDate.of(2026, 12, 18), state.onceDate)
    }

    @Test
    fun `alarma nueva a ultima hora pasa a manana`() {
        val state = AlarmEditorViewModel.newAlarmState(LocalDateTime.of(2026, 12, 18, 23, 10))
        assertEquals(LocalTime.of(0, 0), state.time)
        assertEquals(LocalDate.of(2026, 12, 19), state.onceDate)
    }

    @Test
    fun `sin dias marcados no hay alarma que guardar`() {
        assertNull(EditorState(mode = EditorMode.WEEKLY).toAlarm())
        assertNull(EditorState(mode = EditorMode.DATES).toAlarm())
    }

    @Test
    fun `editar y guardar devuelve la misma alarma`() {
        val alarm = Alarm(
            id = 7,
            time = LocalTime.of(8, 0),
            schedule = AlarmSchedule.SpecificDates(
                setOf(AlarmDate.Fixed(LocalDate.of(2027, 1, 6)), AlarmDate.Yearly(MonthDay.of(12, 31))),
            ),
            label = "Reyes",
        )
        assertEquals(alarm, AlarmEditorViewModel.stateFor(alarm).toAlarm())
    }

    @Test
    fun `el calendario marca las fechas anuales en cualquier ano`() {
        val state = EditorState(dates = setOf(AlarmDate.Yearly(MonthDay.of(3, 10)), AlarmDate.Fixed(LocalDate.of(2027, 5, 1))))
        assertTrue(state.isDateSelected(LocalDate.of(2031, 3, 10)))
        assertTrue(state.isYearly(LocalDate.of(2031, 3, 10)))
        assertTrue(state.isDateSelected(LocalDate.of(2027, 5, 1)))
        assertFalse(state.isDateSelected(LocalDate.of(2028, 5, 1)))
    }

    @Test
    fun `semanal guarda los dias marcados`() {
        val days = setOf(DayOfWeek.MONDAY, DayOfWeek.FRIDAY)
        assertEquals(AlarmSchedule.Weekly(days), EditorState(mode = EditorMode.WEEKLY, weekDays = days).toAlarm()?.schedule)
    }

    @Test
    fun `proxima vez de una fecha anual`() {
        val today = LocalDate.of(2026, 12, 18)
        assertEquals(LocalDate.of(2026, 12, 18), nextOccurrence(MonthDay.of(12, 18), today))
        assertEquals(LocalDate.of(2027, 3, 10), nextOccurrence(MonthDay.of(3, 10), today))
        assertEquals(LocalDate.of(2028, 2, 29), nextOccurrence(MonthDay.of(2, 29), today))
    }
}
