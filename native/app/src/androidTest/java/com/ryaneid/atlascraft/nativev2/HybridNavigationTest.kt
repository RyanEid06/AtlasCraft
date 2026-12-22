package com.ryaneid.atlascraft.nativev2

import android.graphics.Bitmap
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.SystemClock
import android.view.accessibility.AccessibilityNodeInfo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.ryaneid.atlascraft.nativev2.data.BackupPreview
import java.io.ByteArrayOutputStream
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HybridNavigationTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val automation get() = instrumentation.uiAutomation

    @Test
    fun atlasSearchShowsCountryNameAndCapitalAndKeepsSelectionOnBack() = launched {
        setAtlasQuery("Lebanon")
        await("1 country")
        val name = await("Lebanon", excludeEditable = true)
        val card = generateSequence(name) { it.parent }.first { it.isClickable }
        assertTrue("Country row exposes its capital", card.find("Beirut") != null ||
            card.text?.toString()?.contains("Beirut") == true)
        click(card)
        await("Country profile")
        await("Beirut")
        automation.performGlobalAction(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_BACK)
        await("1 country")
        await("Lebanon", excludeEditable = true)
    }

    @Test
    fun appearanceIsReachableFromHomeAndUsesExistingPreferences() = launched {
        click(await("Preferences", clickable = true))
        await("Appearance")
        await("System", clickable = true)
        await("Light", clickable = true)
        await("Dark", clickable = true)
        click(await("Back", clickable = true))
        await("AtlasCraft")
    }

    @Test
    fun atlasSearchSurvivesReturningThroughHome() = launched {
        setAtlasQuery("Lebanon")
        await("1 country")
        click(await("Dashboard", clickable = true))
        await("AtlasCraft")
        openMapReference()
        await("1 country")
        await("Beirut")
    }

    @Test
    fun niagaraMapComesBeforeSideBySideActions() = launched {
        setAtlasQuery("Niagara Falls")
        click(await("Niagara Falls", clickable = true, excludeEditable = true))
        await("Niagara Falls", excludeEditable = true)
        await("Facts", clickable = true)
        assertNull("The focused map must not show zoom controls", automation.rootInActiveWindow?.find("Zoom in"))
        assertNull(automation.rootInActiveWindow?.find("Zoom out"))
        assertNull(automation.rootInActiveWindow?.find("Fit map to region"))
        val map = await("Mapped waterfall study extent")
        val facts = await("Facts", clickable = true)
        val mapBounds = android.graphics.Rect().also(map::getBoundsInScreen)
        val factsBounds = android.graphics.Rect().also(facts::getBoundsInScreen)
        assertTrue("Facts belongs below the focused map", factsBounds.top >= mapBounds.bottom)
        await("Back", clickable = true)
        val explore = await("3D", clickable = true)
        val exploreBounds = android.graphics.Rect().also(explore::getBoundsInScreen)
        assertTrue("Facts is the right-hand map action", factsBounds.centerX() > exploreBounds.centerX())
        assertTrue("Explore area and Facts occupy the same row", kotlin.math.abs(exploreBounds.centerY() - factsBounds.centerY()) < 12)
        click(facts)
        await("Map", clickable = true)
        await("Key facts")
        await("Horseshoe Falls is 57 m high, the tallest of the three.")
        await("Niagara Parks source (internet) ↗", clickable = true)
    }

    @Test
    fun niagaraSearchRequiresAnExplicitStudyActionButTheGuidedVisitSaves() {
        val app = instrumentation.targetContext.applicationContext as AtlasApplication
        assumeTrue(app.packageName.endsWith(".releaseqa"))
        val skill = "feature.waterfall-niagara.identity"
        val original = runBlocking {
            ByteArrayOutputStream().use { buffer ->
                app.backup.export(buffer)
                app.backup.preview(buffer.toByteArray().inputStream())
            }
        }
        val cleanPilot = BackupPreview(original.profile, original.roundCount, original.setCount,
            original.exportedAt, original.schema, original.formatVersion, original.attempts,
            original.tables.mapValues { (table, rows) ->
                if (table in setOf("skill_introduction", "skill_progress")) rows.filterNot {
                    it.getAsString("skillId")?.startsWith("feature.waterfall-niagara.") == true
                } else rows
            })
        try {
            runBlocking { assertTrue(app.backup.restore(cleanPilot)) }
            launched {
                setAtlasQuery("Niagara Falls")
                click(await("Niagara Falls", clickable = true, excludeEditable = true))
                val mark = await("Mark studied", clickable = true)
                val map = await("Mapped waterfall study extent")
                val markBounds = android.graphics.Rect().also(mark::getBoundsInScreen)
                val mapBounds = android.graphics.Rect().also(map::getBoundsInScreen)
                assertTrue("Lookup study is a separate heading action, not a third map button",
                    markBounds.bottom <= mapBounds.top)
                capturePilot(app, "search")
                // Merely opening a lookup never awards credit.
                assertTrue(runBlocking { skill !in app.learning.introductions().first() })
            }
            launched {
                click(await("Learn", clickable = true))
                touch(revealByTouch("Waterfalls"))
                touch(revealByTouch("Study Niagara Falls"))
                await("Back", clickable = true)
                assertNull("A guided visit never shows the manual study action",
                    automation.rootInActiveWindow?.find("Mark studied"))
                await("Studied")
                assertTrue(runBlocking { skill in app.learning.introductions().first() })
                assertTrue(runBlocking { "feature.waterfall-niagara.location" in app.learning.introductions().first() })
                capturePilot(app, "guided")
                click(await("Facts", clickable = true))
                await("Key facts")
                capturePilot(app, "facts")
                click(await("Map", clickable = true))
                await("Mapped waterfall study extent")
            }
        } finally {
            runBlocking { assertTrue(app.backup.restore(original)) }
        }
    }

    private fun capturePilot(app: AtlasApplication, view: String) {
        if (InstrumentationRegistry.getArguments().getString("atlasPilotScreens") != "true") return
        // Wait for the existing 720 ms world-to-local animation before visual proof.
        if (view != "facts") SystemClock.sleep(1_800)
        repeat(20) {
            val screenshot = requireNotNull(automation.takeScreenshot())
            try {
                val mapColors = (2..8).flatMap { x -> (4..7).map { y ->
                    screenshot.getPixel(screenshot.width * x / 10, screenshot.height * y / 10)
                } }.toSet()
                if (view == "facts" || mapColors.size > 1) {
                    File(app.cacheDir, "niagara-pilot-$view.png").outputStream().use {
                        assertTrue(screenshot.compress(Bitmap.CompressFormat.PNG, 100, it))
                    }
                    return
                }
            } finally {
                screenshot.recycle()
            }
            SystemClock.sleep(200)
        }
        error("The focused map did not finish drawing for the proof screenshot.")
    }

    @Test
    fun mountainStudyUsesTheSameMapFirstStandardAndUsefulFacts() = launched {
        setAtlasQuery("Hoverla")
        click(await("Hoverla", clickable = true, excludeEditable = true))
        assertMapFirstActions("Measured local elevation contours and summit reference")
        assertTrue("Peak name remains a screen reader heading", await("Hoverla", excludeEditable = true).isHeading)
        assertNull("The title card should not stack a second generic options action",
            automation.rootInActiveWindow?.find("Map options"))
        click(await("Facts", clickable = true))
        await("Key facts")
        await("Elevation: 2,061 m")
        click(await("Map", clickable = true))
        await("Measured local elevation contours and summit reference")
    }

    @Test
    fun anotherWaterfallUsesTheSameMapFirstStandard() = launched {
        setAtlasQuery("Victoria Falls")
        click(await("Waterfalls · Zambia and Zimbabwe", excludeEditable = true))
        assertMapFirstActions("Mapped waterfall study extent")
    }

    private fun assertMapFirstActions(mapLabel: String) {
        val map = await(mapLabel)
        val facts = await("Facts", clickable = true)
        val mapBounds = android.graphics.Rect().also(map::getBoundsInScreen)
        val factBounds = android.graphics.Rect().also(facts::getBoundsInScreen)
        assertTrue("Facts belongs below the map", factBounds.top >= mapBounds.bottom)
        val area = await("3D", clickable = true)
        val areaBounds = android.graphics.Rect().also(area::getBoundsInScreen)
        assertTrue("Facts is on the right", factBounds.centerX() > areaBounds.centerX())
        assertTrue("Location map does not show zoom buttons",
            automation.rootInActiveWindow?.find("Zoom in") == null)
    }

    @Test
    fun atlasSearchIdentifiesBothTypesForSamePlaceName() = launched {
        setAtlasQuery("Mount Rainier")
        await("2 geographic features")
        await("Mountain peaks · North America", excludeEditable = true)
        await("Volcanoes · United States", excludeEditable = true)
    }

    @Test
    fun countryRoadmapHasLockedLevelsAListViewAndCustomStudy() = launched {
        click(await("Learn", clickable = true))
        click(await("Study roadmaps", clickable = true))
        await("Choose a subject")
        clickReady("Countries")
        await("Countries roadmap")
        clickReady("Europe")
        await("Chapters", clickable = true)
        await("Locked · Finish the previous level", clickable = false)
        click(await("List view", clickable = true))
        await("Trail view", clickable = true)
        click(await("Chapters", clickable = true))
        click(await("Custom study", clickable = true))
        await("Learn countries")
    }

    @Test
    fun featureDetailsRemainReachableWithoutTheOptionalRenderer() = launched {
        val context = instrumentation.targetContext
        val packageManager = context.packageManager
        val renderer = ComponentName(context.packageName, "com.ryaneid.atlascraft.expedition.ExpeditionActivity")
        val launchRenderer = Intent().setComponent(renderer)
        val original = packageManager.resolveActivity(launchRenderer, 0)?.let {
            packageManager.getComponentEnabledSetting(renderer)
        }
        try {
            if (original != null) {
                packageManager.setComponentEnabledSetting(
                    renderer, PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP
                )
            }
            assertNull("The private renderer is unavailable during this case", packageManager.resolveActivity(launchRenderer, 0))
            setAtlasQuery("Baalbek")
            click(await("Landmarks · Lebanon", excludeEditable = true))
            await("Back", clickable = true)
            await("Facts", clickable = true)
            await("Baalbek", excludeEditable = true)
            assertNull(automation.rootInActiveWindow?.find("Explore in 3D"))
            assertNull(automation.rootInActiveWindow?.find("3D"))
        } finally {
            if (original != null) {
                packageManager.setComponentEnabledSetting(renderer, original, PackageManager.DONT_KILL_APP)
            }
        }
    }

    @Test
    fun practiceSearchIsVisibleAndPrioritizesRiverLength() = launched {
        click(await("Practice", clickable = true))
        enterPracticeSearch("river length")
        await("Estimate river length", excludeEditable = true)
        await("Rank river lengths", excludeEditable = true)
        click(await("Clear search", clickable = true))
        await("Search practice")
    }

    @Test
    fun homeStartsNewCountryStudyInChosenSubregion() {
        val app = instrumentation.targetContext.applicationContext as AtlasApplication
        assumeTrue(app.packageName.endsWith(".releaseqa"))
        val queue = app.catalog.load().filter { it.continent == "Europe" && it.subregion == "Northern Europe" }
        fun skill(code: String) = "country.$code.location"
        val targetSkills = queue.map { skill(it.code) }.toSet()
        val original = runBlocking {
            ByteArrayOutputStream().use { buffer ->
                app.backup.export(buffer)
                app.backup.preview(buffer.toByteArray().inputStream())
            }
        }
        val clean = BackupPreview(original.profile, original.roundCount, original.setCount, original.exportedAt,
            original.schema, original.formatVersion, original.attempts, original.tables.mapValues { (table, rows) ->
                if (table in setOf("skill_introduction", "skill_progress"))
                    rows.filterNot { it.getAsString("skillId") in targetSkills } else rows
            })
        fun has(code: String) = runBlocking { skill(code) in app.learning.introductions().first() }
        try {
            runBlocking { assertTrue(app.backup.restore(clean)) }
            launched {
                touch(revealByTouch("Learn countries"))
                await("Learn countries")
                automation.rootInActiveWindow?.find("Stop study round", clickable = true)?.let(::touch)
                touch(revealByTouch("Choose continent"))
                click(await("Europe", clickable = true))
                click(await("Choose subregion", clickable = true))
                click(await("Northern Europe", clickable = true))
                reveal("10 countries", clickable = false)
                clickReady("Start study round")
                await(queue[0].name)
                assertNull(automation.rootInActiveWindow?.find("Study and continue"))
                assertNull(automation.rootInActiveWindow?.find("Mark studied"))
                assertTrue(!has(queue[0].code))
                clickReady("Skip")
                await(queue[1].name)
                assertTrue("Skipping a new country does not record it", !has(queue[0].code))
                await("Next country", clickable = true)
                assertTrue(has(queue[1].code))
                await(queue[1].name) // A saved lesson stays on the same country until Next.
                click(await("Next country", clickable = true))
                await(queue[2].name)
                touch(revealByTouch("Stop study round"))
                reveal("10 countries", clickable = false)
                touch(revealByTouch("Choose a country"))
                val label = await("Search countries")
                val field = generateSequence(label) { it.parent }.firstOrNull { it.isVisibleToUser && it.isEditable }
                    ?: automation.rootInActiveWindow?.visibleEditables()?.singleOrNull()
                    ?: error("Missing country picker search")
                assertTrue(field.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, Bundle().apply {
                    putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, queue[0].name)
                }))
                touch(await(queue[0].name, clickable = true, excludeEditable = true))
                await(queue[0].capital)
                await("Mark studied", clickable = true)
                assertTrue("Lookup credits only on explicit request", !has(queue[0].code))
            }
        } finally {
            runBlocking { assertTrue(app.backup.restore(original)) }
        }
    }

    @Test
    fun explicitCountryPracticeDoesNotSearchRivers() = launched {
        click(await("Practice", clickable = true))
        click(await("Countries"))
        await("Practice countries")
        await("Find country on map", clickable = true)
        click(await("More country modes", clickable = true))
        await("Name highlighted country", clickable = true)
        assertNull(automation.rootInActiveWindow?.find("Search practice"))
        assertNull(automation.rootInActiveWindow?.find("Estimate river length", excludeEditable = true))
        assertNull(automation.rootInActiveWindow?.find("Capital match", excludeEditable = true))
    }

    @Test
    fun lebanonProfileOpensItsShowcaseBeforeTheGenericTerrain() = launched {
        setAtlasQuery("Lebanon")
        click(await("Lebanon", excludeEditable = true))
        click(await("Explore places"))
        await("7 places")
        click(await("Byblos"))
        await("Byblos")
        await("Stone tower ruins at the entrance to Byblos port, photographed from the waterfront")
        assertNull(automation.rootInActiveWindow?.find("3D"))
        assertNull(automation.rootInActiveWindow?.find("Map options"))
        assertNull(automation.rootInActiveWindow?.find("Similar shots"))
        click(await("Facts", clickable = true))
        click(reveal("Similar shots"))
        click(await("Focused map", clickable = true))
        await("Focused geography map")
        await("3D", clickable = true)
    }

    @Test
    fun lebanonJeitaShowsAnOfflineCavePhotoWithoutGenericTerrain() = launched {
        setAtlasQuery("Lebanon")
        click(await("Lebanon", excludeEditable = true))
        click(await("Explore places"))
        click(await("Jeita Grotto", clickable = true))
        await("Illuminated limestone columns and flowstone inside Jeita Grotto")
        assertNull(automation.rootInActiveWindow?.find("3D"))
    }

    @Test
    fun housesTheHighestPeaksInAnOptInStudySequence() = launched {
        await("Learn countries", clickable = true)
        assertNull(automation.rootInActiveWindow?.find("Seven highest peaks"))
        // The dashboard's disclosure is separately exercised by actual touch on
        // the emulator. Use the stable Learn room entry for this sequence test.
        click(await("Learn", clickable = true))
        click(reveal("Mountains"))
        await("Learn mountains")
        touch(revealByTouch("Seven highest peaks"))
        val search = await("Search geographic features")
        val field = generateSequence(search) { it.parent }.firstOrNull { it.isVisibleToUser && it.isEditable }
            ?: automation.rootInActiveWindow?.visibleEditables()?.singleOrNull()
            ?: error("Missing peak search field")
        assertTrue(field.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, "Mount Everest")
        }))
        // Filtering to one peak keeps its full tap target away from the pinned
        // app bar; the result still enters and advances the full seven-peak path.
        click(await("1. Mount Everest", clickable = true, excludeEditable = true))
        await("Peak 1 of 7 · 8,848.86 m")
        assertNull("Guided peak lessons record automatically", automation.rootInActiveWindow?.find("Mark studied"))
        click(await("Next peak", clickable = true))
        await("K2")
        assertTrue(automation.performGlobalAction(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_BACK))
        await("1. Mount Everest")
        click(await("1. Mount Everest", clickable = true))
        await("Next peak", clickable = true)
    }

    @Test
    fun mountainLearnAndPracticeRoomsStayInTheirSubject() = launched {
        click(await("Learn", clickable = true))
        click(await("Mountains", clickable = true))
        await("Learn mountains")
        click(await("Explore mountain ranges", clickable = true))
        await("Back to mountains", clickable = true)
        click(await("Mountain ranges", clickable = true))
        await("Seven highest peaks", clickable = true)
        assertNull(automation.rootInActiveWindow?.find("Rivers"))
        assertTrue(automation.performGlobalAction(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_BACK))
        click(await("Back to mountains", clickable = true))
        click(await("Practice mountains", clickable = true))
        await("Find a mountain peak", clickable = true)
        assertNull(automation.rootInActiveWindow?.find("Search practice"))
        click(await("Find a mountain range", clickable = true))
        await("Study these mountains", clickable = true)
        click(reveal("Round options"))
        // FilterChip exposes its label as a child of the clickable button.
        click(revealByTouch("Estimate peak elevation", clickable = false, distancePercent = 12))
        assertNull(automation.rootInActiveWindow?.find("Find a river"))
        assertNull(automation.rootInActiveWindow?.find("Capital match"))
    }

    @Test
    fun practiceHubFindsSubjectRoomsWithoutAnAppWideSearch() = launched {
        click(await("Practice", clickable = true))
        await("Countries", clickable = true)
        await("Flags", clickable = true)
        assertNull(automation.rootInActiveWindow?.find("Search practice"))
        click(reveal("Oceans & coasts"))
        await("Practice oceans & coasts")
        await("Identify oceans and coasts", clickable = true)
        assertNull(automation.rootInActiveWindow?.find("Find a river"))
    }

    @Test
    fun flagDeckOpensFromLearnAndKeepsItsRegionInPractice() = launched {
        verifyDeckRoom("Flags", "East Asia", "Show country", "Practice these flags", "Flag to country")
    }

    @Test
    fun capitalDeckOpensFromLearnAndKeepsItsRegionInPractice() = launched {
        verifyDeckRoom("Capitals", "South Asia", "Show capital", "Practice these capitals", "Capital match")
    }

    @Test
    fun capitalDeckCreditsOnlyARevealedAnswerAfterReading() {
        val app = instrumentation.targetContext.applicationContext as AtlasApplication
        val country = app.catalog.load().first()
        val skill = "country." + country.code + ".capital"
        withUnstudied(app, setOf(skill)) {
            launched {
                click(await("Learn", clickable = true))
                touch(revealByTouch("Capitals"))
                await(country.name)
                assertTrue(!runBlocking { skill in app.learning.introductions().first() })
                touch(revealByTouch("Show capital"))
                await(country.capital)
                assertNull("The revealed flashcard has no manual credit button",
                    automation.rootInActiveWindow?.find("Mark studied"))
                touch(revealByTouch("Hide answer"))
                assertTrue("Hiding a just-revealed answer does not save it",
                    !runBlocking { skill in app.learning.introductions().first() })
                touch(revealByTouch("Show capital"))
                await("Studied")
                assertTrue(runBlocking { skill in app.learning.introductions().first() })
                await(country.capital)
            }
        }
    }

    @Test
    fun worldFactsCreditsBrowsingButKeepsTypedLookupManual() {
        val app = instrumentation.targetContext.applicationContext as AtlasApplication
        val browseSkill = "country.AF.population"
        val lookupSkill = "country.AL.population"
        withUnstudied(app, setOf(browseSkill, lookupSkill)) {
            launched {
                click(await("Learn", clickable = true))
                touch(revealByTouch("World facts"))
                await("World facts lab")
                await("Search countries to study")
                clickReady("Afghanistan")
                await("Choose another country")
                assertNull("A browsed fact has no manual credit button",
                    automation.rootInActiveWindow?.find("Mark studied"))
                assertTrue(!runBlocking { browseSkill in app.learning.introductions().first() })
                await("Studied")
                assertTrue(runBlocking { browseSkill in app.learning.introductions().first() })
                touch(revealByTouch("Choose another country"))
                val label = await("Search countries to study")
                val field = generateSequence(label) { it.parent }.firstOrNull { it.isVisibleToUser && it.isEditable }
                    ?: automation.rootInActiveWindow?.visibleEditables()?.singleOrNull()
                    ?: error("Missing World Facts search")
                assertTrue(field.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, Bundle().apply {
                    putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, "Albania")
                }))
                clickReady("Albania", excludeEditable = true)
                await("Mark studied", clickable = true)
                assertTrue(!runBlocking { lookupSkill in app.learning.introductions().first() })
            }
        }
    }

    @Test
    fun legacyLearningPathReusesFocusedStudyAndReturnsToItsLevel() {
        val app = instrumentation.targetContext.applicationContext as AtlasApplication
        val locationKeys = app.catalog.load().map { "country." + it.code + ".location" }.toSet()
        withUnstudied(app, locationKeys) {
            launched {
                clickReady("Study roadmaps")
                clickReady("Other learning tools")
                await("Learning paths")
                clickReady("Continue level 1")
                val firstFact = awaitLabelPrefix("Fact 1 of ")
                val count = firstFact.substringAfterLast(' ').toInt()
                assertTrue(count in 1..5)
                assertNull(automation.rootInActiveWindow?.find("Mark studied"))
                await(if (count == 1) "Return to learning path" else "Next fact", clickable = true)
                assertTrue(runBlocking { app.learning.introductions().first().any { it in locationKeys } })
                automation.performGlobalAction(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_BACK)
                await("Continue studying", clickable = true)
                await("Back to levels", clickable = true)
            }
        }
    }

    private fun withUnstudied(app: AtlasApplication, skills: Set<String>, action: () -> Unit) {
        assumeTrue(app.packageName.endsWith(".releaseqa"))
        val original = runBlocking {
            ByteArrayOutputStream().use { buffer ->
                app.backup.export(buffer)
                app.backup.preview(buffer.toByteArray().inputStream())
            }
        }
        val clean = BackupPreview(original.profile, original.roundCount, original.setCount, original.exportedAt,
            original.schema, original.formatVersion, original.attempts, original.tables.mapValues { (table, rows) ->
                if (table in setOf("skill_introduction", "skill_progress"))
                    rows.filterNot { it.getAsString("skillId") in skills } else rows
            })
        try {
            runBlocking { assertTrue(app.backup.restore(clean)) }
            action()
        } finally {
            runBlocking { assertTrue(app.backup.restore(original)) }
        }
    }

    private fun verifyDeckRoom(room: String, subregion: String, revealAnswer: String, practice: String, mode: String) {
        clickReady("Learn")
        clickReady(room)
        fun chooseScope(opener: String, value: String) {
            clickReady(opener)
            // Confirm the picker is active before looking for a row. A swipe
            // during the dialog animation can land outside it and dismiss it.
            await("Close", clickable = true)
            clickReady(value)
        }
        chooseScope("Region: World", "Asia")
        chooseScope("Choose subregion", subregion)
        clickReady(revealAnswer)
        clickReady(practice)
        clickReady(mode)
        await("Region: $subregion")
        assertNull(automation.rootInActiveWindow?.find("Find a river"))
    }

    @Test
    fun riverRoundOptionsFindRiversButNotMountains() {
        // Use two real, freshly opened setup screens. Testing a fresh query
        // avoids coupling category filtering to the lifetime of an old IME editor.
        for (query in listOf("Everest", "Nile")) launched {
            clickReady("Practice")
            clickReady("Rivers")
            clickReady("Find a river")
            assertNull(automation.rootInActiveWindow?.find("Mistake notebook"))
            clickReady("Round options")
            await("Hide round options")
            click(reveal("Choose items", clickable = false))
            val label = await("Search items to include")
            val editor = generateSequence(label) { it.parent }.firstOrNull { it.isEditable }
                ?: automation.rootInActiveWindow?.visibleEditables()?.singleOrNull()
                ?: error("Round options did not expose the item editor")
            touch(editor)
            SystemClock.sleep(400)
            executeInput("keycombination 113 29")
            executeInput("text $query")
            val deadline = SystemClock.uptimeMillis() + 8_000
            var entered = false
            while (!entered && SystemClock.uptimeMillis() < deadline) {
                val root = automation.rootInActiveWindow
                entered = root?.visibleEditables()?.any { it.text?.toString()?.trim() == query } == true ||
                    (query == "Nile" && root?.find("Nile", clickable = true, excludeEditable = true) != null)
                if (!entered) SystemClock.sleep(200)
            }
            assertTrue("The focused setup field did not accept the fresh search: " + query +
                " (visible: " + automation.rootInActiveWindow?.visibleLabels()?.distinct()?.take(25)?.joinToString(" | ") + ")",
                entered)
            executeInput("keyevent 4")
            if (query == "Everest") {
                await("No more matching items in this mode.")
                assertNull(automation.rootInActiveWindow?.find("Mount Everest", excludeEditable = true))
            } else {
                click(await("Nile", clickable = true, excludeEditable = true))
                clickReady("Done")
                await("Hide round options")
                clickReady("Hide round options")
                await("1 selected item")
            }
        }
    }

    private fun openMapReference() {
        click(await("Preferences", clickable = true))
        click(await("Map reference", clickable = true))
    }

    private fun reveal(label: String, clickable: Boolean = true): AccessibilityNodeInfo {
        repeat(7) {
            val root = automation.rootInActiveWindow
            root?.find(label, clickable = clickable)?.let { return it }
            val scroll = root?.firstScrollable()
            if (scroll?.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD) != true) {
                val screen = android.graphics.Rect()
                root?.getBoundsInScreen(screen)
                if (screen.isEmpty) return await(label, clickable = clickable)
                val x = screen.left + (screen.width() * 3 / 100).coerceAtLeast(4)
                val start = screen.top + screen.height() * 76 / 100
                val end = screen.top + screen.height() * 47 / 100
                executeInput("swipe $x $start $x $end 340")
            }
            SystemClock.sleep(400)
        }
        return await(label, clickable = clickable)
    }

    private fun revealByTouch(label: String, clickable: Boolean = true, distancePercent: Int = 31): AccessibilityNodeInfo {
        repeat(8) {
            val root = automation.rootInActiveWindow
            root?.find(label, clickable = clickable)?.let { return it }
            val screen = android.graphics.Rect()
            root?.getBoundsInScreen(screen)
            if (!screen.isEmpty) {
                val x = screen.left + (screen.width() * 3 / 100).coerceAtLeast(4)
                val start = screen.top + screen.height() * 78 / 100
                val end = screen.top + screen.height() * (78 - distancePercent) / 100
                executeInput("swipe $x $start $x $end 350")
            }
            SystemClock.sleep(400)
        }
        return await(label, clickable = clickable)
    }

    private fun touch(node: AccessibilityNodeInfo) {
        val bounds = android.graphics.Rect()
        node.getBoundsInScreen(bounds)
        check(!bounds.isEmpty) { "No touch target bounds" }
        executeInput("tap ${bounds.centerX()} ${bounds.centerY()}")
        SystemClock.sleep(350)
    }

    private fun executeInput(input: String) {
        android.os.ParcelFileDescriptor.AutoCloseInputStream(automation.executeShellCommand("input $input"))
            .use { it.readBytes() }
    }

    private fun AccessibilityNodeInfo.firstScrollable(): AccessibilityNodeInfo? {
        if (isVisibleToUser && isScrollable) return this
        for (index in 0 until childCount) getChild(index)?.firstScrollable()?.let { return it }
        return null
    }

    private fun enterPracticeSearch(query: String) {
        // This directory action is above the room list. Wait for navigation
        // instead of scrolling downward while it is still being composed.
        click(await("Round tools", clickable = true))
        val label = await("Search practice")
        val search = generateSequence(label) { it.parent }.firstOrNull { it.isVisibleToUser && it.isEditable }
            ?: automation.rootInActiveWindow?.visibleEditables()?.singleOrNull()
            ?: error("No editable Practice search")
        assertTrue(search.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, query)
        }))
    }

    private fun setAtlasQuery(query: String) {
        openMapReference()
        // A restored query intentionally replaces the large country map with
        // its search results. The editable field remains the stable entry;
        // requiring an empty-map state makes these flows order-dependent.
        val label = await("Search countries, capitals or regions")
        val search = generateSequence(label) { it.parent }.firstOrNull { it.isVisibleToUser && it.isEditable }
            ?: automation.rootInActiveWindow?.visibleEditables()?.singleOrNull()
            ?: error("Atlas search label is visible but there is no unique editable search field")
        assertTrue(search.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, query)
        }))
    }

    private fun launched(check: () -> Unit) {
        val activity = instrumentation.startActivitySync(Intent(instrumentation.targetContext, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
        try { check() } finally { instrumentation.runOnMainSync { activity.finish() } }
    }

    private fun clickReady(label: String, excludeEditable: Boolean = false) {
        // A Compose transition can invalidate the first clickable node snapshot.
        // Reacquire the semantic button rather than substituting an unchecked screen tap.
        reveal(label)
        repeat(12) {
            val node = automation.rootInActiveWindow?.find(label, clickable = true, excludeEditable = excludeEditable)
            val target = generateSequence(node) { it.parent }.firstOrNull { it.isEnabled && it.isClickable }
            if (target?.refresh() == true && target.isVisibleToUser &&
                target.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return
            SystemClock.sleep(150)
        }
        error("Could not activate the current accessibility button: " + label)
    }

    private fun click(node: AccessibilityNodeInfo) {
        var target: AccessibilityNodeInfo? = node
        while (target != null && !target.isClickable) target = target.parent
        assertTrue("Expected a clickable target", target?.performAction(AccessibilityNodeInfo.ACTION_CLICK) == true)
    }

    private fun await(label: String, clickable: Boolean = false, excludeEditable: Boolean = false): AccessibilityNodeInfo {
        repeat(80) {
            automation.rootInActiveWindow?.find(label, clickable, excludeEditable)?.let { return it }
            SystemClock.sleep(250)
        }
        val visible = automation.rootInActiveWindow?.visibleLabels()?.distinct()?.take(35)?.joinToString(" | ")
        error("No visible accessibility target: $label (visible: $visible)")
    }

    private fun awaitLabelPrefix(prefix: String): String {
        repeat(75) {
            automation.rootInActiveWindow?.visibleLabels()?.firstOrNull { it.startsWith(prefix) }?.let { return it }
            SystemClock.sleep(200)
        }
        error("Expected a study step starting with " + prefix)
    }

    private fun AccessibilityNodeInfo.visibleLabels(): Sequence<String> = sequence {
        if (isVisibleToUser) listOfNotNull(text?.toString(), contentDescription?.toString()).forEach { yield(it) }
        for (index in 0 until childCount) getChild(index)?.let { yieldAll(it.visibleLabels()) }
    }

    private fun AccessibilityNodeInfo.visibleEditables(): Sequence<AccessibilityNodeInfo> = sequence {
        if (isVisibleToUser && isEditable) yield(this@visibleEditables)
        for (index in 0 until childCount) getChild(index)?.let { yieldAll(it.visibleEditables()) }
    }

    private fun AccessibilityNodeInfo.find(label: String, clickable: Boolean = false, excludeEditable: Boolean = false): AccessibilityNodeInfo? {
        val values = listOfNotNull(text?.toString(), contentDescription?.toString(), hintText?.toString())
        // In Compose, an editable field and its punctuated label may be separate
        // accessibility nodes. Match the full label before decoding merged text.
        val match = values.any { label == it || label in it.split("\n", ", ") }
        if (isVisibleToUser && match && (!excludeEditable || !isEditable) &&
            (!clickable || generateSequence(this) { it.parent }.any { it.isClickable })) return this
        for (index in 0 until childCount) getChild(index)?.find(label, clickable, excludeEditable)?.let { return it }
        return null
    }
}
