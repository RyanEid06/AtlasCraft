package com.ryaneid.atlascraft.nativev2.ui.rooms.mountains

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.ryaneid.atlascraft.nativev2.domain.Country
import com.ryaneid.atlascraft.nativev2.ui.rooms.StudyRegionControls
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ryaneid.atlascraft.nativev2.ui.rooms.RoomBanner
import com.ryaneid.atlascraft.nativev2.ui.rooms.RoomRow
import com.ryaneid.atlascraft.nativev2.ui.rooms.PracticeRoomSpec
import com.ryaneid.atlascraft.nativev2.R
import com.ryaneid.atlascraft.nativev2.ui.rooms.RoomColors
import com.ryaneid.atlascraft.nativev2.ui.rooms.RoomPalette
import com.ryaneid.atlascraft.nativev2.ui.rooms.ThemedRoom
import com.ryaneid.atlascraft.nativev2.ui.rooms.tone
import com.ryaneid.atlascraft.nativev2.domain.PracticeMode
import com.ryaneid.atlascraft.nativev2.domain.highestWorldPeaksCategory

internal const val MOUNTAIN_LEARN = "learn/mountains"
internal const val MOUNTAIN_PRACTICE = "practice/mountains"
internal const val MOUNTAIN_SETUP = "practice/mountains/setup"
internal val mountainCategories = setOf("Mountain peaks", "Mountain ranges", highestWorldPeaksCategory)

internal val mountainPracticeModes = listOf(
    PracticeMode.FIND_PEAK, PracticeMode.FIND_RANGE, PracticeMode.ESTIMATE_ELEVATION,
    PracticeMode.COMPARE_ELEVATION, PracticeMode.RANK_ELEVATION,
)

internal val mountainRoomSpec = PracticeRoomSpec(
    "mountains", "Practice mountains", "Mountain modes", "Recall what you studied",
    mountainPracticeModes, R.drawable.art_mountain_room, { content -> MountainRoomSurface(content) },
    compactScope = true, previewMap = false, studyLabel = "Study these mountains",
)

private val palette = RoomPalette(
    dark = RoomColors(
        primary = tone(0xFFF1C6A1, 0xFF38231B),
        primaryContainer = tone(0xFF4F362C, 0xFFFFEADD),
        secondary = tone(0xFFE0C3AC, 0xFF392B22),
        secondaryContainer = tone(0xFF493A31, 0xFFF8EAE0),
        background = tone(0xFF201915, 0xFFF8EEE7),
        surface = tone(0xFF2B211C, 0xFFF8EEE7),
        surfaceVariant = tone(0xFF3C3028, 0xFFDCC4B1),
        outline = 0xFFAC8E79, outlineVariant = 0xFF785F50,
    ),
    light = RoomColors(
        primary = tone(0xFF694432, 0xFFFFFFFF),
        primaryContainer = tone(0xFFEEDBCC, 0xFF35241A),
        secondary = tone(0xFF644F43, 0xFFFFFFFF),
        secondaryContainer = tone(0xFFF0E4DA, 0xFF37291F),
        background = tone(0xFFFAF6F1, 0xFF2D241E),
        surface = tone(0xFFFFFCF8, 0xFF2D241E),
        surfaceVariant = tone(0xFFF1E6DA, 0xFF554439),
        outline = 0xFF927662, outlineVariant = 0xFFBCA38F,
    ),
)

@Composable
internal fun MountainRoomSurface(content: @Composable () -> Unit) = ThemedRoom(palette, content)

@Composable
internal fun MountainLearningRoom(countries: List<Country>, openCategory: (String, String) -> Unit, openPractice: (String) -> Unit) {
    var scope by rememberSaveable { mutableStateOf("") }
    MountainRoomSurface {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            MountainBanner("Learn mountains", "Peaks, ranges and elevation")
            StudyRegionControls(countries, scope, choose = { scope = it }, includeAntarctica = true)
            RoomRow(highestWorldPeaksCategory) { openCategory(highestWorldPeaksCategory, scope) }
            RoomRow("Explore mountain peaks") { openCategory("Mountain peaks", scope) }
            RoomRow("Explore mountain ranges") { openCategory("Mountain ranges", scope) }
            Button(onClick = { openPractice(scope) }, modifier = Modifier.align(Alignment.End).heightIn(min = 48.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Text("Practice mountains")
            }
        }
    }
}

@Composable
internal fun MountainPracticeRoom(
    openMode: (PracticeMode) -> Unit, resume: (() -> Unit)?, openLearning: () -> Unit,
) {
    MountainRoomSurface {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            MountainBanner("Practice mountains", "Recall what you studied")
            if (resume != null) {
                RoomRow("Resume your current round", resume)
            } else {
                MountainPracticeChoices(openMode)
            }
            OutlinedButton(onClick = openLearning, modifier = Modifier.align(Alignment.End).heightIn(min = 48.dp)) {
                Text("Back to learning")
            }
        }
    }
}

@Composable
internal fun MountainBanner(title: String, subtitle: String) = RoomBanner(R.drawable.art_mountain_room, title, subtitle)

@Composable
internal fun MountainPracticeChoices(openMode: (PracticeMode) -> Unit) {
    mountainPracticeModes.forEach { mode -> RoomRow(mode.title) { openMode(mode) } }
}
