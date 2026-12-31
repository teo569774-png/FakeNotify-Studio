package com.fakenotify.studio

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.fakenotify.studio.notify.NotificationHelper
import com.fakenotify.studio.ui.FakeNotifyApp
import com.fakenotify.studio.ui.FakeNotifyTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        NotificationHelper.createChannel(this)
        setContent {
            FakeNotifyTheme {
                FakeNotifyApp()
            }
        }
    }
}
