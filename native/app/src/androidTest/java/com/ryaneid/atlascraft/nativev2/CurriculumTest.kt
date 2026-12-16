package com.ryaneid.atlascraft.nativev2

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.ryaneid.atlascraft.nativev2.domain.PracticeAnswerKind
import com.ryaneid.atlascraft.nativev2.domain.PracticeConfig
import com.ryaneid.atlascraft.nativev2.domain.PracticeMode
import com.ryaneid.atlascraft.nativev2.domain.PracticeReference
import com.ryaneid.atlascraft.nativev2.domain.ordinaryModes
import com.ryaneid.atlascraft.nativev2.domain.physicalModes
import com.ryaneid.atlascraft.nativev2.domain.physicalQuestions
import com.ryaneid.atlascraft.nativev2.domain.practiceQuestions
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CurriculumTest {
    private val app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as AtlasApplication

    @Test
    fun bundledCollectionsHaveCanonicalIdsAndEveryOrdinaryModeBuildsRealQuestions() {
        val countries = app.catalog.load()
        val data = app.geography.load()
        val features = data.features
        assertEquals(197, countries.size)
        val capitalsRound = practiceQuestions(countries, PracticeConfig(PracticeMode.TYPE_ALL_CAPITALS), Random(8))
        val southAfrica = capitalsRound.single { it.subjectId == "ZA" }
        assertEquals("Pretoria", southAfrica.answerLabel)
        assertTrue(southAfrica.accepts("Cape Town"))
        assertTrue(southAfrica.accepts("Bloemfontein"))
        assertFalse(southAfrica.accepts("Johannesburg"))
        assertEquals(listOf("ZA"), capitalsRound.filter { it.accepts("Cape Town") }.map { it.subjectId })
        assertEquals("legislative capital", countries.single { it.code == "ZA" }.capitalRoles["Cape Town"])
        assertTrue(capitalsRound.single { it.subjectId == "SZ" }.accepts("Lobamba"))
        assertFalse(capitalsRound.single { it.subjectId == "NL" }.accepts("The Hague"))
        assertFalse(capitalsRound.single { it.subjectId == "LK" }.accepts("Colombo"))
        assertTrue(capitalsRound.single { it.subjectId == "LK" }.accepts("Sri Jayewardenepura"))
        assertTrue(countries.all { it.capital.isNotBlank() && it.continent.isNotBlank() && it.subregion.isNotBlank() })
        assertTrue(countries.map { it.code }.containsAll(listOf("TW","XK")))
        assertFalse(countries.any { it.code == "AQ" })
        assertTrue(data.countries.values.all { (it.population == null || it.population > 0) && (it.landKm2 == null || it.landKm2 > 0) })
        assertEquals(features.size, features.map { it.id }.toSet().size)
        val ranges = features.filter { it.category == "Mountain ranges" }
        assertEquals(222, ranges.size)
        assertTrue(ranges.any { it.name == "Himalayas" && it.maps.all { shape -> shape.path.endsWith("Z") } })
        val rangeRound = physicalQuestions(features, PracticeConfig(PracticeMode.FIND_RANGE,
            countryCodes = setOf("mountain-ranges-1159104307")), Random(10))
        assertEquals("mountain-ranges-1159104307", rangeRound.single().subjectId)
        assertTrue(rangeRound.single().locations.all { it.shape.path.endsWith("Z") })

        val rivers = features.filter { it.category == "Rivers" }
        assertTrue(rivers.all { it.maps.first().path.startsWith("M") && 'L' in it.maps.first().path })
        val riverQuiz = physicalQuestions(features, PracticeConfig(PracticeMode.FIND_RIVER, questionCount = 8), Random(10))
        assertTrue(riverQuiz.isNotEmpty())
        assertTrue(riverQuiz.all { q -> q.locations.all { location -> location.shape.path.startsWith("M") } })
        assertEquals(5, features.count { it.category == "Oceans" })
        assertEquals(1, features.count { it.name == "Yangtze" })
        assertEquals(3, features.count { it.name == "Mount Olympus" })
        assertEquals(14, features.count { it.collection == "The 14 eight-thousanders" })
        assertEquals(listOf(7, 7, 7), features.filter { it.category == "Wonders" }.groupingBy { it.collection }.eachCount().values.toList())
        val volcanoMap = features.filter { it.category == "Volcanoes" }
        assertEquals(1_209, volcanoMap.size)
        assertEquals(1_205, volcanoMap.count { it.catalogOnly })
        assertTrue(volcanoMap.all { it.source?.startsWith("https://") == true })
        for ((category, mode) in listOf("Volcanoes" to PracticeMode.FIND_VOLCANO, "Waterfalls" to PracticeMode.FIND_WATERFALL)) {
            val selection = features.filter { it.category == category && !it.catalogOnly }
            assertEquals(if (category == "Volcanoes") 4 else 3, selection.size)
            assertTrue(selection.all { it.source?.startsWith("https://") == true })
            val keys = selection.map { it.id }.toSet()
            val rounds = physicalQuestions(features, PracticeConfig(mode), Random(19))
            assertEquals(keys, rounds.map { it.subjectId }.toSet())
            assertTrue(rounds.all { it.locations.size in 2..4 && it.locations.all { location -> location.value in keys } })
        }
        assertEquals(6, features.count { it.lengthKm != null })
        assertEquals(195, data.countries.values.count { it.population != null })
        assertEquals(194, data.countries.values.count { it.landKm2 != null })
        assertTrue(features.all { feature -> feature.maps.size == 2 && feature.maps.all { it.anchor.x.isFinite() && it.anchor.y.isFinite() } })

        val outlines = app.maps.load().scene(emptySet()).countries.filter { it.polygon != null }.mapTo(mutableSetOf()) { it.code }
        val reference = PracticeReference(data.countries, outlines, data.year, features)
        ordinaryModes.forEach { mode ->
            val config = PracticeConfig(mode, questionCount = 3)
            val questions = if (mode in physicalModes) physicalQuestions(features, config, Random(4))
            else practiceQuestions(countries, config, Random(4), reference)
            assertTrue("Eligible questions for ${mode.name}", questions.isNotEmpty())
            assertEquals(mode.name, questions.size, questions.map { it.subjectId }.toSet().size)
            questions.forEach { question ->
                val answer = if (question.mode.answerKind == PracticeAnswerKind.TEXT && question.mode != PracticeMode.TYPE_ALL_CAPITALS)
                    requireNotNull(question.target).name else question.answer
                assertTrue(question.prompt, question.accepts(answer))
                assertFalse(question.prompt, question.accepts("__invalid_answer__"))
                assertEquals(question.choices.size, question.choices.map { it.value }.toSet().size)
            }
        }
    }
}
