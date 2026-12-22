package com.ryaneid.atlascraft.nativev2.ui.rooms

import androidx.compose.runtime.Composable
import com.ryaneid.atlascraft.nativev2.ui.DeckKind
import com.ryaneid.atlascraft.nativev2.ui.rooms.capitals.capitalDeckRoom
import com.ryaneid.atlascraft.nativev2.ui.rooms.flags.flagDeckRoom

internal data class DeckRoomSpec(
    val practice: PracticeRoomSpec,
    val deck: DeckKind,
    val label: String,
    val banner: @Composable () -> Unit,
) {
    val learnRoute = "learn/${practice.key}"
    val practiceRoute = "practice/${practice.key}"
    val setupRoute = "${practiceRoute}/setup"
}

internal val deckRooms by lazy { listOf(flagDeckRoom, capitalDeckRoom) }
