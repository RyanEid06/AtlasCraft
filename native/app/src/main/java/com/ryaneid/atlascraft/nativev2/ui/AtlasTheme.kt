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
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.ryaneid.atlascraft.nativev2.data.ThemeChoice

private val day = lightColorScheme(
    primary = Color(0xFF0B765A),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD9F7E8),
    onPrimaryContainer = Color(0xFF07533F),
    background = Color(0xFFEEF3FB),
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

private val night = darkColorScheme(
    primary = Color(0xFF4BE09A),
    onPrimary = Color(0xFF073123),
    primaryContainer = Color(0xFF123A2B),
    onPrimaryContainer = Color(0xFFABF5CF),
    background = Color(0xFF0D1526),
    onBackground = Color(0xFFEAF0FF),
    surface = Color(0xFF16213A),
    onSurface = Color(0xFFEAF0FF),
    surfaceVariant = Color(0xFF1E2C4D),
    onSurfaceVariant = Color(0xFFB3C1E0),
    outline = Color(0xFF94A4C8),
    outlineVariant = Color(0xFF384767),
    error = Color(0xFFFF8F8F),
    errorContainer = Color(0xFF451D1D),
    onErrorContainer = Color(0xFFFFBEBE),
)

private val baseline = Typography()
private val typography = Typography(
    headlineMedium = baseline.headlineMedium.copy(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black),
    titleLarge = baseline.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
    titleMedium = baseline.titleMedium.copy(fontWeight = FontWeight.Bold),
    labelLarge = baseline.labelLarge.copy(fontWeight = FontWeight.Bold),
)

@Composable
fun AtlasTheme(choice: ThemeChoice, content: @Composable () -> Unit) {
    val dark = when (choice) {
        ThemeChoice.System -> isSystemInDarkTheme()
        ThemeChoice.Dark -> true
        ThemeChoice.Light -> false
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
            large = RoundedCornerShape(22.dp),
        ),
        content = content,
    )
}
