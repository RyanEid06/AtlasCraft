package com.ryaneid.atlascraft.nativev2.ui.rooms.rivers

import androidx.compose.runtime.Composable
import com.ryaneid.atlascraft.nativev2.R
import com.ryaneid.atlascraft.nativev2.domain.PracticeMode
import com.ryaneid.atlascraft.nativev2.ui.rooms.CatalogRoomSpec
import com.ryaneid.atlascraft.nativev2.ui.rooms.PracticeRoomSpec
import com.ryaneid.atlascraft.nativev2.ui.rooms.RoomColors
import com.ryaneid.atlascraft.nativev2.ui.rooms.RoomPalette
import com.ryaneid.atlascraft.nativev2.ui.rooms.ThemedRoom
import com.ryaneid.atlascraft.nativev2.ui.rooms.tone

internal val riverRoom = CatalogRoomSpec(
    practice = PracticeRoomSpec(
        "rivers", "Practice rivers", "River modes", "Trace courses and compare lengths",
        listOf(PracticeMode.FIND_RIVER, PracticeMode.ESTIMATE_RIVER_LENGTH, PracticeMode.RANK_RIVER_LENGTH),
        R.drawable.art_river_room, { content -> RiverRoomSurface(content) },
        compactScope = true, previewMap = false, studyLabel = "Study these rivers",
    ),
    label = "Rivers",
    learnTitle = "Follow the rivers",
    learnDescription = "From the source to the sea",
    categories = linkedMapOf("Rivers" to "Browse river courses", "Major rivers with reference lengths" to "Study river lengths"),
    featured = "rivers-c703ffe1ee35" to "Study the Nile",
)

private val palette = RoomPalette(
    dark = RoomColors(
        primary = tone(0xFF9CE0DF, 0xFF113436),
        primaryContainer = tone(0xFF214849, 0xFFD6F9F5),
        secondary = tone(0xFFB7D4F2, 0xFF293950),
        secondaryContainer = tone(0xFF304355, 0xFFE7F0FF),
        background = tone(0xFF132426, 0xFFE5F5F3),
        surface = tone(0xFF1A3032, 0xFFE5F5F3),
        surfaceVariant = tone(0xFF284143, 0xFFCCE3E2),
        outline = 0xFF8EACAC, outlineVariant = 0xFF537876,
    ),
    light = RoomColors(
        primary = tone(0xFF21585A, 0xFFFFFFFF),
        primaryContainer = tone(0xFFD0EFEB, 0xFF173B3A),
        secondary = tone(0xFF385472, 0xFFFFFFFF),
        secondaryContainer = tone(0xFFE1EEF9, 0xFF25394B),
        background = tone(0xFFF2FAF9, 0xFF193635),
        surface = tone(0xFFFAFFFE, 0xFF193635),
        surfaceVariant = tone(0xFFE0F0EF, 0xFF3B5654),
        outline = 0xFF587876, outlineVariant = 0xFF8CB0AE,
    ),
)

@Composable
internal fun RiverRoomSurface(content: @Composable () -> Unit) = ThemedRoom(palette, content)
