package com.ultimalarm.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import com.ultimalarm.UltimalarmApp
import com.ultimalarm.alarm.AlarmController
import com.ultimalarm.core.Alarm
import com.ultimalarm.core.AlarmSchedule
import com.ultimalarm.core.defaultOnceDate
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.LocalTime

class AlarmListViewModel(private val controller: AlarmController) : ViewModel() {

    val alarms: StateFlow<List<Alarm>> = controller.alarms
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Provisional hasta el editor del paso 3: crea una alarma única a la hora en punto siguiente. */
    fun addExampleAlarm() {
        val now = LocalDateTime.now()
        val time = LocalTime.of(now.hour, 0).plusHours(1)
        viewModelScope.launch {
            controller.save(Alarm(time = time, schedule = AlarmSchedule.Once(defaultOnceDate(time, now))))
        }
    }

    fun setEnabled(alarm: Alarm, enabled: Boolean) {
        viewModelScope.launch { controller.save(alarm.copy(enabled = enabled)) }
    }

    fun delete(alarm: Alarm) {
        viewModelScope.launch { controller.delete(alarm) }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as UltimalarmApp
                AlarmListViewModel(app.controller)
            }
        }
    }
}
