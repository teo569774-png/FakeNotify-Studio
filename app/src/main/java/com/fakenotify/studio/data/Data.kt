package com.fakenotify.studio.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.fakenotify.studio.R
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

/** One notification design: used for drafts, templates and history entries. */
data class NotifData(
    val id: Long = System.currentTimeMillis(),
    val appName: String,
    val title: String,
    val message: String,
    val iconKey: String = "bell",
    val imagePath: String? = null,
    val delaySeconds: Int = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val templateName: String = ""
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("appName", appName)
        put("title", title)
        put("message", message)
        put("iconKey", iconKey)
        put("imagePath", imagePath ?: "")
        put("delaySeconds", delaySeconds)
        put("timestamp", timestamp)
        put("templateName", templateName)
    }

    companion object {
        fun fromJson(o: JSONObject): NotifData = NotifData(
            id = o.optLong("id"),
            appName = o.optString("appName"),
            title = o.optString("title"),
            message = o.optString("message"),
            iconKey = o.optString("iconKey", "bell"),
            imagePath = o.optString("imagePath").ifBlank { null },
            delaySeconds = o.optInt("delaySeconds"),
            timestamp = o.optLong("timestamp"),
            templateName = o.optString("templateName")
        )
    }
}

/** Offline storage for history and templates (SharedPreferences + JSON). */
object Storage {
    private const val PREFS = "fakenotify_prefs"
    private const val KEY_HISTORY = "history"
    private const val KEY_TEMPLATES = "templates"
    private const val MAX_HISTORY = 200

    private fun prefs(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun load(c: Context, key: String): List<NotifData> {
        val raw = prefs(c).getString(key, "[]") ?: "[]"
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { NotifData.fromJson(arr.getJSONObject(it)) }
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun save(c: Context, key: String, list: List<NotifData>) {
        val arr = JSONArray()
        list.forEach { arr.put(it.toJson()) }
        prefs(c).edit().putString(key, arr.toString()).apply()
    }

    @Synchronized
    fun history(c: Context): List<NotifData> = load(c, KEY_HISTORY)

    @Synchronized
    fun addHistory(c: Context, n: NotifData) {
        save(c, KEY_HISTORY, (listOf(n) + load(c, KEY_HISTORY)).take(MAX_HISTORY))
    }

    @Synchronized
    fun clearHistory(c: Context) = save(c, KEY_HISTORY, emptyList())

    @Synchronized
    fun templates(c: Context): List<NotifData> = load(c, KEY_TEMPLATES)

    @Synchronized
    fun saveTemplate(c: Context, n: NotifData) {
        save(c, KEY_TEMPLATES, listOf(n) + load(c, KEY_TEMPLATES).filter { it.id != n.id })
    }

    @Synchronized
    fun deleteTemplate(c: Context, id: Long) {
        save(c, KEY_TEMPLATES, load(c, KEY_TEMPLATES).filter { it.id != id })
    }
}

/** Built-in icons that can be used as the notification's small icon. */
object NotifIcons {
    val all: List<Pair<String, Int>> = listOf(
        "bell" to R.drawable.ic_n_bell,
        "chat" to R.drawable.ic_n_chat,
        "mail" to R.drawable.ic_n_mail,
        "star" to R.drawable.ic_n_star,
        "heart" to R.drawable.ic_n_heart,
        "alert" to R.drawable.ic_n_alert
    )

    fun res(key: String): Int = all.firstOrNull { it.first == key }?.second ?: R.drawable.ic_n_bell
}

object ImageUtils {
    /** Copies a picked image into app storage (max 256 px) and returns its path. */
    fun saveIcon(context: Context, uri: Uri): String? {
        return try {
            val src = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
                ?: return null
            val max = 256
            val scale = minOf(1f, max.toFloat() / maxOf(src.width, src.height))
            val bmp = if (scale < 1f) {
                Bitmap.createScaledBitmap(
                    src,
                    (src.width * scale).toInt().coerceAtLeast(1),
                    (src.height * scale).toInt().coerceAtLeast(1),
                    true
                )
            } else src
            val dir = File(context.filesDir, "icons").apply { mkdirs() }
            val file = File(dir, "icon_${System.currentTimeMillis()}.png")
            FileOutputStream(file).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            file.absolutePath
        } catch (e: Exception) {
            null
        }
    }
}
