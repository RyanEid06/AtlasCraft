package com.ryaneid.atlascraft.nativev2.ui.rooms.lakes

import androidx.compose.runtime.Composable
import com.ryaneid.atlascraft.nativev2.R
import com.ryaneid.atlascraft.nativev2.domain.PracticeMode
import com.ryaneid.atlascraft.nativev2.ui.rooms.CatalogRoomSpec
import com.ryaneid.atlascraft.nativev2.ui.rooms.PracticeRoomSpec
import com.ryaneid.atlascraft.nativev2.ui.rooms.RoomColors
import com.ryaneid.atlascraft.nativev2.ui.rooms.RoomPalette
import com.ryaneid.atlascraft.nativev2.ui.rooms.ThemedRoom
import com.ryaneid.atlascraft.nativev2.ui.rooms.tone

internal val lakeRoom = CatalogRoomSpec(
    practice = PracticeRoomSpec(
        "lakes", "Practice lakes", "Lake modes", "Find lake outlines and estimate area",
        listOf(PracticeMode.FIND_LAKE, PracticeMode.ESTIMATE_LAKE_AREA),
        R.drawable.art_lakes_room, { content -> LakeRoomSurface(content) },
        compactScope = true, previewMap = false, studyLabel = "Study these lakes",
    ),
    label = "Lakes",
    learnTitle = "Lakes and reservoirs",
    learnDescription = "Read shorelines and compare mapped areas",
    categories = linkedMapOf("Lakes and reservoirs" to "Browse lakes and reservoirs"),
    featured = "lakes-and-reservoirs-1159113127" to "Study Lake Baikal",
)

private val palette = RoomPalette(
    dark = RoomColors(
        primary = tone(0xFFABCFFA, 0xFF122F4F),
        primaryContainer = tone(0xFF294568, 0xFFECF5FF),
        secondary = tone(0xFFA9CCCE, 0xFF133634),
        secondaryContainer = tone(0xFF29494B, 0xFFDEF5F3),
        background = tone(0xFF122033, 0xFFECF4FF),
        surface = tone(0xFF1D3049, 0xFFECF4FF),
        surfaceVariant = tone(0xFF2A405C, 0xFFD1E2F6),
        outline = 0xFF92A9C3, outlineVariant = 0xFF5B7391,
    ),
    light = RoomColors(
        primary = tone(0xFF31557C, 0xFFFFFFFF),
        primaryContainer = tone(0xFFDCEBF9, 0xFF193751),
        secondary = tone(0xFF3B6065, 0xFFFFFFFF),
        secondaryContainer = tone(0xFFE0EFF0, 0xFF213E40),
        background = tone(0xFFF4F8FD, 0xFF23374D),
        surface = tone(0xFFFCFDFF, 0xFF23374D),
        surfaceVariant = tone(0xFFE6EFF8, 0xFF43586C),
        outline = 0xFF617E9E, outlineVariant = 0xFF98B0CC,
    ),
)

@Composable
private fun LakeRoomSurface(content: @Composable () -> Unit) = ThemedRoom(palette, content)
