package com.ryaneid.atlascraft.nativev2

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.ryaneid.atlascraft.nativev2.data.SkillIntroduction
import com.ryaneid.atlascraft.nativev2.domain.PracticeConfig
import com.ryaneid.atlascraft.nativev2.domain.PracticeMode
import com.ryaneid.atlascraft.nativev2.ui.PracticeViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class StudyGateInstrumentationTest {
    @Test fun normalSetupUnlocksOnlyAnExplicitlyStudiedMountain() = runBlocking {
        val app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as AtlasApplication
        val countries = app.catalog.load()
        val existing = app.learning.introductions().first().toSet()
        val peaks = app.geography.load().features.filter {
            it.category == "Mountain peaks" && !it.catalogOnly && "feature.${it.id}.identity" !in existing
        }.take(2)
        assertEquals(2, peaks.size)
        val config = PracticeConfig(PracticeMode.IDENTIFY_FEATURE, countryCodes = peaks.map { it.id }.toSet())
        val practice = PracticeViewModel(app)
        assertEquals(0, practice.previewCount(countries, config))
        app.practice.introduceSkills(listOf(SkillIntroduction("feature.${peaks[0].id}.identity", System.currentTimeMillis())))
        assertEquals(1, practice.previewCount(countries, config))
        assertEquals(0, practice.previewCount(countries, config.copy(countryCodes = setOf(peaks[1].id))))
    }
}