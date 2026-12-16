package com.ryaneid.atlascraft.nativev2.ui

internal enum class WidgetDailyLaunch { Wait, ShowDaily, Start, ResumeStored, ResumeActive }

internal fun widgetDailyLaunch(
    assignmentReady: Boolean,
    completed: Boolean,
    hasGuidedSteps: Boolean,
    assignmentSessionId: String?,
    activeSessionId: String?,
): WidgetDailyLaunch = when {
    activeSessionId != null -> WidgetDailyLaunch.ResumeActive
    !assignmentReady -> WidgetDailyLaunch.Wait
    completed -> WidgetDailyLaunch.ShowDaily
    assignmentSessionId != null -> WidgetDailyLaunch.ResumeStored
    hasGuidedSteps -> WidgetDailyLaunch.ShowDaily
    else -> WidgetDailyLaunch.Start
}
