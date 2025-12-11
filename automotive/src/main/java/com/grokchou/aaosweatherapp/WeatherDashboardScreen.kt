package com.grokchou.aaosweatherapp

import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.model.Action
import androidx.car.app.model.ItemList
import androidx.car.app.model.ListTemplate
import androidx.car.app.model.Row
import androidx.car.app.model.Template

/**
 * Weather Dashboard Screen with text-based data visualizations.
 * Displays 24-hour temperature trend and 7-day forecast using unicode characters.
 */
class WeatherDashboardScreen(
    carContext: CarContext,
    private val weatherBundle: WeatherBundle?
) : Screen(carContext) {

    override fun onGetTemplate(): Template {
        val listBuilder = ItemList.Builder()

        if (weatherBundle == null) {
            listBuilder.addItem(
                Row.Builder()
                    .setTitle("数据加载中")
                    .addText("请返回主界面刷新数据")
                    .build()
            )
        } else {
            // Section 1: 24-hour temperature trend
            add24HourSection(listBuilder)
            
            // Section 2: 7-day forecast with visual bars
            add7DaySection(listBuilder)
        }

        return ListTemplate.Builder()
            .setTitle("天气数据可视化")
            .setSingleList(listBuilder.build())
            .setHeaderAction(Action.BACK)
            .build()
    }

    private fun add24HourSection(listBuilder: ItemList.Builder) {
        val hourly = weatherBundle?.hourlyForecast ?: emptyList()
        
        if (hourly.isEmpty()) {
            listBuilder.addItem(
                Row.Builder()
                    .setTitle("24 小时气温趋势")
                    .addText("暂无数据")
                    .build()
            )
            return
        }

        val sparklineText = VisualizationUtils.buildSparkline(hourly)
        val currentTemp = hourly.firstOrNull()?.temp ?: "--"
        
        listBuilder.addItem(
            Row.Builder()
                .setTitle("24 小时气温趋势")
                .addText("当前温度: ${currentTemp}℃")
                .addText(sparklineText)
                .build()
        )
    }

    private fun add7DaySection(listBuilder: ItemList.Builder) {
        val daily = weatherBundle?.sevenDay ?: emptyList()
        
        if (daily.isEmpty()) {
            listBuilder.addItem(
                Row.Builder()
                    .setTitle("7 天预报")
                    .addText("暂无数据")
                    .build()
            )
            return
        }

        // Calculate global min/max for normalization
        val allMins = daily.mapNotNull { it.tempMin.toFloatOrNull() }
        val allMaxs = daily.mapNotNull { it.tempMax.toFloatOrNull() }
        val globalMin = allMins.minOrNull() ?: 0f
        val globalMax = allMaxs.maxOrNull() ?: 0f

        daily.take(7).forEach { forecast ->
            val date = forecast.fxDate.substringAfterLast("-")
            val tempMin = forecast.tempMin.toFloatOrNull() ?: 0f
            val tempMax = forecast.tempMax.toFloatOrNull() ?: 0f
            
            val bar = VisualizationUtils.buildTemperatureBar(
                tempMin, tempMax, globalMin, globalMax
            )
            val emoji = VisualizationUtils.getWeatherEmoji(forecast.textDay)
            
            listBuilder.addItem(
                Row.Builder()
                    .setTitle("$date 日 $emoji ${forecast.textDay}")
                    .addText("${tempMin.toInt()}℃ ~ ${tempMax.toInt()}℃")
                    .addText(bar)
                    .build()
            )
        }
    }
}
