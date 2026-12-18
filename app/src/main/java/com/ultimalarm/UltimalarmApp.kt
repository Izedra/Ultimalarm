package com.ultimalarm

import android.app.Application
import com.ultimalarm.data.AlarmRepository
import com.ultimalarm.data.AppDatabase

class UltimalarmApp : Application() {
    val repository: AlarmRepository by lazy {
        AlarmRepository(AppDatabase.create(this).alarmDao())
    }
}
