package com.ryaneid.atlascraft.nativev2.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetDailyLaunchTest {
    @Test fun startsReadyGameButKeepsGuidedLearning() {
        assertEquals(WidgetDailyLaunch.Start, widgetDailyLaunch(true, false, false, null, null))
        assertEquals(WidgetDailyLaunch.ShowDaily, widgetDailyLaunch(true, false, true, null, null))
    }

    @Test fun waitsForPreparationAndNeverReplaysACompletedAssignment() {
        assertEquals(WidgetDailyLaunch.Wait, widgetDailyLaunch(false, false, false, null, null))
        assertEquals(WidgetDailyLaunch.ShowDaily, widgetDailyLaunch(true, true, false, "old", null))
    }

    @Test fun resumesMatchingRoundWithoutOpeningOrReplacingAnother() {
        assertEquals(WidgetDailyLaunch.ResumeStored, widgetDailyLaunch(true, false, false, "puzzle", null))
        assertEquals(WidgetDailyLaunch.ResumeActive, widgetDailyLaunch(true, false, false, "puzzle", "puzzle"))
        assertEquals(WidgetDailyLaunch.ShowDaily, widgetDailyLaunch(true, false, false, "puzzle", "ordinary"))
        assertEquals(WidgetDailyLaunch.Wait, widgetDailyLaunch(false, false, false, null, "ordinary"))
    }
}
