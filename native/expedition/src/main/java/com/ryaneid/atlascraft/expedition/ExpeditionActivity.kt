package com.ryaneid.atlascraft.expedition

import android.os.Bundle
import android.provider.Settings
import org.godotengine.godot.GodotActivity

/** Renderer only. The app process remains the sole owner of learning and saved games. */
class ExpeditionActivity : GodotActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        val requested = intent.getStringExtra("atlascraft.expedition.FEATURE")
        val site = intent.getStringExtra("atlascraft.expedition.SITE")?.takeIf { validSite.matches(it) }
        val feature = requested?.takeIf { it in supportedFeatures || it == "regional" && site != null }
        if (feature != null) {
            val arguments = mutableListOf("--main-pack", "res://expedition.pck", "--", "--expedition", feature,
                "--text-scale", resources.configuration.fontScale.coerceIn(.85f, 2f).toString())
            if (feature == "regional" && site != null) arguments += listOf("--site", site)
            if (Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f) {
                arguments += "--reduced-motion"
            }
            intent.putExtra("command_line_params", arguments.toTypedArray())
        }
        super.onCreate(savedInstanceState)
        if (feature == null) finish()
    }

    private companion object {
        val validSite = Regex("^[-a-z0-9]{1,90}$")
        val supportedFeatures = setOf("range", "everest", "nile", "dubai", "hagia", "baalbek", "london",
            "paris", "antarctica", "kilauea", "rainier")
    }
}
