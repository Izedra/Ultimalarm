package com.ultimalarm.alarm

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ultimalarm.R
import com.ultimalarm.ui.theme.UltimalarmTheme
import java.time.format.DateTimeFormatter

/**
 * Pantalla de la alarma que está sonando. Se muestra encima de la pantalla de
 * bloqueo y enciende la pantalla. Se cierra sola cuando la alarma deja de sonar.
 */
class RingingActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setShowWhenLocked(true)
        setTurnScreenOn(true)
        enableEdgeToEdge()
        setContent {
            UltimalarmTheme {
                val alarm by AlarmRingingService.ringing.collectAsStateWithLifecycle()
                LaunchedEffect(alarm) { if (alarm == null) finish() }
                alarm?.let {
                    RingingScreen(
                        time = it.time.format(DateTimeFormatter.ofPattern("HH:mm")),
                        label = it.label,
                        onSnooze = { AlarmRingingService.snooze(this, it.id) },
                        onDismiss = { AlarmRingingService.dismiss(this) },
                    )
                }
            }
        }
    }
}

@Composable
private fun RingingScreen(time: String, label: String, onSnooze: () -> Unit, onDismiss: () -> Unit) {
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.primaryContainer) {
        Column(
            Modifier.fillMaxSize().padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(time, style = MaterialTheme.typography.displayLarge)
            Text(
                label.ifBlank { stringResource(R.string.alarm_ringing_title) },
                style = MaterialTheme.typography.headlineSmall,
            )
            Spacer(Modifier.height(64.dp))
            FilledTonalButton(onClick = onSnooze, modifier = Modifier.fillMaxWidth().height(64.dp)) {
                Text(stringResource(R.string.snooze_minutes, AlarmRingingService.SNOOZE_MINUTES))
            }
            Spacer(Modifier.height(16.dp))
            Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth().height(64.dp)) {
                Text(stringResource(R.string.dismiss))
            }
        }
    }
}
