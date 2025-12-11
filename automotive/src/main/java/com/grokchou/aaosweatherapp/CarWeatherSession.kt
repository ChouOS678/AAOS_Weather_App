package com.grokchou.aaosweatherapp

import android.content.Intent
import androidx.car.app.Screen
import androidx.car.app.Session

/**
 * Entry point for the Android Auto experience. Each car host connection gets a fresh session that
 * creates the initial screen to present to the driver.
 */
class CarWeatherSession : Session() {
    override fun onCreateScreen(intent: Intent): Screen {
        return WeatherScreen(carContext)
    }
}
