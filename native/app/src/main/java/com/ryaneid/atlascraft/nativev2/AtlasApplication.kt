package com.ryaneid.atlascraft.nativev2

import android.app.Application
import androidx.room.Room
import com.ryaneid.atlascraft.nativev2.data.AtlasDatabase
import com.ryaneid.atlascraft.nativev2.data.DailyMigration
import com.ryaneid.atlascraft.nativev2.data.CountryCatalog
import com.ryaneid.atlascraft.nativev2.data.LocalPreferences
import com.ryaneid.atlascraft.nativev2.data.MapCatalog
import com.ryaneid.atlascraft.nativev2.data.GeographyCatalog
import com.ryaneid.atlascraft.nativev2.data.PracticeMigration
import com.ryaneid.atlascraft.nativev2.data.ReviewMigration

class AtlasApplication : Application() {
    val catalog by lazy { CountryCatalog(assets) }
    val maps by lazy { MapCatalog(assets) }
    val geography by lazy { GeographyCatalog(assets) }
    val preferences by lazy { LocalPreferences(this) }
    private val database by lazy {
        Room.databaseBuilder(this, AtlasDatabase::class.java, "atlas-progress.db")
            .addMigrations(PracticeMigration, ReviewMigration, DailyMigration).build()
    }
    val learning get() = database.learning()
    val practice get() = database.practice()
}
