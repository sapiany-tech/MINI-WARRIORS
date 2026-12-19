package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SaveDao {
    @Query("SELECT * FROM player_save WHERE id = 1 LIMIT 1")
    fun observeSave(): Flow<PlayerSaveEntity?>

    @Query("SELECT * FROM player_save WHERE id = 1 LIMIT 1")
    suspend fun getSaveOnce(): PlayerSaveEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSave(entity: PlayerSaveEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMatch(entity: MatchHistoryEntity)

    @Query("SELECT * FROM match_history ORDER BY timestampMs DESC LIMIT 20")
    fun observeRecentMatches(): Flow<List<MatchHistoryEntity>>

    @Query("DELETE FROM match_history")
    suspend fun clearMatchHistory()
}
