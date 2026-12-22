package com.ryaneid.atlascraft.nativev2.ui.rooms.polar

import androidx.compose.runtime.Composable
import com.ryaneid.atlascraft.nativev2.R
import com.ryaneid.atlascraft.nativev2.domain.PracticeMode
import com.ryaneid.atlascraft.nativev2.domain.polarStudyIds
import com.ryaneid.atlascraft.nativev2.ui.rooms.CatalogRoomSpec
import com.ryaneid.atlascraft.nativev2.ui.rooms.PracticeRoomSpec
import com.ryaneid.atlascraft.nativev2.ui.rooms.RoomColors
import com.ryaneid.atlascraft.nativev2.ui.rooms.RoomPalette
import com.ryaneid.atlascraft.nativev2.ui.rooms.ThemedRoom
import com.ryaneid.atlascraft.nativev2.ui.rooms.tone

internal val polarRoom = CatalogRoomSpec(
    practice = PracticeRoomSpec(
        "polar", "Practice polar regions", "Polar modes", "Identify the polar places you studied",
        listOf(PracticeMode.IDENTIFY_FEATURE),
        R.drawable.art_polar_room, { content -> PolarRoomSurface(content) },
        compactScope = true, previewMap = false, studyLabel = "Study these polar places",
        featureIds = polarStudyIds, modeLabels = mapOf(PracticeMode.IDENTIFY_FEATURE to "Identify a polar place"),
    ),
    label = "Polar regions",
    learnTitle = "Polar field station",
    learnDescription = "Explore the ice, land and surrounding seas",
    categories = linkedMapOf("Polar regions" to "Browse polar landscapes"),
    featured = "polar-regions-1159320335" to "Study Antarctica",
    related = listOf("oceans-1159115017" to "Study the Arctic Ocean", "oceans-1159115037" to "Study the Southern Ocean", "islands-1159104263" to "Study Greenland"),
)

private val palette = RoomPalette(
    dark = RoomColors(
        primary = tone(0xFFB9D7EB, 0xFF1A3045),
        primaryContainer = tone(0xFF314A60, 0xFFEEF9FF),
        secondary = tone(0xFFD6CEF1, 0xFF392F50),
        secondaryContainer = tone(0xFF433E5A, 0xFFF1EBFE),
        background = tone(0xFF192431, 0xFFEDF6FF),
        surface = tone(0xFF212F3D, 0xFFEDF6FF),
        surfaceVariant = tone(0xFF324454, 0xFFD6E5F0),
        outline = 0xFFA0B8CB, outlineVariant = 0xFF657B90,
    ),
    light = RoomColors(
        primary = tone(0xFF365B74, 0xFFFFFFFF),
        primaryContainer = tone(0xFFE2F0F8, 0xFF213B4D),
        secondary = tone(0xFF605782, 0xFFFFFFFF),
        secondaryContainer = tone(0xFFECEAF7, 0xFF3F3755),
        background = tone(0xFFF3FAFE, 0xFF233746),
        surface = tone(0xFFFCFEFF, 0xFF233746),
        surfaceVariant = tone(0xFFE5EFF5, 0xFF435767),
        outline = 0xFF637E91, outlineVariant = 0xFFABC0D0,
    ),
)

@Composable
private fun PolarRoomSurface(content: @Composable () -> Unit) = ThemedRoom(palette, content)
