package com.ultimalarm.alarm

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.IBinder
import android.os.PowerManager
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.VibratorManager
import com.ultimalarm.R
import com.ultimalarm.UltimalarmApp
import com.ultimalarm.core.Alarm
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.format.DateTimeFormatter

/**
 * Hace sonar una alarma: sonido en bucle por el canal de alarmas, vibración y
 * una notificación que abre [RingingActivity] a pantalla completa. Sigue sonando
 * hasta que se apaga, se pospone o pasan [AUTO_SILENCE_MINUTES] minutos.
 */
class AlarmRingingService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var player: MediaPlayer? = null
    private var autoSilence: Job? = null
    private val controller get() = (application as UltimalarmApp).controller

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val id = intent?.getLongExtra(EXTRA_ALARM_ID, -1) ?: -1
        when (intent?.action) {
            ACTION_RING -> {
                // Hay que pasar a primer plano enseguida; el contenido se completa al leer la alarma.
                startInForeground(buildNotification(id, title = getString(R.string.app_name), text = ""))
                scope.launch { startRinging(id) }
            }
            ACTION_DISMISS -> stopRinging()
            ACTION_SNOOZE -> {
                if (id >= 0) controller.snooze(id, SNOOZE_MINUTES)
                stopRinging()
            }
            else -> if (_ringing.value == null) stopSelf()
        }
        return START_NOT_STICKY
    }

    private suspend fun startRinging(id: Long) {
        val alarm = controller.onRinging(id)
        if (alarm == null) {
            stopRinging()
            return
        }
        // Si ya sonaba otra alarma, esta la sustituye.
        stopSound()
        _ringing.value = alarm
        val title = alarm.label.ifBlank { getString(R.string.alarm_ringing_title) }
        val text = alarm.time.format(DateTimeFormatter.ofPattern("HH:mm"))
        getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, buildNotification(id, title, text))
        startSound(alarm.ringtone)
        autoSilence?.cancel()
        autoSilence = scope.launch {
            delay(AUTO_SILENCE_MINUTES * 60_000)
            stopRinging()
        }
    }

    private fun startSound(ringtone: String?) {
        play(
            listOfNotNull(
                ringtone?.let(Uri::parse),
                RingtoneManager.getActualDefaultRingtoneUri(this, RingtoneManager.TYPE_ALARM),
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE),
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION),
            ).distinct(),
        )
        getSystemService(VibratorManager::class.java).defaultVibrator.vibrate(
            VibrationEffect.createWaveform(longArrayOf(0, 800, 800), 0),
            VibrationAttributes.createForUsage(VibrationAttributes.USAGE_ALARM),
        )
    }

    /**
     * Prueba los tonos en orden hasta que uno suene. Antes de desbloquear el móvil
     * tras un reinicio, el tono elegido puede no estar disponible; la vibración
     * sigue aunque no suene ninguno.
     */
    private fun play(uris: List<Uri>) {
        val uri = uris.firstOrNull() ?: return
        val next = uris.drop(1)
        val mediaPlayer = MediaPlayer()
        player = mediaPlayer
        try {
            mediaPlayer.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
            mediaPlayer.setDataSource(this, uri)
            mediaPlayer.isLooping = true
            mediaPlayer.setWakeMode(this, PowerManager.PARTIAL_WAKE_LOCK)
            // Se prepara en segundo plano para no bloquear el hilo principal.
            mediaPlayer.setOnPreparedListener { if (player === it) it.start() }
            mediaPlayer.setOnErrorListener { failed, _, _ ->
                failed.release()
                if (player === failed) {
                    player = null
                    play(next)
                }
                true
            }
            mediaPlayer.prepareAsync()
        } catch (e: Exception) {
            mediaPlayer.release()
            player = null
            play(next)
        }
    }

    private fun stopSound() {
        player?.let {
            if (it.isPlaying) it.stop()
            it.release()
        }
        player = null
        getSystemService(VibratorManager::class.java).defaultVibrator.cancel()
    }

    private fun stopRinging() {
        autoSilence?.cancel()
        stopSound()
        _ringing.value = null
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        stopSound()
        _ringing.value = null
        scope.cancel()
        super.onDestroy()
    }

    private fun startInForeground(notification: Notification) {
        startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SYSTEM_EXEMPTED)
    }

    private fun buildNotification(id: Long, title: String, text: String): Notification {
        ensureChannel(this)
        val fullScreen = PendingIntent.getActivity(
            this,
            0,
            Intent(this, RingingActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        return Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_alarm)
            .setContentTitle(title)
            .setContentText(text)
            .setCategory(Notification.CATEGORY_ALARM)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setContentIntent(fullScreen)
            .setFullScreenIntent(fullScreen, true)
            .addAction(Notification.Action.Builder(null, getString(R.string.snooze), servicePendingIntent(ACTION_SNOOZE, id, 1)).build())
            .addAction(Notification.Action.Builder(null, getString(R.string.dismiss), servicePendingIntent(ACTION_DISMISS, id, 2)).build())
            .build()
    }

    private fun servicePendingIntent(action: String, id: Long, requestCode: Int): PendingIntent =
        PendingIntent.getService(
            this,
            requestCode,
            Intent(this, AlarmRingingService::class.java).setAction(action).putExtra(EXTRA_ALARM_ID, id),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    companion object {
        const val SNOOZE_MINUTES = 10L
        const val AUTO_SILENCE_MINUTES = 10L

        private const val ACTION_RING = "com.ultimalarm.action.RING"
        private const val ACTION_DISMISS = "com.ultimalarm.action.DISMISS"
        private const val ACTION_SNOOZE = "com.ultimalarm.action.SNOOZE"
        private const val EXTRA_ALARM_ID = "alarm_id"
        private const val CHANNEL_ID = "alarms"
        private const val NOTIFICATION_ID = 1

        private val _ringing = MutableStateFlow<Alarm?>(null)

        /** La alarma que está sonando ahora, o null. */
        val ringing: StateFlow<Alarm?> = _ringing.asStateFlow()

        fun ringIntent(context: Context, id: Long): Intent =
            Intent(context, AlarmRingingService::class.java).setAction(ACTION_RING).putExtra(EXTRA_ALARM_ID, id)

        fun dismiss(context: Context) {
            context.startService(Intent(context, AlarmRingingService::class.java).setAction(ACTION_DISMISS))
        }

        fun snooze(context: Context, id: Long) {
            context.startService(
                Intent(context, AlarmRingingService::class.java).setAction(ACTION_SNOOZE).putExtra(EXTRA_ALARM_ID, id),
            )
        }

        fun ensureChannel(context: Context) {
            val manager = context.getSystemService(NotificationManager::class.java)
            if (manager.getNotificationChannel(CHANNEL_ID) != null) return
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.channel_alarms),
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = context.getString(R.string.channel_alarms_description)
                setSound(null, null) // El sonido lo pone el servicio, por el canal de alarmas.
                enableVibration(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                setBypassDnd(true)
            }
            manager.createNotificationChannel(channel)
        }
    }
}
