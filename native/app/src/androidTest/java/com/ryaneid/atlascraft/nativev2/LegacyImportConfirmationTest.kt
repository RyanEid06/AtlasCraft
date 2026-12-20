package com.ryaneid.atlascraft.nativev2

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.ryaneid.atlascraft.nativev2.data.AtlasDatabase
import com.ryaneid.atlascraft.nativev2.data.LegacyAttempt
import com.ryaneid.atlascraft.nativev2.data.LegacyImportDestination
import com.ryaneid.atlascraft.nativev2.data.LegacyImportPreview
import com.ryaneid.atlascraft.nativev2.data.LegacyImportReviewChanged
import com.ryaneid.atlascraft.nativev2.data.LegacyImportReviewState
import com.ryaneid.atlascraft.nativev2.data.LegacyImportStore
import com.ryaneid.atlascraft.nativev2.domain.PracticeMode
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LegacyImportConfirmationTest {
    @Test fun changedArchiveRequiresAnotherReviewBeforeAnyWrite() = runBlocking {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val db = Room.inMemoryDatabaseBuilder(ctx, AtlasDatabase::class.java).build()
        try {
            val store = LegacyImportStore(db)
            val destination = LegacyImportDestination.RegisterSeparateSource
            val toReview = preview('a')
            val original = store.review(toReview, destination)
            assertEquals(LegacyImportReviewState.READY, original.state)
            assertEquals(1, original.answers)
            assertTrue(store.summaries().isEmpty())
            store.applyConfirmed(preview('b'), destination, 100L)
            assertTrue(runCatching { store.applyConfirmed(toReview, destination, 200L, original) }
                .exceptionOrNull() is LegacyImportReviewChanged)
            assertEquals(1, store.summaries().size)
            assertEquals(1, db.legacyImports().fileCount())
            val fresh = store.review(toReview, destination)
            assertEquals(original.remainingAnswers - 1, fresh.remainingAnswers)
            assertEquals(1, store.applyConfirmed(toReview, destination, 300L, fresh).attemptsAdded)
            assertEquals(2, store.summaries().size)
            assertEquals(LegacyImportReviewState.ALREADY_ARCHIVED, store.review(toReview, destination).state)
        } finally {
            db.close()
        }
    }

    private fun preview(letter: Char): LegacyImportPreview {
        val date = "2026-12-19T10:00:00.000Z"
        val attempt = LegacyAttempt("attempt", "unfinished", PracticeMode.CAPITAL_MATCH, listOf("Asia"),
            "LB", "Synthetic answer", "Beirut", false, 500L, date, withoutCompletedSession = true)
        return LegacyImportPreview(letter.toString().repeat(64), date, emptyList(), listOf(attempt),
            emptyList(), legacyAchievementCount = 0, skipped = emptyMap())
    }
}
