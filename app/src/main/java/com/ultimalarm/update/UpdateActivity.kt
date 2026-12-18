package com.ultimalarm.update

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.ultimalarm.R
import com.ultimalarm.ui.LocalUiSounds
import com.ultimalarm.ui.glass.GlassBackground
import com.ultimalarm.ui.glass.GlassButton
import com.ultimalarm.ui.glass.GlassCard
import com.ultimalarm.ui.rememberUiSounds
import com.ultimalarm.ui.theme.UltimalarmTheme
import com.ultimalarm.ui.theme.glassColors
import kotlinx.coroutines.launch

/**
 * Pantalla que se abre desde la notificación de versión nueva: descarga la APK
 * y la instala encima de la actual, sin perder las alarmas.
 */
class UpdateActivity : ComponentActivity() {
    private lateinit var update: UpdateInfo

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        update = UpdateInfo(
            versionCode = intent.getIntExtra(EXTRA_CODE, 0),
            versionName = intent.getStringExtra(EXTRA_NAME).orEmpty(),
            apkUrl = intent.getStringExtra(EXTRA_URL) ?: return finish(),
        )
        if (savedInstanceState == null) UpdateInstaller.reset()
        enableEdgeToEdge()
        setContent {
            UltimalarmTheme {
                CompositionLocalProvider(LocalUiSounds provides rememberUiSounds()) {
                    val state by UpdateInstaller.state.collectAsStateWithLifecycle()
                    UpdateScreen(
                        versionName = update.versionName,
                        state = state,
                        onUpdate = ::startUpdate,
                        onGrant = {
                            startActivity(
                                Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, "package:$packageName".toUri()),
                            )
                        },
                        onLater = ::finish,
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Al volver de los ajustes con el permiso concedido, se sigue solo.
        if (UpdateInstaller.state.value == UpdateState.NeedsPermission && UpdateInstaller.canInstall(this)) {
            startUpdate()
        }
    }

    private fun startUpdate() {
        lifecycleScope.launch { UpdateInstaller.downloadAndInstall(applicationContext, update) }
    }

    companion object {
        private const val EXTRA_CODE = "code"
        private const val EXTRA_NAME = "name"
        private const val EXTRA_URL = "url"

        fun intent(context: Context, update: UpdateInfo): Intent =
            Intent(context, UpdateActivity::class.java)
                .putExtra(EXTRA_CODE, update.versionCode)
                .putExtra(EXTRA_NAME, update.versionName)
                .putExtra(EXTRA_URL, update.apkUrl)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
    }
}

@Composable
private fun UpdateScreen(
    versionName: String,
    state: UpdateState,
    onUpdate: () -> Unit,
    onGrant: () -> Unit,
    onLater: () -> Unit,
) {
    val colors = glassColors
    GlassBackground {
        Box(Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp), contentAlignment = Alignment.Center) {
            GlassCard(Modifier.fillMaxWidth()) {
                Column(
                    Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Text(
                        stringResource(R.string.update_available_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.content,
                    )
                    val message = when (state) {
                        UpdateState.Ready -> stringResource(R.string.update_ready, versionName)
                        UpdateState.NeedsPermission -> stringResource(R.string.update_needs_permission)
                        is UpdateState.Downloading -> stringResource(R.string.update_downloading)
                        UpdateState.Installing -> stringResource(R.string.update_installing)
                        is UpdateState.Failed -> stringResource(R.string.update_failed)
                    }
                    Text(
                        message,
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.contentMuted,
                        textAlign = TextAlign.Center,
                    )
                    if (state is UpdateState.Downloading) ProgressBar(state.progress)
                    when (state) {
                        UpdateState.Ready, is UpdateState.Failed -> GlassButton(
                            text = stringResource(if (state is UpdateState.Failed) R.string.retry else R.string.update_now),
                            onClick = onUpdate,
                            accent = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        UpdateState.NeedsPermission -> GlassButton(
                            text = stringResource(R.string.update_grant),
                            onClick = onGrant,
                            accent = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        else -> Unit
                    }
                    if (state is UpdateState.Ready || state is UpdateState.NeedsPermission || state is UpdateState.Failed) {
                        GlassButton(
                            text = stringResource(R.string.update_later),
                            onClick = onLater,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProgressBar(progress: Float?) {
    val colors = glassColors
    Box(
        Modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(CircleShape)
            .background(colors.surface),
    ) {
        Box(
            Modifier
                .fillMaxWidth(progress ?: 0.1f)
                .height(8.dp)
                .clip(CircleShape)
                .background(colors.accent),
        )
    }
}
