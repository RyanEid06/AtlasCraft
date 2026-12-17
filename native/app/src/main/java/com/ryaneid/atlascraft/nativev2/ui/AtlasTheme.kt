package com.ryaneid.atlascraft.nativev2.ui

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.ryaneid.atlascraft.nativev2.data.ThemeChoice

internal val hybridForest = Color(0xFF28654D)
internal val hybridGold = Color(0xFFE9B657)
internal val hybridGoldOnForest = Color(0xFFFFDA92)
internal val hybridInk = Color(0xFF20352B)
internal val hybridOcean = Color(0xFFD7ECF4)

private val day = lightColorScheme(
    primary = hybridForest, onPrimary = Color.White,
    primaryContainer = Color(0xFFDCECDD), onPrimaryContainer = hybridInk,
    secondary = Color(0xFF506958), onSecondary = Color.White,
    secondaryContainer = Color(0xFFE4EDDF), onSecondaryContainer = hybridInk,
    tertiary = Color(0xFF775314), onTertiary = Color.White,
    tertiaryContainer = Color(0xFFF9EDC9), onTertiaryContainer = Color(0xFF3A2B12),
    background = Color(0xFFF7F5EE), onBackground = hybridInk,
    surface = Color(0xFFFFFDF9), onSurface = hybridInk,
    surfaceVariant = Color(0xFFEBEEE5), onSurfaceVariant = Color(0xFF4F6558),
    outline = Color(0xFF687A6F), outlineVariant = Color(0xFFD8DED2),
    error = Color(0xFFAC302A), onError = Color.White,
    errorContainer = Color(0xFFF9DBD5), onErrorContainer = Color(0xFF6F241D),
)

private val night = darkColorScheme(
    primary = Color(0xFFA3D8B7), onPrimary = Color(0xFF153A2C),
    primaryContainer = Color(0xFF28503F), onPrimaryContainer = Color(0xFFE4F3E6),
    secondary = Color(0xFFB9CDBD), onSecondary = Color(0xFF24392C),
    secondaryContainer = Color(0xFF30483A), onSecondaryContainer = Color(0xFFE3EFE2),
    tertiary = Color(0xFFF2C97E), onTertiary = Color(0xFF402E14),
    tertiaryContainer = Color(0xFF493820), onTertiaryContainer = Color(0xFFFFE8B2),
    background = Color(0xFF14221D), onBackground = Color(0xFFE7EEE4),
    surface = Color(0xFF1D2E26), onSurface = Color(0xFFE7EEE4),
    surfaceVariant = Color(0xFF2A3B32), onSurfaceVariant = Color(0xFFBDCBBF),
    outline = Color(0xFF93A899), outlineVariant = Color(0xFF42564A),
    error = Color(0xFFFFB4A9), onError = Color(0xFF552019),
    errorContainer = Color(0xFF5B2B27), onErrorContainer = Color(0xFFFFDAD4),
)

private val baseline = Typography()
private val typography = Typography(
    headlineMedium = baseline.headlineMedium.copy(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black),
    titleLarge = baseline.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
    titleMedium = baseline.titleMedium.copy(fontWeight = FontWeight.Bold),
    labelLarge = baseline.labelLarge.copy(fontWeight = FontWeight.Bold),
)

@Composable
internal fun subjectSurface(label: String): Color {
    val dark = MaterialTheme.colorScheme.surface.luminance() < .25f
    val pair = when (label) {
        "Countries", "Places to visit", "World Heritage" -> 0xFFDCECDD to 0xFF294738
        "Flags" -> 0xFFF9DFDA to 0xFF4C3334
        "Capitals", "Practice challenges", "Daily puzzle" -> 0xFFE9E0F8 to 0xFF3F3654
        "Rivers", "Lakes and reservoirs", "Waterfalls", "Seas", "Oceans", "Polar regions" -> 0xFFD9ECF7 to 0xFF263F50
        "Mountain ranges", "Mountain peaks", "Deserts" -> 0xFFE9DFD1 to 0xFF4B3C2F
        "Volcanoes" -> 0xFFFBE0CD to 0xFF513829
        "Wonders", "Daily challenge" -> 0xFFF9EDC9 to 0xFF4B4027
        else -> 0xFFE7EBDB to 0xFF344539
    }
    return Color(if (dark) pair.second else pair.first)
}

@Composable
fun AtlasTheme(theme: ThemeChoice = ThemeChoice.System, content: @Composable () -> Unit) {
    val dark = when (theme) {
        ThemeChoice.System -> isSystemInDarkTheme()
        ThemeChoice.Light -> false
        ThemeChoice.Dark -> true
    }
    val view = LocalView.current
    val window = (view.context as? Activity)?.window
    SideEffect {
        window?.let {
            WindowCompat.getInsetsController(it, view).apply {
                isAppearanceLightStatusBars = !dark
                isAppearanceLightNavigationBars = !dark
            }
        }
    }
    MaterialTheme(
        colorScheme = if (dark) night else day,
        typography = typography,
        shapes = Shapes(
            small = RoundedCornerShape(12.dp),
            medium = RoundedCornerShape(16.dp),
            large = RoundedCornerShape(20.dp),
        ),
        content = content,
    )
}
