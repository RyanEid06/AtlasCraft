package com.ryaneid.atlascraft.nativev2.domain

internal data class LearningActionInputs(
    val activeRound: Boolean, val dueSkills: Int, val lessonInProgress: Boolean,
    val hasStudied: Boolean, val puzzleReady: Boolean,
)

internal enum class NextLearningAction(val action: String, val title: String, val detail: String) {
    RESUME("Resume round", "Pick up where you left off", "Your place is saved."),
    REVIEW("Review due skills", "Refresh what you've learned", "Recall older facts before they fade."),
    CONTINUE_LESSON("Continue today's lesson", "Finish your lesson", "Return to the next study step."),
    START_PATH("Start learning", "Learn your first places", "Start with a guided map lesson."),
    DAILY_PUZZLE("Play today's puzzle", "One map challenge", "Find a country in up to five guesses."),
    PRACTICE("Choose practice", "Pick a topic to practice", "Use facts you've already studied."),
}

internal fun nextLearningAction(input: LearningActionInputs): NextLearningAction = when {
    input.activeRound -> NextLearningAction.RESUME
    input.dueSkills > 0 -> NextLearningAction.REVIEW
    input.lessonInProgress -> NextLearningAction.CONTINUE_LESSON
    !input.hasStudied -> NextLearningAction.START_PATH
    input.puzzleReady -> NextLearningAction.DAILY_PUZZLE
    else -> NextLearningAction.PRACTICE
}

internal data class ReviewScheduleSummary(val dueCount: Int, val nextDay: Long?)

internal fun reviewScheduleSummary(
    skills: Map<String, RecallState>, studied: StudiedFacts, today: Long,
): ReviewScheduleSummary {
    var count = 0
    var next: Long? = null
    for ((id, state) in skills) {
        val day = state.dueDay ?: continue
        if (id !in studied) continue
        if (day <= today) count++
        else next = next?.let { minOf(it, day) } ?: day
    }
    return ReviewScheduleSummary(count, next)
}

internal fun RecallState.reviewEvidenceLabel(today: Long, studied: Boolean): String = when {
    studied && dueDay != null && dueDay <= today -> "Due for review"
    intervalStep >= 1 && lastQualifiedDay != null -> "Remembered after a delay"
    correct > 0 -> "Recalled"
    studied -> "Studied"
    correct + incorrect > 0 -> "Learning"
    else -> "Unseen"
}
