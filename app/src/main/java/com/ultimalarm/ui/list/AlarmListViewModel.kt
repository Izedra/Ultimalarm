package com.ultimalarm.ui.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.ultimalarm.UltimalarmApp
import com.ultimalarm.alarm.AlarmController
import com.ultimalarm.core.Alarm
import com.ultimalarm.core.withEnabled
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.ZonedDateTime

class AlarmListViewModel(private val controller: AlarmController) : ViewModel() {

    val alarms: StateFlow<List<Alarm>> = controller.alarms
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun setEnabled(alarm: Alarm, enabled: Boolean) {
        viewModelScope.launch { controller.save(alarm.withEnabled(enabled, ZonedDateTime.now())) }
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
