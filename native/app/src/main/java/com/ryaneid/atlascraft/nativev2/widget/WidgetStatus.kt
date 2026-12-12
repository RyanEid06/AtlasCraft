package com.ryaneid.atlascraft.nativev2.widget

enum class MascotMood {
    HAPPY, EXCITED, CURIOUS, ENCOURAGING, IMPATIENT, WORRIED, ANGRY, PANICKING, SAD, CELEBRATING, PROUD, SLEEPING,
    MILESTONE,
}

enum class WidgetRoute(val path: String, val compactLabel: String) {
    LESSON("lesson", "Learn"), PUZZLE("puzzle", "Puzzle"), REVIEW("review", "Review"), HOME("home", "Open"),
}

data class WidgetStatus(val mood: MascotMood, val message: String, val primary: WidgetRoute)

fun widgetStatus(
    name: String, hour: Int, streak: Int, activeToday: Boolean, missedDay: Boolean,
    lessonDone: Boolean, puzzleDone: Boolean, due: Int,
): WidgetStatus {
    val primary = when {
        !lessonDone -> WidgetRoute.LESSON
        due > 0 -> WidgetRoute.REVIEW
        !puzzleDone -> WidgetRoute.PUZZLE
        else -> WidgetRoute.HOME
    }
    return when {
        activeToday && streak in listOf(7, 30, 100, 365) ->
            WidgetStatus(MascotMood.MILESTONE, "$streak days of exploring, $name!", primary)
        lessonDone && puzzleDone ->
            WidgetStatus(MascotMood.CELEBRATING, "You did it, $name!", primary)
        lessonDone ->
            WidgetStatus(MascotMood.PROUD, "Challenge complete, $name.", primary)
        puzzleDone ->
            WidgetStatus(MascotMood.EXCITED, "Nice puzzle work, $name!", primary)
        !activeToday && streak > 0 && hour >= 23 ->
            WidgetStatus(MascotMood.PANICKING, "One more hour for your $streak-day streak!", primary)
        !activeToday && streak > 0 && hour >= 21 ->
            WidgetStatus(MascotMood.ANGRY, "$name, the day is nearly over!", primary)
        !activeToday && streak > 0 && hour >= 19 ->
            WidgetStatus(MascotMood.WORRIED, "Keep your $streak-day streak going, $name.", primary)
        missedDay ->
            WidgetStatus(MascotMood.SAD, "Let’s start again, $name.", primary)
        !activeToday && hour >= 22 ->
            WidgetStatus(MascotMood.ENCOURAGING, "There’s still time to learn, $name.", primary)
        hour < 6 || hour >= 22 ->
            WidgetStatus(MascotMood.SLEEPING, "Rest up for tomorrow, $name.", primary)
        hour < 11 ->
            WidgetStatus(MascotMood.HAPPY, "Good morning, $name!", primary)
        hour < 14 ->
            WidgetStatus(MascotMood.CURIOUS, "What will you discover today, $name?", primary)
        hour < 17 ->
            WidgetStatus(MascotMood.ENCOURAGING, "Time to learn something new, $name.", primary)
        else ->
            WidgetStatus(MascotMood.IMPATIENT, "Your daily challenge is waiting, $name.", primary)
    }
}
