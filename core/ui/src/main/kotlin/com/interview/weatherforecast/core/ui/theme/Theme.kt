package com.interview.weatherforecast.core.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

/**
 * Dark only. The eighteen card backgrounds keep their sky dark in every condition so that white
 * text clears contrast anywhere the motif is not, and no light-theme set of them exists.
 */
private val WeatherColorScheme = darkColorScheme(
    primary = Sun,
    onPrimary = SkyDeep,
    secondary = Azure,
    onSecondary = SkyDeep,
    tertiary = Slate,
    onTertiary = SkyDeep,
    background = SkyDeep,
    onBackground = Frost,
    surface = SkySurface,
    onSurface = Frost,
    surfaceVariant = SkyRaised,
    onSurfaceVariant = Slate,
    outline = Slate,
    error = Ember,
    onError = SkyDeep,
)

@Composable
fun WeatherTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = WeatherColorScheme,
        typography = WeatherTypography,
        shapes = WeatherShapes,
        content = content,
    )
}
