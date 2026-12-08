package com.challenge20h.app

import android.app.Application
import com.challenge20h.app.data.local.AppDatabase
import com.challenge20h.app.data.local.SettingsStore
import com.challenge20h.app.data.repository.ChallengeRepository
import com.challenge20h.app.worker.SyncWorker

class Timer20hApplication : Application() {
    lateinit var repository: ChallengeRepository
        private set

    override fun onCreate() {
        super.onCreate()
        val database = AppDatabase.getInstance(this)
        val settingsStore = SettingsStore(this)
        repository = ChallengeRepository(database.challengeDao(), settingsStore)
        SyncWorker.schedule(this)
    }
}
