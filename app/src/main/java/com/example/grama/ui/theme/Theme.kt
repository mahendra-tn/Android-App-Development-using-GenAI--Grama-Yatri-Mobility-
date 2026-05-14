package com.example.grama.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = Forest80,
    secondary = Sky80,
    tertiary = Amber80,
    background = Color(0xFF101711),
    surface = Color(0xFF172019),
    surfaceVariant = Color(0xFF2C362E),
    onPrimary = Color(0xFF00391F),
    onSecondary = Color(0xFF003544),
    onBackground = Color(0xFFE8F0E8),
    onSurface = Color(0xFFE8F0E8)
)

private val LightColorScheme = lightColorScheme(
    primary = Forest40,
    secondary = Sky40,
    tertiary = Amber40,
    background = SoftPaper,
    surface = Color.White,
    surfaceVariant = FieldMist,
    onPrimary = Color.White,
    onSecondary = Color.White,
    onTertiary = Color.White,
    onBackground = Ink,
    onSurface = Ink,
    primaryContainer = Color(0xFFD8F2DE),
    onPrimaryContainer = Color(0xFF073B24),
    secondaryContainer = Color(0xFFD7F0F7),
    onSecondaryContainer = Color(0xFF073544),
    tertiaryContainer = WarningSoft,
    onTertiaryContainer = Color(0xFF382A00),
    errorContainer = ErrorSoft
)

@Composable
fun GRAMATheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
