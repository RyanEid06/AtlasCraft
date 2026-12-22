package com.ryaneid.atlascraft.nativev2.ui.rooms.countries

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ryaneid.atlascraft.nativev2.R
import com.ryaneid.atlascraft.nativev2.ui.rooms.RoomColors
import com.ryaneid.atlascraft.nativev2.ui.rooms.RoomPalette
import com.ryaneid.atlascraft.nativev2.ui.rooms.ThemedRoom
import com.ryaneid.atlascraft.nativev2.ui.rooms.tone
import com.ryaneid.atlascraft.nativev2.domain.PracticeMode
import com.ryaneid.atlascraft.nativev2.domain.ordinaryModes
import com.ryaneid.atlascraft.nativev2.ui.HybridPracticeSubject
import com.ryaneid.atlascraft.nativev2.ui.hybridPracticeSubject
import com.ryaneid.atlascraft.nativev2.ui.rooms.RoomBanner
import com.ryaneid.atlascraft.nativev2.ui.rooms.RoomRow
import com.ryaneid.atlascraft.nativev2.ui.rooms.PracticeRoomSpec

internal const val COUNTRY_PRACTICE = "practice/countries"
internal const val COUNTRY_SETUP = "practice/countries/setup"

internal val countryPracticeModes by lazy {
    ordinaryModes.filter { hybridPracticeSubject(it) == HybridPracticeSubject.COUNTRIES }
}

internal val countryRoomSpec by lazy {
    PracticeRoomSpec(
        "countries", "Practice countries", "Country modes", "Maps, borders and outlines",
        countryPracticeModes, R.drawable.art_country_room, { content -> CountryRoomSurface(content) },
        compactScope = true,
    )
}

private val palette = RoomPalette(
    dark = RoomColors(
        primary = tone(0xFFB7C9F8, 0xFF172C54),
        primaryContainer = tone(0xFF253A60, 0xFFE6EDFF),
        secondary = tone(0xFFF2C890, 0xFF3C2B12),
        secondaryContainer = tone(0xFF4F3A25, 0xFFFFEDD4),
        background = tone(0xFF141B29, 0xFFE7EDF7),
        surface = tone(0xFF202A3D, 0xFFE7EDF7),
        surfaceVariant = tone(0xFF2F3B51, 0xFFCED8E9),
        outline = 0xFF97ABCE, outlineVariant = 0xFF526585,
    ),
    light = RoomColors(
        primary = tone(0xFF284674, 0xFFFFFFFF),
        primaryContainer = tone(0xFFDEE8FC, 0xFF1A2F52),
        secondary = tone(0xFF775223, 0xFFFFFFFF),
        secondaryContainer = tone(0xFFF5E6CC, 0xFF42301B),
        background = tone(0xFFF5F7FC, 0xFF202C40),
        surface = tone(0xFFFCFDFF, 0xFF202C40),
        surfaceVariant = tone(0xFFE5EBF6, 0xFF3E4B61),
        outline = 0xFF637797, outlineVariant = 0xFF98ABC9,
    ),
)

@Composable
internal fun CountryRoomSurface(content: @Composable () -> Unit) = ThemedRoom(palette, content)

@Composable
internal fun CountryBanner(title: String, subtitle: String) =
    RoomBanner(R.drawable.art_country_room, title, subtitle)

@Composable
internal fun CountryPracticeRoom(openMode: (PracticeMode) -> Unit, openLearning: () -> Unit) {
    CountryRoomSurface {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            CountryBanner("Practice countries", "Maps, borders and outlines")
            val firstRound = PracticeMode.FIND_COUNTRY
            RoomRow(firstRound.title) { openMode(firstRound) }
            var more by rememberSaveable { mutableStateOf(false) }
            OutlinedButton(onClick = { more = !more }, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(if (more) "Fewer modes" else "More country modes")
            }
            if (more) countryPracticeModes.filterNot { it == firstRound }.forEach { mode ->
                RoomRow(mode.title) { openMode(mode) }
            }
            OutlinedButton(onClick = openLearning, modifier = Modifier.align(Alignment.End).heightIn(min = 48.dp)) {
                Text("Back to learning")
            }
        }
    }
}
