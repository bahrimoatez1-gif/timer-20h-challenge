package com.challenge20h.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ChallengeDao {

    @Query("SELECT * FROM challenges ORDER BY updatedAtMs DESC")
    fun observeAllChallenges(): Flow<List<ChallengeEntity>>

    @Query("SELECT * FROM challenges WHERE id = :id LIMIT 1")
    suspend fun getChallengeById(id: String): ChallengeEntity?

    @Query("SELECT * FROM challenges WHERE status = 'RUNNING' LIMIT 1")
    suspend fun getRunningChallenge(): ChallengeEntity?

    @Query("SELECT * FROM challenges WHERE syncState != 'SYNCED'")
    suspend fun getPendingChallenges(): List<ChallengeEntity>

    @Query("SELECT COUNT(*) FROM challenges WHERE syncState != 'SYNCED'")
    fun observePendingChallengeCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChallenge(challenge: ChallengeEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChallenges(challenges: List<ChallengeEntity>)

    @Query("DELETE FROM challenges WHERE id = :id")
    suspend fun deleteChallengeById(id: String)

    @Query("SELECT * FROM session_logs ORDER BY endTimeMs DESC")
    fun observeAllSessions(): Flow<List<SessionLogEntity>>

    @Query("SELECT * FROM session_logs WHERE challengeId = :challengeId ORDER BY endTimeMs DESC")
    fun observeSessionsForChallenge(challengeId: String): Flow<List<SessionLogEntity>>

    @Query("SELECT * FROM session_logs WHERE syncState != 'SYNCED'")
    suspend fun getPendingSessions(): List<SessionLogEntity>

    @Query("SELECT COUNT(*) FROM session_logs WHERE syncState != 'SYNCED'")
    fun observePendingSessionCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: SessionLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSessions(sessions: List<SessionLogEntity>)

    @Query("UPDATE challenges SET syncState = 'SYNCED' WHERE id IN (:ids)")
    suspend fun markChallengesSynced(ids: List<String>)

    @Query("UPDATE session_logs SET syncState = 'SYNCED' WHERE id IN (:ids)")
    suspend fun markSessionsSynced(ids: List<String>)
}
