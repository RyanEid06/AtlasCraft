package com.ryaneid.atlascraft.nativev2

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.ryaneid.atlascraft.nativev2.ui.AtlasScreen
import com.ryaneid.atlascraft.nativev2.ui.AtlasViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val factory = viewModelFactory { initializer { AtlasViewModel(application as AtlasApplication) } }
        setContent { AtlasScreen(viewModel(factory = factory)) }
    }
}
