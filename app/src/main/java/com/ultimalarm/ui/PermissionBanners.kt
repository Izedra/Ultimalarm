package com.ultimalarm.ui

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.ultimalarm.R

/**
 * Avisos de los permisos que hacen falta para que las alarmas suenen y se vean.
 * Se comprueban cada vez que se vuelve a la app, por si se han cambiado en Ajustes.
 */
@Composable
fun PermissionBanners(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var refresh by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) {
        refresh++
        onPauseOrDispose { }
    }

    val notificationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        refresh++
    }
    // Se pide una vez al abrir la app; si se niega, queda el aviso.
    LaunchedEffect(Unit) {
        if (!hasNotificationPermission(context)) notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    // Leer refresh hace que se recalculen los permisos al volver a la app.
    val notificationsOk = refresh >= 0 && hasNotificationPermission(context)
    val fullScreenOk = refresh >= 0 && context.getSystemService(NotificationManager::class.java).canUseFullScreenIntent()
    val exactOk = refresh >= 0 && context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()

    Column(modifier) {
        if (!notificationsOk) {
            Banner(stringResource(R.string.permission_notifications)) {
                context.startActivity(
                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
                )
            }
        }
        if (!fullScreenOk) {
            Banner(stringResource(R.string.permission_full_screen)) {
                context.startActivity(
                    Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, "package:${context.packageName}".toUri()),
                )
            }
        }
        if (!exactOk) {
            Banner(stringResource(R.string.permission_exact_alarm)) {
                context.startActivity(
                    Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, "package:${context.packageName}".toUri()),
                )
            }
        }
    }
}

private fun hasNotificationPermission(context: Context) =
    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

@Composable
private fun Banner(text: String, onAllow: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(text, style = MaterialTheme.typography.bodyMedium)
            TextButton(onClick = onAllow) { Text(stringResource(R.string.permission_allow)) }
        }
    }
}
