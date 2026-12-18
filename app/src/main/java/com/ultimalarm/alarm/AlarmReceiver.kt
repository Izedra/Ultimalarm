package com.ultimalarm.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Lo despierta el sistema cuando llega la hora de una alarma o de un posponer. */
class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_FIRE) return
        val id = intent.getLongExtra(EXTRA_ALARM_ID, -1)
        if (id < 0) return
        // setAlarmClock permite arrancar un servicio en primer plano desde aquí.
        context.startForegroundService(AlarmRingingService.ringIntent(context, id))
    }

    companion object {
        const val ACTION_FIRE = "com.ultimalarm.action.FIRE"
        const val EXTRA_ALARM_ID = "alarm_id"
    }
}
