package com.challenge20h.app.data.repository

import com.challenge20h.app.data.local.ChallengeConstants
import com.challenge20h.app.data.local.ChallengeDao
import com.challenge20h.app.data.local.ChallengeEntity
import com.challenge20h.app.data.local.ChallengeStatus
import com.challenge20h.app.data.local.SessionLogEntity
import com.challenge20h.app.data.local.SettingsStore
import com.challenge20h.app.data.local.SyncState
import com.challenge20h.app.data.remote.NetworkClient
import com.challenge20h.app.data.remote.SyncBatchRequest
import com.challenge20h.app.data.remote.toDto
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

sealed class SyncResult {
    data object OfflineNoServer : SyncResult()
    data class Success(val syncedCount: Int) : SyncResult()
    data class Failure(val message: String) : SyncResult()
}

class ChallengeRepository(
    private val dao: ChallengeDao,
    private val settings: SettingsStore
) {
    val challengesFlow: Flow<List<ChallengeEntity>> = dao.observeAllChallenges()
    val sessionsFlow: Flow<List<SessionLogEntity>> = dao.observeAllSessions()
    val activeChallengeIdFlow: Flow<String?> = settings.activeChallengeIdFlow
    val backendUrlFlow: Flow<String> = settings.backendUrlFlow
    val lastSyncMsFlow: Flow<Long?> = settings.lastSyncMsFlow

    val pendingSyncCountFlow: Flow<Int> = combine(
        dao.observePendingChallengeCount(),
        dao.observePendingSessionCount()
    ) { c, s -> c + s }

    suspend fun ensureDefaultChallenge(): ChallengeEntity {
        val existing = dao.observeAllChallenges().first()
        if (existing.isNotEmpty()) {
            val activeId = settings.activeChallengeIdFlow.first()
            return existing.firstOrNull { it.id == activeId } ?: existing.first().also {
                settings.setActiveChallengeId(it.id)
            }
        }
        val starter = ChallengeEntity(
            title = "My First 20-Hour Challenge",
            category = "Deep Focus",
            targetDurationMs = ChallengeConstants.TWENTY_HOURS_MS
        )
        dao.upsertChallenge(starter)
        settings.setActiveChallengeId(starter.id)
        return starter
    }

    suspend fun createChallenge(title: String, category: String): ChallengeEntity {
        val entity = ChallengeEntity(
            title = title.trim().ifEmpty { "20-Hour Challenge" },
            category = category.trim().ifEmpty { "Skill Mastery" },
            targetDurationMs = ChallengeConstants.TWENTY_HOURS_MS
        )
        dao.upsertChallenge(entity)
        settings.setActiveChallengeId(entity.id)
        return entity
    }

    suspend fun selectChallenge(challengeId: String) {
        settings.setActiveChallengeId(challengeId)
    }

    suspend fun deleteChallenge(challengeId: String) {
        dao.deleteChallengeById(challengeId)
    }

    suspend fun getRunningChallenge(): ChallengeEntity? = dao.getRunningChallenge()

    suspend fun startOrResume(challengeId: String): ChallengeEntity? {
        val now = System.currentTimeMillis()
        // Pause any other running challenge first to keep single active timer
        val currentlyRunning = dao.getRunningChallenge()
        if (currentlyRunning != null && currentlyRunning.id != challengeId) {
            pause(currentlyRunning.id, note = "Switched challenge")
        }

        val target = dao.getChallengeById(challengeId) ?: return null
        if (target.status == ChallengeStatus.RUNNING || target.status == ChallengeStatus.COMPLETED) {
            return target
        }

        val updated = target.copy(
            status = ChallengeStatus.RUNNING,
            activeSessionStartMs = now,
            updatedAtMs = now,
            syncState = SyncState.PENDING
        )
        dao.upsertChallenge(updated)
        settings.setActiveChallengeId(updated.id)
        return updated
    }

    suspend fun pause(challengeId: String, note: String = ""): ChallengeEntity? {
        val now = System.currentTimeMillis()
        val current = dao.getChallengeById(challengeId) ?: return null
        if (current.status != ChallengeStatus.RUNNING || current.activeSessionStartMs == null) {
            return current
        }

        val sessionDuration = (now - current.activeSessionStartMs).coerceAtLeast(0L)
        val totalElapsed = (current.accumulatedElapsedMs + sessionDuration)
            .coerceAtMost(current.targetDurationMs)
        val reachedGoal = totalElapsed >= current.targetDurationMs

        val updated = current.copy(
            accumulatedElapsedMs = totalElapsed,
            status = if (reachedGoal) ChallengeStatus.COMPLETED else ChallengeStatus.PAUSED,
            activeSessionStartMs = null,
            updatedAtMs = now,
            syncState = SyncState.PENDING
        )
        dao.upsertChallenge(updated)

        if (sessionDuration >= 1000L) {
            dao.insertSession(
                SessionLogEntity(
                    challengeId = current.id,
                    startTimeMs = current.activeSessionStartMs,
                    endTimeMs = now,
                    durationMs = sessionDuration,
                    note = note.trim(),
                    updatedAtMs = now,
                    syncState = SyncState.PENDING
                )
            )
        }
        return updated
    }

    suspend fun completeIfFinished(challengeId: String): Boolean {
        val now = System.currentTimeMillis()
        val current = dao.getChallengeById(challengeId) ?: return false
        if (current.status == ChallengeStatus.RUNNING && current.currentElapsedMs(now) >= current.targetDurationMs) {
            pause(challengeId, note = "20-Hour Challenge Completed!")
            return true
        }
        return false
    }

    suspend fun resetChallenge(challengeId: String): ChallengeEntity? {
        val now = System.currentTimeMillis()
        val current = dao.getChallengeById(challengeId) ?: return null
        val reset = current.copy(
            accumulatedElapsedMs = 0L,
            status = ChallengeStatus.IDLE,
            activeSessionStartMs = null,
            updatedAtMs = now,
            syncState = SyncState.PENDING
        )
        dao.upsertChallenge(reset)
        return reset
    }

    suspend fun setBackendUrl(url: String) = settings.setBackendUrl(url)

    suspend fun exportOfflineJsonBackup(): String {
        val challenges = dao.observeAllChallenges().first().map { it.toDto() }
        val sessions = dao.observeAllSessions().first().map { it.toDto() }
        val payload = SyncBatchRequest(challenges = challenges, sessions = sessions)
        return Json { prettyPrint = true; encodeDefaults = true }.encodeToString(payload)
    }

    suspend fun syncWithBackend(): SyncResult {
        val baseUrl = settings.getBackendUrl()
        if (baseUrl.isBlank()) return SyncResult.OfflineNoServer

        return try {
            val pendingChallenges = dao.getPendingChallenges()
            val pendingSessions = dao.getPendingSessions()
            val api = NetworkClient.create(baseUrl)
            val response = api.syncBatch(
                SyncBatchRequest(
                    challenges = pendingChallenges.map { it.toDto() },
                    sessions = pendingSessions.map { it.toDto() }
                )
            )

            // Mark local pushed records synced and merge remote state
            if (pendingChallenges.isNotEmpty()) {
                dao.markChallengesSynced(pendingChallenges.map { it.id })
            }
            if (pendingSessions.isNotEmpty()) {
                dao.markSessionsSynced(pendingSessions.map { it.id })
            }

            // Merge server records that are newer than local
            val mergedChallenges = response.challenges.mapNotNull { remote ->
                val local = dao.getChallengeById(remote.id)
                if (local == null || remote.updatedAtMs > local.updatedAtMs) {
                    remote.toEntity()
                } else null
            }
            if (mergedChallenges.isNotEmpty()) {
                dao.upsertChallenges(mergedChallenges)
            }
            if (response.sessions.isNotEmpty()) {
                dao.upsertSessions(response.sessions.map { it.toEntity() })
            }

            settings.setLastSyncMs(response.serverTimeMs)
            SyncResult.Success(pendingChallenges.size + pendingSessions.size)
        } catch (e: Exception) {
            SyncResult.Failure(e.localizedMessage ?: "Network unavailable — changes remain saved offline.")
        }
    }
}
