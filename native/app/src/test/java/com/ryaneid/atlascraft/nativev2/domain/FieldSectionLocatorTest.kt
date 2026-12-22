package com.ryaneid.atlascraft.nativev2.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FieldSectionLocatorTest {
    @Test fun locatorOnlyAppearsWhenTheExtentIsTooSmallToRead() {
        assertTrue(showFieldSectionLocator(2f, 8f, 12f))
        assertFalse(showFieldSectionLocator(40f, 19f, 12f))
        assertFalse(showFieldSectionLocator(1f, 12f, 12f))
        assertFalse(showFieldSectionLocator(0f, 8f, 12f))
        assertFalse(showFieldSectionLocator(Float.NaN, 8f, 12f))
    }
}
