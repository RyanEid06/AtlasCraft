package com.ryaneid.atlascraft.nativev2.domain

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DailySimulationTest {
    private val countries = List(36) { index ->
        Country("C$index", "Country $index", "Capital $index", "Asia", "Eastern Asia", "", emptyList())
    }
    private val wonders = List(9) { index ->
        GeographyFeature("wonder-$index", "Wonder $index", "Wonders", "Place $index", null, null, emptyList())
    }
    private val reference = PracticeReference(features = wonders)

    @Test
    fun simulatesNinetyDaysWithPartialKnowledgeAndAWeekAway() {
        simulate(90, countries, DailyFocus.COUNTRIES, 3, setOf("country.C0.flag"), 0.18, 43..49)
    }

    @Test
    fun simulatesOneYearAcrossMixedSkillsAndASeparateNarrowKnownPool() {
        simulate(365, countries, DailyFocus.MIXED, 5, emptySet(), 0.29, 170..184)
        val narrow = countries.take(2)
        val known = narrow.flatMap { country -> countryLessonSkills.map { "country.${country.code}.$it" } }.toSet()
        simulate(365, narrow, DailyFocus.COUNTRIES, 3, known, 0.56, 200..210)
    }

    private fun simulate(
        days: Int, bank: List<Country>, focus: DailyFocus, goal: Int,
        initial: Set<String>, errorRate: Double, breakDays: IntRange,
    ) {
        val random = Random(days)
        val learned = initial.toMutableSet()
        val state = mutableMapOf<String, RecallState>()
        val seenInPuzzles = mutableSetOf<String>()
        val modes = mutableMapOf<PracticeMode, Int>()
        var previous = emptySet<String>()
        var introduced = 0
        var duePresented = 0
        var dueAvailable = 0
        var adjacentDue = 0
        var adjacentOther = 0
        var avoidableAdjacent = 0
        var empty = 0
        var short = 0

        fun recall(question: PracticeQuestion, day: Long) {
            val outcome = if (random.nextDouble() < errorRate) RecallOutcome.INCORRECT else RecallOutcome.CORRECT
            val before = state[question.skillId] ?: RecallState()
            val after = before.answer(outcome, day, 1_200)
            if (before.lastQualifiedDay == day) assertEquals(day, after.lastQualifiedDay)
            state[question.skillId] = after
        }

        for (offset in 0 until days) {
            val day = 10_000L + offset
            if (offset in breakDays) {
                previous = emptySet()
                continue
            }
            val lesson = dailyContent(DailyKind.LESSON, day, goal, bank, learned, state, reference, focus = focus)
            assertTrue(lesson.newSkills.none { it in learned })
            learned += lesson.newSkills
            introduced += lesson.newSkills.size
            lesson.questions.forEach { recall(it, day) }

            val due = learned.filterTo(mutableSetOf()) { state[it]?.dueDay?.let { date -> date <= day } == true }
            val puzzle = dailyContent(DailyKind.PUZZLE, day, goal, bank, learned, state, reference, previous)
            val ids = puzzle.questions.map { it.skillId }
            assertTrue(ids.all { it in learned })
            assertEquals(ids.toSet().size, ids.size)
            duePresented += ids.count { it in due }
            dueAvailable += due.size
            adjacentDue += ids.count { it in previous && it in due }
            adjacentOther += ids.count { it in previous && it !in due }
            val fresh = learned - previous - ids.toSet()
            val subjects = ids.mapTo(mutableSetOf()) { it.substringBeforeLast('.') }
            if (fresh.any { it !in due && it.substringBeforeLast('.') !in subjects }) {
                avoidableAdjacent += ids.count { it in previous && it !in due }
            }
            if (ids.isEmpty()) empty++
            else if (ids.size < 5) short++
            puzzle.questions.forEach {
                modes[it.mode] = (modes[it.mode] ?: 0) + 1
                recall(it, day)
            }
            seenInPuzzles += ids
            previous = ids.toSet()
        }
        assertEquals(learned.size - initial.size, introduced)
        assertTrue(seenInPuzzles.isNotEmpty())
        assertTrue(state.values.all { it.intervalStep in -1..6 })
        println("SIM days=$days focus=$focus countries=${bank.size} introduced=$introduced tested=${seenInPuzzles.size} " +
            "duePresented=$duePresented dueAvailable=$dueAvailable adjacentDue=$adjacentDue " +
            "adjacentOther=$adjacentOther avoidableAdjacent=$avoidableAdjacent empty=$empty short=$short modes=$modes")
    }
}
