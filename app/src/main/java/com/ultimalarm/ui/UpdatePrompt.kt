package com.ultimalarm.ui

import android.content.Context
import android.os.SystemClock
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.ultimalarm.R
import com.ultimalarm.ui.glass.GlassButton
import com.ultimalarm.ui.glass.GlassShape
import com.ultimalarm.ui.glass.glass
import com.ultimalarm.ui.theme.glassColors
import com.ultimalarm.update.UpdateActivity
import com.ultimalarm.update.UpdateChecker
import com.ultimalarm.update.UpdateInfo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Búsqueda de versiones nuevas desde la pantalla principal, cada vez que se
 * abre la app o se vuelve a ella.
 */
@Stable
class UpdatePrompt(private val context: Context, private val scope: CoroutineScope) {
    var available by mutableStateOf<UpdateInfo?>(null)
        private set
    private var checking = false
    private var lastCheck = 0L

    /** Al volver a la app; como mucho una vez por minuto. */
    fun checkQuietly() {
        if (lastCheck != 0L && SystemClock.elapsedRealtime() - lastCheck < 60_000) return
        check()
    }

    fun open(update: UpdateInfo) = context.startActivity(UpdateActivity.intent(context, update))

    private fun check() {
        if (checking || !UpdateChecker.enabled) return
        checking = true
        scope.launch {
            // Sin conexión se deja el aviso como estaba y se reintenta al volver.
            runCatching { UpdateChecker.check() }.onSuccess {
                available = it
                lastCheck = SystemClock.elapsedRealtime()
            }
            checking = false
        }
    }
}

@Composable
fun rememberUpdatePrompt(): UpdatePrompt {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prompt = remember(context) { UpdatePrompt(context, scope) }
    LifecycleResumeEffect(prompt) {
        prompt.checkQuietly()
        onPauseOrDispose { }
    }
    return prompt
}

/** Aviso dentro de la app cuando hay una versión nueva. */
@Composable
fun UpdateBanner(prompt: UpdatePrompt, modifier: Modifier = Modifier) {
    val update = prompt.available ?: return
    val colors = glassColors
    Column(
        modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .glass(GlassShape, colors.accent.copy(alpha = 0.16f), colors.accent.copy(alpha = 0.5f))
            .padding(16.dp),
    ) {
        Text(
            stringResource(R.string.update_available_text, update.versionName),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.content,
        )
        Spacer(Modifier.height(12.dp))
        GlassButton(text = stringResource(R.string.update_now), onClick = { prompt.open(update) }, accent = true)
    }
}
