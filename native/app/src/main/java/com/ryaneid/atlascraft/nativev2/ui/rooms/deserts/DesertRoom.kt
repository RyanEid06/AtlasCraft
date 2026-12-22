package com.ryaneid.atlascraft.nativev2.ui.rooms.deserts

import androidx.compose.runtime.Composable
import com.ryaneid.atlascraft.nativev2.R
import com.ryaneid.atlascraft.nativev2.domain.PracticeMode
import com.ryaneid.atlascraft.nativev2.ui.rooms.CatalogRoomSpec
import com.ryaneid.atlascraft.nativev2.ui.rooms.PracticeRoomSpec
import com.ryaneid.atlascraft.nativev2.ui.rooms.RoomColors
import com.ryaneid.atlascraft.nativev2.ui.rooms.RoomPalette
import com.ryaneid.atlascraft.nativev2.ui.rooms.ThemedRoom
import com.ryaneid.atlascraft.nativev2.ui.rooms.tone

internal val desertRoom = CatalogRoomSpec(
    practice = PracticeRoomSpec(
        "deserts", "Practice deserts", "Desert modes", "Recognize the outlines of dry regions",
        listOf(PracticeMode.IDENTIFY_FEATURE),
        R.drawable.art_deserts_room, { content -> DesertRoomSurface(content) },
        compactScope = true, previewMap = false, studyLabel = "Study these deserts", featureCategories = setOf("Deserts"),
        modeLabels = mapOf(PracticeMode.IDENTIFY_FEATURE to "Identify a desert"),
    ),
    label = "Deserts",
    learnTitle = "Desert survey",
    learnDescription = "Explore drylands beyond the dunes",
    categories = linkedMapOf("Deserts" to "Browse deserts"),
    featured = "deserts-1159104081" to "Study the Atacama Desert",
)

private val palette = RoomPalette(
    dark = RoomColors(
        primary = tone(0xFFFFD59A, 0xFF442B0C),
        primaryContainer = tone(0xFF54402B, 0xFFFFF0CE),
        secondary = tone(0xFFEAC7AE, 0xFF3E2F21),
        secondaryContainer = tone(0xFF4D3C33, 0xFFFFF1E3),
        background = tone(0xFF281F19, 0xFFFDF0DF),
        surface = tone(0xFF35291F, 0xFFFFF1E4),
        surfaceVariant = tone(0xFF443629, 0xFFE9D4BF),
        outline = 0xFFB7A18C, outlineVariant = 0xFF7F6958,
    ),
    light = RoomColors(
        primary = tone(0xFF80521D, 0xFFFFFFFF),
        primaryContainer = tone(0xFFFBE8C7, 0xFF462F17),
        secondary = tone(0xFF76553B, 0xFFFFFFFF),
        secondaryContainer = tone(0xFFF2E4D4, 0xFF473226),
        background = tone(0xFFFFF8EC, 0xFF382B20),
        surface = tone(0xFFFFFCF6, 0xFF382B20),
        surfaceVariant = tone(0xFFF6EAD9, 0xFF4E3A30),
        outline = 0xFF8E7056, outlineVariant = 0xFFB89D81,
    ),
)

@Composable
private fun DesertRoomSurface(content: @Composable () -> Unit) = ThemedRoom(palette, content)
