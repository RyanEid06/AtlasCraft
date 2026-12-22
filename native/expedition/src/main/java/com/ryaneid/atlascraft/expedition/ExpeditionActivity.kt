package com.ryaneid.atlascraft.expedition

import android.os.Bundle
import android.provider.Settings
import androidx.activity.OnBackPressedCallback
import org.godotengine.godot.GodotActivity

/** Renderer only. The app process remains the sole owner of learning and saved games. */
class ExpeditionActivity : GodotActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        val requested = intent.getStringExtra("atlascraft.expedition.FEATURE")
        val site = intent.getStringExtra("atlascraft.expedition.SITE")?.takeIf { validSite.matches(it) }
        val feature = requested?.takeIf {
            it in supportedFeatures || (it == "regional" && site != null) ||
                isDetailedFieldRequest(it, site)
        }
        if (feature != null) {
            val arguments = mutableListOf("--main-pack", "res://expedition.pck", "--", "--expedition", feature,
                "--text-scale", resources.configuration.fontScale.coerceIn(.85f, 2f).toString())
            if ((feature == "regional" || feature == "summit-detail" || feature == "measured-grid") && site != null) arguments += listOf("--site", site)
            if (Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f) {
                arguments += "--reduced-motion"
            }
            if (BuildConfig.DEBUG) arguments += "--viewport-qa"
            intent.putExtra("command_line_params", arguments.toTypedArray())
        }
        super.onCreate(savedInstanceState)
        if (feature == null) {
            finish()
            return
        }
        // Android Back means leaving this single-scene activity. Sending it to
        // Godot's render thread drops the action before that thread is ready.
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (!isFinishing) finish()
            }
        })
    }

    override fun onGodotMainLoopStarted() {
        super.onGodotMainLoopStarted()
        runOnUiThread {
            if (isFinishing || isDestroyed) return@runOnUiThread
            // Reapply Godot's own non-edge-to-edge insets once the renderer has
            // configured the window. Its decor listener also maintains IME
            // insets and avoids applying system bars twice in nested views.
            getGodot()?.apply {
                enableEdgeToEdge(false, true)
                // Android's transparent bars expose this backdrop. Godot
                // also selects light system icons from its luminance.
                setWindowColor("#0E1A26")
            }
        }
    }

    private companion object {
        val validSite = Regex("^[-a-z0-9]{1,90}$")
        val supportedFeatures = setOf("range", "everest", "nile", "dubai", "hagia", "baalbek", "london",
            "paris", "antarctica", "kilauea", "rainier", "great-wall", "karakoram", "mont-blanc", "aconcagua-range", "columbia-icefield", "high-atlas", "southern-alps", "ellsworth", "drakensberg", "broad-peak", "aconcagua-peak", "kilimanjaro", "fujisan-peak", "mont-blanc-peak", "denali", "toubkal-peak", "aoraki-peak", "vinson-peak", "elbrus", "manaslu", "puncak-jaya", "kosciuszko", "rainier-peak", "mount-kenya", "mount-stanley")
    }
}
