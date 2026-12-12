package com.ryaneid.atlascraft.nativev2.ui

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

internal val atlasNavy = Color(0xFF123257)

private val day = lightColorScheme(
    primary = Color(0xFF0969DA),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE2EFFC),
    onPrimaryContainer = atlasNavy,
    secondaryContainer = Color(0xFFE2EFFC),
    onSecondaryContainer = atlasNavy,
    background = Color(0xFFF2F6FC),
    onBackground = Color(0xFF16213A),
    surface = Color.White,
    onSurface = Color(0xFF16213A),
    surfaceVariant = Color(0xFFE9F0FC),
    onSurfaceVariant = Color(0xFF4B5A76),
    outline = Color(0xFF657491),
    outlineVariant = Color(0xFFDBE4F3),
    error = Color(0xFFC62F2F),
    errorContainer = Color(0xFFFFE1E1),
    onErrorContainer = Color(0xFF8A1F1F),
)

private val baseline = Typography()
private val typography = Typography(
    headlineMedium = baseline.headlineMedium.copy(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black),
    titleLarge = baseline.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
    titleMedium = baseline.titleMedium.copy(fontWeight = FontWeight.Bold),
    labelLarge = baseline.labelLarge.copy(fontWeight = FontWeight.Bold),
)

@Composable
fun AtlasTheme(content: @Composable () -> Unit) {
    val view = LocalView.current
    val window = (view.context as? Activity)?.window
    SideEffect {
        window?.let {
            WindowCompat.getInsetsController(it, view).apply {
                isAppearanceLightStatusBars = false
                isAppearanceLightNavigationBars = true
            }
        }
    }
    MaterialTheme(
        colorScheme = day,
        typography = typography,
        shapes = Shapes(
            small = RoundedCornerShape(12.dp),
            medium = RoundedCornerShape(16.dp),
            large = RoundedCornerShape(22.dp),
        ),
        content = content,
    )
}
