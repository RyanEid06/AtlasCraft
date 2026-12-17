package com.ryaneid.atlascraft.nativev2.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class HybridLayoutTest {
    @Test fun compactNormalKeepsApprovedTwoTilesButLargeTextStacksThem() {
        assertEquals(2, hybridColumnCount(widthDp = 288f, fontScale = 1f, limit = 2))
        assertEquals(1, hybridColumnCount(widthDp = 288f, fontScale = 2f, limit = 2))
    }

    @Test fun compactLargeTextNeedsMoreRoomForNavigationLabels() {
        assertEquals(4, hybridColumnCount(widthDp = 320f, fontScale = 1f, limit = 4, minTileDp = 64f))
        assertEquals(3, hybridColumnCount(widthDp = 320f, fontScale = 2f, limit = 4, minTileDp = 64f))
        assertEquals(4, hybridColumnCount(widthDp = 560f, fontScale = 2f, limit = 4, minTileDp = 64f))
    }

    @Test fun roomyLayoutsKeepGroupsTogetherWithoutExceedingTheirDesignLimit() {
        assertEquals(3, hybridColumnCount(widthDp = 600f, fontScale = 2f, limit = 3, minTileDp = 84f))
        assertEquals(2, hybridColumnCount(widthDp = 288f, fontScale = 2f, limit = 3, minTileDp = 84f))
        assertEquals(1, hybridColumnCount(widthDp = 80f, fontScale = 2f, limit = 2))
    }
}
