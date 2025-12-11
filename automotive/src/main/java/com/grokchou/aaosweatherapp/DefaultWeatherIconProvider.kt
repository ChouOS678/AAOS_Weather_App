package com.grokchou.aaosweatherapp

import android.content.Context

class DefaultWeatherIconProvider : WeatherIconProvider {

    override fun getIcon(
        type: WeatherType,
        level: PrecipitationLevel?,
        isDay: Boolean
    ): WeatherIconConfig {
        // Implement mapping logic here
        // For now, return placeholders or use basic mapping
        val fallback = getCarIconRes(type, level, isDay)
        
        // TODO: Map to actual Lottie resources when available
        // val dayLottie = ...
        // val nightLottie = ...
        
        return WeatherIconConfig(
            lottieResDay = null, // R.raw.weather_sunny_day
            lottieResNight = null, // R.raw.weather_sunny_night
            fallbackDrawable = fallback
        )
    }

    override fun getCarIconRes(
        type: WeatherType,
        level: PrecipitationLevel?,
        isDay: Boolean
    ): Int {
         return when (type) {
            WeatherType.SUNNY -> if (isDay) R.drawable.ic_weather_sun_day else R.drawable.ic_weather_sun_night
            WeatherType.CLOUDY -> if (isDay) R.drawable.ic_weather_cloud_day else R.drawable.ic_weather_cloud_night
            WeatherType.OVERCAST -> R.drawable.ic_weather_cloud_day // Assuming same icon for now
            WeatherType.RAIN -> {
                when (level) {
                   PrecipitationLevel.LIGHT, PrecipitationLevel.MODERATE -> R.drawable.ic_weather_rain_light
                   PrecipitationLevel.HEAVY -> R.drawable.ic_weather_rain_medium
                   PrecipitationLevel.STORM -> R.drawable.ic_weather_rain_heavy
                   else -> R.drawable.ic_weather_rain_medium
                }
            }
            WeatherType.SNOW -> R.drawable.ic_weather_snow
            WeatherType.STORM -> R.drawable.ic_weather_thunder
            WeatherType.FOG -> R.drawable.ic_weather_fog
            WeatherType.WIND -> R.drawable.ic_weather_wind
            else -> R.drawable.ic_weather_sun_day
        }
    }
}
