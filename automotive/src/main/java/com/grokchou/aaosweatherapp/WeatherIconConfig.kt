package com.grokchou.aaosweatherapp

data class WeatherIconConfig(
    val lottieResDay: Int?,
    val lottieResNight: Int?,
    val fallbackDrawable: Int
)

interface WeatherIconProvider {
    fun getIcon(
        type: WeatherType,
        level: PrecipitationLevel?,
        isDay: Boolean
    ): WeatherIconConfig
    
    fun getCarIconRes(
        type: WeatherType,
        level: PrecipitationLevel?,
        isDay: Boolean
    ): Int
}
