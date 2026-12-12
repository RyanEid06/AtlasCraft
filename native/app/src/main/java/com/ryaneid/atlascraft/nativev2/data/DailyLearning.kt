package com.ryaneid.atlascraft.nativev2.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.ryaneid.atlascraft.nativev2.domain.DailyKind

@Entity(tableName = "daily_assignment", primaryKeys = ["day", "kind"], indices = [Index("sessionId", unique = true)])
data class DailyAssignment(
    val day: Long,
    val kind: DailyKind,
    val zone: String,
    val target: Int,
    val introductionCodes: String,
    val questions: String,
    val guidedCount: Int = 0,
    val sessionId: String? = null,
    val endedAt: Long? = null,
    val correct: Int? = null,
    val total: Int? = null,
)

@Entity(tableName = "daily_reward", indices = [Index("day")])
data class DailyReward(
    @PrimaryKey val source: String,
    val day: Long,
    val zone: String,
    val earnedAt: Long,
    val xp: Int,
)
