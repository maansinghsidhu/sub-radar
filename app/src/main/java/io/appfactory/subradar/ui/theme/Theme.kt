package io.appfactory.subradar.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext

@Composable
fun SubRadarTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme =
        when {
            dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                val context = LocalContext.current
                if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            }
            darkTheme -> SubRadarDarkColorScheme
            else -> SubRadarLightColorScheme
        }
    val accents = if (darkTheme) DarkAccents else LightAccents

    CompositionLocalProvider(LocalSubRadarAccents provides accents) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SubRadarTypography,
            shapes = SubRadarShapes,
            content = content,
        )
    }
}

@Composable
fun AppFactoryTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) = SubRadarTheme(
    darkTheme = darkTheme,
    dynamicColor = dynamicColor,
    content = content,
)
