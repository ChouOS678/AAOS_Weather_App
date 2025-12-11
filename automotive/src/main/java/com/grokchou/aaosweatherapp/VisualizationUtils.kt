package com.grokchou.aaosweatherapp

import kotlin.math.roundToInt

/**
 * Utility functions for text-based data visualization in AAOS Car App templates.
 */
object VisualizationUtils {
    
    private val SPARKLINE_CHARS = arrayOf("▁", "▂", "▃", "▄", "▅", "▆", "▇", "█")
    
    /**
     * Builds a sparkline string from hourly temperature data.
     * Uses unicode block characters to represent temperature variations.
     * 
     * @param hourly List of hourly forecasts (up to 24 items)
     * @return Sparkline string with min/max info
     */
    fun buildSparkline(hourly: List<HourlyForecast>): String {
        if (hourly.isEmpty()) return "无数据"
        
        val temps = hourly.mapNotNull { it.temp.toFloatOrNull() }
        if (temps.isEmpty()) return "数据无效"
        
        val minTemp = temps.minOrNull() ?: 0f
        val maxTemp = temps.maxOrNull() ?: 0f
        val range = maxTemp - minTemp
        
        val sparkline = if (range < 0.1f) {
            // All temperatures are similar
            SPARKLINE_CHARS[4].repeat(temps.size.coerceAtMost(24))
        } else {
            temps.take(24).joinToString("") { temp ->
                val normalized = ((temp - minTemp) / range * (SPARKLINE_CHARS.size - 1)).roundToInt()
                val index = normalized.coerceIn(0, SPARKLINE_CHARS.size - 1)
                SPARKLINE_CHARS[index]
            }
        }
        
        return "$sparkline\n最低 ${minTemp.roundToInt()}℃ | 最高 ${maxTemp.roundToInt()}℃"
    }
    
    /**
     * Builds a visual temperature range bar for a single day.
     * Uses block characters to show the relative range.
     * 
     * @param tempMin Minimum temperature
     * @param tempMax Maximum temperature
     * @param globalMin Global minimum across all days (for normalization)
     * @param globalMax Global maximum across all days (for normalization)
     * @return Visual bar string
     */
    fun buildTemperatureBar(
        tempMin: Float,
        tempMax: Float,
        globalMin: Float,
        globalMax: Float
    ): String {
        val totalRange = globalMax - globalMin
        if (totalRange < 0.1f) return "━".repeat(10)
        
        val barWidth = 20
        val startPos = ((tempMin - globalMin) / totalRange * barWidth).roundToInt().coerceIn(0, barWidth)
        val endPos = ((tempMax - globalMin) / totalRange * barWidth).roundToInt().coerceIn(0, barWidth)
        
        return buildString {
            repeat(barWidth) { pos ->
                when {
                    pos < startPos -> append("░")
                    pos >= startPos && pos <= endPos -> append("█")
                    else -> append("░")
                }
            }
        }
    }
    
    /**
     * Formats a simple weather icon emoji based on weather text.
     */
    fun getWeatherEmoji(weatherText: String): String {
        return when {
            weatherText.contains("雪") -> "❄️"
            weatherText.contains("雨") -> "🌧️"
            weatherText.contains("雷") -> "⛈️"
            weatherText.contains("阴") -> "☁️"
            weatherText.contains("云") -> "⛅"
            weatherText.contains("晴") -> "☀️"
            weatherText.contains("雾") || weatherText.contains("霾") -> "🌫️"
            else -> "🌤️"
        }
    }
}
