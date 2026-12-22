package com.ryaneid.atlascraft.nativev2.ui.rooms.flags

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.ryaneid.atlascraft.nativev2.R
import com.ryaneid.atlascraft.nativev2.ui.rooms.RoomColors
import com.ryaneid.atlascraft.nativev2.ui.rooms.RoomPalette
import com.ryaneid.atlascraft.nativev2.ui.rooms.ThemedRoom
import com.ryaneid.atlascraft.nativev2.ui.rooms.tone
import com.ryaneid.atlascraft.nativev2.domain.PracticeMode
import com.ryaneid.atlascraft.nativev2.ui.DeckKind
import com.ryaneid.atlascraft.nativev2.ui.rooms.DeckRoomSpec
import com.ryaneid.atlascraft.nativev2.ui.rooms.PracticeRoomSpec
import com.ryaneid.atlascraft.nativev2.ui.rooms.RoomBanner

internal val flagRoomSpec = PracticeRoomSpec(
    "flags", "Practice flags", "Flag modes", "Recognize colors, symbols and layouts",
    listOf(PracticeMode.FLAG_TO_COUNTRY, PracticeMode.COUNTRY_TO_FLAG, PracticeMode.FLAG_ON_MAP, PracticeMode.TYPE_FLAG),
    R.drawable.art_flag_room, { content -> FlagRoomSurface(content) }, compactScope = true, previewMap = false,
)

private val palette = RoomPalette(
    dark = RoomColors(
        primary = tone(0xFFFFB9C4, 0xFF461D2B),
        primaryContainer = tone(0xFF5C3141, 0xFFFFEDF0),
        secondary = tone(0xFFE5BCCF, 0xFF38242F),
        secondaryContainer = tone(0xFF4E3747, 0xFFFFE9F3),
        background = tone(0xFF25191F, 0xFFFFEDF0),
        surface = tone(0xFF302129, 0xFFFFEDF0),
        surfaceVariant = tone(0xFF43313A, 0xFFE3C9D3),
        outline = 0xFFB38D9C, outlineVariant = 0xFF80606F,
    ),
    light = RoomColors(
        primary = tone(0xFF833C55, 0xFFFFFFFF),
        primaryContainer = tone(0xFFF7DCE6, 0xFF421F2D),
        secondary = tone(0xFF684459, 0xFFFFFFFF),
        secondaryContainer = tone(0xFFF6E4EE, 0xFF3E2534),
        background = tone(0xFFFCF5F8, 0xFF37232D),
        surface = tone(0xFFFFFCFD, 0xFF37232D),
        surfaceVariant = tone(0xFFF1E3EB, 0xFF553F4B),
        outline = 0xFF896478, outlineVariant = 0xFFB494A6,
    ),
)

@Composable
internal fun FlagRoomSurface(content: @Composable () -> Unit) = ThemedRoom(palette, content)

internal val flagDeckRoom = DeckRoomSpec(flagRoomSpec, DeckKind.Flags, "Flags") {
    RoomBanner(R.drawable.art_flag_room, "Flag studio", "Learn the symbols of each country")
}
