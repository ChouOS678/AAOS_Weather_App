package com.grokchou.aaosweatherapp

import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

// 天气数据模型（适配和风天气 v7/weather/now 接口）
data class WeatherData(
    val city: String, // 城市名称
    val temperature: String, // 温度（如 "25℃"）
    val condition: String, // 天气状况（如 "晴"）
    val wind: String, // 风力风向（如 "3级西北风"）
    val humidity: String, // 湿度（如 "45%"）
    val feelsLike: String, // 体感温度（如 "26℃"）
    val iconRes: Int, // 资源 ID 由 WeatherIconMapper 负责映射
    val weatherType: WeatherType = WeatherType.UNKNOWN,
    val precipitationLevel: PrecipitationLevel? = null
)

data class WeatherBundle(
    val current: WeatherData,
    val threeDay: List<DailyForecast>,
    val sevenDay: List<DailyForecast>,
    val hourlyForecast: List<HourlyForecast>, // Added hourly forecast
    val sunInfo: SunInfo
)
// 和风天气 API 响应外层结构
data class WeatherApiResponse(
    val code: String, // 响应状态码（200=成功）
    val now: NowData, // 实时天气数据
    val refer: ReferData // 参考信息（无需展示）
)
// 实时天气核心字段
data class NowData(
    val temp: String, // 温度
    val text: String, // 天气状况
    val windDir: String, // 风向
    val windScale: String, // 风力
    val humidity: String, // 湿度
    val feelsLike: String, // 体感温度
    val precip: String = "0.0" // 降水量
)
// 参考信息（API 文档要求保留，无需处理）
data class ReferData(
    val sources: List<String>,
    val license: List<String>
)

data class DailyForecast(
    val fxDate: String,
    val textDay: String,
    val textNight: String,
    val tempMax: String,
    val tempMin: String,
    val iconDay: String,
    val iconNight: String,
    val windScaleDay: String,
    val windScaleNight: String,
    val sunrise: String,
    val sunset: String
)


data class DailyApiResponse(
    val code: String,
    val daily: List<DailyData>
)

data class DailyData(
    val fxDate: String,
    val textDay: String,
    val textNight: String,
    val tempMax: String,
    val tempMin: String,
    val iconDay: String,
    val iconNight: String,
    val windScaleDay: String,
    val windScaleNight: String,
    val sunrise: String,
    val sunset: String
)

data class HourlyForecast(
    val fxTime: String,
    val temp: String,
    val text: String,
    val icon: String,
    val windDir: String,
    val windScale: String
)

data class HourlyApiResponse(
    val code: String,
    val hourly: List<HourlyData>
)

data class HourlyData(
    val fxTime: String,
    val temp: String,
    val icon: String,
    val text: String,
    val windDir: String,
    val windScale: String
)

data class AstronomyApiResponse(
    val code: String,
    val sunrise: String,
    val sunset: String
)

data class SunInfo(
    val sunrise: String,
    val sunset: String
)

data class WeatherContext(
    val temperature: Double,
    val humidity: Int,
    val windSpeed: Double,
    val weatherType: WeatherType,
    val precipitationLevel: PrecipitationLevel?,
    val location: android.location.Location? = null
)

enum class RoadType {
    HIGHWAY, VIADUCT, CITY, UNKNOWN
}

data class CarContextInfo(
    val isEngineCold: Boolean = false,
    val hasHeatedSeats: Boolean = false,
    val hasDefrostFunction: Boolean = false,
    val roadType: RoadType? = null
)

object WeatherIconMapper {
    private val timeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

    fun getIconRes(weatherText: String, sunInfo: SunInfo? = null): Int {
        val normalized = weatherText.trim()
        val text = if (normalized.isBlank()) "晴" else normalized
        val lowerText = text.lowercase(Locale.CHINA)
        val isNight = isNightTime(sunInfo)

        return when {
            text.contains("暴雪") || text.contains("大雪") -> R.drawable.ic_weather_snow
            text.contains("雪") -> R.drawable.ic_weather_snow
            text.contains("冰雹") -> R.drawable.ic_weather_snow
            text.contains("雷电") || text.contains("雷阵雨") -> R.drawable.ic_weather_thunder
            text.contains("暴雨") -> R.drawable.ic_weather_rain_storm
            text.contains("大雨") -> R.drawable.ic_weather_rain_heavy
            text.contains("中雨") -> R.drawable.ic_weather_rain_medium
            text.contains("阵雨") || text.contains("小雨") -> R.drawable.ic_weather_rain_light
            text.contains("雨") -> R.drawable.ic_weather_rain_medium
            lowerText.contains("风") && !lowerText.contains("微风") -> R.drawable.ic_weather_wind
            text.contains("雾") || text.contains("霾") || text.contains("沙") -> R.drawable.ic_weather_fog
            text.contains("阴") -> if (isNight) R.drawable.ic_weather_cloud_night else R.drawable.ic_weather_cloud_day
            text.contains("多云") || text.contains("云") -> if (isNight) R.drawable.ic_weather_cloud_night else R.drawable.ic_weather_cloud_day
            text.contains("晴") -> if (isNight) R.drawable.ic_weather_sun_night else R.drawable.ic_weather_sun_day
            else -> if (isNight) R.drawable.ic_weather_sun_night else R.drawable.ic_weather_sun_day
        }
    }

    fun getWeatherType(text: String): WeatherType {
        val normalized = text.trim()
        val t = if (normalized.isBlank()) "晴" else normalized
        val lower = t.lowercase(Locale.CHINA)
        return when {
             t.contains("暴雪") || t.contains("大雪") || t.contains("雪") || t.contains("冰雹") -> WeatherType.SNOW
             t.contains("雷") -> WeatherType.STORM
             t.contains("雨") -> WeatherType.RAIN
             lower.contains("风") && !lower.contains("微风") -> WeatherType.WIND
             t.contains("雾") || t.contains("霾") || t.contains("沙") -> WeatherType.FOG
             t.contains("阴") -> WeatherType.OVERCAST
             t.contains("多云") || t.contains("云") -> WeatherType.CLOUDY
             t.contains("晴") -> WeatherType.SUNNY
             else -> WeatherType.UNKNOWN
        }
    }

    private fun isNightTime(sunInfo: SunInfo?): Boolean {
        if (sunInfo == null) return false

        return try {
            // QWeather Astronomy API returns format like "2021-11-16T06:58+08:00" or just "06:58" depending on endpoint/version. 
            // The daily API returned "06:58", astronomy often returns ISO. Let's handle both or robustly parse.
            // Assuming ISO from astronomy API based on typical usage, or just HH:mm if simplified.
            // Actually, looks like QWeather /v7/astronomy/sun returns ISO8601 usually.
            
            val sunTimeFormatter = if (sunInfo.sunrise.contains("T")) java.time.format.DateTimeFormatter.ISO_OFFSET_DATE_TIME else DateTimeFormatter.ofPattern("HH:mm")

            val sunrise = LocalTime.parse(sunInfo.sunrise, sunTimeFormatter)
            val sunset = LocalTime.parse(sunInfo.sunset, sunTimeFormatter)
            val now = LocalTime.now()
            
            // isNight = NOT isDaytime
            // isDaytime = now after sunrise AND now before sunset
            val isDay = now.isAfter(sunrise) && now.isBefore(sunset)
            !isDay
        } catch (_: Exception) {
            // Fallback to simple 6am-6pm if parse fails
            val hour = LocalTime.now().hour
            hour < 6 || hour >= 18
        }
    }
}
