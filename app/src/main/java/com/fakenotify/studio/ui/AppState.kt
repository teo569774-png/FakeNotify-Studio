package com.fakenotify.studio.ui

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.fakenotify.studio.data.NotifData
import com.fakenotify.studio.data.Storage

class AppState(private val context: Context) {
    var appName by mutableStateOf("FakeNotify")
    var title by mutableStateOf("Hello 👋")
    var message by mutableStateOf("This is a custom notification made with FakeNotify Studio.")
    var iconKey by mutableStateOf("bell")
    var imagePath by mutableStateOf<String?>(null)
    var delaySeconds by mutableStateOf(0)

    val history = mutableStateListOf<NotifData>()
    val templates = mutableStateListOf<NotifData>()

    fun refresh() {
        history.clear()
        history.addAll(Storage.history(context))
        templates.clear()
        templates.addAll(Storage.templates(context))
    }

    fun draft(templateName: String = ""): NotifData = NotifData(
        id = System.currentTimeMillis(),
        appName = appName.ifBlank { "FakeNotify" },
        title = title,
        message = message,
        iconKey = iconKey,
        imagePath = imagePath,
        delaySeconds = delaySeconds,
        templateName = templateName
    )

    fun load(n: NotifData) {
        appName = n.appName
        title = n.title
        message = n.message
        iconKey = n.iconKey
        imagePath = n.imagePath
        delaySeconds = n.delaySeconds
    }
}
