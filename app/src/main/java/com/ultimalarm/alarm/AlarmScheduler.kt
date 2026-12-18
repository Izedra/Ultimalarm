package com.ultimalarm.alarm

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import com.ultimalarm.MainActivity
import com.ultimalarm.core.Alarm
import com.ultimalarm.core.nextTrigger
import java.time.Instant
import java.time.ZonedDateTime

/**
 * Programa las alarmas en el sistema con [AlarmManager.setAlarmClock], que es
 * exacta, despierta el móvil aunque esté en reposo y muestra el icono de alarma
 * en la barra de estado.
 *
 * Cada alarma tiene dos avisos posibles en el sistema: su próxima vez normal y,
 * si se ha pospuesto, el aviso de posponer. Se distinguen por su URI.
 */
class AlarmScheduler(private val context: Context) {

    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    /** Si el sistema nos deja programar alarmas exactas. Con USE_EXACT_ALARM siempre es true. */
    fun canSchedule(): Boolean = alarmManager.canScheduleExactAlarms()

    /**
     * Programa la próxima vez que suena [alarm], o la anula si ya no va a sonar.
     * Devuelve cuándo sonará.
     */
    fun schedule(alarm: Alarm, now: ZonedDateTime = ZonedDateTime.now()): ZonedDateTime? {
        val next = nextTrigger(alarm, now)
        if (next == null) {
            cancelPending(alarm.id, Kind.RING)
        } else {
            setAlarmClock(alarm.id, Kind.RING, next.toInstant())
        }
        return next
    }

    /** Hace sonar otra vez [alarmId] dentro de [minutes] minutos. */
    fun snooze(alarmId: Long, minutes: Long) {
        setAlarmClock(alarmId, Kind.SNOOZE, Instant.now().plusSeconds(minutes * 60))
    }

    /** Anula la próxima vez y el posponer de [alarmId]. */
    fun cancel(alarmId: Long) {
        cancelPending(alarmId, Kind.RING)
        cancelPending(alarmId, Kind.SNOOZE)
    }

    // USE_EXACT_ALARM, declarado en el manifiesto, da el permiso; lint solo conoce SCHEDULE_EXACT_ALARM.
    @SuppressLint("MissingPermission")
    private fun setAlarmClock(alarmId: Long, kind: Kind, at: Instant) {
        if (!canSchedule()) return
        val showIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        alarmManager.setAlarmClock(
            AlarmManager.AlarmClockInfo(at.toEpochMilli(), showIntent),
            firePendingIntent(alarmId, kind, create = true)!!,
        )
    }

    private fun cancelPending(alarmId: Long, kind: Kind) {
        firePendingIntent(alarmId, kind, create = false)?.let {
            alarmManager.cancel(it)
            it.cancel()
        }
    }

    private fun firePendingIntent(alarmId: Long, kind: Kind, create: Boolean): PendingIntent? {
        val intent = Intent(context, AlarmReceiver::class.java)
            .setAction(AlarmReceiver.ACTION_FIRE)
            .setData("ultimalarm://${kind.path}/$alarmId".toUri())
            .putExtra(AlarmReceiver.EXTRA_ALARM_ID, alarmId)
        val flags = PendingIntent.FLAG_IMMUTABLE or
            if (create) PendingIntent.FLAG_UPDATE_CURRENT else PendingIntent.FLAG_NO_CREATE
        return PendingIntent.getBroadcast(context, 0, intent, flags)
    }

    private enum class Kind(val path: String) { RING("ring"), SNOOZE("snooze") }
}
