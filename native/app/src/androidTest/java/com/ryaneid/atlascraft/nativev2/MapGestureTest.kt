package com.ryaneid.atlascraft.nativev2

import android.app.UiAutomation
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Rect
import android.os.SystemClock
import android.os.Bundle
import org.junit.Assert.assertNull
import android.view.InputDevice
import android.view.MotionEvent
import android.view.accessibility.AccessibilityNodeInfo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlin.math.abs
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MapGestureTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val automation get() = instrumentation.uiAutomation

    @Test
    fun aPinchAndDragMoveTheCanvasAndFitRestoresIt() {
        val intent = Intent(instrumentation.targetContext, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        val activity = instrumentation.startActivitySync(intent)
        try {
            openMapReference()
            awaitNode("Atlas map. Use the linked list to select a feature.")
            // Exercise the same renderer in its non-scrolling, fully visible map viewport.
            click(awaitNode("Full screen"))
            awaitNode("Exit full screen")
            // During navigation both the clipped directory map and the full-screen map
            // can expose the same description. Wait for the actual gesture viewport.
            val minHeight = instrumentation.targetContext.resources.displayMetrics.heightPixels * 0.45f
            val map = awaitNode("Atlas map. Use the linked list to select a feature.") { node ->
                Rect().also(node::getBoundsInScreen).height() >= minHeight
            }
            val frame = Rect().also(map::getBoundsInScreen)
            val original = sample(frame)
            val centerX = frame.exactCenterX()
            val centerY = frame.exactCenterY()
            val half = frame.width() * 0.08f
            val left = centerX - half
            val right = centerX + half
            val down = SystemClock.uptimeMillis()

            send(down, MotionEvent.ACTION_DOWN, centerY, left)
            send(down, MotionEvent.ACTION_POINTER_DOWN or (1 shl MotionEvent.ACTION_POINTER_INDEX_SHIFT), centerY, left, right)
            for (step in 1..5) {
                val distance = half + step * half / 4f
                send(down, MotionEvent.ACTION_MOVE, centerY, centerX - distance, centerX + distance)
            }
            send(down, MotionEvent.ACTION_POINTER_UP or (1 shl MotionEvent.ACTION_POINTER_INDEX_SHIFT),
                centerY, centerX - half * 2.25f, centerX + half * 2.25f)
            send(down, MotionEvent.ACTION_UP, centerY, centerX - half * 2.25f)
            assertTrue("Pinch did not change the map pixels", difference(original, sample(frame)) > 30)
            awaitNode("Tap a country, or zoom in to find places.")

            val beforeDrag = sample(frame)
            val drag = SystemClock.uptimeMillis()
            send(drag, MotionEvent.ACTION_DOWN, centerY, centerX)
            for (step in 1..5) send(drag, MotionEvent.ACTION_MOVE, centerY, centerX + half * step / 3)
            send(drag, MotionEvent.ACTION_UP, centerY, centerX + half * 5 / 3)
            assertTrue("Drag did not change the map pixels", difference(beforeDrag, sample(frame)) > 30)
            awaitNode("Tap a country, or zoom in to find places.")

            click(awaitNode("Fit map to region"))
            var changed = difference(original, sample(frame))
            var waits = 0
            while (changed >= 8 && waits++ < 8) changed = difference(original, sample(frame))
            assertTrue("Fit did not restore the original map: $changed sampled pixels differ", changed < 8)
        } finally {
            instrumentation.runOnMainSync { activity.finish() }
        }
    }

    @Test
    fun riverDirectoryShowsLinkedMapBeforeOpeningAnIndividualCourse() {
        val intent = Intent(instrumentation.targetContext, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        val activity = instrumentation.startActivitySync(intent)
        try {
            openMapReference()
            click(awaitNode("Rivers"))
            val label = "River map. Use the linked list to select a river."
            awaitNode(label)
            var maxBlue = 0
            val deadline = SystemClock.uptimeMillis() + 3000
            // A composed semantics node can precede its first presented frame.
            // Poll the same pixel assertion without accepting a blank map.
            do {
                val node = automation.rootInActiveWindow?.find(label)
                val picture = if (node == null) null else automation.takeScreenshot()
                if (node != null && picture != null) {
                    val bounds = Rect().also(node::getBoundsInScreen)
                    try {
                        var blue = 0
                        for (y in bounds.top.coerceAtLeast(0) until bounds.bottom.coerceAtMost(picture.height) step 2) {
                            for (x in bounds.left.coerceAtLeast(0) until bounds.right.coerceAtMost(picture.width) step 2) {
                                val pixel = picture.getPixel(x, y)
                                val red = (pixel shr 16) and 255
                                val green = (pixel shr 8) and 255
                                val b = pixel and 255
                                if (red < 35 && green in 68..120 && b in 115..180 && b - green >= 35) blue++
                            }
                        }
                        maxBlue = maxOf(maxBlue, blue)
                    } finally { picture.recycle() }
                }
                if (maxBlue <= 20) SystemClock.sleep(120)
            } while (maxBlue <= 20 && SystemClock.uptimeMillis() < deadline)
            assertTrue("River course blue was not drawn on the map ($maxBlue pixels in 3 seconds)", maxBlue > 20)
        } finally {
            instrumentation.runOnMainSync { activity.finish() }
        }
    }

    @Test
    fun atlasSearchShowsTheResultInsteadOfLeavingItBelowTheMap() {
        val intent = Intent(instrumentation.targetContext, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        val activity = instrumentation.startActivitySync(intent)
        try {
            openMapReference()
            awaitNode("Atlas map. Use the linked list to select a feature.")
            enterSearch("Search countries, capitals or regions", "Lebanon")
            awaitNode("1 country")
            assertNull(automation.rootInActiveWindow?.find("Atlas map. Use the linked list to select a feature."))
            assertNull(automation.rootInActiveWindow?.find("World country map"))
            click(awaitNode("Lebanon", excludeEditable = true))
            awaitNode("Beirut", excludeEditable = true)
        } finally {
            instrumentation.runOnMainSync { activity.finish() }
        }
    }

    @Test
    fun himalayasSearchOpensTheFocusedTerrainMap() {
        val intent = Intent(instrumentation.targetContext, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        val activity = instrumentation.startActivitySync(intent)
        try {
            openMapReference()
            click(awaitNode("Mountain ranges"))
            enterSearch("Search geographic features", "Himalayas")
            awaitNode("1 feature")
            click(awaitNode("Himalayas", excludeEditable = true))
            val node = awaitNode("Focused terrain map")
            val frame = Rect().also(node::getBoundsInScreen)
            val displayHeight = instrumentation.targetContext.resources.displayMetrics.heightPixels
            assertTrue("Focused mountains map should use at least 45% of the viewport", frame.height() > displayHeight * 0.45f)
            assertNull(automation.rootInActiveWindow?.find("Zoom in"))
            assertNull(automation.rootInActiveWindow?.find("Zoom out"))
            assertNull(automation.rootInActiveWindow?.find("Fit map to region"))
            assertNull(automation.rootInActiveWindow?.find("Pacific projection"))
            assertNull(automation.rootInActiveWindow?.find("Practice this item"))
            click(awaitNode("Facts"))
            awaitNode("Key facts")
            click(awaitNode("Map"))
            awaitNode("Focused terrain map")
            assertNull(automation.rootInActiveWindow?.find("Pacific projection"))
            assertNull(automation.rootInActiveWindow?.find("Practice this item"))
        } finally {
            instrumentation.runOnMainSync { activity.finish() }
        }
    }

    @Test
    fun countryProfileUsesTheMapFirstStudyActions() {
        val intent = Intent(instrumentation.targetContext, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        val activity = instrumentation.startActivitySync(intent)
        try {
            openMapReference()
            enterSearch("Search countries, capitals or regions", "Lebanon")
            awaitNode("1 country")
            click(awaitNode("Lebanon", excludeEditable = true))
            awaitNode("Beirut", excludeEditable = true)
            val map = Rect().also(awaitNode("World country map")::getBoundsInScreen)
            assertTrue("Country name remains a screen reader heading", awaitNode("Lebanon", excludeEditable = true).isHeading)
            val explore = Rect().also(awaitNode("Explore places")::getBoundsInScreen)
            val facts = Rect().also(awaitNode("Facts")::getBoundsInScreen)
            assertTrue("Country actions belong below the map", minOf(explore.top, facts.top) >= map.bottom)
            assertTrue("Facts stays on the right", facts.centerX() > explore.centerX())
            assertNull(automation.rootInActiveWindow?.find("Zoom in"))
            assertNull(automation.rootInActiveWindow?.find("Fit map to region"))
            click(awaitNode("Facts"))
            awaitNode("Key facts")
            awaitNode("World Bank \u2197")
            val mapReturn = generateSequence(awaitNode("Map")) { it.parent }.first { it.isClickable }
            val mapReturnBounds = Rect().also(mapReturn::getBoundsInScreen)
            val density = instrumentation.targetContext.resources.displayMetrics.density
            assertTrue("The full Facts return target stays above the tab bar", mapReturnBounds.height() >= 47 * density)
            click(mapReturn)
            click(awaitNode("Explore places"))
            awaitNode("7 places")
        } finally {
            instrumentation.runOnMainSync { activity.finish() }
        }
    }

    private fun openMapReference() {
        click(awaitNode("Preferences"))
        click(awaitNode("Map reference"))
        // A map-gesture test needs the blank directory view. The app preserves
        // prior searches legitimately, so explicitly clear this test's query.
        awaitNode("Search countries, capitals or regions")
        automation.rootInActiveWindow?.find("Clear")?.let(::click)
    }

    private fun enterSearch(label: String, query: String) {
        val node = awaitNode(label)
        var field: AccessibilityNodeInfo? = node
        while (field != null && !field.isEditable) field = field.parent
        if (field == null) field = automation.rootInActiveWindow?.firstEditable()
        val args = Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, query)
        }
        assertTrue("Search field did not accept $query", field?.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args) == true)
    }

    private fun AccessibilityNodeInfo.firstEditable(): AccessibilityNodeInfo? {
        if (isEditable) return this
        for (index in 0 until childCount) getChild(index)?.firstEditable()?.let { return it }
        return null
    }

    private fun click(node: AccessibilityNodeInfo) {
        var target: AccessibilityNodeInfo? = node
        while (target != null && !target.isClickable) target = target.parent
        check(target?.performAction(AccessibilityNodeInfo.ACTION_CLICK) == true)
    }

    private fun awaitNode(
        label: String,
        excludeEditable: Boolean = false,
        accepts: (AccessibilityNodeInfo) -> Boolean = { true },
    ): AccessibilityNodeInfo {
        repeat(80) {
            val node = automation.rootInActiveWindow?.find(label, excludeEditable, accepts)
            if (node != null) return node
            SystemClock.sleep(250)
        }
        val visible = mutableListOf<String>()
        fun visit(node: AccessibilityNodeInfo) {
            node.text?.toString()?.takeIf { it.isNotBlank() }?.let(visible::add)
            node.contentDescription?.toString()?.takeIf { it.isNotBlank() }?.let(visible::add)
            for (index in 0 until node.childCount) node.getChild(index)?.let(::visit)
        }
        automation.rootInActiveWindow?.let(::visit)
        error("Map UI did not show $label. Visible: ${visible.take(24)}")
    }

    private fun AccessibilityNodeInfo.find(
        label: String,
        excludeEditable: Boolean = false,
        accepts: (AccessibilityNodeInfo) -> Boolean = { true },
    ): AccessibilityNodeInfo? {
        if (isVisibleToUser && (!excludeEditable || !isEditable) &&
            (text?.toString() == label || contentDescription?.toString() == label) && accepts(this)
        ) return this
        for (index in 0 until childCount) {
            getChild(index)?.find(label, excludeEditable, accepts)?.let { return it }
        }
        return null
    }

    private fun sample(frame: Rect): IntArray {
        instrumentation.waitForIdleSync()
        SystemClock.sleep(350)
        val screenshot = automation.takeScreenshot().copy(Bitmap.Config.ARGB_8888, false)
        try {
            return IntArray(1200) { i ->
                // Sample rendered geography, not the buttons' click/ripple pixels.
                val x = frame.left + (i % 40 + 8) * frame.width() / 60
                val y = frame.top + (i / 40 + 8) * frame.height() / 43
                screenshot.getPixel(x, y)
            }
        } finally {
            screenshot.recycle()
        }
    }

    private fun difference(before: IntArray, after: IntArray): Int = before.indices.count { i ->
        val a = before[i]
        val b = after[i]
        abs((a and 0xff) - (b and 0xff)) + abs(((a shr 8) and 0xff) - ((b shr 8) and 0xff)) +
            abs(((a shr 16) and 0xff) - ((b shr 16) and 0xff)) > 35
    }

    private fun send(down: Long, action: Int, y: Float, vararg x: Float) {
        val properties = Array(x.size) { index ->
            MotionEvent.PointerProperties().apply { id = index; toolType = MotionEvent.TOOL_TYPE_FINGER }
        }
        val coords = Array(x.size) { index ->
            MotionEvent.PointerCoords().apply { this.x = x[index]; this.y = y; pressure = 1f; size = 0.12f }
        }
        val event = MotionEvent.obtain(down, SystemClock.uptimeMillis(), action, x.size, properties, coords,
            0, 0, 1f, 1f, 0, 0, InputDevice.SOURCE_TOUCHSCREEN, 0)
        try {
            assertTrue(automation.injectInputEvent(event, true))
        } finally {
            event.recycle()
        }
        SystemClock.sleep(24)
    }
}
