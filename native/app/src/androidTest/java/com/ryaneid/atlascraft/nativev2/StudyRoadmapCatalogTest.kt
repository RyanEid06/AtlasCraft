package com.ryaneid.atlascraft.nativev2

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.ryaneid.atlascraft.nativev2.domain.*
import com.ryaneid.atlascraft.nativev2.ui.rooms.indexedRoomKeys
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.random.Random

@RunWith(AndroidJUnit4::class)
class StudyRoadmapCatalogTest {
    @Test fun everyRoomHasOfflineLevelsWhoseQuizzesAskOnlyTheLevelTargets() {
        val app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as AtlasApplication
        val countries = app.catalog.load()
        val geography = app.geography.load()
        val population = geography.countries.filterValues { it.population != null }.keys
        val reference = PracticeReference(geography.countries, emptySet(), geography.year, geography.features, hasBundledWdi = true)
        val ids = mutableSetOf<String>()
        assertEquals(14, indexedRoomKeys.size)
        indexedRoomKeys.forEach { room ->
            val chapters = if (room in roadmapFeatureRooms) featureRoadmap(room, geography.features)
                else countryRoadmap(room, countries, population)
            assertTrue("No chapters in $room", chapters.isNotEmpty())
            chapters.forEach { chapter -> chapter.levels.forEach { level ->
                assertTrue("Duplicate level ID: ${level.id}", ids.add(level.id))
                val learned = StudiedFacts(level.facts)
                val config = level.practiceConfig()
                val questions = (listOf(config.mode) + config.additionalModes).flatMap { mode ->
                    if (mode in physicalModes) physicalQuestions(geography.features, config.copy(mode = mode),
                        Random(24), countries = countries, studied = learned)
                    else practiceQuestions(countries, config.copy(mode = mode), Random(24), reference, studied = learned)
                }
                assertEquals("$room / ${chapter.title} / ${level.title}", level.targetIds,
                    questions.mapTo(hashSetOf()) { it.subjectId })
                assertTrue(questions.all(learned::allows))
            } }
        }
    }
}
