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

private val grandTetonUsgs = NumericFactSource(
    "grand-teton-usgs", "USGS Grand Teton summit reference", null, "m",
    "The USGS lists Grand Teton at 4,199 m, the highest summit of the Teton Range.",
    "Some NPS descriptions list 13,770 ft. AtlasCraft retains the existing USGS reference; the sampled terrain is not a new summit survey.",
    "https://www.usgs.gov/geology-and-ecology-of-national-parks/grand-teton-national-park",
)

private val bakerUsgs = NumericFactSource(
    "baker-usgs", "USGS Mount Baker summit reference", null, "m",
    "The U.S. Geological Survey lists Mount Baker at 3,286 m, the highest peak in the North Cascades.",
    "The measured model grid is not a new summit-height survey.",
    "https://www.usgs.gov/volcanoes/mount-baker/",
)

private val whitneyNps = NumericFactSource(
    "whitney-nps", "NPS Mount Whitney NAVD88 reference", null, "m",
    "The NPS lists the Mount Whitney summit at 4,421 m (14,505 ft), NAVD88.",
    "The model's sampled highest elevation is not a new survey of the summit.",
    "https://www.nps.gov/seki/planyourvisit/whitney.htm",
)

private val shastaUsgs = NumericFactSource(
    "shasta-usgs", "USGS Mount Shasta summit reference", null, "m",
    "The U.S. Geological Survey lists Mount Shasta at 4,317 m.",
    "The measured model grid is not a new summit-height survey. The older map value is retained in old question snapshots.",
    "https://www.usgs.gov/volcanoes/mount-shasta",
)

private val monteRosaSac = NumericFactSource(
    "monte-rosa-sac", "Swiss Alpine Club Monte Rosa summit", null, "m",
    "Dufourspitze is the massif's highest point at 4,634 m.",
    "The catalog uses the official Dufourspitze height, not the highest sampled raster cell.",
    "https://www.sac-cas.ch/en/huts-and-tours/sac-route-portal/pointe-dufour-539/alpinism/",
)

private val matterhornSac = NumericFactSource(
    "matterhorn-sac", "Swiss Alpine Club Matterhorn reference", null, "m",
    "The Swiss summit is 4,478 m; the Italian summit is 4,477 m.",
    "The lesson uses the Swiss summit as the catalog height. The measured raster samples are not a new summit survey.",
    "https://www.sac-cas.ch/en/huts-and-tours/sac-route-portal/monte-cervino-1138/alpinism/",
)

private val hoodUsgs = NumericFactSource(
    "hood-usgs", "USGS Mount Hood summit reference", null, "m",
    "The U.S. Geological Survey lists Mount Hood at 3,426 m, Oregon's highest peak.",
    "The measured terrain samples are not a new official summit-height survey.",
    "https://www.usgs.gov/volcanoes/mount-hood/",
)

private val stanleyUwa = NumericFactSource(
    "stanley-uwa", "Uganda Wildlife Authority: summit reference", null, "m",
    "Margherita Peak, 5,109 m, is the highest summit of Mount Stanley in the Rwenzori range.",
    "The measured terrain surface is not a new summit-height survey.",
    "https://ugandawildlife.org/national-parks/rwenzori-mountains/",
)

private val kenyaKws = NumericFactSource(
    "kenya-kws", "Kenya Wildlife Service: summit reference", null, "m",
    "The park lists Batian (5,199 m), Nelion (5,188 m) and Point Lenana (4,984 m).",
    "The 30 m terrain smooths narrow summit towers and is not a new height survey.",
    "https://kws.go.ke/park/mt-kenya-national-park/",
)

private val rainierNps = NumericFactSource(
    "rainier-nps", "National Park Service: official height reference", null, "m",
    "The National Park Service lists 14,410 ft (4,392.2 m). The quiz uses rounded metres.",
    "The gridded ground sample is not an official new summit measurement.",
    "https://www.nps.gov/mora/faqs.htm",
)

private val kosciuszkoGa = NumericFactSource(
    "kosciuszko-geoscience-australia", "Geoscience Australia: highest mainland features", null, "m",
    "Geoscience Australia lists mainland Australia's highest mountain at 2,228 m.",
    "This reference is not a new survey of the gridded terrain cell.",
    "https://www.ga.gov.au/scientific-topics/national-location-information/geography/largest-longest-highest",
)

private val puncakJayaUsgs = NumericFactSource(
    "puncak-jaya-usgs-atlas", "U.S. Geological Survey: Satellite Image Atlas of Glaciers", null, "m",
    "The atlas lists 4,884 m for Puncak Jaya.",
    "Reference height is not the height of a cell in the resampled terrain.",
    "https://pubs.usgs.gov/pp/p1386h/indonesia/indonesia.html",
)

private val elbrusNasa2002 = NumericFactSource(
    "elbrus-nasa-2002", "NASA Earth Observatory: Mount Elbrus", "2002", "m",
    "NASA shows the western and eastern summits of Mount Elbrus and reports 5,642 m for the highest summit.",
    "The published elevation is not the elevation of the sampled terrain grid.",
    "https://science.nasa.gov/earth/earth-observatory/mt-elbrus-caucasus-range-2941/",
)

private val vinsonGps2004 = NumericFactSource(
    "vinson-gps-2004", "Gildea and Splettstoesser: Vinson elevation, USGS Open-File Report", "2004", "m",
    "The report published in 2007 records the 2004 GPS height of 4,892 m.",
    "The terrain teaching point and contour model are not the elevation survey.",
    "https://doi.org/10.3133/ofr20071047SRP069",
)

private val toubkalAnef2024 = NumericFactSource(
    "toubkal-anef-2024", "Morocco’s National Agency for Water and Forests: Jbel Toubkal", "2024", "m",
    "Moroccan regional geography report lists Jbel Toubkal at 4,167 m.",
    "The published reference is not a coordinate survey, and the terrain mesh has a separate grid height.",
    "https://anef.gov.ma/documents/publications/eies-padidzof-fev-2024-final.pdf#page=118",
)

private val denaliUsgsNoaa2015 = NumericFactSource(
    "denali-usgs-noaa-2015", "USGS and NOAA: Denali south summit survey", "2015", "m",
    "GPS survey elevation of 20,310 ft, shown as 6,190 m in AtlasCraft.",
    "The point on the 3D terrain is a teaching reference; its grid height is not the surveyed height.",
    "https://www.usgs.gov/news/national-news-release/new-elevation-nations-highest-peak",
)

private val montBlancIgn2026 = NumericFactSource(
    "mont-blanc-ign-2026", "IGN and Haute-Savoie surveyors: Mont Blanc 2026", "2026-09-17", "m",
    "Surveyed snow summit: 4,807.47 m ± 0.10 m, rounded to whole metres for practice.",
    "The snow and ice cap changes height; the mapped reference and model are not a current summit survey.",
    "https://geodesie.ign.fr/actualites/premiere-mesure-de-la-pesanteur-au-sommet-du-mont-blanc",
)

private val aconcaguaIgn2012 = NumericFactSource(
    "aconcagua-ign-2011-2012", "Argentina’s Instituto Geográfico Nacional Aconcagua survey", "2011–2012", "m",
    "GPS and gravimetric survey: 6,960.8 m above mean sea level, rounded to whole metres for practice.",
    "The separate 3D teaching model is sampled terrain, not the geodetic survey.",
    "https://www.ign.gob.ar/Novedades/NuevaAlturaAconcagua",
)

private val aoraki2013 = NumericFactSource(
    "aoraki-survey-2013", "University of Otago: AORAKI2013 summit survey", "2013", "m",
    "Surveyed summit elevation supported by GPS and an independent photogrammetric model.",
    "The separate 3D teaching model uses a downsampled terrain grid, not this summit survey.",
    "https://www.otago.ac.nz/surveying/research/geodetic/aoraki2013-surveying-the-height-of-aoraki-mt-cook",
)

private val mainSummits = NumericFactSource(
    "8000ers-main-heights", "8000ers.com: Geographical facts of the Main 8000ers", null, "m",
    "Whole-metre height in the named reference table.",
    "Table edition and individual survey dates are not recorded; some other references disagree.",
    "https://8000ers.com/cms/en/8000ers-mainmenu-205.html",
)

private val hoverlaPark = NumericFactSource(
    "hoverla-carpathian-national-park", "Carpathian National Nature Park", null, "m",
    "Published reference elevation at the highest point of Ukraine.",
    "The park does not specify the summit survey edition.",
    "https://karpatskyi-park.in.ua/en/location/hoverla-2/",
)

private val marcyUsgs1979 = NumericFactSource(
    "usgs-mt-marcy-1979", "USGS Mount Marcy quadrangle", "1979", "m",
    "5,344 feet converted and rounded to a whole metre.",
    "Legacy USGS quadrangle figure, also cited by the New York State DEC.",
    "https://www.usgs.gov/educational-resources/elevations-selected-summits-east-rocky-mountains",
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
        if (id == "mountain-peaks-1159106019") return hoverlaPark.takeIf { elevationM == 2061 }
        if (id == "mountain-peaks-1159106087") return marcyUsgs1979.takeIf { elevationM == 1629 }
        if (id == "mountain-peaks-1159106281" && elevationM == 4199) return grandTetonUsgs
        if (id == "mountain-peaks-1159106239" && elevationM == 3286) return bakerUsgs
        if (id == "mountain-peaks-1159106313" && elevationM == 4421) return whitneyNps
        if (id == "mountain-peaks-1159106277" && elevationM == 4317) return shastaUsgs
        if (id == "mountain-peaks-1159105985" && elevationM == 4634) return monteRosaSac
        if (id == "mountain-peaks-1159105929" && elevationM == 4478) return matterhornSac
        if (id == "mountain-peaks-1159106287" && elevationM == 3426) return hoodUsgs
        if (id == "mountain-peaks-1159105299" && elevationM == 5109) return stanleyUwa
        if (id == "mountain-peaks-1159105297" && elevationM == 5199) return kenyaKws
        if (id == "mountain-peaks-1159106339" && elevationM == 4392) return rainierNps
        if (id == "mountain-peaks-1159106753" && elevationM == 2228) return kosciuszkoGa
        if (id == "mountain-peaks-1159107539" && elevationM == 4884) return puncakJayaUsgs
        if (id == "mountain-peaks-1159105953" && elevationM == 5642) return elbrusNasa2002
        if (id == "mountain-peaks-1159105413" && elevationM == 4892) return vinsonGps2004
        if (id == "mountain-peaks-1159105269" && elevationM == 4167) return toubkalAnef2024
        if (id == "mountain-peaks-1159106297" && elevationM == 6190) return denaliUsgsNoaa2015
        if (id == "mountain-peaks-1159105949" && elevationM == 4807) return montBlancIgn2026
        if (id == "mountain-peaks-1159108719" && elevationM == 6961) return aconcaguaIgn2012
        if (id == "mountain-peaks-1159107729" && elevationM == 3724) return aoraki2013
        if (collection == mainSummitsCollection) {
            if (summitReferences[id] != elevationM) return null
            return if (id == everest) everest2020 else mainSummits
        }
        return naturalEarthElevation.takeIf { id.startsWith("mountain-peaks-") }
    }

internal val GeographyFeature.elevationSource: String
    get() = when (knownElevationSource) {
        everest2020 -> "Nepal and China's 2020 joint survey: 8,848.86 m, rounded to metres."
        hoverlaPark -> "Carpathian National Nature Park: 2,061 m, highest point of Ukraine."
        marcyUsgs1979 -> "USGS Mount Marcy quadrangle: 5,344 ft, rounded to 1,629 m."
        grandTetonUsgs -> "USGS Grand Teton reference: 4,199 m, highest peak of the Teton Range."
        bakerUsgs -> "USGS Mount Baker reference: 3,286 m, highest peak in the North Cascades."
        whitneyNps -> "NPS reference: 4,421 m (NAVD88), highest summit in the lower 48 states."
        shastaUsgs -> "USGS Mount Shasta reference: 4,317 m."
        monteRosaSac -> "Dufourspitze, the highest summit of Monte Rosa: 4,634 m (Swiss Alpine Club)."
        matterhornSac -> "Swiss summit: 4,478 m; Italian summit: 4,477 m (Swiss Alpine Club)."
        hoodUsgs -> "USGS Mount Hood reference: 3,426 m."
        stanleyUwa -> "Uganda Wildlife Authority: Margherita Peak, 5,109 m."
        kenyaKws -> "Kenya Wildlife Service: Batian, 5,199 m."
        rainierNps -> "National Park Service: 4,392.2 m, rounded to metres."
        kosciuszkoGa -> "Geoscience Australia: 2,228 m, highest summit on the Australian mainland."
        puncakJayaUsgs -> "U.S. Geological Survey glacier atlas: 4,884 m."
        elbrusNasa2002 -> "NASA Earth Observatory (2002): west summit, 5,642 m."
        vinsonGps2004 -> "2004 GPS: 4,892 m, reported by Gildea and Splettstoesser for USGS in 2007."
        toubkalAnef2024 -> "Morocco’s National Agency for Water and Forests (2024): 4,167 m."
        denaliUsgsNoaa2015 -> "USGS / NOAA GPS survey (2015): 20,310 ft, or about 6,190 m."
        montBlancIgn2026 -> "IGN and Haute-Savoie surveyors: 4,807.47 m on 17 September 2026. Snow and ice can change the height."
        aconcaguaIgn2012 -> "Argentina’s IGN: 6,960.8 m (2011–2012 survey), rounded to metres."
        aoraki2013 -> "University of Otago summit survey (2013): 3,724 m."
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
