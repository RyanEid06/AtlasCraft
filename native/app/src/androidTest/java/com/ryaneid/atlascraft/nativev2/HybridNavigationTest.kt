package com.ryaneid.atlascraft.nativev2

import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.SystemClock
import android.view.accessibility.AccessibilityNodeInfo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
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
        click(reveal("Countries"))
        await("Countries roadmap")
        click(reveal("Europe"))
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
            await("Site details", clickable = true)
            await("Baalbek", excludeEditable = true)
            assertNull(automation.rootInActiveWindow?.find("Explore in 3D"))
            assertNull(automation.rootInActiveWindow?.find("Explore regional terrain"))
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
    fun homeStartsNewCountryStudyInChosenSubregion() = launched {
        touch(revealByTouch("Learn countries"))
        await("Learn countries")
        // The QA profile is shared across cases and deliberately restores an
        // unfinished custom lesson. Exit that lesson before selecting a new one.
        automation.rootInActiveWindow?.find("Stop study round", clickable = true)?.let(::touch)
        touch(revealByTouch("Choose continent"))
        click(await("Europe", clickable = true))
        click(await("Choose subregion", clickable = true))
        click(await("Northern Europe", clickable = true))
        reveal("10 countries", clickable = false)
        val app = instrumentation.targetContext.applicationContext as AtlasApplication
        val northern = app.catalog.load().filter { it.continent == "Europe" && it.subregion == "Northern Europe" }
        val progress = com.ryaneid.atlascraft.nativev2.domain.StudiedFacts(kotlinx.coroutines.runBlocking {
            app.learning.introductions().first()
        })
        val unseen = northern.filter { "country.${it.code}.location" !in progress }
        val partial = unseen.size in 1 until northern.size
        val queue = if (partial) unseen else northern
        val action = when {
            partial -> "Study remaining"
            unseen.isEmpty() -> "Study this region again"
            else -> "Start study round"
        }
        touch(revealByTouch(action))
        await(queue.first().name)
        click(await("Skip", clickable = true))
        if (queue.size > 1) {
            await(queue[1].name)
            click(await("Stop study round", clickable = true))
        } else await(action, clickable = true)
        reveal("10 countries", clickable = false)
        click(reveal("Choose a country"))
        click(await("Denmark", clickable = true))
        await("Copenhagen")
        await("Mark studied", clickable = true)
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
        click(await("Featured places"))
        await("7 places")
        click(await("Byblos"))
        await("Byblos")
        await("Stone tower ruins at the entrance to Byblos port, photographed from the waterfront")
        assertNull(automation.rootInActiveWindow?.find("Explore regional terrain"))
    }

    @Test
    fun lebanonJeitaShowsAnOfflineCavePhotoWithoutGenericTerrain() = launched {
        setAtlasQuery("Lebanon")
        click(await("Lebanon", excludeEditable = true))
        click(await("Featured places"))
        click(await("Jeita Grotto", clickable = true))
        await("Illuminated limestone columns and flowstone inside Jeita Grotto")
        assertNull(automation.rootInActiveWindow?.find("Explore regional terrain"))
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
        if (automation.rootInActiveWindow?.find("Next peak") == null) {
            click(await("Mark studied", clickable = true))
        }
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
        click(await("Estimate peak elevation"))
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

    private fun verifyDeckRoom(room: String, subregion: String, revealAnswer: String, practice: String, mode: String) {
        click(await("Learn", clickable = true))
        click(await(room, clickable = true))
        click(await("Region: World", clickable = true))
        click(reveal("Asia"))
        click(await("Choose subregion", clickable = true))
        click(reveal(subregion))
        click(reveal(revealAnswer))
        click(reveal(practice))
        click(reveal(mode))
        await("Region: $subregion")
        assertNull(automation.rootInActiveWindow?.find("Find a river"))
    }

    @Test
    fun riverRoundOptionsFindRiversButNotMountains() = launched {
        click(await("Practice", clickable = true))
        click(reveal("Rivers"))
        click(reveal("Find a river"))
        assertNull(automation.rootInActiveWindow?.find("Mistake notebook"))
        click(reveal("Round options"))
        await("Hide round options", clickable = true)
        reveal("Search items to include")
        fun search(query: String) {
            val args = Bundle().apply {
                putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, query)
            }
            repeat(12) {
                val root = automation.rootInActiveWindow
                val label = root?.find("Search items to include")
                val input = generateSequence(label) { it.parent }.firstOrNull { it.isEditable }
                    ?: root?.visibleEditables()?.singleOrNull()
                if (input?.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args) == true) {
                    // Verify the query on a freshly resolved editable node:
                    // an accessibility label or merged hint is not its value.
                    repeat(5) {
                        SystemClock.sleep(160)
                        val updatedRoot = automation.rootInActiveWindow
                        val updatedLabel = updatedRoot?.find("Search items to include")
                        val updatedInput = generateSequence(updatedLabel) { it.parent }.firstOrNull { it.isEditable }
                            ?: updatedRoot?.visibleEditables()?.singleOrNull()
                        if (updatedInput?.text?.toString()?.contains(query) == true) return
                        if (updatedInput == null) {
                            updatedRoot?.firstScrollable()?.performAction(AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD)
                        }
                    }
                }
                // Results can recompose or scroll the original node out of view.
                // Resolve a fresh editable node rather than retaining a stale handle.
                if (input == null) {
                    root?.firstScrollable()?.performAction(AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD)
                }
                SystemClock.sleep(300)
            }
            error("Could not enter the river item query: $query")
        }
        // Check exclusion while the editable field is on screen; checking a
        // valid result first can scroll that field out of the virtual tree.
        search("Everest")
        assertNull(automation.rootInActiveWindow?.find("Mount Everest", excludeEditable = true))
        search("Nile")
        // Item results are below the field, and the initial scroll position
        // can put the result offscreen while its query field is visible.
        repeat(6) {
            val root = automation.rootInActiveWindow
            if (root?.find("Nile", excludeEditable = true) == null) {
                root?.firstScrollable()?.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD)
                SystemClock.sleep(350)
            }
        }
        await("Nile", excludeEditable = true)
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

    private fun revealByTouch(label: String): AccessibilityNodeInfo {
        repeat(8) {
            val root = automation.rootInActiveWindow
            root?.find(label, clickable = true)?.let { return it }
            val screen = android.graphics.Rect()
            root?.getBoundsInScreen(screen)
            if (!screen.isEmpty) {
                val x = screen.left + (screen.width() * 3 / 100).coerceAtLeast(4)
                val start = screen.top + screen.height() * 78 / 100
                val end = screen.top + screen.height() * 47 / 100
                executeInput("swipe $x $start $x $end 350")
            }
            SystemClock.sleep(400)
        }
        return await(label, clickable = true)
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
        if (automation.rootInActiveWindow?.find("Search practice") == null) click(reveal("Round tools"))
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
