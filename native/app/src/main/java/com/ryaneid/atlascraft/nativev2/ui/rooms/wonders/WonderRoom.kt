package com.ryaneid.atlascraft.nativev2.ui.rooms.wonders

import androidx.compose.runtime.Composable
import com.ryaneid.atlascraft.nativev2.R
import com.ryaneid.atlascraft.nativev2.domain.PracticeMode
import com.ryaneid.atlascraft.nativev2.ui.rooms.CatalogRoomSpec
import com.ryaneid.atlascraft.nativev2.ui.rooms.PracticeRoomSpec
import com.ryaneid.atlascraft.nativev2.ui.rooms.RoomColors
import com.ryaneid.atlascraft.nativev2.ui.rooms.RoomPalette
import com.ryaneid.atlascraft.nativev2.ui.rooms.ThemedRoom
import com.ryaneid.atlascraft.nativev2.ui.rooms.tone

internal val wonderRoom = CatalogRoomSpec(
    practice = PracticeRoomSpec(
        "wonders", "Practice wonders", "Wonder modes", "Recognize the world's wonders and place them",
        listOf(PracticeMode.WONDER_LOCATION, PracticeMode.IDENTIFY_WONDER),
        R.drawable.art_wonders_room, { content -> WonderRoomSurface(content) },
        compactScope = true, previewMap = false, studyLabel = "Study these wonders",
    ),
    label = "Wonders & landmarks",
    learnTitle = "Gallery of wonders",
    learnDescription = "Visit iconic places and learn where they stand",
    categories = linkedMapOf("Wonders" to "Browse the wonder collections", "Landmarks" to "Explore famous landmarks", "World Heritage" to "Explore UNESCO sites"),
    featured = "wonder-great-wall" to "Study the Great Wall",
    related = listOf("heritage-294" to "Visit Baalbek in 3D", "place-paris" to "Visit the Eiffel Tower in 3D",
        "cities-1159151497" to "Visit Dubai in 3D"),
    subcollections = setOf("New Seven Wonders of the World", "New7Wonders of Nature", "Seven Wonders of the Ancient World"),
)

private val palette = RoomPalette(
    dark = RoomColors(
        primary = tone(0xFFF5DAA6, 0xFF3B2C0D),
        primaryContainer = tone(0xFF4D422B, 0xFFFFF0CE),
        secondary = tone(0xFFA7CCD7, 0xFF193945),
        secondaryContainer = tone(0xFF324650, 0xFFDCEFF3),
        background = tone(0xFF1B2428, 0xFFF1F3EA),
        surface = tone(0xFF253138, 0xFFF1F3EA),
        surfaceVariant = tone(0xFF364147, 0xFFDDE5E3),
        outline = 0xFFA5AAA4, outlineVariant = 0xFF687475,
    ),
    light = RoomColors(
        primary = tone(0xFF65501F, 0xFFFFFFFF),
        primaryContainer = tone(0xFFF5EACF, 0xFF3B3019),
        secondary = tone(0xFF345867, 0xFFFFFFFF),
        secondaryContainer = tone(0xFFE3EFF1, 0xFF29434A),
        background = tone(0xFFFAF8F0, 0xFF31342F),
        surface = tone(0xFFFFFDF7, 0xFF31342F),
        surfaceVariant = tone(0xFFEEECDD, 0xFF49473B),
        outline = 0xFF79745E, outlineVariant = 0xFFACA68B,
    ),
)

@Composable
private fun WonderRoomSurface(content: @Composable () -> Unit) = ThemedRoom(palette, content)
