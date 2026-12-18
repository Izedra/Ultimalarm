package com.ultimalarm.update

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import androidx.core.content.IntentCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/** Estado de una actualización en curso, para la pantalla de actualizar. */
sealed interface UpdateState {
    data object Ready : UpdateState
    data object NeedsPermission : UpdateState
    data class Downloading(val progress: Float?) : UpdateState
    data object Installing : UpdateState
    data class Failed(val message: String?) : UpdateState
}

/** Descarga la APK nueva y la instala encima de la actual con PackageInstaller. */
object UpdateInstaller {
    private val _state = MutableStateFlow<UpdateState>(UpdateState.Ready)
    val state: StateFlow<UpdateState> = _state.asStateFlow()

    fun reset() {
        _state.value = UpdateState.Ready
    }

    fun canInstall(context: Context): Boolean = context.packageManager.canRequestPackageInstalls()

    suspend fun downloadAndInstall(context: Context, update: UpdateInfo) {
        if (!canInstall(context)) {
            _state.value = UpdateState.NeedsPermission
            return
        }
        _state.value = UpdateState.Downloading(null)
        val apk = try {
            download(context, update.apkUrl)
        } catch (e: Exception) {
            _state.value = UpdateState.Failed(e.message)
            return
        }
        _state.value = UpdateState.Installing
        try {
            install(context, apk)
        } catch (e: Exception) {
            _state.value = UpdateState.Failed(e.message)
        }
    }

    private suspend fun download(context: Context, url: String): File = withContext(Dispatchers.IO) {
        val file = File(File(context.cacheDir, "updates").apply { mkdirs() }, "ultimalarm.apk")
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 30_000
            instanceFollowRedirects = true
        }
        try {
            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                error("HTTP ${connection.responseCode}")
            }
            val total = connection.contentLengthLong
            connection.inputStream.use { input ->
                file.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var done = 0L
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        output.write(buffer, 0, read)
                        done += read
                        if (total > 0) _state.value = UpdateState.Downloading(done.toFloat() / total)
                    }
                }
            }
            file
        } finally {
            connection.disconnect()
        }
    }

    private suspend fun install(context: Context, apk: File) = withContext(Dispatchers.IO) {
        val installer = context.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
            setAppPackageName(context.packageName)
            setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
        }
        val sessionId = installer.createSession(params)
        installer.openSession(sessionId).use { session ->
            session.openWrite("ultimalarm.apk", 0, apk.length()).use { out ->
                apk.inputStream().use { it.copyTo(out) }
                session.fsync(out)
            }
            val result = PendingIntent.getBroadcast(
                context,
                sessionId,
                Intent(context, InstallResultReceiver::class.java),
                // El sistema añade el resultado al intent, por eso tiene que ser mutable.
                PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            session.commit(result.intentSender)
        }
    }

    internal fun onResult(context: Context, intent: Intent) {
        when (intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                // Android pide confirmar la instalación: se muestra su diálogo.
                IntentCompat.getParcelableExtra(intent, Intent.EXTRA_INTENT, Intent::class.java)
                    ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    ?.let(context::startActivity)
            }
            // Si sale bien, Android cierra la app para sustituirla; no hay nada más que hacer.
            PackageInstaller.STATUS_SUCCESS -> Unit
            PackageInstaller.STATUS_FAILURE_ABORTED -> _state.value = UpdateState.Ready
            else -> _state.value =
                UpdateState.Failed(intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE))
        }
    }
}

/** Recibe el resultado de la instalación. */
class InstallResultReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = UpdateInstaller.onResult(context, intent)
}
