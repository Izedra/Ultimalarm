package com.ultimalarm

import android.app.Application
import com.ultimalarm.alarm.AlarmController
import com.ultimalarm.alarm.AlarmRingingService
import com.ultimalarm.alarm.AlarmScheduler
import com.ultimalarm.data.AlarmRepository
import com.ultimalarm.data.AppDatabase

class UltimalarmApp : Application() {
    val controller: AlarmController by lazy {
        AlarmController(
            repository = AlarmRepository(AppDatabase.create(this).alarmDao()),
            scheduler = AlarmScheduler(this),
        )
    }

    override fun onCreate() {
        super.onCreate()
        AlarmRingingService.ensureChannel(this)
    }
}
