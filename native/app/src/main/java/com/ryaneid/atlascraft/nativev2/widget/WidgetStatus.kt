package com.ryaneid.atlascraft.nativev2.widget

import com.ryaneid.atlascraft.nativev2.domain.DailyKind
import java.util.TimeZone

enum class WidgetRoute(val path: String) {
    LESSON("lesson"), PUZZLE("puzzle"), REVIEW("review"), HOME("home"), ATLAS("atlas"),
    PRACTICE("practice"), COUNTRY_STUDY("country-study"),
}

internal data class WidgetPrompt(
    val action: String,
    val context: String,
    val route: WidgetRoute,
    val progress: String? = null,
)

internal data class WidgetDailyActivity(
    val day: Long,
    val kind: DailyKind,
    val started: Boolean,
    val finished: Boolean,
    val sessionId: String? = null,
)

internal fun widgetCountryStudyRegion(position: Int, continent: String, subregion: String): String? =
    if (position < 0) null else subregion.ifBlank { continent.ifBlank { "World" } }

internal fun resolveWidgetPrompt(
    localDay: Long,
    activity: List<WidgetDailyActivity>,
    latestRewardDay: Long?,
    studiedCount: Int,
    resumableSessionId: String? = null,
    countryStudyRegion: String? = null,
): WidgetPrompt {
    val day = maxOf(localDay, activity.filter(WidgetDailyActivity::finished).maxOfOrNull { it.day } ?: localDay,
        latestRewardDay ?: localDay)
    val lesson = activity.firstOrNull { it.day == day && it.kind == DailyKind.LESSON }
    val puzzle = activity.firstOrNull { it.day == day && it.kind == DailyKind.PUZZLE }
    val resumableDaily = resumableSessionId?.let { id -> activity.firstOrNull { it.sessionId == id } }
    val currentRound = resumableSessionId != null && (resumableDaily == null ||
        (resumableDaily.day == day && !resumableDaily.finished))
    val prompt = when {
        currentRound -> when (resumableDaily?.kind) {
            DailyKind.PUZZLE -> WidgetPrompt("Keep playing", "Daily puzzle", WidgetRoute.PUZZLE)
            DailyKind.LESSON -> WidgetPrompt("Keep learning", "Daily challenge", WidgetRoute.LESSON)
            else -> WidgetPrompt("Resume practice", "Practice in progress", WidgetRoute.PRACTICE)
        }
        countryStudyRegion != null -> WidgetPrompt("Resume study", countryStudyRegion, WidgetRoute.COUNTRY_STUDY)
        else -> widgetPrompt(lesson?.finished == true, lesson?.started == true, puzzle?.finished == true, puzzle?.started == true)
    }
    val progress = when (studiedCount) {
        0 -> null
        1 -> "1 fact studied"
        else -> "$studiedCount facts studied"
    }
    return prompt.copy(progress = progress)
}

internal fun nextWidgetRefresh(now: Long, zone: TimeZone = TimeZone.getDefault()): Long = nextReminder(now, 0, zone)

internal fun widgetPrompt(
    lessonDone: Boolean,
    lessonStarted: Boolean,
    puzzleDone: Boolean,
    puzzleStarted: Boolean,
): WidgetPrompt = when {
    !puzzleDone && puzzleStarted -> WidgetPrompt("Keep playing", "Daily puzzle", WidgetRoute.PUZZLE)
    !lessonDone -> WidgetPrompt(if (lessonStarted) "Keep learning" else "Start learning", "Daily challenge", WidgetRoute.LESSON)
    !puzzleDone -> WidgetPrompt("Play puzzle", "Daily puzzle", WidgetRoute.PUZZLE)
    else -> WidgetPrompt("Explore Atlas", "Daily goals done", WidgetRoute.ATLAS)
}
