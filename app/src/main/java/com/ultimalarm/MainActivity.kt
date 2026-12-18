package com.ultimalarm

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.ultimalarm.ui.AlarmListScreen
import com.ultimalarm.ui.theme.UltimalarmTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            UltimalarmTheme {
                AlarmListScreen()
            }
        }
    }
}
