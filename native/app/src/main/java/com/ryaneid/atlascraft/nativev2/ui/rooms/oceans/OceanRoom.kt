package com.ryaneid.atlascraft.nativev2.ui.rooms.oceans

import androidx.compose.runtime.Composable
import com.ryaneid.atlascraft.nativev2.R
import com.ryaneid.atlascraft.nativev2.domain.PracticeMode
import com.ryaneid.atlascraft.nativev2.ui.rooms.CatalogRoomSpec
import com.ryaneid.atlascraft.nativev2.ui.rooms.PracticeRoomSpec
import com.ryaneid.atlascraft.nativev2.ui.rooms.RoomColors
import com.ryaneid.atlascraft.nativev2.ui.rooms.RoomPalette
import com.ryaneid.atlascraft.nativev2.ui.rooms.ThemedRoom
import com.ryaneid.atlascraft.nativev2.ui.rooms.tone

internal val oceanRoom = CatalogRoomSpec(
    practice = PracticeRoomSpec(
        "oceans", "Practice oceans & coasts", "Ocean modes", "Recognize open water and coastal features",
        listOf(PracticeMode.IDENTIFY_FEATURE),
        R.drawable.art_oceans_room, { content -> OceanRoomSurface(content) },
        compactScope = true, previewMap = false, studyLabel = "Study these waters",
        featureCategories = setOf("Oceans", "Seas", "Islands", "Bays and gulfs", "Straits and channels", "Peninsulas and capes"),
        modeLabels = mapOf(PracticeMode.IDENTIFY_FEATURE to "Identify oceans and coasts"),
    ),
    label = "Oceans & coasts",
    learnTitle = "Open-water charts",
    learnDescription = "Oceans, seas and the shapes of coasts",
    categories = linkedMapOf("Oceans" to "Explore the oceans", "Seas" to "Explore the seas", "Islands" to "Find islands", "Bays and gulfs" to "Browse bays and gulfs", "Straits and channels" to "Study straits and channels", "Peninsulas and capes" to "Study peninsulas and capes"),
    featured = "seas-1159116607" to "Study the Adriatic Sea",
)

private val palette = RoomPalette(
    dark = RoomColors(
        primary = tone(0xFFA4D0F5, 0xFF152C4B),
        primaryContainer = tone(0xFF243D60, 0xFFE5F3FE),
        secondary = tone(0xFFF2CF9F, 0xFF3D2915),
        secondaryContainer = tone(0xFF4D3828, 0xFFFFEDD6),
        background = tone(0xFF121E2D, 0xFFEAF3FF),
        surface = tone(0xFF1D2C40, 0xFFEAF3FF),
        surfaceVariant = tone(0xFF2D4159, 0xFFCCDEF0),
        outline = 0xFF9AAEC9, outlineVariant = 0xFF576B87,
    ),
    light = RoomColors(
        primary = tone(0xFF284B76, 0xFFFFFFFF),
        primaryContainer = tone(0xFFDBEAF9, 0xFF192E49),
        secondary = tone(0xFF785229, 0xFFFFFFFF),
        secondaryContainer = tone(0xFFF7E9D3, 0xFF43301E),
        background = tone(0xFFF4F8FC, 0xFF22354A),
        surface = tone(0xFFFBFDFF, 0xFF22354A),
        surfaceVariant = tone(0xFFE5EFF8, 0xFF41556B),
        outline = 0xFF607B99, outlineVariant = 0xFF94AAC4,
    ),
)

@Composable
private fun OceanRoomSurface(content: @Composable () -> Unit) = ThemedRoom(palette, content)
