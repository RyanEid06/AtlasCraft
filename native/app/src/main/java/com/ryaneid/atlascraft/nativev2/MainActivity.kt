package com.ryaneid.atlascraft.nativev2

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.ryaneid.atlascraft.nativev2.ui.AtlasScreen
import com.ryaneid.atlascraft.nativev2.ui.AtlasViewModel
import com.ryaneid.atlascraft.nativev2.ui.PracticeViewModel
import com.ryaneid.atlascraft.nativev2.widget.WidgetRoute

class MainActivity : ComponentActivity() {
    private var launchTarget: WidgetRoute? by mutableStateOf(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) openWidgetDestination(intent)
        else launchTarget = WidgetRoute.entries.firstOrNull { it.name == savedInstanceState.getString(pendingWidgetRoute) }
        val factory = viewModelFactory {
            initializer { AtlasViewModel(application as AtlasApplication) }
            initializer { PracticeViewModel(application as AtlasApplication) }
        }
        setContent { AtlasScreen(viewModel(factory = factory), viewModel(factory = factory), launchTarget) { launchTarget = null } }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        launchTarget?.let { outState.putString(pendingWidgetRoute, it.name) }
        super.onSaveInstanceState(outState)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        openWidgetDestination(intent)
    }

    private fun openWidgetDestination(intent: Intent?) {
        val uri = intent?.data ?: return
        if (intent.action != Intent.ACTION_VIEW || uri.scheme != "atlascraft" || uri.host != "widget") return
        launchTarget = WidgetRoute.entries.firstOrNull { it.path == uri.pathSegments.singleOrNull() }
    }

    private companion object {
        const val pendingWidgetRoute = "atlas.pendingWidgetRoute"
    }
}
