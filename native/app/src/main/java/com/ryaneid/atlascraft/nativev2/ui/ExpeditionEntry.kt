package com.ryaneid.atlascraft.nativev2.ui

import android.app.Activity
import android.app.ActivityManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.SystemClock
import android.util.Log
import android.widget.Toast
import com.ryaneid.atlascraft.nativev2.domain.GeographyFeature
import java.io.IOException
import java.io.InputStream

private const val expeditionActivity = "com.ryaneid.atlascraft.expedition.ExpeditionActivity"
private const val expeditionFeature = "atlascraft.expedition.FEATURE"
private const val expeditionSite = "atlascraft.expedition.SITE"
private const val expeditionPack = "expedition.pck"
private val expeditionUi by lazy { Handler(Looper.getMainLooper()) }
private val expeditionLaunchGate by lazy {
    RendererLaunchGate(SystemClock::elapsedRealtime) { delay, action ->
        expeditionUi.postDelayed(Runnable(action), delay)
    }
}

// Mirrors the private renderer Activity contract. Do not repair or rewrite stable IDs.
private val regionalSiteIdPattern = Regex("[-a-z0-9]{1,90}")

internal fun isValidRegionalSiteId(siteId: String): Boolean = regionalSiteIdPattern.matches(siteId)

internal enum class ExpeditionDestination(val key: String, val localFieldOnly: Boolean = false) {
    HimalayanRange("range"), Everest("everest"), Nile("nile"), Dubai("dubai"),
    HagiaSophia("hagia"), Baalbek("baalbek"), ElizabethTower("london"), EiffelTower("paris"), Antarctica("antarctica"),
    Kilauea("kilauea"), Rainier("rainier"), GreatWall("great-wall"), Karakoram("karakoram"), MontBlanc("mont-blanc"), AconcaguaRange("aconcagua-range"), ColumbiaIcefield("columbia-icefield"), HighAtlas("high-atlas"), SouthernAlps("southern-alps"), Ellsworth("ellsworth"), Drakensberg("drakensberg"), BroadPeak("broad-peak", true), AconcaguaPeak("aconcagua-peak", true), Kilimanjaro("kilimanjaro", true), FujisanPeak("fujisan-peak", true), MontBlancPeak("mont-blanc-peak", true), Denali("denali", true), ToubkalPeak("toubkal-peak", true), AorakiPeak("aoraki-peak", true), VinsonPeak("vinson-peak", true), Elbrus("elbrus", true), Manaslu("manaslu", true), PuncakJaya("puncak-jaya", true), Kosciuszko("kosciuszko", true), RainierPeak("rainier-peak", true), MountKenya("mount-kenya", true), MountStanley("mount-stanley", true),
}

internal fun geographicExpedition(id: String): ExpeditionDestination? = when (id) {
    "heritage-294" -> ExpeditionDestination.Baalbek
    "wonder-great-wall", "heritage-438" -> ExpeditionDestination.GreatWall
    "mountain-ranges-1159104307" -> ExpeditionDestination.HimalayanRange
    "mountain-ranges-1159104185" -> ExpeditionDestination.Karakoram
    "mountain-ranges-1159104297" -> ExpeditionDestination.MontBlanc
    "mountain-ranges-1159104309" -> ExpeditionDestination.AconcaguaRange
    "mountain-ranges-1159104311" -> ExpeditionDestination.ColumbiaIcefield
    "mountain-ranges-1159103879" -> ExpeditionDestination.HighAtlas
    "mountain-ranges-1159104623" -> ExpeditionDestination.SouthernAlps
    "mountain-ranges-1159104437" -> ExpeditionDestination.Ellsworth
    "mountain-ranges-1159103881" -> ExpeditionDestination.Drakensberg
    "mountain-peaks-broad-peak" -> ExpeditionDestination.BroadPeak
    "mountain-peaks-1159108719" -> ExpeditionDestination.AconcaguaPeak
    "mountain-peaks-1159105301" -> ExpeditionDestination.Kilimanjaro
    "mountain-peaks-1159105623" -> ExpeditionDestination.FujisanPeak
    "mountain-peaks-1159105949" -> ExpeditionDestination.MontBlancPeak
    "mountain-peaks-1159106297" -> ExpeditionDestination.Denali
    "mountain-peaks-1159105269" -> ExpeditionDestination.ToubkalPeak
    "mountain-peaks-1159107729" -> ExpeditionDestination.AorakiPeak
    "mountain-peaks-1159105413" -> ExpeditionDestination.VinsonPeak
    "mountain-peaks-1159105953" -> ExpeditionDestination.Elbrus
    "mountain-peaks-manaslu" -> ExpeditionDestination.Manaslu
    "mountain-peaks-1159107539" -> ExpeditionDestination.PuncakJaya
    "mountain-peaks-1159106753" -> ExpeditionDestination.Kosciuszko
    "mountain-peaks-1159105715" -> ExpeditionDestination.Everest
    "rivers-c703ffe1ee35" -> ExpeditionDestination.Nile
    "cities-1159151497" -> ExpeditionDestination.Dubai
    "volcano-332010" -> ExpeditionDestination.Kilauea
    "mountain-peaks-1159105299" -> ExpeditionDestination.MountStanley
    "mountain-peaks-1159105297" -> ExpeditionDestination.MountKenya
    "mountain-peaks-1159106339" -> ExpeditionDestination.RainierPeak
    "volcano-321030" -> ExpeditionDestination.Rainier
    "polar-regions-1159320335" -> ExpeditionDestination.Antarctica
    else -> id.removePrefix("place-").takeIf { id.startsWith("place-") }
        ?.let { key -> ExpeditionDestination.entries.firstOrNull { it.key == key } }
}

internal fun Context.expeditionAction(destination: ExpeditionDestination?): (() -> Unit)? =
    destination?.let { expeditionAction(it.key) }

/** Stable catalog IDs independently checked against the bundled elevation meshes. */
internal val detailedSummitIds = setOf(
    "mountain-peaks-1159105729", "mountain-peaks-1159105823", "mountain-peaks-lhotse",
    "mountain-peaks-makalu", "mountain-peaks-cho-oyu", "mountain-peaks-1159105705",
    "mountain-peaks-1159105791", "mountain-peaks-gasherbrum-i", "mountain-peaks-gasherbrum-ii",
    "mountain-peaks-annapurna-i", "mountain-peaks-shishapangma",
)

internal fun Context.summitDetailAction(siteId: String): (() -> Unit)? =
    siteId.takeIf(detailedSummitIds::contains)?.let { expeditionAction("summit-detail", it) }

internal fun GeographyFeature?.hasMeasuredGridField(): Boolean =
    this != null && isValidRegionalSiteId(id) && fieldSection?.measuredGrid == true &&
        ((category == "Mountain peaks" && id.startsWith("mountain-peaks-")) ||
            (category == "Mountain ranges" && id.startsWith("mountain-ranges-")))

internal fun Context.measuredGridAction(feature: GeographyFeature?): (() -> Unit)? =
    feature?.takeIf { it.hasMeasuredGridField() }?.let { expeditionAction("measured-grid", it.id) }

internal fun Context.regionalReliefAction(siteId: String): (() -> Unit)? =
    siteId.takeIf(::isValidRegionalSiteId)?.let { expeditionAction("regional", it) }

private fun Context.expeditionAction(key: String, siteId: String? = null): (() -> Unit)? {
    val intent = Intent().setClassName(packageName, expeditionActivity)
        .putExtra(expeditionFeature, key)
        .apply { if (siteId != null) putExtra(expeditionSite, siteId) }
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    // An explicit Intent echoes its class without checking whether Android can launch it.
    if (packageManager.resolveActivity(intent, 0)?.activityInfo?.packageName != packageName) return null
    return launch@{
        if (!hasExpeditionPackHeader { assets.open(expeditionPack) }) {
            showExpeditionFallback("pack_unavailable")
            return@launch
        }
        val host = expeditionHost()
        val request = {
            expeditionLaunchGate.request(
                hostVisible = { host == null || (!host.isFinishing && !host.isDestroyed && host.hasWindowFocus()) },
                rendererAlive = { expeditionProcessIsAlive() },
                launch = {
                    // The optional renderer may disappear after resolveActivity succeeds.
                    try {
                        startActivity(intent)
                    } catch (_: ActivityNotFoundException) {
                        showExpeditionFallback("activity_missing")
                    } catch (_: SecurityException) {
                        showExpeditionFallback("activity_denied")
                    }
                },
                onTimeout = { showExpeditionFallback("renderer_busy") },
            )
        }
        if (Looper.myLooper() == Looper.getMainLooper()) request() else expeditionUi.post(Runnable(request))
    }
}

private fun Context.expeditionHost(): Activity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        val base = current.baseContext
        if (base == null || base === current) break
        current = base
    }
    return current as? Activity
}

private fun Context.expeditionProcessIsAlive(): Boolean {
    val rendererName = "$packageName:expedition"
    return getSystemService(ActivityManager::class.java)?.runningAppProcesses.orEmpty().any {
        it.uid == Process.myUid() && it.processName == rendererName
    }
}

// A cheap launch-time preflight for an absent, inaccessible, or wrong-format pack;
// this does not validate the pack contents or imply the scene has rendered.
internal fun hasExpeditionPackHeader(open: () -> InputStream): Boolean = try {
    open().use { stream -> "GDPC".all { stream.read() == it.code } }
} catch (_: IOException) {
    false
}

private fun Context.showExpeditionFallback(reason: String) {
    Log.w("AtlasExpedition", "Launch unavailable: $reason")
    Toast.makeText(this, "3D couldn't open. You can still explore this place in the offline Atlas.",
        Toast.LENGTH_LONG).show()
}
