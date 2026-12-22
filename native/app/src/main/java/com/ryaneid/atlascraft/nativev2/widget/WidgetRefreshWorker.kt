package com.ryaneid.atlascraft.nativev2.widget

import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.updateAll
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import java.util.concurrent.Executor
import java.util.concurrent.TimeUnit

private const val clockChangedKey = "clockChanged"

/** Inexact by design: the launcher keeps its hourly refresh as a fallback. */
internal fun scheduleWidgetRefresh(context: Context, clockChanged: Boolean = false) {
    val now = System.currentTimeMillis()
    val target = nextWidgetRefresh(now)
    val request = OneTimeWorkRequestBuilder<WidgetRefreshWorker>()
        .setInitialDelay(target - now, TimeUnit.MILLISECONDS)
        .build()
    WorkManager.getInstance(context).enqueueUniqueWork("atlas.widget.day.$target",
        if (clockChanged) ExistingWorkPolicy.REPLACE else ExistingWorkPolicy.KEEP, request)
}

class WidgetRefreshWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val context = applicationContext
        if (GlanceAppWidgetManager(context).getGlanceIds(AtlasWidget::class.java).isEmpty()) return Result.success()
        // Enqueue the next day's work even if the existing Glance session is still active.
        scheduleWidgetRefresh(context, inputData.getBoolean(clockChangedKey, false))
        AtlasWidget().updateAll(context)
        return Result.success()
    }
}

/** Recalculate on real clock changes only; no per-minute broadcasts or exact alarms. */
class WidgetClockReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_TIME_CHANGED && intent.action != Intent.ACTION_TIMEZONE_CHANGED) return
        val provider = ComponentName(context, AtlasWidgetReceiver::class.java)
        if (AppWidgetManager.getInstance(context).getAppWidgetIds(provider).isEmpty()) return
        val pending = goAsync()
        try {
            val request = OneTimeWorkRequestBuilder<WidgetRefreshWorker>()
                .setInputData(workDataOf(clockChangedKey to true))
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork("atlas.widget.clock-change", ExistingWorkPolicy.REPLACE, request)
                .result.addListener({ pending.finish() }, Executor { it.run() })
        } catch (failure: IllegalStateException) {
            pending.finish()
            Log.w("AtlasWidget", "Unable to enqueue refresh after a clock change", failure)
        }
    }
}
