package com.ryaneid.atlascraft.nativev2.domain

import com.ryaneid.atlascraft.nativev2.ui.nextClockTick
import com.ryaneid.atlascraft.nativev2.ui.roundClockSeconds
import org.junit.Assert.assertEquals
import org.junit.Test

class RoundClockTest {
    @Test fun untimedClockUpdatesAtWholeSecondsOnly() {
        assertEquals(0L, roundClockSeconds(999L, false))
        assertEquals(1L, roundClockSeconds(1000L, false))
        assertEquals(1L, nextClockTick(999L, false))
        assertEquals(1000L, nextClockTick(1000L, false))
    }

    @Test fun countdownCannotExpireBeforeTheActualLimit() {
        assertEquals(60L, roundClockSeconds(0L, true))
        assertEquals(1L, roundClockSeconds(59_999L, true))
        assertEquals(1L, nextClockTick(59_999L, true))
        assertEquals(0L, roundClockSeconds(60_000L, true))
        assertEquals(0L, roundClockSeconds(60_200L, true))
    }
}
