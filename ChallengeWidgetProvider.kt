package com.challenge20h.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.challenge20h.app.MainActivity
import com.challenge20h.app.R
import com.challenge20h.app.Timer20hApplication
import com.challenge20h.app.data.local.ChallengeStatus
import com.challenge20h.app.service.TimerForegroundService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ChallengeWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                updateWidgets(context, appWidgetManager, appWidgetIds)
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_TOGGLE_TIMER) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val repo = (context.applicationContext as Timer20hApplication).repository
                    val active = repo.ensureDefaultChallenge()
                    if (active.status == ChallengeStatus.RUNNING) {
                        repo.pause(active.id, note = "Paused from widget")
                        TimerForegroundService.stop(context)
                    } else if (active.status != ChallengeStatus.COMPLETED) {
                        repo.startOrResume(active.id)
                        TimerForegroundService.start(context)
                    }
                    val manager = AppWidgetManager.getInstance(context)
                    val ids = manager.getAppWidgetIds(
                        ComponentName(context, ChallengeWidgetProvider::class.java)
                    )
                    updateWidgets(context, manager, ids)
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }

    companion object {
        const val ACTION_TOGGLE_TIMER = "com.challenge20h.app.widget.ACTION_TOGGLE_TIMER"

        fun requestUpdate(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, ChallengeWidgetProvider::class.java)
            )
            if (ids.isEmpty()) return
            CoroutineScope(Dispatchers.IO).launch {
                updateWidgets(context, manager, ids)
            }
        }

        private suspend fun updateWidgets(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            val repo = (context.applicationContext as Timer20hApplication).repository
            val active = repo.ensureDefaultChallenge()
            val now = System.currentTimeMillis()
            val elapsed = active.currentElapsedMs(now)
            val progress = active.progressFraction(now)
            val isRunning = active.status == ChallengeStatus.RUNNING
            val isCompleted = active.status == ChallengeStatus.COMPLETED

            val openAppIntent = PendingIntent.getActivity(
                context,
                100,
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val toggleIntent = PendingIntent.getBroadcast(
                context,
                101,
                Intent(context, ChallengeWidgetProvider::class.java).apply {
                    action = ACTION_TOGGLE_TIMER
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val buttonLabel = when {
                isCompleted -> "Done"
                isRunning -> "Pause"
                elapsed > 0L -> "Resume"
                else -> "Start"
            }

            for (appWidgetId in appWidgetIds) {
                val views = RemoteViews(context.packageName, R.layout.widget_challenge_20h)
                views.setTextViewText(R.id.widget_title, active.title)
                views.setTextViewText(R.id.widget_status, active.status)
                views.setTextViewText(R.id.widget_timer, TimerForegroundService.formatHms(elapsed))
                views.setTextViewText(
                    R.id.widget_subtitle,
                    String.format("%.1f%% of 20:00:00", progress * 100f)
                )
                views.setProgressBar(R.id.widget_progress, 1000, (progress * 1000f).toInt(), false)
                views.setTextViewText(R.id.widget_toggle_btn, buttonLabel)
                views.setOnClickPendingIntent(R.id.widget_root, openAppIntent)
                views.setOnClickPendingIntent(R.id.widget_toggle_btn, toggleIntent)
                appWidgetManager.updateAppWidget(appWidgetId, views)
            }
        }
    }
}
