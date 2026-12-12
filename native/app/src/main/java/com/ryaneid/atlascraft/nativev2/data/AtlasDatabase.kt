package com.ryaneid.atlascraft.nativev2.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "skill_introduction")
data class SkillIntroduction(@PrimaryKey val skillId: String, val introducedAt: Long)

@Entity(tableName = "capital_attempt")
data class CapitalAttempt(
    @PrimaryKey val id: String,
    val skillId: String,
    val submitted: String,
    val expected: String,
    val correct: Boolean,
    val answeredAt: Long,
)

data class AttemptTotals(val total: Int, val correct: Int)

@Dao
interface LearningDao {
    @Query("SELECT skillId FROM skill_introduction ORDER BY introducedAt DESC")
    fun introductions(): Flow<List<String>>

    @Query("SELECT COUNT(*) AS total, COALESCE(SUM(correct), 0) AS correct FROM capital_attempt")
    fun totals(): Flow<AttemptTotals>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun introduce(introduction: SkillIntroduction)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun record(attempt: CapitalAttempt)
}

@Database(entities = [SkillIntroduction::class, CapitalAttempt::class], version = 1, exportSchema = true)
abstract class AtlasDatabase : RoomDatabase() {
    abstract fun learning(): LearningDao
}
