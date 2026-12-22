package com.ryaneid.atlascraft.nativev2

import android.content.Intent
import android.os.SystemClock
import android.view.accessibility.AccessibilityNodeInfo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.ryaneid.atlascraft.nativev2.data.BackupPreview
import com.ryaneid.atlascraft.nativev2.data.PracticeSessionRow
import com.ryaneid.atlascraft.nativev2.data.SkillIntroduction
import com.ryaneid.atlascraft.nativev2.data.SkillProgress
import com.ryaneid.atlascraft.nativev2.domain.PracticeQuestion
import com.ryaneid.atlascraft.nativev2.domain.PracticeMode
import com.ryaneid.atlascraft.nativev2.domain.RecallState
import com.ryaneid.atlascraft.nativev2.domain.localReviewDay
import com.ryaneid.atlascraft.nativev2.ui.freezeQuestions
import org.junit.Assert.assertEquals
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ProgressReviewEvidenceTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val automation get() = instrumentation.uiAutomation

    @Test fun progressExplainsTheActualReviewSchedule() {
        val app = instrumentation.targetContext.applicationContext as AtlasApplication
        // The fixture changes persisted progress. Never run it against a real installation.
        assumeTrue(app.packageName.endsWith(".releaseqa"))
        val stored = runBlocking {
            ByteArrayOutputStream().use { buffer -> app.backup.export(buffer); buffer.toByteArray() }
        }
        var activity: android.app.Activity? = null
        try {
            runBlocking {
                val now = System.currentTimeMillis()
                val day = localReviewDay(now)
                val id = "country.TV.location"
                app.learning.introduce(SkillIntroduction(id, now))
                app.practice.saveSkill(SkillProgress(id, RecallState(correct = 1, intervalStep = 0,
                    dueDay = day, lastReviewDay = day - 1, lastQualifiedDay = day - 1)))
            }
            activity = instrumentation.startActivitySync(Intent(app, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
            click("Stats")
            await { it.startsWith("Due for review: ") && it.substringAfterLast(' ').toIntOrNull()?.let { n -> n > 0 } == true }
            click("Why this review?")
            await { it.startsWith("Reviews start with studied skills") }
            click("Done")
            await { it == "Next for you" }
        } finally {
            activity?.let { screen -> instrumentation.runOnMainSync { screen.finish() } }
            runBlocking { assertTrue(app.backup.restore(app.backup.preview(stored.inputStream()))) }
        }
    }

    @Test fun missingFlagStudyReturnsToTheExactFrozenRound() {
        val app = instrumentation.targetContext.applicationContext as AtlasApplication
        assumeTrue(app.packageName.endsWith(".releaseqa"))
        val backup = runBlocking {
            ByteArrayOutputStream().use { buffer -> app.backup.export(buffer); buffer.toByteArray() }
        }
        var activity: android.app.Activity? = null
        val roundId = "upgrade-recovery-instrumented"
        val skill = "country.TV.flag"
        try {
            val target = app.catalog.load().first { it.code == "TV" }
            val prompt = "Which country uses this flag?"
            val frozen = freezeQuestions(listOf(PracticeQuestion(
                PracticeMode.TYPE_FLAG, target, prompt, emptyList(), target.name, target.name,
                skillId = skill,
            )))
            runBlocking {
                val original = app.backup.preview(backup.inputStream())
                val clean = BackupPreview(original.profile, original.roundCount, original.setCount, original.exportedAt,
                    original.schema, original.formatVersion, original.attempts, original.tables.mapValues { (table, rows) ->
                        if (table in setOf("skill_introduction", "skill_progress"))
                            rows.filterNot { it.getAsString("skillId") == skill } else rows
                    })
                assertTrue(app.backup.restore(clean))
                app.practice.resumable()?.let { app.practice.update(it.copy(shelved = true)) }
                app.practice.create(PracticeSessionRow(
                    id = roundId, setId = null, mode = PracticeMode.TYPE_FLAG.name, setName = null,
                    scopeKeys = "[]", questions = frozen, total = 1, position = 0, correct = 0, score = 0,
                    streak = 0, bestStreak = 0, elapsedMs = 1200, startedAt = System.currentTimeMillis(),
                ))
            }
            activity = instrumentation.startActivitySync(Intent(app, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
            click("Practice")
            click("Study to resume")
            await { it == target.name }
            assertTrue("Focused study must not expose a manual credit button", visibleLabel("Mark studied") == null)
            assertTrue("Opening the answer cannot award instant credit",
                runBlocking { skill !in app.learning.introductions().first() })
            click("Return to saved round")
            assertTrue(runBlocking { skill in app.learning.introductions().first() })
            await { it == "Round paused" }
            click("Resume")
            await { it == prompt }
            runBlocking {
                val saved = requireNotNull(app.practice.session(roundId))
                assertEquals(frozen, saved.questions)
                assertEquals(0, saved.position)
                assertTrue(app.practice.answers(roundId).isEmpty())
                assertTrue(!saved.shelved)
            }
        } finally {
            activity?.let { screen -> instrumentation.runOnMainSync { screen.finish() } }
            runBlocking { assertTrue(app.backup.restore(app.backup.preview(backup.inputStream()))) }
        }
    }

    @Test fun oldNumericRoundShowsThatItsSourceEditionWasNotRecorded() {
        val app = instrumentation.targetContext.applicationContext as AtlasApplication
        assumeTrue(app.packageName.endsWith(".releaseqa"))
        val backup = runBlocking {
            ByteArrayOutputStream().use { buffer -> app.backup.export(buffer); buffer.toByteArray() }
        }
        var activity: android.app.Activity? = null
        val roundId = "old-numeric-source-instrumented"
        try {
            val target = app.catalog.load().first { it.code == "TV" }
            val skill = "country.TV.population"
            val prompt = "Estimate Tuvalu's population."
            val frozen = freezeQuestions(listOf(PracticeQuestion(
                PracticeMode.ESTIMATE_POPULATION, target, prompt, emptyList(), "10000", "10,000",
                skillId = skill, tolerance = 1000.0,
            )))
            runBlocking {
                val now = System.currentTimeMillis()
                app.learning.introduce(SkillIntroduction(skill, now))
                app.practice.resumable()?.let { app.practice.update(it.copy(shelved = true)) }
                app.practice.create(PracticeSessionRow(
                    id = roundId, setId = null, mode = PracticeMode.ESTIMATE_POPULATION.name, setName = null,
                    scopeKeys = "[]", questions = frozen, total = 1, position = 0, correct = 0, score = 0,
                    streak = 0, bestStreak = 0, elapsedMs = 0, startedAt = now,
                ))
            }
            activity = instrumentation.startActivitySync(Intent(app, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
            click("Practice")
            click("Resume")
            await { it == prompt }
            click("Skip question")
            await { it == "See results" }
            await { it == "Source edition unavailable for this round." }
            runBlocking {
                val saved = requireNotNull(app.practice.session(roundId))
                assertEquals(frozen, saved.questions)
                assertEquals(0, saved.score)
                assertEquals(1, app.practice.answers(roundId).size)
            }
        } finally {
            activity?.let { screen -> instrumentation.runOnMainSync { screen.finish() } }
            runBlocking { assertTrue(app.backup.restore(app.backup.preview(backup.inputStream()))) }
        }
    }

    private fun click(label: String) {
        val node = await { it == label }
        val target = generateSequence(node) { it.parent }.first { it.isClickable }
        assertTrue(target.performAction(AccessibilityNodeInfo.ACTION_CLICK))
    }

    private fun visibleLabel(label: String) = findVisible { it == label }

    private fun findVisible(match: (String) -> Boolean): AccessibilityNodeInfo? {
        fun search(node: AccessibilityNodeInfo?): AccessibilityNodeInfo? {
            if (node == null) return null
            if (node.isVisibleToUser && (match(node.text?.toString().orEmpty()) ||
                match(node.contentDescription?.toString().orEmpty()))) return node
            for (i in 0 until node.childCount) search(node.getChild(i))?.let { return it }
            return null
        }
        return search(automation.rootInActiveWindow)
    }

    private fun await(match: (String) -> Boolean): AccessibilityNodeInfo {
        repeat(70) {
            findVisible(match)?.let { return it }
            SystemClock.sleep(200)
        }
        error("Expected Progress review control did not appear")
    }
}
