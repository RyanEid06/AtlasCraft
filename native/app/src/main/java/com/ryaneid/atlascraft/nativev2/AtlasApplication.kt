package com.ryaneid.atlascraft.nativev2

import android.app.Application
import androidx.room.Room
import com.ryaneid.atlascraft.nativev2.data.AtlasDatabase
import com.ryaneid.atlascraft.nativev2.data.CountryCatalog
import com.ryaneid.atlascraft.nativev2.data.LocalPreferences
import com.ryaneid.atlascraft.nativev2.data.MapCatalog

class AtlasApplication : Application() {
    val catalog by lazy { CountryCatalog(assets) }
    val maps by lazy { MapCatalog(assets) }
    val preferences by lazy { LocalPreferences(this) }
    val learning by lazy {
        Room.databaseBuilder(this, AtlasDatabase::class.java, "atlas-progress.db").build().learning()
    }
}
