package com.ultimalarm

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreOwner
import com.ultimalarm.ui.LocalUiSounds
import com.ultimalarm.ui.editor.AlarmEditorScreen
import com.ultimalarm.ui.rememberUiSounds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import com.ultimalarm.ui.list.AlarmListScreen
import com.ultimalarm.ui.theme.UltimalarmTheme
import com.ultimalarm.update.UpdateWorker

/** Valor de la pantalla visible cuando se muestra la lista; cualquier otro es el editor. */
private const val LIST = -1L

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Forzar la detención de la app o restaurar una copia borra las alarmas del
        // sistema; al abrir la app se vuelven a programar todas.
        if (savedInstanceState == null) {
            lifecycleScope.launch(Dispatchers.Default) { (application as UltimalarmApp).controller.rescheduleAll() }
            // Busca versiones nuevas en segundo plano cada hora.
            UpdateWorker.schedule(this)
        }
        // El fondo de cristal siempre es oscuro: iconos de la barra de estado claros.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent {
            UltimalarmTheme {
                // Sonidos de la interfaz (rueda de la hora, botones y opciones).
                CompositionLocalProvider(LocalUiSounds provides rememberUiSounds()) {
                    // LIST muestra la lista; 0 abre el editor para una alarma nueva y otro número, para esa alarma.
                    var screen by rememberSaveable { mutableStateOf(LIST) }
                    AnimatedContent(
                        targetState = screen,
                        transitionSpec = {
                            (fadeIn() + scaleIn(initialScale = 0.96f)) togetherWith (fadeOut() + scaleOut(targetScale = 1.04f))
                        },
                        label = "screen",
                    ) { shown ->
                        if (shown == LIST) {
                            AlarmListScreen(onAdd = { screen = 0L }, onEdit = { screen = it.id })
                        } else {
                            // Cada visita al editor tiene su propio ViewModel, que se borra al salir.
                            CompositionLocalProvider(LocalViewModelStoreOwner provides rememberViewModelStoreOwner()) {
                                AlarmEditorScreen(alarmId = shown, onDone = { screen = LIST })
                            }
                        }
                    }
                }
            }
        }
    }
}
