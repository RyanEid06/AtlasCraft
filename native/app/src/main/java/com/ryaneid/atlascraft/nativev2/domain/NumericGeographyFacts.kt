package com.ryaneid.atlascraft.nativev2.domain

data class NumericFactSource(
    val id: String,
    val name: String,
    val edition: String?,
    val unit: String,
    val definition: String,
    val limitation: String,
    val url: String?,
)

internal val wdiPopulation2023 = NumericFactSource(
    "wdi-population-2023", "World Bank World Development Indicators", "2023 observations", "people",
    "Total population (SP.POP.TOTL).",
    "A historical observation, not a live population count.",
    "https://data.worldbank.org/indicator/SP.POP.TOTL",
)

internal val wdiLand2023 = NumericFactSource(
    "wdi-land-2023", "World Bank World Development Indicators", "2023 observations", "km² of land",
    "Land area (AG.LND.TOTL.K2).",
    "Not total area and not an estimate traced from the map outline.",
    "https://data.worldbank.org/indicator/AG.LND.TOTL.K2",
)

internal val wdiDerivedDensity2023 = NumericFactSource(
    "wdi-derived-density-2023", "Derived from World Bank World Development Indicators", "2023 observations",
    "people per km² of land", "Bundled 2023 population divided by bundled 2023 land area.",
    "Not a separately sourced density indicator or a live estimate.", null,
)

internal const val riverLengthSource =
    "CIA World Factbook, Major rivers (2024 archive). Whole-kilometre reference; source and mouth conventions can change comparisons."

private val ciaRivers = NumericFactSource(
    "cia-major-rivers-2024-02-24", "CIA World Factbook: Major rivers (by length in km)", "2024 archive",
    "km", "Historical whole-kilometre value from the named Major rivers field, not measured from the map.",
    "The archived field does not specify common exact endpoints or a common method. The separate Waterways field can disagree.",
    "https://webarchive-beta.loc.gov/playback-services/general/20240224010919mp_/https%3A/www.cia.gov/the-world-factbook/field/major-rivers-by-length-in-km",
)

private val riverReferences = mapOf(
    "rivers-c703ffe1ee35" to 6650, "rivers-c9ebf000b546" to 6436,
    "rivers-42b69224c634" to 6300, "rivers-804fe1fb1e05" to 4700,
    "rivers-d0f596486373" to 4350, "rivers-9a9d0ef6b139" to 2888,
)

internal val GeographyFeature.confirmedRiverLengthSource: NumericFactSource?
    get() = ciaRivers.takeIf { category == "Rivers" && lengthKm != null && riverReferences[id] == lengthKm }

private val everest2020 = NumericFactSource(
    "everest-joint-2020", "Nepal–China joint summit-height announcement", "8 December 2020", "m",
    "Joint-announced height of 8,848.86 m, rounded to 8,849 m in AtlasCraft.",
    "The bundled 8,849 m is a whole-metre display, not survey precision.",
    "https://au.china-embassy.gov.cn/eng/zgxw_4/202012/t20201210_743624.htm",
)

private val mainSummits = NumericFactSource(
    "8000ers-main-heights", "8000ers.com: Geographical facts of the Main 8000ers", null, "m",
    "Whole-metre height in the named reference table.",
    "Table edition and individual survey dates are not recorded; some other references disagree.",
    "https://8000ers.com/cms/en/8000ers-mainmenu-205.html",
)

private val naturalEarthElevation = NumericFactSource(
    "natural-earth-elevation-5.1.2", "Natural Earth elevation points", "v5.1.2", "m",
    "Elevation recorded in the generalized 1:10 million point layer.",
    "Survey date and measurement method are not recorded.",
    "https://github.com/nvkelso/natural-earth-vector/blob/v5.1.2/geojson/ne_10m_geography_regions_elevation_points.geojson",
)

private const val mainSummitsCollection = "The 14 eight-thousanders"
private const val everest = "mountain-peaks-1159105715"
private val summitReferences = mapOf(
    everest to 8849, "mountain-peaks-1159105729" to 8611, "mountain-peaks-1159105823" to 8586,
    "mountain-peaks-lhotse" to 8516, "mountain-peaks-makalu" to 8485, "mountain-peaks-cho-oyu" to 8188,
    "mountain-peaks-1159105705" to 8167, "mountain-peaks-manaslu" to 8163,
    "mountain-peaks-1159105791" to 8125, "mountain-peaks-annapurna-i" to 8091,
    "mountain-peaks-gasherbrum-i" to 8080, "mountain-peaks-broad-peak" to 8051,
    "mountain-peaks-gasherbrum-ii" to 8034, "mountain-peaks-shishapangma" to 8027,
)

internal val GeographyFeature.knownElevationSource: NumericFactSource?
    get() {
        if (category != "Mountain peaks" || elevationM == null) return null
        if (collection == mainSummitsCollection) {
            if (summitReferences[id] != elevationM) return null
            return if (id == everest) everest2020 else mainSummits
        }
        return naturalEarthElevation.takeIf { id.startsWith("mountain-peaks-") }
    }

internal val GeographyFeature.elevationSource: String
    get() = when (knownElevationSource) {
        everest2020 -> "Nepal and China's 2020 joint survey: 8,848.86 m, rounded to metres."
        mainSummits -> "8000ers.com, Geographical facts of the Main 8000ers. Table edition and survey date are not recorded."
        naturalEarthElevation -> "Natural Earth v5.1.2 elevation points. " + naturalEarthElevation.limitation
        else -> "Reference source not verified for this value."
    }

internal val GeographyFeature.hasPartialMappedLakeArea: Boolean
    get() = id == "lakes-and-reservoirs-1159126747" || id == "lakes-and-reservoirs-1159126865"

internal val GeographyFeature.mappedLakeAreaSource: String
    get() = if (hasPartialMappedLakeArea)
        "Natural Earth v5.1.2: this value covers only one source polygon. It is not a whole-lake area and is not used in new quizzes."
    else "Estimated from generalized Natural Earth v5.1.2 lake outlines, not a surveyed or current shoreline."

/** Informational evidence frozen at generation. Never consulted by the answer grader. */
data class NumericFactOperand(
    val subjectId: String,
    val subjectName: String,
    val referenceValue: Double,
    val displayedValue: String,
    val source: NumericFactSource,
)

private val naturalEarthMappedLake = NumericFactSource(
    "natural-earth-lake-5.1.2", "Natural Earth mapped lake outlines", "v5.1.2", "km²",
    "Approximate spherical area of the generalized 1:50 million lake polygon, rounded to 0.1 km².",
    "Not a surveyed area or a current shoreline observation.",
    "https://github.com/nvkelso/natural-earth-vector/blob/v5.1.2/geojson/ne_50m_lakes.geojson",
)

internal val GeographyFeature.knownMappedLakeAreaSource: NumericFactSource?
    get() = naturalEarthMappedLake.takeIf {
        category == "Lakes and reservoirs" && mappedAreaKm2 != null && !hasPartialMappedLakeArea &&
            id.startsWith("lakes-and-reservoirs-")
    }
