package com.ryaneid.atlascraft.nativev2.ui.rooms.capitals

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

internal val capitalRoomSpec = PracticeRoomSpec(
    "capitals", "Practice capitals", "Capital modes", "Recall the cities that run each country",
    listOf(PracticeMode.CAPITAL_MATCH, PracticeMode.CAPITAL_TO_COUNTRY, PracticeMode.FIND_CAPITAL,
        PracticeMode.TYPE_ALL_CAPITALS, PracticeMode.MATCH_CAPITALS),
    R.drawable.art_capital_room, { content -> CapitalRoomSurface(content) }, compactScope = true, previewMap = false,
)

internal val capitalDeckRoom = DeckRoomSpec(capitalRoomSpec, DeckKind.Capitals, "Capitals") {
    RoomBanner(R.drawable.art_capital_room, "Capital cities", "Connect each city with its country")
}

private val palette = RoomPalette(
    dark = RoomColors(
        primary = tone(0xFFECCC8E, 0xFF3B290D),
        primaryContainer = tone(0xFF4D3C36, 0xFFFFE8BF),
        secondary = tone(0xFFCDC0EF, 0xFF322748),
        secondaryContainer = tone(0xFF443753, 0xFFF2E9FF),
        background = tone(0xFF211B28, 0xFFF3EAF8),
        surface = tone(0xFF2C2534, 0xFFF3EAF8),
        surfaceVariant = tone(0xFF3A2F44, 0xFFE1D4E7),
        outline = 0xFFAA97B7, outlineVariant = 0xFF746182,
    ),
    light = RoomColors(
        primary = tone(0xFF5D496F, 0xFFFFFFFF),
        primaryContainer = tone(0xFFF1E5CB, 0xFF3C2B23),
        secondary = tone(0xFF73531E, 0xFFFFFFFF),
        secondaryContainer = tone(0xFFF1E3F7, 0xFF402D4B),
        background = tone(0xFFFAF6FC, 0xFF31263B),
        surface = tone(0xFFFFFCFF, 0xFF31263B),
        surfaceVariant = tone(0xFFF0E7F5, 0xFF51405D),
        outline = 0xFF7A6688, outlineVariant = 0xFFA693AE,
    ),
)

@Composable
internal fun CapitalRoomSurface(content: @Composable () -> Unit) = ThemedRoom(palette, content)
