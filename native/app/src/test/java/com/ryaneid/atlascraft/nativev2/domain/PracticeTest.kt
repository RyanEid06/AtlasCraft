package com.ryaneid.atlascraft.nativev2.domain

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PracticeTest {
    private val canada = sample("CA", "Canada", "Ottawa", "North America", "Northern America")
    private val jamaica = sample("JM", "Jamaica", "Kingston", "North America", "Caribbean")
    private val saintLucia = sample("LC", "Saint Lucia", "Castries", "North America", "Caribbean")
    private val mexico = sample("MX", "Mexico", "Mexico City", "North America", "Central America")
    private val ivoryCoast = sample("CI", "Côte d’Ivoire", "Yamoussoukro", aliases = listOf("Ivory Coast"))
    private val republicOfCongo = sample("CG", "Republic of the Congo", "Brazzaville", aliases = listOf("Congo"))
    private val democraticCongo = sample("CD", "DR Congo", "Kinshasa", aliases = listOf("Congo Kinshasa"))
    private val countries = listOf(canada, jamaica, saintLucia, mexico, ivoryCoast, republicOfCongo, democraticCongo)

    @Test
    fun scopedTargetsAreSeededUniqueAndCapped() {
        val scopes = setOf("r:North America|Caribbean", "c:Africa")
        val config = PracticeConfig(PracticeMode.FIND_COUNTRY, scopes, questionCount = 20)
        val round = practiceQuestions(countries, config, Random(42))
        assertEquals(round, practiceQuestions(countries, config, Random(42)))
        assertEquals(setOf("JM", "LC", "CI", "CG", "CD"), round.map { it.target.code }.toSet())
        assertEquals(5, round.size)
        assertTrue(round.all { it.choices.isEmpty() })
        assertTrue(practiceQuestions(countries, config.copy(scopes = setOf("r:unknown")), Random(42)).isEmpty())
        assertEquals(listOf(jamaica), practicePool(countries, config.copy(countryCodes = setOf("JM", "CA"))))
    }

    @Test
    fun typeAllUsesTheEntireSelectedPoolAndAcceptsReferenceAliases() {
        val config = PracticeConfig(PracticeMode.TYPE_ALL, questionCount = 1)
        assertEquals(countries.size, practiceQuestions(countries, config, Random(3)).size)
        assertEquals(ivoryCoast, resolveCountryName("  Côte d’Ivoire ", countries))
        assertEquals(ivoryCoast, resolveCountryName("IvoRY  Coast", countries))
        assertEquals(saintLucia, resolveCountryName("St. Lucia", countries))
        assertEquals(republicOfCongo, resolveCountryName("the Congo", countries))
        assertEquals(democraticCongo, resolveCountryName("Congo Kinshasa", countries))
        assertNull(resolveCountryName("", countries))
        assertNull(resolveCountryName("Congo", countries + canada.copy(aliases = listOf("Congo"))))
        assertEquals(canada, resolveCountryName("Canada", countries + jamaica.copy(aliases = listOf("Canada"))))
    }

    @Test
    fun capitalDistractorsPreferSelectedContinentAndSkipDuplicateLabels() {
        val duplicateCapital = mexico.copy(capital = "KÍNGSTON")
        val bank = listOf(canada, jamaica, saintLucia, duplicateCapital, ivoryCoast, republicOfCongo)
        val config = PracticeConfig(PracticeMode.CAPITAL_MATCH, setOf("c:North America"))
        val question = practiceQuestion(bank, config, jamaica, Random(16))
        assertEquals(4, question.choices.size)
        assertEquals(4, question.choices.map { normalize(it.label) }.toSet().size)
        assertTrue(question.choices.map { it.value }.containsAll(listOf("CA", "JM", "LC")))
        assertFalse(question.choices.any { it.value == "MX" })
        assertTrue(question.accepts("JM"))
        assertFalse(question.accepts("Kingston"))
        assertEquals("Kingston", question.answerLabel)
        assertEquals("country.JM.capital", question.skillId)
    }

    @Test
    fun promptHintsAndInputsDistinguishAllLegacyModes() {
        fun question(mode: PracticeMode) = practiceQuestion(countries, PracticeConfig(mode), jamaica, Random(15))
        assertEquals(PracticeAnswerKind.MAP, question(PracticeMode.FIND_COUNTRY).mode.answerKind)
        assertTrue(question(PracticeMode.FIND_COUNTRY).accepts("JM"))
        assertFalse(question(PracticeMode.FIND_COUNTRY).accepts("Jamaica"))
        assertEquals("JM", question(PracticeMode.NAME_HIGHLIGHT).highlightedCode)
        assertTrue(question(PracticeMode.FIND_CAPITAL).prompt.contains("Kingston"))
        assertEquals("JM", question(PracticeMode.FLAG_TO_COUNTRY).flagCode)
        assertEquals("JM", question(PracticeMode.FLAG_ON_MAP).flagCode)
        assertTrue(question(PracticeMode.COUNTRY_TO_FLAG).choices.all { it.flagCode == it.value })
        assertTrue(question(PracticeMode.TYPE_HIGHLIGHT).accepts("Jamaica"))
        assertTrue(question(PracticeMode.TYPE_FLAG).accepts("  jamaica! "))
    }

    @Test
    fun regionLevelFollowsTheSelectedScope() {
        val world = practiceQuestion(countries, PracticeConfig(PracticeMode.IDENTIFY_REGION), jamaica, Random(1))
        assertEquals("c:North America", world.answer)
        assertEquals("country.JM.continent", world.skillId)
        val continentConfig = PracticeConfig(PracticeMode.IDENTIFY_REGION, setOf("c:North America"))
        val continent = practiceQuestion(countries, continentConfig, jamaica, Random(1))
        assertEquals("r:North America|Caribbean", continent.answer)
        assertEquals("country.JM.subregion", continent.skillId)
        val subregionConfig = continentConfig.copy(scopes = setOf("r:North America|Caribbean"))
        val subregion = practiceQuestion(countries, subregionConfig, jamaica, Random(1))
        assertEquals("c:North America", subregion.answer)
    }

    @Test
    fun scoringUsesLegacyPreviousStreakAndExactTimeBoundaries() {
        assertEquals(0, practicePoints(false, 5, 1_000))
        assertEquals(135, practicePoints(true, 0, 2_499))
        assertEquals(115, practicePoints(true, 0, 2_500))
        assertEquals(115, practicePoints(true, 0, 4_999))
        assertEquals(100, practicePoints(true, 0, 5_000))
        assertEquals(195, practicePoints(true, 4, 1_500))
        assertEquals(285, practicePoints(true, 50, 1_500))
    }

    private fun sample(
        code: String,
        name: String,
        capital: String,
        continent: String = "Africa",
        subregion: String = "Central Africa",
        aliases: List<String> = emptyList(),
    ) = Country(code, name, capital, continent, subregion, "", aliases)
}
