package com.ryaneid.atlascraft.nativev2.ui.rooms

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/** Palette tokens only. All rooms use the same Material roles and type scale. */
internal data class RoomTone(val surface: Color, val ink: Color)
internal fun tone(surface: Long, ink: Long) = RoomTone(Color(surface), Color(ink))

internal data class RoomColors(
    val primary: RoomTone,
    val primaryContainer: RoomTone,
    val secondary: RoomTone,
    val secondaryContainer: RoomTone,
    val background: RoomTone,
    val surface: RoomTone,
    val surfaceVariant: RoomTone,
    val outline: Long,
    val outlineVariant: Long,
) {
    fun apply(base: ColorScheme) = base.copy(
        primary = primary.surface, onPrimary = primary.ink,
        primaryContainer = primaryContainer.surface, onPrimaryContainer = primaryContainer.ink,
        secondary = secondary.surface, onSecondary = secondary.ink,
        secondaryContainer = secondaryContainer.surface, onSecondaryContainer = secondaryContainer.ink,
        background = background.surface, onBackground = background.ink,
        surface = surface.surface, onSurface = surface.ink,
        surfaceVariant = surfaceVariant.surface, onSurfaceVariant = surfaceVariant.ink,
        outline = Color(outline), outlineVariant = Color(outlineVariant),
    )
}

internal data class RoomPalette(val dark: RoomColors, val light: RoomColors)

@Composable
internal fun ThemedRoom(palette: RoomPalette, content: @Composable () -> Unit) {
    val base = MaterialTheme.colorScheme
    val colors = remember(base, palette) {
        val selected = if (base.background.luminance() < .24f) palette.dark else palette.light
        selected.apply(base)
    }
    MaterialTheme(colorScheme = colors) {
        Surface(Modifier.fillMaxSize(), color = colors.background, contentColor = colors.onBackground) { content() }
    }
}
