package com.ryaneid.atlascraft.nativev2.ui.rooms.waterfalls

import androidx.compose.runtime.Composable
import com.ryaneid.atlascraft.nativev2.R
import com.ryaneid.atlascraft.nativev2.domain.PracticeMode
import com.ryaneid.atlascraft.nativev2.ui.rooms.CatalogRoomSpec
import com.ryaneid.atlascraft.nativev2.ui.rooms.PracticeRoomSpec
import com.ryaneid.atlascraft.nativev2.ui.rooms.RoomColors
import com.ryaneid.atlascraft.nativev2.ui.rooms.RoomPalette
import com.ryaneid.atlascraft.nativev2.ui.rooms.ThemedRoom
import com.ryaneid.atlascraft.nativev2.ui.rooms.tone

internal val waterfallRoom = CatalogRoomSpec(
    practice = PracticeRoomSpec(
        "waterfalls", "Practice waterfalls", "Waterfall modes", "Locate the falls you explored",
        listOf(PracticeMode.FIND_WATERFALL),
        R.drawable.art_waterfalls_room, { content -> WaterfallRoomSurface(content) },
        compactScope = true, previewMap = false, studyLabel = "Study these waterfalls",
    ),
    label = "Waterfalls",
    learnTitle = "Waterfall field guide",
    learnDescription = "Find the places where rivers drop",
    categories = linkedMapOf("Waterfalls" to "Browse the waterfalls"),
    featured = "waterfall-niagara" to "Study Niagara Falls",
)

private val palette = RoomPalette(
    dark = RoomColors(
        primary = tone(0xFFFFC39B, 0xFF422611),
        primaryContainer = tone(0xFF54382A, 0xFFFFE9D8),
        secondary = tone(0xFFABCFDB, 0xFF1D373E),
        secondaryContainer = tone(0xFF32474C, 0xFFE3F2F5),
        background = tone(0xFF25201E, 0xFFFFF0E8),
        surface = tone(0xFF322925, 0xFFFFF0E8),
        surfaceVariant = tone(0xFF433832, 0xFFE6D5CA),
        outline = 0xFFB09A8C, outlineVariant = 0xFF745F53,
    ),
    light = RoomColors(
        primary = tone(0xFF884A2A, 0xFFFFFFFF),
        primaryContainer = tone(0xFFF8E3D5, 0xFF4B2B1C),
        secondary = tone(0xFF4C6571, 0xFFFFFFFF),
        secondaryContainer = tone(0xFFDFEBEF, 0xFF2B4049),
        background = tone(0xFFFCF6F1, 0xFF3A2B22),
        surface = tone(0xFFFFFCF9, 0xFF3A2B22),
        surfaceVariant = tone(0xFFF1E7E1, 0xFF52423B),
        outline = 0xFF8C7060, outlineVariant = 0xFFB8A195,
    ),
)

@Composable
private fun WaterfallRoomSurface(content: @Composable () -> Unit) = ThemedRoom(palette, content)
