package com.ultimalarm.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ultimalarm.R
import com.ultimalarm.core.Alarm
import com.ultimalarm.core.AlarmSchedule
import com.ultimalarm.core.nextTrigger
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/**
 * Lista de alarmas. Es provisional: el paso 3 del plan trae la pantalla
 * definitiva y el editor con los tres modos.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmListScreen(viewModel: AlarmListViewModel = viewModel(factory = AlarmListViewModel.Factory)) {
    val alarms by viewModel.alarms.collectAsStateWithLifecycle()

    Scaffold(
        topBar = { TopAppBar(title = { Text(stringResource(R.string.app_name)) }) },
        floatingActionButton = {
            ExtendedFloatingActionButton(onClick = viewModel::addExampleAlarm) {
                Text(stringResource(R.string.add_example_alarm))
            }
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
        PermissionBanners()
        if (alarms.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.no_alarms), style = MaterialTheme.typography.bodyLarge)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(alarms, key = { it.id }) { alarm ->
                    AlarmRow(
                        alarm = alarm,
                        onToggle = { viewModel.setEnabled(alarm, it) },
                        onDelete = { viewModel.delete(alarm) },
                    )
                }
            }
        }
        }
    }
}

private val timeFormat = DateTimeFormatter.ofPattern("HH:mm")
private val nextFormat = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.FULL, FormatStyle.SHORT)

@Composable
private fun AlarmRow(alarm: Alarm, onToggle: (Boolean) -> Unit, onDelete: () -> Unit) {
    val next = nextTrigger(alarm, ZonedDateTime.now())
    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(alarm.time.format(timeFormat), style = MaterialTheme.typography.displaySmall)
                Text(modeName(alarm.schedule), style = MaterialTheme.typography.labelLarge)
                Text(
                    text = next?.let { stringResource(R.string.next_ring, it.format(nextFormat)) }
                        ?: stringResource(R.string.will_not_ring),
                    style = MaterialTheme.typography.bodyMedium,
                )
                TextButton(onClick = onDelete) { Text(stringResource(R.string.delete)) }
            }
            Switch(checked = alarm.enabled, onCheckedChange = onToggle)
        }
    }
}

@Composable
private fun modeName(schedule: AlarmSchedule): String = stringResource(
    when (schedule) {
        is AlarmSchedule.Once -> R.string.mode_once
        is AlarmSchedule.Weekly -> R.string.mode_weekly
        is AlarmSchedule.SpecificDates -> if (schedule.yearly) R.string.mode_dates_yearly else R.string.mode_dates
    },
)
