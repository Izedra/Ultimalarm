package com.ultimalarm.ui.editor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.ultimalarm.UltimalarmApp
import com.ultimalarm.alarm.AlarmController
import com.ultimalarm.core.Alarm
import com.ultimalarm.core.AlarmDate
import com.ultimalarm.core.AlarmSchedule
import com.ultimalarm.core.defaultOnceDate
import com.ultimalarm.ui.nextOccurrence
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.MonthDay

/** Los tres modos, en el orden en que aparecen en el selector. */
enum class EditorMode { ONCE, WEEKLY, DATES }

/**
 * Lo que se está editando. Cada modo guarda su propia selección, así que
 * cambiar de modo y volver no pierde lo que se había marcado.
 */
data class EditorState(
    val loaded: Boolean = false,
    val id: Long = 0,
    val time: LocalTime = LocalTime.of(8, 0),
    val label: String = "",
    val mode: EditorMode = EditorMode.ONCE,
    val onceDate: LocalDate = LocalDate.now(),
    /** Si el usuario ya ha elegido el día de la alarma única; si no, se ajusta solo a la hora. */
    val onceDateChosen: Boolean = false,
    val weekDays: Set<DayOfWeek> = emptySet(),
    val dates: Set<AlarmDate> = emptySet(),
    /** URI del sonido elegido; null para el tono de alarma del sistema. */
    val ringtone: String? = null,
    /** Si las fechas que se marquen en el calendario se repiten cada año. */
    val newDatesYearly: Boolean = false,
) {
    val isNew: Boolean get() = id == 0L

    /** La alarma tal como quedaría al guardar, o null si al modo le falta algo. */
    fun toAlarm(): Alarm? {
        val schedule = when (mode) {
            EditorMode.ONCE -> AlarmSchedule.Once(onceDate)
            EditorMode.WEEKLY -> if (weekDays.isEmpty()) return null else AlarmSchedule.Weekly(weekDays)
            EditorMode.DATES -> if (dates.isEmpty()) return null else AlarmSchedule.SpecificDates(dates)
        }
        return Alarm(id = id, time = time, schedule = schedule, label = label.trim(), enabled = true, ringtone = ringtone)
    }

    /** ¿Está marcado [day] en el calendario de días concretos? */
    fun isDateSelected(day: LocalDate): Boolean =
        AlarmDate.Fixed(day) in dates || AlarmDate.Yearly(MonthDay.from(day)) in dates

    /** ¿Está marcado [day] por una fecha que se repite cada año? */
    fun isYearly(day: LocalDate): Boolean = AlarmDate.Yearly(MonthDay.from(day)) in dates

    /**
     * Marca o desmarca [day] en el calendario. Las fechas nuevas se repiten cada
     * año si [newDatesYearly] está activado; si no, son solo de ese año.
     */
    fun withToggledDate(day: LocalDate): EditorState {
        val fixed = AlarmDate.Fixed(day)
        val yearly = AlarmDate.Yearly(MonthDay.from(day))
        val updated = when {
            fixed in dates -> dates - fixed
            yearly in dates -> dates - yearly
            newDatesYearly -> dates + yearly
            else -> dates + fixed
        }
        return copy(dates = updated)
    }

    /**
     * Activa o desactiva «Repetir cada año» para todas las fechas: cambia las ya
     * marcadas y las que se marquen después. Una fecha anual que pasa a ser de un
     * solo año toma su próxima vez a partir de [today].
     */
    fun withAllYearly(yearly: Boolean, today: LocalDate): EditorState = copy(
        newDatesYearly = yearly,
        dates = dates.map { date ->
            when {
                yearly && date is AlarmDate.Fixed -> AlarmDate.Yearly(MonthDay.from(date.date))
                !yearly && date is AlarmDate.Yearly -> AlarmDate.Fixed(nextOccurrence(date.monthDay, today))
                else -> date
            }
        }.toSet(),
    )

    /** ¿Se repiten cada año todas las fechas marcadas (y las que se marquen)? */
    val allYearly: Boolean
        get() = if (dates.isEmpty()) newDatesYearly else dates.all { it is AlarmDate.Yearly }
}

class AlarmEditorViewModel(
    private val controller: AlarmController,
    private val alarmId: Long,
    private val clock: () -> LocalDateTime = LocalDateTime::now,
) : ViewModel() {

    private val _state = MutableStateFlow(EditorState())
    val state: StateFlow<EditorState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val existing = if (alarmId != 0L) controller.get(alarmId) else null
            _state.value = if (existing != null) stateFor(existing) else newAlarmState(clock())
        }
    }

    fun setTime(time: LocalTime) = _state.update {
        val onceDate = if (it.onceDateChosen) it.onceDate else defaultOnceDate(time, clock())
        it.copy(time = time, onceDate = onceDate)
    }

    fun setLabel(label: String) = _state.update { it.copy(label = label) }

    fun setRingtone(ringtone: String?) = _state.update { it.copy(ringtone = ringtone) }

    fun setMode(mode: EditorMode) = _state.update { it.copy(mode = mode) }

    fun setOnceDate(date: LocalDate) = _state.update { it.copy(onceDate = date, onceDateChosen = true) }

    fun toggleWeekDay(day: DayOfWeek) = _state.update {
        it.copy(weekDays = if (day in it.weekDays) it.weekDays - day else it.weekDays + day)
    }

    fun setWeekDays(days: Set<DayOfWeek>) = _state.update { it.copy(weekDays = days) }

    /** Marca o desmarca [day] en el calendario de días concretos. Los días nuevos son de año fijo. */
    fun toggleDate(day: LocalDate) = _state.update { it.withToggledDate(day) }

    fun setAllYearly(yearly: Boolean) = _state.update { it.withAllYearly(yearly, clock().toLocalDate()) }

    /** Pasa una fecha de año fijo a anual, o al revés (a su próxima vez a partir de hoy). */
    fun toggleYearly(date: AlarmDate) = _state.update {
        val replacement = when (date) {
            is AlarmDate.Fixed -> AlarmDate.Yearly(MonthDay.from(date.date))
            is AlarmDate.Yearly -> AlarmDate.Fixed(nextOccurrence(date.monthDay, clock().toLocalDate()))
        }
        it.copy(dates = it.dates - date + replacement)
    }

    fun removeDate(date: AlarmDate) = _state.update { it.copy(dates = it.dates - date) }

    /** Guarda y programa la alarma, y llama a [onDone] cuando ya está hecho. */
    fun save(onDone: () -> Unit) {
        val alarm = _state.value.toAlarm() ?: return
        viewModelScope.launch {
            controller.save(alarm)
            onDone()
        }
    }

    fun delete(onDone: () -> Unit) {
        val alarm = _state.value.toAlarm() ?: Alarm(
            id = _state.value.id,
            time = _state.value.time,
            schedule = AlarmSchedule.Once(_state.value.onceDate),
        )
        viewModelScope.launch {
            if (alarm.id != 0L) controller.delete(alarm)
            onDone()
        }
    }

    companion object {
        fun factory(alarmId: Long) = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as UltimalarmApp
                AlarmEditorViewModel(app.controller, alarmId)
            }
        }

        /** Alarma nueva: a la siguiente hora en punto, en el modo por defecto (una vez). */
        internal fun newAlarmState(now: LocalDateTime): EditorState {
            val time = LocalTime.of(now.hour, 0).plusHours(1)
            return EditorState(
                loaded = true,
                time = time,
                onceDate = defaultOnceDate(time, now),
            )
        }

        internal fun stateFor(alarm: Alarm): EditorState {
            val base = EditorState(loaded = true, id = alarm.id, time = alarm.time, label = alarm.label, ringtone = alarm.ringtone)
            return when (val s = alarm.schedule) {
                is AlarmSchedule.Once -> base.copy(mode = EditorMode.ONCE, onceDate = s.date, onceDateChosen = true)
                is AlarmSchedule.Weekly -> base.copy(mode = EditorMode.WEEKLY, weekDays = s.days)
                is AlarmSchedule.SpecificDates -> base.copy(
                    mode = EditorMode.DATES,
                    dates = s.dates,
                    newDatesYearly = s.dates.all { it is AlarmDate.Yearly },
                )
            }
        }
    }
}
