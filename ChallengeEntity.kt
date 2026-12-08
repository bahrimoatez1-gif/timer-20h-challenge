package com.challenge20h.app.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

object ChallengeConstants {
    const val TWENTY_HOURS_MS: Long = 20L * 60L * 60L * 1000L // 72,000,000 ms
}

object ChallengeStatus {
    const val IDLE = "IDLE"
    const val RUNNING = "RUNNING"
    const val PAUSED = "PAUSED"
    const val COMPLETED = "COMPLETED"
}

object SyncState {
    const val PENDING = "PENDING"
    const val SYNCED = "SYNCED"
}

@Entity(tableName = "challenges")
data class ChallengeEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val category: String = "Skill Mastery",
    val targetDurationMs: Long = ChallengeConstants.TWENTY_HOURS_MS,
    val accumulatedElapsedMs: Long = 0L,
    val status: String = ChallengeStatus.IDLE,
    val activeSessionStartMs: Long? = null,
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis(),
    val syncState: String = SyncState.PENDING
) {
    fun currentElapsedMs(nowMs: Long = System.currentTimeMillis()): Long {
        val runningDelta = if (status == ChallengeStatus.RUNNING && activeSessionStartMs != null) {
            (nowMs - activeSessionStartMs).coerceAtLeast(0L)
        } else {
            0L
        }
        return (accumulatedElapsedMs + runningDelta).coerceAtMost(targetDurationMs)
    }

    fun remainingMs(nowMs: Long = System.currentTimeMillis()): Long {
        return (targetDurationMs - currentElapsedMs(nowMs)).coerceAtLeast(0L)
    }

    fun progressFraction(nowMs: Long = System.currentTimeMillis()): Float {
        if (targetDurationMs <= 0L) return 1f
        return (currentElapsedMs(nowMs).toFloat() / targetDurationMs.toFloat()).coerceIn(0f, 1f)
    }
}

@Entity(
    tableName = "session_logs",
    foreignKeys = [
        ForeignKey(
            entity = ChallengeEntity::class,
            parentColumns = ["id"],
            childColumns = ["challengeId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("challengeId")]
)
data class SessionLogEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val challengeId: String,
    val startTimeMs: Long,
    val endTimeMs: Long,
    val durationMs: Long,
    val note: String = "",
    val updatedAtMs: Long = System.currentTimeMillis(),
    val syncState: String = SyncState.PENDING
)
