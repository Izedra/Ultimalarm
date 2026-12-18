package com.ultimalarm.ui.editor

import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.ultimalarm.R
import com.ultimalarm.ui.glass.GlassButton
import com.ultimalarm.ui.glass.GlassIcons
import com.ultimalarm.ui.glass.glass
import com.ultimalarm.ui.theme.glassColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Sonido de la alarma: muestra el elegido y deja cambiarlo por un tono del
 * sistema o por un archivo de audio del móvil (una canción, por ejemplo).
 * [ringtone] null es el tono de alarma del sistema.
 */
@Composable
fun SoundField(ringtone: String?, onRingtone: (String?) -> Unit) {
    val colors = glassColors
    val context = LocalContext.current

    val systemPicker = rememberLauncherForActivityResult(PickAlarmTone()) { result ->
        if (result is PickResult.Picked) onRingtone(result.uri?.toString())
    }
    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            // Permiso de lectura que dura más allá de esta sesión, para poder sonar mañana.
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            onRingtone(uri.toString())
        }
    }

    val defaultName = stringResource(R.string.sound_default)
    val title by produceState(if (ringtone == null) defaultName else "…", ringtone) {
        value = if (ringtone == null) defaultName else soundTitle(context, ringtone.toUri()) ?: defaultName
    }

    Column(
        Modifier.fillMaxWidth().glass(RoundedCornerShape(20.dp)).padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(GlassIcons.Music, contentDescription = null, tint = colors.content, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.sound), style = MaterialTheme.typography.labelMedium, color = colors.contentMuted)
                Text(
                    title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.content,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassButton(
                text = stringResource(R.string.sound_system),
                onClick = { systemPicker.launch(ringtone?.toUri()) },
                modifier = Modifier.weight(1f),
            )
            GlassButton(
                text = stringResource(R.string.sound_file),
                onClick = { filePicker.launch(arrayOf("audio/*")) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/** Nombre que se muestra para un sonido: el del archivo o el del tono del sistema. */
private suspend fun soundTitle(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
    runCatching {
        if (DocumentsContract.isDocumentUri(context, uri)) {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
                if (it.moveToFirst()) it.getString(0).substringBeforeLast('.') else null
            }
        } else {
            RingtoneManager.getRingtone(context, uri)?.getTitle(context)
        }
    }.getOrNull()
}

/** Lo que devuelve el selector de tonos: un tono (null es el predeterminado) o nada si se cancela. */
sealed interface PickResult {
    data class Picked(val uri: Uri?) : PickResult
    data object Cancelled : PickResult
}

/** Selector de tonos de alarma del sistema, que ya deja escucharlos antes de elegir. */
class PickAlarmTone : ActivityResultContract<Uri?, PickResult>() {
    override fun createIntent(context: Context, input: Uri?): Intent =
        Intent(RingtoneManager.ACTION_RINGTONE_PICKER)
            .putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
            .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
            .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
            .putExtra(RingtoneManager.EXTRA_RINGTONE_DEFAULT_URI, Settings.System.DEFAULT_ALARM_ALERT_URI)
            .putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, input ?: Settings.System.DEFAULT_ALARM_ALERT_URI)

    override fun parseResult(resultCode: Int, intent: Intent?): PickResult {
        if (resultCode != android.app.Activity.RESULT_OK || intent == null) return PickResult.Cancelled
        val uri = intent.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
        // El tono predeterminado se guarda como null, para que siga al que elija el sistema.
        return PickResult.Picked(uri?.takeUnless { it == Settings.System.DEFAULT_ALARM_ALERT_URI })
    }
}
