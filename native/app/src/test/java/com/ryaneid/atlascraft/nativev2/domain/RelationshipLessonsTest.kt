package com.ryaneid.atlascraft.nativev2.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RelationshipLessonsTest {
    private fun lesson(id: String) = relationshipLessons.single { it.id == id }

    @Test fun nileRequiresBothDownstreamOrderAndOutlet() {
        val lesson = lesson("nile")
        assertEquals(1, lesson.correctFields(listOf("Egypt", "Sudan", "Mediterranean Sea")))
        assertTrue(lesson.passes(listOf("  Sudan ", "egypt", "Mediterranean")))
        assertFalse(lesson.passes(listOf("Sudan", "Egypt", "Red Sea")))
    }

    @Test fun himalayasRequiresSummitRangeAndBothDistinctCountries() {
        val lesson = lesson("himalayas")
        assertTrue(lesson.passes(listOf("Everest", "Himalaya", "China & Nepal")))
        assertFalse(lesson.passes(listOf("Everest", "Himalayas", "Nepal, Nepal")))
        assertFalse(lesson.passes(listOf("Everest", "Nepal", "China and Nepal")))
    }

    @Test fun bordersTestsStatedMainlandShoreRelationship() {
        val lesson = lesson("borders")
        assertTrue(lesson.passes(listOf("land border", "water separation", "Gibraltar Strait")))
        assertFalse(lesson.passes(listOf("land border", "shared land boundary", "Gibraltar Strait")))
    }

    @Test fun densityChecksBothQuotientsAsWellAsOrder() {
        val lesson = lesson("density")
        assertTrue(lesson.passes(listOf("341.6", "4,6", "Japan")))
        assertTrue(lesson.passes(listOf("342", "5", "Japan")))
        assertFalse(lesson.passes(listOf("341.6", "4.6", "Canada")))
        assertFalse(lesson.passes(listOf("3e2", "Infinity", "Japan")))
    }

    @Test fun lessonsUseStableIdsAndOneUnhintedImmediateCheckEach() {
        assertEquals(setOf("nile", "himalayas", "borders", "density"), relationshipLessons.map { it.id }.toSet())
        for (lesson in relationshipLessons) {
            assertTrue(lesson.version == 1 && lesson.sources.isNotEmpty())
            assertEquals(3, lesson.fields.size)
            assertFalse(lesson.passes(emptyList()))
            assertFalse(lesson.passes(listOf("", "", "")))
        }
    }
}
