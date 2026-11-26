package com.example.notificationlog

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.example.notificationlog.ui.NotificationLogApp
import com.example.notificationlog.ui.NotificationLogTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            NotificationLogTheme {
                NotificationLogApp()
            }
        }
    }
}
