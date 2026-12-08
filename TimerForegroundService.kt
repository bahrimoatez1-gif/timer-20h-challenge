package com.challenge20h.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.challenge20h.app.MainActivity
import com.challenge20h.app.Timer20hApplication
import com.challenge20h.app.data.local.ChallengeStatus
import com.challenge20h.app.widget.ChallengeWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class TimerForegroundService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var tickerJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val repo = (application as Timer20hApplication).repository
        when (intent?.action) {
            ACTION_PAUSE -> {
                val id = intent.getStringExtra(EXTRA_CHALLENGE_ID)
                serviceScope.launch {
                    if (id != null) repo.pause(id)
                    ChallengeWidgetProvider.requestUpdate(this@TimerForegroundService)
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                }
                return START_NOT_STICKY
            }
            ACTION_STOP -> {
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            else -> {
                startForeground(NOTIFICATION_ID, buildTimerNotification("20-Hour Challenge", "Timer running offline...", null))
                startTicker()
                return START_STICKY
            }
        }
    }

    private fun startTicker() {
        tickerJob?.cancel()
        val repo = (application as Timer20hApplication).repository
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        tickerJob = serviceScope.launch {
            while (isActive) {
                val running = repo.getRunningChallenge()
                if (running == null || running.status != ChallengeStatus.RUNNING) {
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                    break
                }

                val now = System.currentTimeMillis()
                val elapsed = running.currentElapsedMs(now)
                val remaining = running.remainingMs(now)

                if (elapsed >= running.targetDurationMs) {
                    repo.completeIfFinished(running.id)
                    showCompletionNotification(running.title)
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                    break
                }

                val subtitle = "Elapsed ${formatHms(elapsed)}  •  Left ${formatHms(remaining)}"
                manager.notify(NOTIFICATION_ID, buildTimerNotification(running.title, subtitle, running.id))
                ChallengeWidgetProvider.requestUpdate(this@TimerForegroundService)
                delay(1000L)
            }
        }
    }

    private fun buildTimerNotification(title: String, content: String, challengeId: String?): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(this, CHANNEL_TIMER)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(title)
            .setContentText(content)
            .setContentIntent(openIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)

        if (challengeId != null) {
            val pauseIntent = PendingIntent.getService(
                this,
                1,
                Intent(this, TimerForegroundService::class.java).apply {
                    action = ACTION_PAUSE
                    putExtra(EXTRA_CHALLENGE_ID, challengeId)
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(android.R.drawable.ic_media_pause, "Pause", pauseIntent)
        }

        return builder.build()
    }

    private fun showCompletionNotification(title: String) {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val notification = NotificationCompat.Builder(this, CHANNEL_ALERTS)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("20-Hour Challenge Completed!")
            .setContentText("Congratulations! You finished 20 hours on $title.")
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        manager.notify(COMPLETION_NOTIFICATION_ID, notification)
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val timerChannel = NotificationChannel(
                CHANNEL_TIMER,
                "Active 20H Timer",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows live elapsed and remaining time while offline timer is running."
            }
            val alertChannel = NotificationChannel(
                CHANNEL_ALERTS,
                "Challenge Completion Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifies you when you complete the 20-hour target."
            }
            manager.createNotificationChannel(timerChannel)
            manager.createNotificationChannel(alertChannel)
        }
    }

    override fun onDestroy() {
        tickerJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val CHANNEL_TIMER = "timer_20h_active"
        const val CHANNEL_ALERTS = "timer_20h_alerts"
        const val NOTIFICATION_ID = 2001
        const val COMPLETION_NOTIFICATION_ID = 2002
        const val ACTION_START = "com.challenge20h.app.ACTION_START"
        const val ACTION_PAUSE = "com.challenge20h.app.ACTION_PAUSE"
        const val ACTION_STOP = "com.challenge20h.app.ACTION_STOP"
        const val EXTRA_CHALLENGE_ID = "extra_challenge_id"

        fun start(context: Context) {
            val intent = Intent(context, TimerForegroundService::class.java).apply {
                action = ACTION_START
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, TimerForegroundService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }

        fun formatHms(ms: Long): String {
            val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
            val hours = totalSeconds / 3600L
            val minutes = (totalSeconds % 3600L) / 60L
            val seconds = totalSeconds % 60L
            return String.format("%02d:%02d:%02d", hours, minutes, seconds)
        }
    }
}
