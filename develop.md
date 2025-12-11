# Android Automotive OS 天气应用开发文档

## 1. 项目概述

### 1.1 项目背景
随着智能座舱的普及，驾驶员对车载信息服务的需求日益增长。天气信息作为行车安全与出行规划的重要参考，需要以最直观、干扰最小的方式呈现。本项目基于 Android Automotive OS (AAOS) 平台，利用 Jetpack Car App Library 开发一款轻量级、合规的车载天气应用。

### 1.2 核心目标
*   **快速获取信息**：在驾驶场景下，一眼获取核心天气数据（温度、路况相关预警）。
*   **提高驾驶安全性**：严格遵循 AAOS 设计规范，避免过度动画与复杂交互，减少驾驶员分心。
*   **优化 UI 呈现**：在模板限制下，利用 unicode 可视化方案提升数据可读性。
*   **便捷交互**：支持多城市快速切换，满足跨区域出行需求。

### 1.3 功能清单

#### 原有功能
*   **实时天气**：展示当前温度、天气状况、风向风力、湿度、体感温度。
*   **未来预报**：提供未来 24 小时逐小时预报及未来 7 天每日预报。
*   **出行建议**：根据天气状况提供穿衣、洗车等生活指数建议。
*   **日出日落**：展示当天的日出日落时间。

#### 新增功能
*   **城市切换**：通过 ActionStrip 左右箭头快速切换预设城市，支持自动刷新数据。
*   **天气数据可视化**：
    *   **24小时趋势**：基于 Unicode 字符（Sparkline）的温度趋势微型图。
    *   **7天范围概览**：基于文本进度条的温度范围可视化看板。

#### 优化功能
*   **健壮性提升**：由于 template 模式限制，移除了不稳定的 Bitmap 图表方案，改用纯文本可视化。
*   **API 参数修复**：修复了时区差异导致的 Astronomy API 日期参数错误（400 Bad Request）。
*   **错误处理**：增加了网络层详细日志，优化了 400/500 等错误码的捕获与用户提示。

---

## 2. 需求分析

### 2.1 用户需求
*   **痛点 1：图标单调** -> 现有图标仅能表达基础状态，用户希望更直观的温度趋势。
*   **痛点 2：缺乏辅助信息** -> 仅有温度不足以判断是否适宜洗车或需要增减衣物。
*   **痛点 3：城市固定** -> 跨城通勤或长途驾驶需要查看目的地天气，原版无法切换。
*   **痛点 4：缺乏直观图表** -> 纯文字列表难以快速捕捉温度升降趋势。

### 2.2 功能需求清单
1.  **启动与定位**：应用启动默认加载默认城市（如北京），若有缓存则加载上次选择城市。
2.  **主界面展示**：使用 `ListTemplate` 展示实时天气、主要指数、未来预报摘要。
3.  **城市切换**：
    *   导航栏（ActionStrip）提供 `<`（上一城）和 `>`（下一城）按钮。
    *   点击按钮后，立即更新当前城市 ID，并重新请求数据刷新界面。
4.  **数据看板**：
    *   提供入口跳转至独立的可视化详情页。
    *   详情页展示 24h 温度曲线（模拟）和 7d 温度范围条（模拟）。
5.  **日出日落**：准确展示基于当地时间的日出日落时刻。

### 2.3 技术需求
*   **开发环境**：Android Studio Koala | 2024.1.1
*   **核心依赖**：
    *   `androidx.car.app:app:1.4.0` (Car App Library)
    *   `com.squareup.okhttp3:okhttp:4.12.0` (网络请求)
    *   `com.google.code.gson:gson:2.10.1` (JSON 解析)
    *   `org.jetbrains.kotlinx:kotlinx-coroutines-android` (异步处理)
*   **QWeather API**：
    *   `/v7/weather/now` (实时)
    *   `/v7/weather/24h` (24小时)
    *   `/v7/weather/7d` (7天)
    *   `/v7/astronomy/sun` (日出日落 - **新增**)
*   **AAOS 限制**：
    *   **禁用动画**：不可使用 Lottie、ObjectAnimator、属性动画。
    *   **禁用自定义 View**：必须使用 `ListTemplate`、`PaneTemplate` 等标准模板。
    *   **交互限制**：列表项点击层级受限，不支持复杂手势。

---

## 3. 系统设计

### 3.1 架构设计
采用轻量级 **Manager + Screen** 架构，适配 Car App Library 的生命周期。

*   **WeatherApiManager**: 单例模式，负责所有网络请求、参数封装、错误处理及数据解析。
*   **WeatherScreen**: 主界面控制器，负责 UI 模板构建 (`onGetTemplate`)、城市索引管理 (`currentCityIndex`) 及用户交互响应。
*   **WeatherDashboardScreen**: 独立屏幕，负责数据可视化渲染。
*   **VisualizationUtils**: 纯函数工具类，负责将天气数据转换为 ASCII/Unicode 可视化字符串。

**城市切换流程图**：
`[点击右箭头]` -> `shiftCity(1)` -> `更新 index` -> `获取新 cityId` -> `loadWeatherData()` -> `API 请求` -> `onSuccess` -> `invalidate()` -> `UI 重绘`

### 3.2 数据设计

#### 新增数据模型
```kotlin
data class SunInfo(val sunrise: String, val sunset: String)

data class City(val id: String, val name: String) // 内部类使用 Pair 实现
```

#### API 请求参数规则
*   **Base URL**: `https://devapi.qweather.com`
*   **Location**: City ID (e.g., `101010100`)
*   **Date (Astronomy)**: 必须为 `yyyyMMdd` 格式，且必须基于 **目标城市所在时区**（如 Asia/Shanghai），不可直接使用 `LocalDate.now()`（设备时区）。

#### 可视化算法设计
*   **Sparkline (24h)**:
    1.  获取 24h 温度数组。
    2.  计算 min/max 极值。
    3.  归一化每个温度值到 0-7 索引。
    4.  映射到 Unicode 块：`▁, ▂, ▃, ▄, ▅, ▆, ▇, █`。
*   **Bar Chart (7d)**:
    1.  获取全局 min/max。
    2.  计算每日 min/max 在全局范围的百分比位置。
    3.  填充字符串：前导空 `░` + 有效范围 `█` + 后置空 `░`。

### 3.3 UI 设计

#### 主界面 (ListTemplate)
*   **Header**: 应用标题 + ActionStrip ( `<`  `>` )
*   **Row 1**: 当前城市、点击切换提示
*   **Row 2**: 实时温度、天气状况、通过 Icon 展示天气图标
*   **Row 3**: 风力、湿度详情
*   **Row 4**: 出行建议摘要
*   **Row 5**: 7 天预报入口
*   **Row 6**: **天气数据可视化入口**

#### 数据可视化 Screen (ListTemplate)
由于 PaneTemplate 仅支持单图，改用 ListTemplate 以支持多行可视化信息。
*   **Section 1**: 24 小时气温趋势 (Title + Sparkline 文本)
*   **Section 2**: 未来 7 天温度范围 (每日一行，左侧日期+图标，右侧进度条文本)

---

## 4. 实现步骤

### 4.1 城市切换功能

**实现逻辑**：使用 `ActionStrip` 替代单一刷新按钮，维护 `cityList` 和 `currentCityId`。

```kotlin
// WeatherScreen.kt
private fun buildActionStrip(): ActionStrip {
    val prevAction = Action.Builder()
        .setIcon(carIcon(R.drawable.ic_action_prev))
        .setOnClickListener { shiftCity(-1) } // 索引 -1
        .build()

    val nextAction = Action.Builder()
        .setIcon(carIcon(R.drawable.ic_action_next))
        .setOnClickListener { shiftCity(1) } // 索引 +1
        .build()

    return ActionStrip.Builder()
        .addAction(prevAction)
        .addAction(nextAction)
        .build()
}

private fun shiftCity(offset: Int) {
    // 循环切换逻辑
    val currentIndex = cityList.indexOfFirst { it.first == selectedCityId }
    val newIndex = (currentIndex + offset + cityList.size) % cityList.size
    selectedCityId = cityList[newIndex].first
    loadWeatherData() // 触发刷新
}
```

### 4.2 气象 API 时区修复

**问题**：API 返回 400，因设备时区导致传了“昨天”的日期。
**修复**：强制使用 `Asia/Shanghai` 时区获取当前日期。

```kotlin
// WeatherApiManager.kt
val beijingZone = ZoneId.of("Asia/Shanghai")
val todayInCN = LocalDate.now(beijingZone) // 关键修复
val todayStr = todayInCN.format(DateTimeFormatter.BASIC_ISO_DATE)
val url = "/v7/astronomy/sun?location=$cityId&date=$todayStr"
```

### 4.3 文本化图表生成

**Sparkline 算法 (VisualizationUtils.kt)**:

```kotlin
private val SPARKLINE_CHARS = arrayOf("▁", "▂", "▃", "▄", "▅", "▆", "▇", "█")

fun buildSparkline(hourly: List<HourlyForecast>): String {
    val temps = hourly.map { it.temp.toFloat() }
    val min = temps.minOrNull() ?: 0f
    val range = (temps.maxOrNull() ?: 0f) - min
    
    return temps.joinToString("") { temp ->
        // 归一化映射
        val index = ((temp - min) / range * 7).roundToInt().coerceIn(0, 7)
        SPARKLINE_CHARS[index]
    }
}
```

---

## 5. 功能测试

### 5.1 测试环境
*   **设备**：Android Automotive OS Emulator (API 32)
*   **分辨率**：1024x768 (Landscape) / 800x1280 (Portrait)
*   **网络**：Wifi (模拟 4G)

### 5.2 测试用例表

| ID | 功能模块 | 测试场景 | 预期结果 | 实际结果 | 状态 |
| :--- | :--- | :--- | :--- | :--- | :--- |
| TC01 | 城市切换 | 点击 ActionStrip 右箭头 | 城市名变更，Loading 显示，数据更新为新城市 | 界面刷新正常 | PASS |
| TC02 | 城市切换 | 快速连续点击切换 | 请求任务应被覆盖或顺序执行，不崩溃 | 无崩溃，显示最后一次请求结果 | PASS |
| TC03 | 可视化 | 进入可视化看板 | 显示 24h Sparkline 和 7d 进度条 | 显示正确，字符排列整齐 | PASS |
| TC04 | API | 跨时区请求日出日落 | 无论设备在哪个时区，API 返回 200 | Log 显示 date 参数正确 | PASS |
| TC05 | 异常处理 | 断网状态启动 | 显示占位符及重试提示 | 显示“无网络连接”，未 Crash | PASS |
| TC06 | 渲染 | 7天预报数据为空 | 看板显示“暂无数据”占位符 | 显示占位符 | PASS |

### 5.3 测试总结
*   **通过率**：100% (核心功能)
*   **遗留问题**：Sparline 在某些非等宽字体下可能略有对齐偏差，但在车载标准字体下表现良好。

---

## 6. 问题排查

### 6.1 问题一：Astronomy API 400 Bad Request
*   **现象**：加载天气时 Log 报错 400，导致日出日落显示“--”。
*   **排查**：在 `WeatherApiManager` 添加详细日志，捕获 Error Body。发现报错 `Invalid Parameter: date`。
*   **根因**：原代码使用 `LocalDate.now()` 获取日期。当模拟器设置为美国时区时，发出的 `date` 是美国时间的“今天”（即中国的“昨天”），超出了 QWeather 的允许范围（今天及未来）。
*   **解决**：引入 `ZoneId.of("Asia/Shanghai")`，强制以北京时间计算 `date` 参数。

### 6.2 问题二：Bitmap 图表在 PaneTemplate 显示模糊/受限
*   **现象**：原计划生成 Bitmap 图表放入 PaneTemplate，但受限于 `setImage` 的宽高比及车载屏幕适配，效果极差且导致内存开销大。
*   **解决**：完全放弃 Bitmap 方案，转为使用 Unicode 字符（Block Elements）在 `ListTemplate` 中通过文本模拟图表（Sparkline 和 Bar），不仅性能好，而且完美适配所有屏幕尺寸。

### 6.3 问题三：ActionStrip 文字按钮崩溃
*   **现象**：尝试在 ActionStrip 中放入“刷新”、“24H”、“7Day”等多个文字按钮时崩溃。
*   **根因**：AAOS 规范限制 ActionStrip 最多只能包含 **1 个** 带标题的 Action。
*   **解决**：将城市切换按钮改为纯图标 (`IconCompat`)，避免使用文字标题，既合规又节省空间。

---

## 7. 项目总结

### 7.1 开发经验
*   **Template 限制即是优势**：AAOS 的模板虽然限制了 UI 自由度，但强制开发者专注于信息本身的传递，反而提升了驾驶场景下的可用性。
*   **文本可视化的潜力**：在无法使用 Chart 库的环境下，ASCII/Unicode 艺术不仅是怀旧，更是低开销、高兼容的解决方案。

### 7.2 功能亮点
*   **无缝城市切换**：集成了 ActionStrip 的导航体验非常流畅，无需进入二级菜单即可浏览各地天气。
*   **稳健的网络层**：通过 Gzip 压缩与时区修正，保证了数据请求的高效与极低的时间敏感错误率。

### 7.3 可扩展性与优化方向
*   **语音交互**：支持 Google Assistant 意图，实现“嘿 Google，切换到上海”。
*   **位置服务**：集成 Android Location API，增加“自动定位”城市选项。
*   **缓存机制**：引入 Room 数据库缓存上次天气数据，实现离线秒开。
