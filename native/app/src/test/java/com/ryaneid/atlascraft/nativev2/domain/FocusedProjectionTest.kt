package com.ryaneid.atlascraft.nativev2.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FocusedProjectionTest {
    @Test fun preservesWorldAndAutomaticallyCentersOceaniaWithoutAProjectionPicker() {
        assertFalse(featureDetailsUsePacific("", "Asia", "Nepal"))
        assertFalse(featureDetailsUsePacific("c:Europe", "Oceania", null))
        assertTrue(featureDetailsUsePacific("", "Oceania", null))
        assertTrue(featureDetailsUsePacific("", null, "Oceania"))
        assertTrue(featureDetailsUsePacific("r:Oceania|Australasia", null, null))
    }
}
