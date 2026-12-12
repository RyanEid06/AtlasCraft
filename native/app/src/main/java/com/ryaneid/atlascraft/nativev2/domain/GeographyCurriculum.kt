package com.ryaneid.atlascraft.nativev2.domain

private val segmentGroups = listOf(
    listOf("rivers-42b69224c634", "rivers-4a43a9350bfe", "rivers-9edeaf222138"),
    listOf("rivers-9a9d0ef6b139", "rivers-c4ce98a9dbbc"),
    listOf("rivers-804fe1fb1e05", "rivers-cb4e26fa9d36"),
    listOf("rivers-d0f596486373", "rivers-eccc02ffa3f6"),
    listOf("rivers-5345802fa71f", "rivers-15d1b1744987"),
    listOf("rivers-2686993089ad", "rivers-c25e7ed168ea"),
    listOf("lakes-and-reservoirs-1159126747", "lakes-and-reservoirs-1159126865"),
    listOf("oceans-1159115057", "oceans-1159115149"),
    listOf("oceans-1159115079", "oceans-1159115099"),
)

internal val featureAliases = segmentGroups.flatMap { group -> group.drop(1).map { it to group.first() } }.toMap()

fun canonicalFeatureId(id: String): String = featureAliases[id] ?: id

fun canonicalSkillId(id: String): String {
    if (!id.startsWith("feature.")) return id
    val feature = id.removePrefix("feature.").substringBeforeLast('.')
    return "feature.${canonicalFeatureId(feature)}.${id.substringAfterLast('.')}"
}

private val riverLengths = mapOf(
    "rivers-c703ffe1ee35" to Triple("Nile", 6_650, "Africa"),
    "rivers-c9ebf000b546" to Triple("Amazon", 6_436, "South America"),
    "rivers-42b69224c634" to Triple("Yangtze", 6_300, "Asia"),
    "rivers-804fe1fb1e05" to Triple("Congo", 4_700, "Africa"),
    "rivers-d0f596486373" to Triple("Mekong", 4_350, "Asia"),
    "rivers-9a9d0ef6b139" to Triple("Danube", 2_888, "Europe"),
)

private val olympusRegions = mapOf(
    "mountain-peaks-1159105937" to "Greece",
    "mountain-peaks-1159106145" to "Washington, United States",
    "mountain-peaks-1159107369" to "Cyprus",
)

fun canonicalFeatures(raw: List<GeographyFeature>): List<GeographyFeature> =
    raw.groupBy { canonicalFeatureId(it.id) }.map { (id, parts) ->
        val main = parts.firstOrNull { it.id == id } ?: parts.first().copy(id = id)
        val maps = if (parts.size == 1) main.maps else main.maps.indices.map { projection ->
            val shapes = parts.map { it.maps[projection] }
            val x = shapes.minOf { it.frame.x }
            val y = shapes.minOf { it.frame.y }
            val right = shapes.maxOf { it.frame.x + it.frame.width }
            val bottom = shapes.maxOf { it.frame.y + it.frame.height }
            GeographyShape(main.maps[projection].anchor, MapFrame(x, y, right - x, bottom - y),
                shapes.joinToString(" ") { it.path })
        }
        val river = riverLengths[id]
        main.copy(
            name = river?.first ?: main.name,
            region = olympusRegions[id] ?: main.region,
            maps = maps,
            lengthKm = river?.second,
            collection = if (river == null) main.collection else "Major rivers with reference lengths",
            continent = river?.third ?: main.continent,
            source = if (river == null) main.source else "https://thefactbook.org/fields/major-rivers-by-length-in-km/2024",
        )
    }
