package com.interview.weatherforecast.feature.detail.component

import androidx.annotation.RawRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.rememberLottieComposition
import com.interview.weatherforecast.core.ui.R
import com.interview.weatherforecast.core.ui.theme.WeatherTheme

/**
 * The one animated element in the app: measurements ruled it out for the scrolling cards, but it is
 * affordable for a single hero on a screen someone sits and reads.
 */
@Composable
internal fun WeatherHero(
    modifier: Modifier = Modifier,
    @RawRes animationRes: Int,
) {
    val composition by rememberLottieComposition(LottieCompositionSpec.RawRes(animationRes))
    LottieAnimation(
        composition = composition,
        iterations = LottieConstants.IterateForever,
        modifier = modifier,
    )
}

@Preview(showBackground = true)
@Composable
fun WeatherHeroPreview() {
    WeatherTheme {
        WeatherHero(animationRes = R.raw.anim_weather_partly_cloudy_day)
    }
}
