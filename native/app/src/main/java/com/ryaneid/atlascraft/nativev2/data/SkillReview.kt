package com.ryaneid.atlascraft.nativev2.data

import androidx.room.Embedded
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.ryaneid.atlascraft.nativev2.domain.RecallOutcome
import com.ryaneid.atlascraft.nativev2.domain.RecallState

@Entity(tableName = "skill_progress", indices = [Index("dueDay")])
data class SkillProgress(
    @PrimaryKey val skillId: String,
    @Embedded val recall: RecallState,
    @ColumnInfo(defaultValue = "0") val masteredBefore: Boolean = false,
)

@Entity(tableName = "skill_review", primaryKeys = ["sessionId", "position"], indices = [Index("answeredAt"), Index("skillId")])
data class SkillReview(
    val sessionId: String,
    val position: Int,
    val skillId: String,
    val outcome: RecallOutcome,
    val assisted: Boolean,
    val localDay: Long,
    val expected: String,
    val submitted: String?,
    val responseMs: Long,
    val answeredAt: Long,
    val questionMode: String? = null,
)
