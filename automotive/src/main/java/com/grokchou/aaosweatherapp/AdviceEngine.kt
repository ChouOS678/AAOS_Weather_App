package com.grokchou.aaosweatherapp

import androidx.annotation.DrawableRes

enum class AdviceCategory {
    CLOTHING, CAR_USAGE, ROAD_SAFETY
}

data class AdviceItem(
    val category: AdviceCategory,
    val title: String,
    val message: String,
    @DrawableRes val iconRes: Int
)

interface AdviceEngine {
    fun generateAdvice(
        weather: WeatherContext,
        car: CarContextInfo
    ): List<AdviceItem>
}
