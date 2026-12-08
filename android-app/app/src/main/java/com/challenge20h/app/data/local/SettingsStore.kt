package com.challenge20h.app.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "timer_20h_settings")

class SettingsStore(private val context: Context) {

    private object Keys {
        val BACKEND_URL = stringPreferencesKey("backend_url")
        val ACTIVE_CHALLENGE_ID = stringPreferencesKey("active_challenge_id")
        val LAST_SYNC_MS = longPreferencesKey("last_sync_ms")
    }

    val backendUrlFlow: Flow<String> = context.dataStore.data.map { it[Keys.BACKEND_URL] ?: "" }
    val activeChallengeIdFlow: Flow<String?> = context.dataStore.data.map { it[Keys.ACTIVE_CHALLENGE_ID] }
    val lastSyncMsFlow: Flow<Long?> = context.dataStore.data.map { it[Keys.LAST_SYNC_MS] }

    suspend fun getBackendUrl(): String = backendUrlFlow.first()

    suspend fun setBackendUrl(url: String) {
        context.dataStore.edit { it[Keys.BACKEND_URL] = url.trim() }
    }

    suspend fun setActiveChallengeId(id: String) {
        context.dataStore.edit { it[Keys.ACTIVE_CHALLENGE_ID] = id }
    }

    suspend fun setLastSyncMs(timestampMs: Long) {
        context.dataStore.edit { it[Keys.LAST_SYNC_MS] = timestampMs }
    }
}
