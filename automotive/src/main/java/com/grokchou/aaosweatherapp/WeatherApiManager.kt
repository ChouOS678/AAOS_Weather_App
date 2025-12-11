package com.grokchou.aaosweatherapp

import android.content.Context
import android.net.ConnectivityManager
import android.util.Log
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.ByteArrayInputStream
import java.io.IOException
import java.util.zip.GZIPInputStream
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

class WeatherApiManager(private val context: Context) {
    // 替换为你的 API 凭证（从和风天气控制台获取）
    private val apiHost = "me4ewt55ce.re.qweatherapi.com"
    private val apiKey = "1957ea6a9a4440d9b1c0deb2a409a7ce"
    private val client = OkHttpClient()
    private val gson = Gson()
    private val baseUrl = "https://$apiHost"

    // 城市 ID 映射（可扩展更多城市）
    private val cityIdMap = mapOf(
        "101010100" to "北京",
        "101020100" to "上海",
        "101280101" to "广州",
        "101280601" to "深圳",
        "101030100" to "天津",
        "101190101" to "南京",
        "101210101" to "杭州",
        "101230101" to "厦门"
    )

    fun fetchWeather(cityId: String, onSuccess: (WeatherBundle) -> Unit, onFailure: (String) -> Unit) {
        val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val isConnected = connectivityManager.activeNetworkInfo?.isConnected == true
        if (!isConnected) {
            onFailure("无网络连接，请检查网络")
            return
        }

        GlobalScope.launch(Dispatchers.IO) {
            try {
                // 逐小时天气（24h）
                val hourlyResponse: HourlyApiResponse =
                    requestAndParse("/v7/weather/24h?location=$cityId")
                ensureSuccess(hourlyResponse.code, "weather/24h")
                // 实时天气
                val nowResponse: WeatherApiResponse =
                    requestAndParse("/v7/weather/now?location=$cityId")
                ensureSuccess(nowResponse.code, "weather/now")
                // 3d天气
                val threeDayResponse: DailyApiResponse =
                    requestAndParse("/v7/weather/3d?location=$cityId")
                ensureSuccess(threeDayResponse.code, "weather/3d")
                // 7d天气
                val sevenDayResponse: DailyApiResponse =
                    requestAndParse("/v7/weather/7d?location=$cityId")
                ensureSuccess(sevenDayResponse.code, "weather/7d")

                // 日出日落Astronomy - Use Beijing timezone to avoid past dates
                val beijingZone = ZoneId.of("Asia/Shanghai")
                val todayInCN = LocalDate.now(beijingZone)
                val todayStr = todayInCN.format(DateTimeFormatter.BASIC_ISO_DATE)
                val astronomyResponse: AstronomyApiResponse =
                    requestAndParse("/v7/astronomy/sun?location=$cityId&date=$todayStr")
                ensureSuccess(astronomyResponse.code, "astronomy/sun")

                // 响应参数映射
                val threeDay = threeDayResponse.daily.take(3).map { it.toDailyForecast() }
                val sevenDay = sevenDayResponse.daily.take(7).map { it.toDailyForecast() }
                val hourlyForecast = hourlyResponse.hourly.map { it.toHourlyForecast() }
                
                val sunInfo = SunInfo(
                    sunrise = astronomyResponse.sunrise,
                    sunset = astronomyResponse.sunset
                )

                val nowData = nowResponse.now
                val weatherIconRes = WeatherIconMapper.getIconRes(nowData.text, sunInfo)
                val type = WeatherIconMapper.getWeatherType(nowData.text)
                val precipMm = nowData.precip.toDoubleOrNull() ?: 0.0
                val pLevel = when {
                    precipMm < 2 -> PrecipitationLevel.LIGHT
                    precipMm < 10 -> PrecipitationLevel.MODERATE
                    precipMm < 50 -> PrecipitationLevel.HEAVY
                    else -> PrecipitationLevel.STORM
                }

                val weatherData = WeatherData(
                    city = cityIdMap[cityId] ?: "未知城市",
                    temperature = "${nowData.temp}℃",
                    condition = nowData.text,
                    wind = "${nowData.windScale}级${nowData.windDir}",
                    humidity = "${nowData.humidity}%",
                    feelsLike = "${nowData.feelsLike}℃",
                    iconRes = weatherIconRes,
                    weatherType = type,
                    precipitationLevel = pLevel
                )

                val bundle = WeatherBundle(
                    current = weatherData,
                    threeDay = threeDay,
                    sevenDay = sevenDay,
                    hourlyForecast = hourlyForecast,
                    sunInfo = sunInfo
                )
                
                withContext(Dispatchers.Main) { onSuccess(bundle) }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    onFailure("异常：${e.message ?: "未知错误"}")
                }
            }
        }
    }
// 请求参数
private inline fun <reified T> requestAndParse(path: String): T {
    val fullUrl = "$baseUrl$path"

    // 暂时不要打码，先完整看到 URL
    Log.d("WEATHER_DEBUG", "Requesting URL: $fullUrl")

    val request = Request.Builder()
        .url(fullUrl)
        .addHeader("Accept-Encoding", "gzip")
        .addHeader("X-QW-Api-Key", apiKey)
        .build()

    client.newCall(request).execute().use { response ->
        val responseCode = response.code
        Log.d("WEATHER_DEBUG", "Response code: $responseCode for $fullUrl")

        if (responseCode == 400) {
            val bodyBytes = response.body?.byteStream()?.readBytes()
            val bodyStr = if (bodyBytes != null) {
                try {
                    // 先尝试当 gzip 解
                    decompressGzip(bodyBytes).toString(Charsets.UTF_8)
                } catch (e: Exception) {
                    // 不是 gzip 就直接当文本
                    bodyBytes.toString(Charsets.UTF_8)
                }
            } else {
                "【无响应体】"
            }

            Log.e(
                "WEATHER_DEBUG",
                "API 400 on URL: $fullUrl\nError Body: $bodyStr"
            )

            throw IOException("API 400 错误 - 见日志")
        }

        if (!response.isSuccessful) {
            throw IOException("请求失败：状态码 ${response.code}，URL: $fullUrl")
        }

        val responseBody = response.body?.byteStream() ?: throw IOException("无响应数据")
        val responseStr = decompressGzip(responseBody.readBytes()).toString(Charsets.UTF_8)
        return gson.fromJson(responseStr, T::class.java)
    }
}


    private fun ensureSuccess(code: String, endpoint: String) {
        if (code != "200") {
            throw IOException("API 错误：$endpoint 返回 $code")
        }
    }

    private fun decompressGzip(compressedData: ByteArray): ByteArray {
        return GZIPInputStream(ByteArrayInputStream(compressedData)).use { inputStream ->
            inputStream.readBytes()
        }
    }

    private fun DailyData.toDailyForecast(): DailyForecast {
        return DailyForecast(
            fxDate = fxDate,
            textDay = textDay,
            textNight = textNight,
            tempMax = tempMax,
            tempMin = tempMin,
            iconDay = iconDay,
            iconNight = iconNight,
            windScaleDay = windScaleDay,
            windScaleNight = windScaleNight,
            sunrise = sunrise,
            sunset = sunset
        )
    }

    private fun HourlyData.toHourlyForecast(): HourlyForecast {
        return HourlyForecast(
            fxTime = fxTime,
            temp = temp,
            text = text,
            icon = icon,
            windDir = windDir,
            windScale = windScale
        )
    }
}
