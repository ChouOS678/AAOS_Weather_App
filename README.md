# AAOS 车载天气应用 (AAOS Weather App)

基于 Android Automotive OS (AAOS) 的 Jetpack Car App Library 开发的轻量级车载天气应用。该项目专为驾驶场景设计，严格遵循车载 UI 规范，提供直观、安全的天气信息查询服务。

## ✨ 核心特性

*   **⚡️ 极速预览**：主界面一目了然地展示实时温度、天气状况、风力湿度及生活指数。
*   **🏙 城市切换**：支持通过导航栏（ActionStrip）左右箭头快速切换预设城市，自动刷新数据。
*   **📊 数据可视化**：
    *   **24小时趋势**：独创的文本化 Sparkline (微型趋势图)，直观展示全天气温走势。
    *   **7天范围看板**：使用可视化进度条展示未来一周的气温波动范围。
*   **☀️ 日出日落**：精准展示当地日出日落时间（已修复跨时区计算问题）。
*   **🛡 安全优先**：完全基于 template 模板开发，无复杂动画，符合车规级防分心要求。

## 🛠 技术栈

*   **平台**: Android Automotive OS
*   **框架**: [Jetpack Car App Library](https://developer.android.com/training/cars/apps) (1.4.0+)
*   **语言**: Kotlin
*   **网络**: OkHttp + Gson (支持 Gzip 压缩)
*   **API**: [QWeather (和风天气)](https://www.qweather.com/)
    *   `/v7/weather/now` (实时)
    *   `/v7/weather/24h` (逐小时)
    *   `/v7/weather/7d` (7天)
    *   `/v7/astronomy/sun` (日出日落)

## 🏗 项目结构

```
com.grokchou.aaosweatherapp
├── WeatherApiManager.kt    # 网络请求核心，含时区参数修复与 Gzip 解压
├── WeatherScreen.kt        # 主界面，包含城市切换逻辑
├── WeatherDashboardScreen.kt # 数据可视化看板 (Sparkline/Bar)
├── VisualizationUtils.kt   # 文本可视化算法工具类 (Sparkline 生成器)
├── WeatherData.kt          # 数据模型 (Hourly, Daily, SunInfo)
└── ...
```

## 🚀 快速开始

### 1. 配置 API Key
本项目使用和风天气 API。请前往 [和风天气控制台](https://console.qweather.com/) 申请免费 Key。

打开 `WeatherApiManager.kt`，填入你的 Key：
```kotlin
private val apiKey = "YOUR_QWEATHER_API_KEY"
```

### 2. 构建与运行
1.  使用 Android Studio 打开项目。
2.  选择 `automotive` 模块。
3.  连接 AAOS 模拟器或真实车机设备。
4.  运行应用。

### 3. 使用说明
*   **切换城市**：点击右上角 ActionStrip 的 `<` 或 `>` 按钮。
*   **查看详情**：点击主界面底部的“天气数据可视化”进入图表看板。
*   **刷新数据**：切换城市时会自动刷新，或点击 ActionStrip 的刷新按钮（如果配置）。

## 🔧 关键技术点

### 文本化图表 (Text-based Visualization)
由于 AAOS 模板限制了 Bitmap 的使用场景，我们采用了 Unicode 字符生成图表，既轻量又清晰：
*   **Sparkline**: 使用 `▁ ▂ ▃ ▄ ▅ ▆ ▇ █` 模拟温度曲线。
*   **Range Bar**: 使用 `░` 和 `█` 模拟温度范围进度条。

### 时区与日期修复
针对 Astronomy API 的 400 错误，项目内置了时区修正逻辑，强制使用目标城市时区（如 `Asia/Shanghai`）计算日期参数，确保跨时区请求（如在国外模拟器测试国内天气）时 API 调用成功。

## 📄 许可证

本项目开源，仅供学习交流使用。API 数据版权归和风天气所有。
