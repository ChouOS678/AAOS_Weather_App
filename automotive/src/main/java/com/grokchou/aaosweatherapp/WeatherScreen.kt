package com.grokchou.aaosweatherapp

import android.Manifest
import androidx.annotation.RequiresPermission
import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.model.Action
import androidx.car.app.model.ActionStrip
import androidx.car.app.model.CarIcon
import androidx.car.app.model.ItemList
import androidx.car.app.model.ListTemplate
import androidx.car.app.model.MessageTemplate
import androidx.car.app.model.Pane
import androidx.car.app.model.PaneTemplate
import androidx.car.app.model.Row
import androidx.car.app.model.Template
import androidx.core.graphics.drawable.IconCompat

private const val DEFAULT_CITY_ID = "101010100"

class WeatherScreen(carContext: CarContext) : Screen(carContext) {
    private val weatherApiManager = WeatherApiManager(carContext)
    private val adviceEngine = DefaultAdviceEngine(carContext)
    private var weatherBundle: WeatherBundle? = null
    private var selectedCityId: String = DEFAULT_CITY_ID
    private var adviceItems: List<AdviceItem> = emptyList()

    private val cityList = listOf(
        "101010100" to "北京",
        "101020100" to "上海",
        "101280101" to "广州",
        "101280601" to "深圳",
        "101030100" to "天津",
        "101190101" to "南京",
        "101210101" to "杭州",
        "101230101" to "厦门"
    )

    init {
        loadWeatherData()
    }

    override fun onGetTemplate(): Template = buildWeatherListTemplate()

    @RequiresPermission(Manifest.permission.ACCESS_NETWORK_STATE)
    private fun loadWeatherData() {
        val placeholderCity = cityList.firstOrNull { it.first == selectedCityId }?.second ?: "数据获取中"
        weatherApiManager.fetchWeather(
            cityId = selectedCityId,
            onSuccess = { bundle ->
                weatherBundle = bundle
                updateDerivedContent(bundle)
                invalidate()
            },
            onFailure = { errorMsg ->
                weatherBundle = WeatherBundle(
                    current = WeatherData(
                        city = placeholderCity,
                        temperature = "",
                        condition = errorMsg,
                        wind = "",
                        humidity = "",
                        feelsLike = "",
                        iconRes = R.drawable.ic_weather_loading
                    ),
                    threeDay = emptyList(),
                    sevenDay = emptyList(),
                    hourlyForecast = emptyList(),
                    sunInfo = SunInfo("--", "--")
                )
                adviceItems = emptyList()
                invalidate()
            }
        )
    }

    private fun buildWeatherListTemplate(): Template {
        val fallbackCity = cityList.firstOrNull { it.first == selectedCityId }?.second ?: "加载中..."
        val bundle = weatherBundle
        val weather = bundle?.current ?: WeatherData(
            city = fallbackCity,
            temperature = "",
            condition = "请稍候",
            wind = "",
            humidity = "",
            feelsLike = "",
            iconRes = R.drawable.ic_weather_loading
        )
        val weatherSummary = listOf(weather.condition, weather.temperature)
            .filter { it.isNotBlank() }
            .joinToString(" · ")
        val astronomySummary = bundle?.sunInfo?.let { "日出 ${it.sunrise} · 日落 ${it.sunset}" } ?: "日出日落计算中"
        val itemListBuilder = ItemList.Builder()
            .addItem(
                Row.Builder()
                    .setTitle("当前城市")
                    .addText("${weather.city} · 点击切换")
                    .setOnClickListener { showCitySelector() }
                    .build()
            )
            .addItem(
                Row.Builder()
                    .setTitle("实时天气")
                    .addText(weatherSummary.ifBlank { "暂无数据" })
                    .addText(astronomySummary)
                    .setImage(
                        CarIcon.Builder(IconCompat.createWithResource(carContext, weather.iconRes)).build(),
                        Row.IMAGE_TYPE_ICON
                    )
                    .build()
            )
            .addItem(
                Row.Builder()
                    .setTitle("风力 / 湿度")
                    .addText(weather.wind.ifBlank { "—" })
                    .addText("湿度 ${weather.humidity.ifBlank { "—" }} · 体感 ${weather.feelsLike.ifBlank { "—" }}")
                    .build()
            )

        val suggestionSummary = adviceItems.firstOrNull()
        val suggestionRow = Row.Builder()
            .setTitle(suggestionSummary?.title ?: "出行建议")
            .addText(suggestionSummary?.message ?: "建议生成中，稍候可查看更多")
            .setImage(
                CarIcon.Builder(
                    IconCompat.createWithResource(
                        carContext,
                        suggestionSummary?.iconRes ?: R.drawable.ic_suggestion_route
                    )
                ).build(),
                Row.IMAGE_TYPE_ICON
            )
        if (adviceItems.isNotEmpty()) {
            suggestionRow.addText("点击查看更多")
            suggestionRow.setBrowsable(true)
            suggestionRow.setOnClickListener { showSuggestionsScreen() }
        }
        itemListBuilder.addItem(suggestionRow.build())

        // Screen Adaptation: Check available width
        val config = carContext.resources.configuration
        val isWideScreen = config.screenWidthDp > 600 // Example threshold for wide screen
        
        val forecastLimit = if (isWideScreen) 5 else 3
        val forecastPreview = bundle?.sevenDay?.take(forecastLimit)?.joinToString(" | ") {
            val dateLabel = it.fxDate.substringAfterLast("-")
            "$dateLabel ${it.textDay} ${it.tempMax}/${it.tempMin}C"
        } ?: "Forecast unavailable"
        val forecastRow = Row.Builder()
            .setTitle("一周天气预报")
            .addText(forecastPreview)
            .setBrowsable(true)
            .setOnClickListener { showForecastScreen() }
            
        if (bundle?.sevenDay?.isNotEmpty() == true) {
             forecastRow.addText(if (isWideScreen) "查看更多" else "点击查看更多")
        }
        itemListBuilder.addItem(forecastRow.build())

        if (weatherBundle != null) {
            itemListBuilder.addItem(
                Row.Builder()
                    .setTitle("天气数据可视化")
                    .addText("24小时温度变化, 3天天气概览 & 7天天气概览")
                    .setBrowsable(true)
                    .setOnClickListener { showChartsScreen() }
                    .build()
            )
        }

        itemListBuilder.addItem(
            Row.Builder()
                .setTitle("刷新数据")
                .addText("点击即可获取最新天气信息")
                .setOnClickListener { loadWeatherData() }
                .build()
        )

        return ListTemplate.Builder()
            .setSingleList(itemListBuilder.build())
            .setTitle("车载天气")
            .setHeaderAction(Action.APP_ICON)
            .setActionStrip(buildActionStrip())
            .build()
    }

    private fun updateDerivedContent(bundle: WeatherBundle) {
        val current = bundle.current
        val temp = parseValue(current.temperature)
        val hum = parseValue(current.humidity)
        val wind = parseValue(current.wind)

        val weatherContext = WeatherContext(
            temperature = temp.toDouble(),
            humidity = hum,
            windSpeed = wind.toDouble(),
            weatherType = current.weatherType,
            precipitationLevel = current.precipitationLevel
        )
        val carContext = CarContextInfo(
            isEngineCold = true,
            hasHeatedSeats = true,
            hasDefrostFunction = true
        )

        adviceItems = adviceEngine.generateAdvice(weatherContext, carContext)
    }

    private fun parseValue(raw: String): Int {
        val match = Regex("(-?\\d+)").find(raw)
        return match?.value?.toIntOrNull() ?: 0
    }



    private fun shiftCity(offset: Int) {
        if (cityList.isEmpty()) return
        val currentIndex = cityList.indexOfFirst { it.first == selectedCityId }.takeIf { it >= 0 } ?: 0
        val newIndex = (currentIndex + offset + cityList.size) % cityList.size
        if (newIndex != currentIndex) {
            selectedCityId = cityList[newIndex].first
            loadWeatherData()
        }
    }

    private fun buildActionStrip(): ActionStrip {
        val prevCityAction = Action.Builder()
            .setIcon(
                CarIcon.Builder(
                    IconCompat.createWithResource(carContext, R.drawable.ic_action_prev)
                ).build()
            )
            .setOnClickListener { shiftCity(-1) }
            .build()

        val nextCityAction = Action.Builder()
            .setIcon(
                CarIcon.Builder(
                    IconCompat.createWithResource(carContext, R.drawable.ic_action_next)
                ).build()
            )
            .setOnClickListener { shiftCity(1) }
            .build()

        return ActionStrip.Builder()
            .addAction(prevCityAction)
            .addAction(nextCityAction)
            .build()
    }

    private fun showSuggestionsScreen() {
        if (adviceItems.isEmpty()) return
        screenManager.push(AdviceListScreen(carContext, adviceItems))
    }

    private fun showForecastScreen() {
        val daily = weatherBundle?.sevenDay ?: emptyList()
        if (daily.isEmpty()) return
        screenManager.push(DailyForecastScreen(carContext, daily))
    }

    private fun showChartsScreen() {
        val bundle = weatherBundle
        if (bundle == null) return
        screenManager.push(WeatherDashboardScreen(carContext, bundle))
    }

    private fun showCitySelector() {
        screenManager.push(
            CitySelectionScreen(
                carContext = carContext,
                cityList = cityList,
                currentCityId = selectedCityId
            ) { cityId ->
                if (selectedCityId != cityId) {
                    selectedCityId = cityId
                    loadWeatherData()
                }
            }
        )
    }

    private class AdviceListScreen(
        carContext: CarContext,
        private val suggestions: List<AdviceItem>
    ) : Screen(carContext) {
        override fun onGetTemplate(): Template {
            val listBuilder = ItemList.Builder()
            if (suggestions.isEmpty()) {
                listBuilder.addItem(
                    Row.Builder()
                        .setTitle("建议生成中")
                        .addText("天气数据同步后稍候再试")
                        .build()
                )
            } else {
                suggestions.forEach { suggestion ->
                    listBuilder.addItem(
                        Row.Builder()
                            .setTitle(suggestion.title)
                            .addText(suggestion.message)
                            .setImage(
                                CarIcon.Builder(
                                    IconCompat.createWithResource(carContext, suggestion.iconRes)
                                ).build(),
                                Row.IMAGE_TYPE_ICON
                            )
                            .build()
                    )
                }
            }
            return ListTemplate.Builder()
                .setTitle("出行建议")
                .setSingleList(listBuilder.build())
                .setHeaderAction(Action.BACK)
                .build()
        }
    }

    private class DailyForecastScreen(
        carContext: CarContext,
        private val forecasts: List<DailyForecast>
    ) : Screen(carContext) {
        override fun onGetTemplate(): Template {
            val listBuilder = ItemList.Builder()
            forecasts.take(6).forEach { daily ->
                val dateLabel = daily.fxDate.substringAfterLast("-")
                val title = "$dateLabel ${daily.textDay}/${daily.textNight}"
                val range = "最高 ${daily.tempMax}℃ · 最低 ${daily.tempMin}℃"
                val wind = "风力 ${daily.windScaleDay}级 / ${daily.windScaleNight}级"
                listBuilder.addItem(
                    Row.Builder()
                        .setTitle(title)
                        .addText(range)
                        .addText(wind)
                        .build()
                )
            }
            return ListTemplate.Builder()
                .setTitle("未来 7 天预报")
                .setSingleList(listBuilder.build())
                .setHeaderAction(Action.BACK)
                .build()
        }
    }

    private class ChartScreen(
        carContext: CarContext,
        private val threeDayIcon: CarIcon?,
        private val sevenDayIcon: CarIcon?,
        private val hourlyIcon: CarIcon?
    ) : Screen(carContext) {

        private var currentChartIndex = 0

        init {
            currentChartIndex = when {
                hourlyIcon != null -> 0
                threeDayIcon != null -> 1
                sevenDayIcon != null -> 2
                else -> 0
            }
        }
        override fun onGetTemplate(): Template {
            // Sanity check: use the simplest MessageTemplate with a safe header action.
            return MessageTemplate.Builder("Debug Mode: If you see this, the connection is fine.")
                .setTitle("Sanity Check")
                .setHeaderAction(Action.APP_ICON)
                .build()
        }
    }

    private class CitySelectionScreen(
        carContext: CarContext,
        private val cityList: List<Pair<String, String>>,
        private val currentCityId: String,
        private val onCitySelected: (String) -> Unit
    ) : Screen(carContext) {
        override fun onGetTemplate(): Template {
            val listBuilder = ItemList.Builder()
            cityList.forEach { (cityId, cityName) ->
                val subtitle = if (cityId == currentCityId) "当前选择" else "点击切换"
                listBuilder.addItem(
                    Row.Builder()
                        .setTitle(cityName)
                        .addText(subtitle)
                        .setOnClickListener {
                            onCitySelected(cityId)
                            screenManager.pop()
                        }
                        .build()
                )
            }
            return ListTemplate.Builder()
                .setTitle("选择城市")
                .setSingleList(listBuilder.build())
                .setHeaderAction(Action.BACK)
                .build()
        }
    }
}
