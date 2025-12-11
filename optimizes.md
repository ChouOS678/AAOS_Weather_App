## AAOS 车载天气 App 功能技术方案（Android 技术视角）

一、核心创新功能
--------

### 1. 动态天气图标模块（Weather Icon Animation Module）

#### 1.1 功能目标

在 AAOS 车载环境中，基于实时天气与昼夜状态，渲染动态天气图标并支持同一天气类型的多强度表现。

#### 1.2 主要技术方案

1. **天气图标组件设计**
   
   * 定义统一的天气状态枚举与强度枚举：
        enum class WeatherType {
     
            SUNNY, CLOUDY, RAIN, SNOW, WIND, STORM, FOG, // ...
     
        }
        enum class PrecipitationLevel {
     
            LIGHT, MODERATE, HEAVY, STORM
     
        }
* 定义图标资源映射表：
  
      data class WeatherIconConfig(
          val lottieResDay: Int?,     // 白天 Lottie 动画资源
          val lottieResNight: Int?,   // 夜间 Lottie 动画资源
          val fallbackDrawable: Int   // 无法播放动画时的静态图
      )
      
      interface WeatherIconProvider {
          fun getIcon(
              type: WeatherType,
              level: PrecipitationLevel?,
              isDay: Boolean
          ): WeatherIconConfig
      }
2. **动画实现**
   
   * **首选 Lottie**：
     
     * 引入依赖：  
       `implementation "com.airbnb.android:lottie:<version>"`
     
     * 使用 `LottieAnimationView` 作为天气图标 View：
          <com.airbnb.lottie.LottieAnimationView
       
              android:id="@+id/weatherIcon"
              android:layout_width="48dp"
              android:layout_height="48dp"
              app:lottie_autoPlay="true"
              app:lottie_loop="true" />
     
     * 运行时根据 `WeatherIconConfig` 设置动画：
          fun LottieAnimationView.applyConfig(config: WeatherIconConfig) {
       
              val res = if (isDayMode) config.lottieResDay else config.lottieResNight
              if (res != null) {
                  setAnimation(res)
                  playAnimation()
              } else {
                  setImageResource(config.fallbackDrawable)
              }
       
          }
* **备选方案：AnimationDrawable**
  
  * 将帧动画配置在 `drawable/` 下，通过 `AnimationDrawable` 启动。
  
  * 在 Lottie 无法使用或性能受限时作为降级方案。
3. **昼夜判断逻辑（接口出错）**
   
   * 使用和风天气 `/v7/astronomy/sun` 接口获取当日日出日落时间：
        data class SunInfo(
     
            val sunrise: LocalTime,
            val sunset: LocalTime
     
        )
        interface AstronomyRepository {
     
            suspend fun getSunInfo(location: Location): SunInfo
     
        }
* 根据当前时间判断是否为白天：
  
      fun isDaytime(now: LocalTime, sunInfo: SunInfo): Boolean {
          return now.isAfter(sunInfo.sunrise) && now.isBefore(sunInfo.sunset)
      }
4. **天气强度映射**
   
   * 对接和风天气 API 中降水强度字段（如 `precip`, `text`, `icon` 等），归一化到内部 `PrecipitationLevel`：
        fun mapToPrecipitationLevel(precipMm: Double): PrecipitationLevel =
     
            when {
                precipMm < 2    -> PrecipitationLevel.LIGHT
                precipMm < 10   -> PrecipitationLevel.MODERATE
                precipMm < 50   -> PrecipitationLevel.HEAVY
                else            -> PrecipitationLevel.STORM
            }

5. **AAOS 集成方式**
   
   * 若使用 **Car App Library 模板（Template API）**：
     
     * 通过 `PaneTemplate` 或 `ListTemplate` 的 `Row` 的 `setImage()` 设置动态图标时，需考虑模板不支持真正动画的情况：
       
       * 方案 A：在静态模板中使用代表性帧图（主色 + 状态）。
       
       * 方案 B：在支持 `SurfaceCallback` 的自定义渲染区域中，用 `LottieAnimationView` 做动画展示。
   
   * 若 App 以 **传统 Activity + Car UI 授权** 方式运行：
     
     * 直接在布局中嵌入 `LottieAnimationView`，与普通 Android 应用方式相同。

#### 1.3 验收要点（技术角度）

* 在 AAOS 模拟器及真实车机上，`LottieAnimationView` 渲染帧率稳定，无明显掉帧。

* `isDaytime()` 判断与 `/v7/astronomy/sun` 数据同步准确，无异常切换。

* API 返回的天气强度与内部 `PrecipitationLevel` 映射一致，图标状态正确切换。

* * *

### 2. 场景化出行建议模块（Context-aware Driving Advice Engine）（实现）

#### 2.1 功能目标

基于天气数据与车辆使用场景，输出多维度建议（穿搭、用车、路况），并提供统一的数据结构供 UI 渲染。

#### 2.2 数据模型与规则引擎

1. **输入数据模型**（从天气 API + 车辆状态获取）：
      data class WeatherContext(
   
          val temperature: Double,
          val humidity: Int,
          val windSpeed: Double,
          val weatherType: WeatherType,
          val precipitationLevel: PrecipitationLevel?,
          val location: Location
   
      )
      data class CarContextInfo(
   
          val isEngineCold: Boolean,
          val hasHeatedSeats: Boolean,
          val hasDefrostFunction: Boolean,
          val roadType: RoadType? // HIGHWAY, VIADUCT, CITY, ...
   
      )

2. **输出建议模型**：
      enum class AdviceCategory {
   
          CLOTHING, CAR_USAGE, ROAD_SAFETY
   
      }
      data class AdviceItem(
   
          val category: AdviceCategory,
          val message: String,
          @DrawableRes val iconRes: Int
   
      )
      interface AdviceEngine {
   
          fun generateAdvice(
              weather: WeatherContext,
              car: CarContextInfo
          ): List<AdviceItem>
   
      }

3. **规则配置方式**
   
   * 采用配置驱动的规则引擎：将阈值和文案模板在 JSON 或本地数据库中配置，支持后续 OTA / 热更新。
   
   * 示例阈值：
     
     * `temperature <= 5℃` → 保暖建议 + 车辆预热建议
     
     * `windSpeed >= 8m/s` 且 `weatherType == RAIN` → 高风雨天路况提醒
   
   * 示例规则实现：
        class DefaultAdviceEngine(
     
            private val resourceProvider: ResourceProvider
     
        ) : AdviceEngine {
     
            override fun generateAdvice(
                weather: WeatherContext,
                car: CarContextInfo
            ): List<AdviceItem> {
                val result = mutableListOf<AdviceItem>()
         
                if (weather.temperature <= 5) {
                    result += AdviceItem(
                        category = AdviceCategory.CLOTHING,
                        message = resourceProvider.getString(
                            R.string.advice_cold_clothing,
                            weather.temperature.toInt()
                        ),
                        iconRes = R.drawable.ic_coat
                    )
                }
         
                if (weather.temperature <= -5 && car.isEngineCold) {
                    result += AdviceItem(
                        category = AdviceCategory.CAR_USAGE,
                        message = resourceProvider.getString(
                            R.string.advice_preheat_engine
                        ),
                        iconRes = R.drawable.ic_preheat
                    )
                }
         
                if (weather.weatherType == WeatherType.RAIN &&
                    weather.precipitationLevel!! >= PrecipitationLevel.HEAVY &&
                    weather.windSpeed >= 6.0
                ) {
                    result += AdviceItem(
                        category = AdviceCategory.ROAD_SAFETY,
                        message = resourceProvider.getString(
                            R.string.advice_heavy_rain_windy
                        ),
                        iconRes = R.drawable.ic_road_warning
                    )
                }
         
                return result
            }
     
        }
     
     

#### 2.3 UI 集成

* 在天气主界面中，通过 `ListTemplate` / `PaneTemplate` 添加「出行建议」区域：
  
  * 每条 `AdviceItem` 映射为一行：左侧图标，右侧短文本。

* 注意文案长度控制（车载环境），尽量控制在一行内，超出使用省略号。

* * *

### 3. 天气数据可视化看板（Weather Dashboard）

#### 3.1 功能目标

将 24 小时温度变化与 7 天预报以图表形式展示，提升信息可读性，同时保证车载场景下的简洁与安全。

#### 3.2 技术选型与架构

1. **图表库**
   
   * 使用 `MPAndroidChart`：
        implementation "com.github.PhilJay:MPAndroidChart:<version>"
* 封装 `WeatherChartView`，内部包含：
  
  * `LineChart`：24 小时温度曲线
  
  * `BarChart`：7 天温度范围条形图
2. **数据来源与模型**
   
   * 使用和风天气：
     
     * `/v7/weather/24h`：24 小时预报
     
     * `/v7/weather/7d`：7 天预报
   
   * 数据模型：
        data class HourlyForecast(
     
            val time: LocalDateTime,
            val temperature: Double
     
        )
        data class DailyForecast(
     
            val date: LocalDate,
            val tempMin: Double,
            val tempMax: Double,
            val weatherType: WeatherType
     
        )
        interface ForecastRepository {
     
            suspend fun getHourlyForecast(location: Location): List<HourlyForecast>
            suspend fun getDailyForecast(location: Location): List<DailyForecast>
     
        }
     
     

#### 3.3 图表渲染逻辑

1. **24 小时温度折线图**
      fun LineChart.bindHourlyData(data: List<HourlyForecast>) {
   
          val entries = data.mapIndexed { index, forecast ->
              Entry(index.toFloat(), forecast.temperature.toFloat())
          }
          val dataSet = LineDataSet(entries, "24h Temp").apply {
              setDrawValues(false)
              setDrawCircles(false)
              lineWidth = 2f
          }
          this.data = LineData(dataSet)
          xAxis.apply {
              position = XAxis.XAxisPosition.BOTTOM
              setDrawGridLines(false)
          }
          axisRight.isEnabled = false
          description.isEnabled = false
          legend.isEnabled = false
          invalidate()
   
      }
* 当前温度位置可通过高亮当前小时索引实现：`highlightValue(Highlight(index, 0))`。
2. **7 天柱状图**
      fun BarChart.bindDailyData(data: List<DailyForecast>) {
   
          val entries = data.mapIndexed { index, forecast ->
              BarEntry(index.toFloat(), floatArrayOf(
                  forecast.tempMin.toFloat(),
                  forecast.tempMax.toFloat()
              ))
          }
          val dataSet = BarDataSet(entries, "7d Temp Range").apply {
              setDrawValues(false)
              isHighlightEnabled = false
          }
          this.data = BarData(dataSet)
          xAxis.position = XAxis.XAxisPosition.BOTTOM
          axisRight.isEnabled = false
          description.isEnabled = false
          legend.isEnabled = false
          invalidate()
   
      }

3. **AAOS 布局适配**
   
   * 在使用 `Template` 时，图表区域可以通过 `CarAppSurface` 或嵌入支持自定义 View 的区域实现。
   
   * 横向布局：
     
     * 主区域：当前天气 + 24 小时折线图
     
     * 次区域：7 天柱状图，支持水平滑动查看更多日期（`HorizontalScrollView` 或 `RecyclerView + 自绘图表`）。

#### 3.4 性能与一致性校验

* 预加载图表数据，与文本天气模块共用同一 `ViewModel` / `Repository`。

* 单一数据源，避免相同接口多次请求：
  
  * 使用 `Flow` / `LiveData` 缓存最近一次天气结果，并共享给图表与文字模块。

* 确保图表中的数值与文字展示使用同一模型实例，避免因时间差导致不一致。

* * *

二、可选优化功能
--------

### 1. 车载友好型交互优化（AAOS Touch & Gesture Optimization）

#### 1.1 城市列表滑动切换（实现）

* UI 组件：`RecyclerView` + 自定义 `LinearLayoutManager`（横向），或 `ViewPager2`。

* 手势逻辑：
  
  * 在城市卡片列表上启用横向滑动切换当前城市：
    
        val gestureDetector = GestureDetector(context, object : GestureDetector.SimpleOnGestureListener() {
            override fun onFling(
                e1: MotionEvent?, e2: MotionEvent?,
                velocityX: Float, velocityY: Float
            ): Boolean {
                // 根据 velocityX 判断左右滑，切换城市索引
                return true
            }
        })
        
        recyclerView.setOnTouchListener { _, event ->
            gestureDetector.onTouchEvent(event)
            false
        }
    
    

#### 1.2 长按操作菜单

* 使用 `PopupMenu` 或在 AAOS 中使用 `ActionStrip` / `ContextualActionStrip`：
  
      itemView.setOnLongClickListener {
          showCityOptionsPopup(it, city)
          true
      }

* 菜单项：
  
  * 添加到分组（调用分组管理逻辑）
  
  * 删除城市（调用 Repository 删除并更新列表）

#### 1.3 下拉刷新

* 使用 `SwipeRefreshLayout` 包裹天气主列表：
  
      swipeRefreshLayout.setOnRefreshListener {
          viewModel.refreshWeatherForCurrentCity()
      }

* 在 AAOS 环境中确保手势区域在驾驶安全范围内（避免覆盖导航交互），并遵守车厂 HMI 规范。

* * *

### 2. 车载屏幕适配与主题优化（Display & Theming）

#### 2.1 屏幕尺寸与排版策略

* 通过 `CarContext.getCarAppService().carConfiguration` 或 `WindowMetrics` 获取屏幕宽高信息，分类为：
  
  * 小屏（宽度 < X dp）：只显示核心信息（当前温度 + 天气图标）。
  
  * 大屏：展示完整看板（当前天气 + 24h 曲线 + 7d + 出行建议）。

* 使用 `ConstraintLayout` / `MotionLayout` 做自适应布局：
  
  * 小屏隐藏图表容器，或使用 `ViewStub` 延迟加载。
  
  * 大屏启用 `two-pane` 布局（左右双列）。

#### 2.2 字体与可读性

* 全局使用 `sp` 控制字体大小，根据屏幕分类设置不同 `textAppearance`：
  
      <style name="TextAppearance.Car.Title.Small">
          <item name="android:textSize">18sp</item>
      </style>
      
      <style name="TextAppearance.Car.Title.Large">
          <item name="android:textSize">22sp</item>
      </style>

* 运行时，根据屏幕宽度 / dpi 选择合适的 textAppearance 或通过 `Configuration` 判断。

#### 2.3 深色 / 浅色主题适配

* 使用 `DayNight` 主题：
  
      <application
          android:theme="@style/Theme.CarWeather.DayNight">

* 自定义 `values-night/colors.xml` 与 `values/colors.xml`：
  
  * 对天气图标配置不同前景色 / 背景色以保持对比度。

* 获取系统夜间模式：
  
      val isNightMode = (resources.configuration.uiMode and
              Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
  
  

#### 2.4 验收与测试环境

* 在以下环境进行 UI 验证：
  
  * Android Automotive OS Emulator（不同分辨率）
  
  * 具有横屏/竖屏差异的车机方案（模拟）

* 检查：
  
  * 无文本裁切（`ellipsize` 合理使用）
  
  * 无控件重叠、错位
  
  * 图表在最小可用宽度下仍可识别趋势，必要时自动降级为文字列表。
    
    
