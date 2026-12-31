package com.fakenotify.studio.notify

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.fakenotify.studio.MainActivity
import com.fakenotify.studio.R
import com.fakenotify.studio.data.NotifData
import com.fakenotify.studio.data.NotifIcons
import com.fakenotify.studio.data.Storage
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

object NotificationHelper {
    const val CHANNEL_ID = "fakenotify_custom"
    const val WORK_TAG = "fakenotify_scheduled"

    fun createChannel(c: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                c.getString(R.string.channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = c.getString(R.string.channel_desc)
                enableLights(true)
                lightColor = 0xFF39FF14.toInt()
                enableVibration(true)
            }
            c.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    fun hasPermission(c: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(c, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(c).areNotificationsEnabled()
        }

    /** Displays a real local notification through NotificationManager. */
    @SuppressLint("MissingPermission")
    fun show(c: Context, n: NotifData): Boolean {
        createChannel(c)
        if (!hasPermission(c)) return false

        val intent = Intent(c, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val notifId = (n.id % Int.MAX_VALUE).toInt()
        val pending = PendingIntent.getActivity(
            c, notifId, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val builder = NotificationCompat.Builder(c, CHANNEL_ID)
            .setSmallIcon(NotifIcons.res(n.iconKey))
            .setContentTitle(n.title)
            .setContentText(n.message)
            .setSubText(n.appName)
            .setStyle(NotificationCompat.BigTextStyle().bigText(n.message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setColor(0xFF39FF14.toInt())
            .setAutoCancel(true)
            .setContentIntent(pending)

        n.imagePath?.let { path ->
            if (File(path).exists()) {
                BitmapFactory.decodeFile(path)?.let { builder.setLargeIcon(it) }
            }
        }

        return try {
            NotificationManagerCompat.from(c).notify(notifId, builder.build())
            Storage.addHistory(c, n.copy(timestamp = System.currentTimeMillis()))
            true
        } catch (e: SecurityException) {
            false
        }
    }

    /** Sends now, or schedules with WorkManager when a delay is set. */
    fun schedule(c: Context, n: NotifData): Boolean {
        if (n.delaySeconds <= 0) return show(c, n)
        val request = OneTimeWorkRequestBuilder<NotifyWorker>()
            .setInitialDelay(n.delaySeconds.toLong(), TimeUnit.SECONDS)
            .setInputData(workDataOf(NotifyWorker.KEY_JSON to n.toJson().toString()))
            .addTag(WORK_TAG)
            .build()
        WorkManager.getInstance(c).enqueue(request)
        return true
    }

    fun cancelScheduled(c: Context) {
        WorkManager.getInstance(c).cancelAllWorkByTag(WORK_TAG)
    }

    fun openSystemSettings(c: Context) {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, c.packageName)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        c.startActivity(intent)
    }
}

class NotifyWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result {
        val json = inputData.getString(KEY_JSON) ?: return Result.failure()
        val n = NotifData.fromJson(JSONObject(json))
        NotificationHelper.show(applicationContext, n)
        return Result.success()
    }

    companion object {
        const val KEY_JSON = "json"
    }
}
