package com.interview.weatherforecast.core.ui.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import com.interview.weatherforecast.core.ui.R
import com.interview.weatherforecast.core.ui.theme.WeatherTheme

/**
 * No content description: the condition is either spelled out in words beside the icon, or
 * deliberately left unsaid in the dense rows of hours and days.
 */
@Composable
fun WeatherIcon(
    @DrawableRes iconRes: Int,
    modifier: Modifier = Modifier,
) {
    Image(
        painter = painterResource(iconRes),
        contentDescription = null,
        modifier = modifier,
    )
}

@Preview(showBackground = true)
@Composable
fun WeatherIconPreview() {
    WeatherTheme {
        WeatherIcon(
            iconRes = R.drawable.ic_weather_partly_cloudy_day
        )
    }
}