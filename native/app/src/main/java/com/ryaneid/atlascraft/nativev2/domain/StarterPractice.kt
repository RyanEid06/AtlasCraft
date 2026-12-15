package com.ryaneid.atlascraft.nativev2.domain

internal enum class StarterPractice(val label: String, val needsFeatures: Boolean = false) {
    WESTERN_ASIA("Western Asia countries"),
    EUROPE_FLAGS("European flags"),
    AFRICA_CAPITALS("African capitals"),
    MAJOR_RIVERS("Major rivers", true),
    HIGHEST_PEAKS("Highest peaks", true),
    WORLD_WONDERS("New Seven Wonders", true),
    VOLCANOES("Notable volcanoes"),
    WATERFALLS("Notable waterfalls"),
    MISSED("Practice past mistakes"),
    DUE("Practice due skills");

    fun config(features: List<GeographyFeature>): PracticeConfig? {
        fun forFeatures(mode: PracticeMode, keep: (GeographyFeature) -> Boolean): PracticeConfig? {
            val ids = features.asSequence().filter(keep).map { it.id }.toSet()
            return if (ids.isEmpty()) null else PracticeConfig(mode, questionCount = 10, countryCodes = ids)
        }
        fun forProgress(focus: PracticeFocus) = PracticeConfig(
            PracticeMode.FIND_COUNTRY, questionCount = 10, focus = focus,
            additionalModes = setOf(PracticeMode.FLAG_TO_COUNTRY, PracticeMode.CAPITAL_MATCH,
                PracticeMode.IDENTIFY_FEATURE, PracticeMode.WONDER_LOCATION),
        )
        return when (this) {
            WESTERN_ASIA -> PracticeConfig(PracticeMode.FIND_COUNTRY, setOf("r:Asia|Western Asia"), 10)
            EUROPE_FLAGS -> PracticeConfig(PracticeMode.FLAG_TO_COUNTRY, setOf("c:Europe"), 10)
            AFRICA_CAPITALS -> PracticeConfig(PracticeMode.CAPITAL_MATCH, setOf("c:Africa"), 10)
            MAJOR_RIVERS -> forFeatures(PracticeMode.FIND_RIVER) { it.category == "Rivers" && it.lengthKm != null }
            HIGHEST_PEAKS -> forFeatures(PracticeMode.FIND_PEAK) { it.collection == "The 14 eight-thousanders" }
            WORLD_WONDERS -> forFeatures(PracticeMode.WONDER_LOCATION) { it.collection == "New Seven Wonders of the World" }
            VOLCANOES -> PracticeConfig(PracticeMode.FIND_VOLCANO, questionCount = 10)
            WATERFALLS -> PracticeConfig(PracticeMode.FIND_WATERFALL, questionCount = 10)
            MISSED -> forProgress(PracticeFocus.INCORRECT)
            DUE -> forProgress(PracticeFocus.DUE)
        }
    }
}
