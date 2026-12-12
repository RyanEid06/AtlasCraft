package com.ryaneid.atlascraft.nativev2.domain

import java.util.TimeZone
import kotlin.random.Random

enum class DailyKind(val title: String, val mode: PracticeMode) {
    LESSON("Daily challenge", PracticeMode.DAILY_LESSON),
    PUZZLE("Daily puzzle", PracticeMode.DAILY_PUZZLE),
}

val dailyGoals = listOf(1, 3, 5, 10)

data class ActivityTime(val day: Long, val zone: String, val instant: Long) {
    companion object {
        fun now(): ActivityTime {
            val instant = System.currentTimeMillis()
            val zone = TimeZone.getDefault()
            return ActivityTime(localReviewDay(instant, zone), zone.id, instant)
        }
    }
}

data class DailyContent(val introductions: List<Country>, val questions: List<PracticeQuestion>)

fun dailyContent(
    kind: DailyKind, day: Long, goal: Int, countries: List<Country>,
    learned: Set<String>, progress: Map<String, RecallState>,
    reference: PracticeReference = PracticeReference(),
): DailyContent {
    val random = Random(day xor (kind.ordinal.toLong() shl 32))
    val priorities = prioritizeReview(learned, progress, day)
    if (kind == DailyKind.PUZZLE) return DailyContent(emptyList(), skillReviewQuestions(countries, priorities, 5, random, reference))
    val seen = learned.mapTo(mutableSetOf()) { it.substringAfter("country.").substringBefore('.') }
    val introductions = countries.filterNot { it.code in seen }.shuffled(random).take(goal)
    val introducedSkills = introductions.flatMap { country ->
        listOf("location", "flag", "capital").map { "country.${country.code}.$it" }
    }
    val review = skillReviewQuestions(countries, priorities, goal - introductions.size, random, reference)
    val recall = skillReviewQuestions(countries, introducedSkills, introducedSkills.size, random)
    return DailyContent(introductions, recall + review)
}

data class Streak(val current: Int, val longest: Int)

fun activityStreak(dates: Collection<Long>, today: Long): Streak {
    val days = dates.distinct().filter { it <= today }.sorted()
    var length = 0
    var longest = 0
    var previous: Long? = null
    for (day in days) {
        length = if (previous == day - 1) length + 1 else 1
        longest = maxOf(length, longest)
        previous = day
    }
    return Streak(if (previous == today || previous == today - 1) length else 0, longest)
}
