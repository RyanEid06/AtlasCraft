package com.ryaneid.atlascraft.nativev2.domain

enum class LearningLevel(val label: String, val skills: List<String>, val mode: PracticeMode) {
    MAP("Find countries", listOf("location"), PracticeMode.FIND_COUNTRY),
    FLAGS("Name countries from flags", listOf("flag"), PracticeMode.TYPE_FLAG),
    CAPITALS("Recall capitals", listOf("capital"), PracticeMode.TYPE_ALL_CAPITALS),
    MIXED("Mix your geography skills", coreSkills, PracticeMode.TYPE_ALL_CAPITALS),
}

internal val mixedCoreModes = setOf(PracticeMode.FIND_COUNTRY, PracticeMode.TYPE_FLAG)

data class LevelProgress(
    val level: LearningLevel, val requirement: Int, val cleared: Int, val toPractice: Set<String>,
) {
    val complete get() = requirement > 0 && cleared >= requirement
}

fun learningTrack(countries: Set<String>, correctIndependentSkills: Set<String>): List<LevelProgress> =
    LearningLevel.entries.map { level ->
        val goal = minOf(5, countries.size)
        val missing = countries.filterNot { code ->
            level.skills.all { skill -> "country.$code.$skill" in correctIndependentSkills }
        }
        val cleared = (countries.size - missing.size).coerceAtMost(goal)
        LevelProgress(level, goal, cleared, missing.take(goal - cleared).toSet())
    }
