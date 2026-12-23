package com.vitta.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface SessionDao {
    @Query("SELECT * FROM local_sessions WHERE syncStatus = '${SyncStatus.IN_PROGRESS}' ORDER BY startedAt DESC LIMIT 1")
    fun observeActiveSession(): Flow<LocalSessionEntity?>

    @Query("SELECT * FROM local_sessions WHERE syncStatus = '${SyncStatus.IN_PROGRESS}' ORDER BY startedAt DESC LIMIT 1")
    suspend fun getActiveSession(): LocalSessionEntity?

    @Query("SELECT * FROM local_sessions WHERE id = :sessionId LIMIT 1")
    suspend fun getSessionById(sessionId: String): LocalSessionEntity?

    @Query("SELECT * FROM local_sessions WHERE syncStatus = '${SyncStatus.PENDING}' ORDER BY startedAt ASC")
    suspend fun getPendingSessions(): List<LocalSessionEntity>

    @Query("SELECT COUNT(*) FROM local_sessions WHERE syncStatus = '${SyncStatus.PENDING}'")
    fun observePendingCount(): Flow<Int>

    @Query(
        "SELECT COUNT(*) FROM local_sessions " +
            "WHERE syncStatus != '${SyncStatus.IN_PROGRESS}' AND startedAt >= :sinceIso"
    )
    fun observeCompletedCountSince(sinceIso: String): Flow<Int>

    // REPLACE apagaria a linha antiga e o CASCADE levaria as séries junto.
    @Upsert
    suspend fun upsertSession(session: LocalSessionEntity)

    @Query("UPDATE local_sessions SET syncStatus = :status WHERE id IN (:ids)")
    suspend fun updateSyncStatus(ids: List<String>, status: String)

    @Query("SELECT * FROM local_sets WHERE sessionId = :sessionId ORDER BY performedAt ASC, setNumber ASC")
    fun observeSetsForSession(sessionId: String): Flow<List<LocalSetEntity>>

    @Query("SELECT * FROM local_sets WHERE sessionId = :sessionId ORDER BY performedAt ASC, setNumber ASC")
    suspend fun getSetsForSession(sessionId: String): List<LocalSetEntity>

    @Query(
        "SELECT * FROM local_sessions " +
            "WHERE syncStatus != '${SyncStatus.IN_PROGRESS}' " +
            "ORDER BY startedAt DESC"
    )
    fun observeCompletedSessions(): Flow<List<LocalSessionEntity>>

    @Query(
        "SELECT s.* FROM local_sets s " +
            "INNER JOIN local_sessions ws ON ws.id = s.sessionId " +
            "WHERE ws.syncStatus != '${SyncStatus.IN_PROGRESS}' " +
            "ORDER BY ws.startedAt ASC, s.setNumber ASC"
    )
    fun observeCompletedSets(): Flow<List<LocalSetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSet(set: LocalSetEntity)

    @Transaction
    suspend fun saveWithSets(session: LocalSessionEntity, sets: List<LocalSetEntity>) {
        upsertSession(session)
        sets.forEach { upsertSet(it) }
    }

    @Query("DELETE FROM local_sessions WHERE id = :id AND syncStatus != '${SyncStatus.SYNCED}'")
    suspend fun deleteUnsyncedSession(id: String)

    @Query("DELETE FROM local_sessions")
    suspend fun clearAllSessions()
}
