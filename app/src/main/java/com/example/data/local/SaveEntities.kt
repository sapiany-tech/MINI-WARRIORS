package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "player_save")
data class PlayerSaveEntity(
    @PrimaryKey val id: Int = 1,
    val schemaVersion: Int,
    val payloadJson: String,
    val updatedAtMs: Long
)

@Entity(tableName = "match_history")
data class MatchHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val modeId: String,
    val worldId: String,
    val score: Int,
    val coinsEarned: Int,
    val victory: Boolean,
    val timestampMs: Long
)
