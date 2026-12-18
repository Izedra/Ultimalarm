package com.ultimalarm.ui

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import com.ultimalarm.R

/**
 * Sonidos cortos de la interfaz: un tic al girar la rueda de la hora y un toque
 * al pulsar botones y opciones. Van por el canal de sonidos del sistema, así que
 * siguen su volumen y se callan con el móvil en silencio.
 */
class UiSounds(context: Context) {
    private val pool = SoundPool.Builder()
        .setMaxStreams(4)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .build()
    private val tickId = pool.load(context, R.raw.ui_tick, 1)
    private val tapId = pool.load(context, R.raw.ui_tap, 1)

    /** Al pasar la rueda de un valor a otro. */
    fun tick() {
        pool.play(tickId, 0.6f, 0.6f, 0, 0, 1f)
    }

    /** Al pulsar un botón o una opción. */
    fun tap() {
        pool.play(tapId, 0.7f, 0.7f, 1, 0, 1f)
    }

    fun release() = pool.release()
}

/** Los sonidos de la interfaz; null en las vistas previas, donde no suenan. */
val LocalUiSounds = staticCompositionLocalOf<UiSounds?> { null }

/** Crea los sonidos para la pantalla y los libera al salir. */
@Composable
fun rememberUiSounds(): UiSounds {
    val context = LocalContext.current.applicationContext
    val sounds = remember(context) { UiSounds(context) }
    DisposableEffect(sounds) { onDispose { sounds.release() } }
    return sounds
}

/** [action] precedida del sonido de toque. */
@Composable
fun withTap(action: () -> Unit): () -> Unit {
    val sounds = LocalUiSounds.current
    return { sounds?.tap(); action() }
}

/** [action] precedida del sonido de toque, para opciones que se marcan y desmarcan. */
@Composable
fun <T> withTap(action: (T) -> Unit): (T) -> Unit {
    val sounds = LocalUiSounds.current
    return { sounds?.tap(); action(it) }
}
