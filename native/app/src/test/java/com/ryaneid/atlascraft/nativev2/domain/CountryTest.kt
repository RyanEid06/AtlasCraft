package com.ryaneid.atlascraft.nativev2.domain

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CountryTest {
    private val target = Country("CI", "Côte d’Ivoire", "Yamoussoukro", "Africa", "West Africa", "", listOf("Ivory Coast"))

    @Test
    fun directoryFindsNamesAliasesAndRegions() {
        assertTrue(target.matches("cote d'ivoire"))
        assertTrue(target.matches("Ivory Coast"))
        assertTrue(target.matches("West Africa"))
        assertTrue(target.matches("yamoussoukro"))
        assertEquals("country.CI.capital", target.capitalSkill)
    }

    @Test
    fun capitalChoicesAreStableWithSeedAndExcludeDuplicateAnswers() {
        val pool = listOf(
            target, target.copy(code = "DU", capital = "YAMOUSSOUKRO"),
            target.copy(code = "SN", capital = "Dakar"),
            target.copy(code = "GH", capital = "Accra"),
            target.copy(code = "JP", capital = "Tokyo", continent = "Asia"),
            target.copy(code = "US", capital = "Washington, D.C.", continent = "North America"),
        )
        val first = capitalQuestion(pool, target, Random(42))
        assertEquals(first, capitalQuestion(pool, target, Random(42)))
        assertEquals(4, first.options.size)
        assertEquals(4, first.options.map(::normalize).toSet().size)
        assertTrue(first.options.containsAll(listOf("Dakar", "Accra", target.capital)))
    }
}
