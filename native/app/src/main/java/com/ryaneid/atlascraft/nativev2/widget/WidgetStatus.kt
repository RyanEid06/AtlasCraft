package com.ryaneid.atlascraft.nativev2.widget

enum class MascotMood {
    HAPPY, EXCITED, CURIOUS, ENCOURAGING, IMPATIENT, WORRIED, ANGRY, PANICKING, SAD, CELEBRATING, PROUD, SLEEPING,
    MILESTONE,
}

enum class WidgetRoute(val path: String) {
    LESSON("lesson"), PUZZLE("puzzle"), REVIEW("review"), HOME("home"), ATLAS("atlas"),
}

internal data class WidgetPrompt(val action: String, val context: String, val route: WidgetRoute)

internal fun widgetPrompt(
    lessonDone: Boolean,
    lessonStarted: Boolean,
    puzzleDone: Boolean,
    puzzleStarted: Boolean,
): WidgetPrompt = when {
    !lessonDone -> WidgetPrompt(if (lessonStarted) "Keep learning" else "Start learning", "Daily challenge", WidgetRoute.LESSON)
    !puzzleDone -> WidgetPrompt(if (puzzleStarted) "Keep playing" else "Play puzzle", "Daily puzzle", WidgetRoute.PUZZLE)
    else -> WidgetPrompt("Explore Atlas", "Daily goals done", WidgetRoute.ATLAS)
}
