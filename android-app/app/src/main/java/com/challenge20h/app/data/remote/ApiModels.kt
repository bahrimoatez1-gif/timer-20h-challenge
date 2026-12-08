package com.challenge20h.app.data.remote

import com.challenge20h.app.data.local.ChallengeEntity
import com.challenge20h.app.data.local.SessionLogEntity
import com.challenge20h.app.data.local.SyncState
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ChallengeDto(
    val id: String,
    val title: String,
    val category: String,
    @SerialName("target_duration_ms") val targetDurationMs: Long,
    @SerialName("accumulated_elapsed_ms") val accumulatedElapsedMs: Long,
    val status: String,
    @SerialName("active_session_start_ms") val activeSessionStartMs: Long? = null,
    @SerialName("created_at_ms") val createdAtMs: Long,
    @SerialName("updated_at_ms") val updatedAtMs: Long
) {
    fun toEntity(): ChallengeEntity = ChallengeEntity(
        id = id,
        title = title,
        category = category,
        targetDurationMs = targetDurationMs,
        accumulatedElapsedMs = accumulatedElapsedMs,
        status = status,
        activeSessionStartMs = activeSessionStartMs,
        createdAtMs = createdAtMs,
        updatedAtMs = updatedAtMs,
        syncState = SyncState.SYNCED
    )
}

@Serializable
data class SessionLogDto(
    val id: String,
    @SerialName("challenge_id") val challengeId: String,
    @SerialName("start_time_ms") val startTimeMs: Long,
    @SerialName("end_time_ms") val endTimeMs: Long,
    @SerialName("duration_ms") val durationMs: Long,
    val note: String = "",
    @SerialName("updated_at_ms") val updatedAtMs: Long
) {
    fun toEntity(): SessionLogEntity = SessionLogEntity(
        id = id,
        challengeId = challengeId,
        startTimeMs = startTimeMs,
        endTimeMs = endTimeMs,
        durationMs = durationMs,
        note = note,
        updatedAtMs = updatedAtMs,
        syncState = SyncState.SYNCED
    )
}

@Serializable
data class SyncBatchRequest(
    val challenges: List<ChallengeDto>,
    val sessions: List<SessionLogDto>
)

@Serializable
data class SyncBatchResponse(
    @SerialName("server_time_ms") val serverTimeMs: Long,
    val challenges: List<ChallengeDto>,
    val sessions: List<SessionLogDto>
)

fun ChallengeEntity.toDto(): ChallengeDto = ChallengeDto(
    id = id,
    title = title,
    category = category,
    targetDurationMs = targetDurationMs,
    accumulatedElapsedMs = accumulatedElapsedMs,
    status = status,
    activeSessionStartMs = activeSessionStartMs,
    createdAtMs = createdAtMs,
    updatedAtMs = updatedAtMs
)

fun SessionLogEntity.toDto(): SessionLogDto = SessionLogDto(
    id = id,
    challengeId = challengeId,
    startTimeMs = startTimeMs,
    endTimeMs = endTimeMs,
    durationMs = durationMs,
    note = note,
    updatedAtMs = updatedAtMs
)
