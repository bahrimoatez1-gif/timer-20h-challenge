package com.challenge20h.app.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.challenge20h.app.Timer20hApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pendingResult = goAsync()
        val app = context.applicationContext as Timer20hApplication
        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (app.repository.getRunningChallenge() != null) {
                    TimerForegroundService.start(context)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
