package com.ryaneid.atlascraft.nativev2.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AccessibleMapAnswersTest {
    private val countries = listOf(
        Country("LB", "Lebanon", "Beirut", "Asia", "Western Asia", "", listOf("Lebanese Republic")),
        Country("NZ", "New Zealand", "Wellington", "Oceania", "Australasia", "", emptyList()),
        Country("TV", "Tuvalu", "Funafuti", "Oceania", "Polynesia", "", emptyList()),
    )
    private val world = MapScene(listOf(
        MapCountry("LB", null, MapPoint(540f, 200f), 1f),
        MapCountry("NZ", null, MapPoint(940f, 420f), 4f),
        MapCountry("TV", null, MapPoint(960f, 300f), 1f),
    ), emptyList())
    private val pacific = MapScene(listOf(
        MapCountry("NZ", null, MapPoint(490f, 420f), 4f),
        MapCountry("TV", null, MapPoint(545f, 300f), 1f),
    ), emptyList())
    private val geometry = AtlasGeometry(world, pacific, mapOf(
        "" to MapFrame(0f, 0f, 1000f, 500f),
        "c:Oceania" to MapFrame(450f, 250f, 150f, 200f),
    ))

    @Test fun locationChoicesUseTheSameScopeAndKeepMarkerOnlyCountries() {
        val options = accessibleMapAnswers(geometry, countries, setOf("c:Oceania"))
        assertEquals(setOf("NZ", "TV"), options.map { it.code }.toSet())
        assertTrue(options.all { it.label.contains("Pacific map") })
    }

    @Test fun choicesAreNeutralAndDoNotDiscloseCountryNamesOrAliases() {
        val options = accessibleMapAnswers(geometry, countries, emptySet())
        assertEquals(3, options.count())
        assertTrue(options.all { it.label.contains("World map") })
        assertFalse(options.any { "Lebanon" in it.label || "Lebanese" in it.label || "Tuvalu" in it.label })
        assertEquals(options.map { it.code }, accessibleMapAnswers(geometry, countries.reversed(), emptySet()).map { it.code })
    }
}
