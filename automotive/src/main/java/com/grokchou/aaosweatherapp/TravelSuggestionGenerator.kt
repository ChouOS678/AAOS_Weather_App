
package com.grokchou.aaosweatherapp

import android.content.Context
import kotlin.math.abs

class DefaultAdviceEngine(private val context: Context) : AdviceEngine {

    override fun generateAdvice(
        weather: WeatherContext,
        car: CarContextInfo
    ): List<AdviceItem> {
        val suggestions = mutableListOf<AdviceItem>()
        val temp = weather.temperature.toInt()
        
        // Clothing Advice
        suggestions += outfitAdvice(temp, weather)

        // Car Usage Advice
        suggestions += carAdvice(temp, weather, car)

        // Road Safety Advice
        suggestions += roadAdvice(weather)

        return suggestions
    }

    private fun outfitAdvice(temp: Int, weather: WeatherContext): AdviceItem {
        val humidity = weather.humidity
        val description = when {
            temp <= 5 -> "气温低至 ${temp}℃，建议穿着厚外套或羽绒服，配合围巾手套保暖。"
            temp <= 15 -> "${temp}℃，薄外套+长裤舒适，早晚可加穿针织开衫。"
            temp <= 25 -> "舒适的 ${temp}℃，可选择轻薄上衣。若湿度 ${humidity}% 偏高建议备一件速干外套。"
            else -> "高温 ${temp}℃，建议短袖+透气面料，备遮阳帽并适当补水。"
        }
        val title = when {
            temp <= 5 -> "防寒穿搭"
            temp <= 15 -> "温差穿搭"
            temp <= 25 -> "舒适穿搭"
            else -> "清爽穿搭"
        }
        return AdviceItem(
            category = AdviceCategory.CLOTHING,
            title = title,
            message = description,
            iconRes = R.drawable.ic_suggestion_outfit // Ensure this resource exists
        )
    }

    private fun carAdvice(temp: Int, weather: WeatherContext, car: CarContextInfo): AdviceItem {
        val type = weather.weatherType
        val description = when {
            temp <= 0 || type == WeatherType.SNOW -> {
                if (car.isEngineCold) "低温或降雪天气，建议提前热车 10 分钟，并检查除霜/胎压。"
                else "路面可能湿滑，请小心驾驶。"
            }
            type == WeatherType.RAIN -> "降雨天气，下车注意积水；及时开启自动除雾保持视野。"
            // abs(upcomingLow - temp) >= 8 -> "昼夜温差大..." // Logic needs forecast data which isn't in WeatherContext currently, skipping or assuming check
            else -> "当前天气平稳，仍建议每次行车前进行胎压和油量巡检。"
        }
        val title = when {
            temp <= 0 || type == WeatherType.SNOW -> "极寒用车"
            type == WeatherType.RAIN -> "雨天用车"
            else -> "日常用车"
        }
        return AdviceItem(
            category = AdviceCategory.CAR_USAGE,
            title = title,
            message = description,
            iconRes = R.drawable.ic_suggestion_car // Ensure this resource exists
        )
    }

    private fun roadAdvice(weather: WeatherContext): AdviceItem {
        val windScale = weather.windSpeed.toInt()
        val type = weather.weatherType
        
        val description = when {
            windScale >= 6 && type == WeatherType.RAIN -> "大雨伴随 ${windScale}级大风，建议避开高架和桥梁，注意侧风。"
            windScale >= 6 -> "风力 ${windScale}级，避免长时间并线或超车，稳住方向盘。"
            type == WeatherType.FOG || type == WeatherType.UNKNOWN -> "能见度受限，请使用雾灯+近光灯，并保持车距。" // Simple mapping for now
            type == WeatherType.SNOW -> "路面可能结冰，降低车速并延长刹车距离。"
            else -> "路况正常，注意与前车保持 3 秒以上安全距离。"
        }
        val title = when {
            windScale >= 6 -> "风力提醒"
            type == WeatherType.FOG -> "能见度提醒"
            type == WeatherType.SNOW -> "冰雪提醒"
            type == WeatherType.RAIN -> "湿滑提醒"
            else -> "路况提醒"
        }
        return AdviceItem(
            category = AdviceCategory.ROAD_SAFETY,
            title = title,
            message = description,
            iconRes = R.drawable.ic_suggestion_route // Ensure this resource exists
        )
    }
}
