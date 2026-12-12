package com.ryaneid.atlascraft.nativev2.widget

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.ryaneid.atlascraft.nativev2.AtlasApplication
import com.ryaneid.atlascraft.nativev2.R
import com.ryaneid.atlascraft.nativev2.domain.ActivityTime
import com.ryaneid.atlascraft.nativev2.domain.DailyKind
import java.util.Calendar
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.first

private const val reminderTag = "atlas.daily.reminder"
private const val channel = "atlas_learning"

fun nextReminder(instant: Long, minute: Int, zone: TimeZone = TimeZone.getDefault()): Long {
    fun Calendar.chooseTime() {
        set(Calendar.HOUR_OF_DAY, minute / 60)
        set(Calendar.MINUTE, minute % 60)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val next = Calendar.getInstance(zone).apply { timeInMillis = instant; chooseTime() }
    if (next.timeInMillis <= instant) {
        next.add(Calendar.DAY_OF_YEAR, 1)
        next.chooseTime()
    }
    return next.timeInMillis
}

fun scheduleReminder(context: Context, minute: Int?) {
    val manager = WorkManager.getInstance(context)
    if (minute == null) {
        manager.cancelAllWorkByTag(reminderTag)
        return
    }
    val now = System.currentTimeMillis()
    val target = nextReminder(now, minute)
    val request = OneTimeWorkRequestBuilder<ReminderWorker>()
        .setInputData(workDataOf("minute" to minute))
        .setInitialDelay(target - now, TimeUnit.MILLISECONDS)
        .addTag(reminderTag)
        .build()
    manager.enqueueUniqueWork("$reminderTag.$target", ExistingWorkPolicy.KEEP, request)
}

class ReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as AtlasApplication
        val profile = app.preferences.profile.first()
        val minute = profile.reminderMinute ?: return Result.success()
        if (minute != inputData.getInt("minute", -1)) return Result.success()
        scheduleReminder(app, minute)
        val calendar = Calendar.getInstance()
        if (calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE) < minute) return Result.success()
        val now = ActivityTime.now()
        val completed = app.practice.assignment(now.day, DailyKind.LESSON)?.endedAt != null
        if (completed || !canNotify(app)) return Result.success()
        val manager = app.getSystemService(NotificationManager::class.java)
        if (!manager.areNotificationsEnabled() || !app.preferences.claimReminderDay(now.day)) return Result.success()
        if (Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(NotificationChannel(channel, "AtlasCraft learning", NotificationManager.IMPORTANCE_DEFAULT))
        }
        val intent = PendingIntent.getActivity(app, 0, widgetIntent(app, WidgetRoute.LESSON),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val notification = NotificationCompat.Builder(app, channel)
            .setSmallIcon(R.drawable.ic_atlas)
            .setContentTitle("AtlasCraft daily challenge")
            .setContentText("${profile.name}, your next geography lesson is ready.")
            .setContentIntent(intent)
            .setAutoCancel(true)
            .build()
        manager.notify(101, notification)
        return Result.success()
    }
}

internal fun canNotify(context: Context): Boolean =
    Build.VERSION.SDK_INT < 33 ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
