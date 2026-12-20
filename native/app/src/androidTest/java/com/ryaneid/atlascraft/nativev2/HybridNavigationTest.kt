package com.ryaneid.atlascraft.nativev2

import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.SystemClock
import android.view.accessibility.AccessibilityNodeInfo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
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
        click(await("Home", clickable = true))
        await("AtlasCraft")
        click(await("Atlas", clickable = true))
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
    fun learningTrackShowsTheRecommendedLevelBeforeAnyScroll() = launched {
        // An unfinished round takes precedence on Home; the same track remains
        // reachable from Progress without changing or clearing the test user's data.
        val home = automation.rootInActiveWindow
        val continueLearning = home?.find("Start learning", clickable = true)
            ?: home?.find("Continue learning", clickable = true)
        if (continueLearning != null) {
            click(continueLearning)
        } else {
            click(await("Progress", clickable = true))
            click(await("Learning paths", clickable = true))
        }
        await("Learning track: World")
        val root = automation.rootInActiveWindow
        assertTrue("One recommended level is visible in the track summary before browsing the levels",
            (1..4).count { root?.find("Continue level ${it}") != null } == 1)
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
            await("Back to Geography")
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

    private fun enterPracticeSearch(query: String) {
        val label = await("Search practice")
        val search = generateSequence(label) { it.parent }.firstOrNull { it.isVisibleToUser && it.isEditable }
            ?: automation.rootInActiveWindow?.visibleEditables()?.singleOrNull()
            ?: error("No editable Practice search")
        assertTrue(search.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, query)
        }))
    }

    private fun setAtlasQuery(query: String) {
        click(await("Atlas"))
        await("World country map")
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
        error("No visible accessibility target: " + label)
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
