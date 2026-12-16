package com.ryaneid.atlascraft.nativev2

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.SystemClock
import android.view.accessibility.AccessibilityNodeInfo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.ryaneid.atlascraft.nativev2.widget.AtlasWidgetReceiver
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Manual emulator-only preparation for verify-launcher-widget.py; never pins in CI or the real app. */
@RunWith(AndroidJUnit4::class)
class WidgetLauncherPinTest {
    @Test fun pinStagingWidgetToRealLauncher() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        assumeTrue("Only the disposable staging package may request a launcher pin",
            context.packageName.endsWith(".releaseqa"))
        val manager = AppWidgetManager.getInstance(context)
        val receiver = ComponentName(context, AtlasWidgetReceiver::class.java)
        if (manager.getAppWidgetIds(receiver).isNotEmpty()) return
        assertTrue("Launcher does not support app-widget pin requests", manager.isRequestPinAppWidgetSupported)

        val intent = Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val activity = instrumentation.startActivitySync(intent)
        val automation = instrumentation.uiAutomation
        try {
            var requested = false
            instrumentation.runOnMainSync {
                requested = manager.requestPinAppWidget(receiver, null, null)
            }
            assertTrue("Launcher refused the staging pin request", requested)
            val actions = setOf("add", "add automatically", "add widget", "add to home screen")
            var tapped = false
            val deadline = SystemClock.uptimeMillis() + 22_000
            while (SystemClock.uptimeMillis() < deadline && manager.getAppWidgetIds(receiver).isEmpty()) {
                if (!tapped) {
                    val root = automation.rootInActiveWindow
                    val action = root?.findAdd(actions)
                    if (action != null) tapped = action.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                }
                SystemClock.sleep(220)
            }
            assertTrue("No widget bound. Launcher confirmation UI: " +
                automation.rootInActiveWindow?.visibleLabels().orEmpty(),
                manager.getAppWidgetIds(receiver).isNotEmpty())
        } finally {
            instrumentation.runOnMainSync { activity.finish() }
        }
    }

    private fun AccessibilityNodeInfo.findAdd(labels: Set<String>): AccessibilityNodeInfo? {
        if (isVisibleToUser && packageName != "com.ryaneid.atlascraft.nativev2.releaseqa" &&
            text?.toString()?.trim()?.lowercase() in labels
        ) {
            var current: AccessibilityNodeInfo? = this
            while (current != null && !current.isClickable) current = current.parent
            if (current != null) return current
        }
        for (i in 0 until childCount) getChild(i)?.findAdd(labels)?.let { return it }
        return null
    }

    private fun AccessibilityNodeInfo.visibleLabels(): List<String> = buildList {
        if (isVisibleToUser) text?.toString()?.takeIf(String::isNotBlank)?.let(::add)
        for (i in 0 until childCount) getChild(i)?.visibleLabels()?.let(::addAll)
    }
}
