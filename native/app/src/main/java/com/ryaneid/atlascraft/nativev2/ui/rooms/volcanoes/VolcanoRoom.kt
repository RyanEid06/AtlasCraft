package com.ryaneid.atlascraft.nativev2.ui.rooms.volcanoes

import androidx.compose.runtime.Composable
import com.ryaneid.atlascraft.nativev2.R
import com.ryaneid.atlascraft.nativev2.domain.PracticeMode
import com.ryaneid.atlascraft.nativev2.ui.rooms.CatalogRoomSpec
import com.ryaneid.atlascraft.nativev2.ui.rooms.PracticeRoomSpec
import com.ryaneid.atlascraft.nativev2.ui.rooms.RoomColors
import com.ryaneid.atlascraft.nativev2.ui.rooms.RoomPalette
import com.ryaneid.atlascraft.nativev2.ui.rooms.ThemedRoom
import com.ryaneid.atlascraft.nativev2.ui.rooms.tone

internal val volcanoRoom = CatalogRoomSpec(
    practice = PracticeRoomSpec(
        "volcanoes", "Practice volcanoes", "Volcano modes", "Locate volcanoes you have studied",
        listOf(PracticeMode.FIND_VOLCANO),
        R.drawable.art_volcanoes_room, { content -> VolcanoRoomSurface(content) },
        compactScope = true, previewMap = false, studyLabel = "Study these volcanoes",
    ),
    label = "Volcanoes",
    learnTitle = "Volcano observatory",
    learnDescription = "Study landforms, craters and calderas",
    categories = linkedMapOf("Volcanoes" to "Browse volcanoes", "Holocene volcano reference" to "Open the Holocene reference"),
    featured = "volcano-332010" to "Visit Kīlauea",
)

private val palette = RoomPalette(
    dark = RoomColors(
        primary = tone(0xFFFFBF9D, 0xFF472313),
        primaryContainer = tone(0xFF59342B, 0xFFFFE7DB),
        secondary = tone(0xFFEAD2B1, 0xFF463326),
        secondaryContainer = tone(0xFF4D3A34, 0xFFFAE7DC),
        background = tone(0xFF251D20, 0xFFFFF0EB),
        surface = tone(0xFF33272A, 0xFFFFF0EB),
        surfaceVariant = tone(0xFF473638, 0xFFE8D1CD),
        outline = 0xFFB8A09E, outlineVariant = 0xFF836963,
    ),
    light = RoomColors(
        primary = tone(0xFF863E2D, 0xFFFFFFFF),
        primaryContainer = tone(0xFFF5DFD7, 0xFF4A2319),
        secondary = tone(0xFF605353, 0xFFFFFFFF),
        secondaryContainer = tone(0xFFEBE3E0, 0xFF403536),
        background = tone(0xFFFBF5F3, 0xFF38272A),
        surface = tone(0xFFFFFCFA, 0xFF38272A),
        surfaceVariant = tone(0xFFF2E6E4, 0xFF553E3D),
        outline = 0xFF8E6A65, outlineVariant = 0xFFB99A92,
    ),
)

@Composable
private fun VolcanoRoomSurface(content: @Composable () -> Unit) = ThemedRoom(palette, content)
