package com.interview.weatherforecast.core.ui.provider

import androidx.annotation.DrawableRes
import androidx.annotation.RawRes
import com.interview.weatherforecast.core.domain.model.WeatherCondition
import com.interview.weatherforecast.core.ui.R

/**
 * The three asset sets are not filename-interchangeable: icons and animations name `CLOUDY`
 * `overcast` and ship one file for the four conditions that look the same after dark.
 */
class WeatherDrawableProviderImpl : WeatherDrawableProvider {

    @DrawableRes
    override fun icon(condition: WeatherCondition, isDay: Boolean): Int = when (condition) {
        WeatherCondition.CLEAR ->
            if (isDay) R.drawable.ic_weather_clear_day else R.drawable.ic_weather_clear_night

        WeatherCondition.PARTLY_CLOUDY ->
            if (isDay) {
                R.drawable.ic_weather_partly_cloudy_day
            } else {
                R.drawable.ic_weather_partly_cloudy_night
            }

        WeatherCondition.CLOUDY ->
            if (isDay) R.drawable.ic_weather_overcast_day else R.drawable.ic_weather_overcast_night

        WeatherCondition.FOG ->
            if (isDay) R.drawable.ic_weather_fog_day else R.drawable.ic_weather_fog_night

        WeatherCondition.DRIZZLE -> R.drawable.ic_weather_drizzle
        WeatherCondition.RAIN -> R.drawable.ic_weather_rain
        WeatherCondition.SNOW -> R.drawable.ic_weather_snow

        WeatherCondition.THUNDERSTORM ->
            if (isDay) {
                R.drawable.ic_weather_thunderstorms_day
            } else {
                R.drawable.ic_weather_thunderstorms_night
            }

        WeatherCondition.UNKNOWN -> R.drawable.ic_weather_not_available
    }

    @DrawableRes
    override fun background(condition: WeatherCondition, isDay: Boolean): Int = when (condition) {
        WeatherCondition.CLEAR ->
            if (isDay) R.drawable.bg_weather_clear_day else R.drawable.bg_weather_clear_night

        WeatherCondition.PARTLY_CLOUDY ->
            if (isDay) {
                R.drawable.bg_weather_partly_cloudy_day
            } else {
                R.drawable.bg_weather_partly_cloudy_night
            }

        WeatherCondition.CLOUDY ->
            if (isDay) R.drawable.bg_weather_cloudy_day else R.drawable.bg_weather_cloudy_night

        WeatherCondition.FOG ->
            if (isDay) R.drawable.bg_weather_fog_day else R.drawable.bg_weather_fog_night

        WeatherCondition.DRIZZLE ->
            if (isDay) R.drawable.bg_weather_drizzle_day else R.drawable.bg_weather_drizzle_night

        WeatherCondition.RAIN ->
            if (isDay) R.drawable.bg_weather_rain_day else R.drawable.bg_weather_rain_night

        WeatherCondition.SNOW ->
            if (isDay) R.drawable.bg_weather_snow_day else R.drawable.bg_weather_snow_night

        WeatherCondition.THUNDERSTORM ->
            if (isDay) {
                R.drawable.bg_weather_thunderstorm_day
            } else {
                R.drawable.bg_weather_thunderstorm_night
            }

        WeatherCondition.UNKNOWN ->
            if (isDay) R.drawable.bg_weather_unknown_day else R.drawable.bg_weather_unknown_night
    }

    @RawRes
    override fun animation(condition: WeatherCondition, isDay: Boolean): Int = when (condition) {
        WeatherCondition.CLEAR ->
            if (isDay) R.raw.anim_weather_clear_day else R.raw.anim_weather_clear_night

        WeatherCondition.PARTLY_CLOUDY ->
            if (isDay) {
                R.raw.anim_weather_partly_cloudy_day
            } else {
                R.raw.anim_weather_partly_cloudy_night
            }

        WeatherCondition.CLOUDY ->
            if (isDay) R.raw.anim_weather_overcast_day else R.raw.anim_weather_overcast_night

        WeatherCondition.FOG ->
            if (isDay) R.raw.anim_weather_fog_day else R.raw.anim_weather_fog_night

        WeatherCondition.DRIZZLE -> R.raw.anim_weather_drizzle
        WeatherCondition.RAIN -> R.raw.anim_weather_rain
        WeatherCondition.SNOW -> R.raw.anim_weather_snow

        WeatherCondition.THUNDERSTORM ->
            if (isDay) {
                R.raw.anim_weather_thunderstorms_day
            } else {
                R.raw.anim_weather_thunderstorms_night
            }

        WeatherCondition.UNKNOWN -> R.raw.anim_weather_not_available
    }
}
