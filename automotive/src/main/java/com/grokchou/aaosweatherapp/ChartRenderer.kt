package com.grokchou.aaosweatherapp

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.view.ContextThemeWrapper
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.View
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.github.mikephil.charting.formatter.ValueFormatter
import kotlin.math.max
import kotlin.math.min

class ChartRenderer(private val context: Context) {

    // Wrap the CarContext with an AppCompat theme so CardView/MPAndroidChart can resolve theme attrs.
    private val themedContext = ContextThemeWrapper(context, androidx.appcompat.R.style.Theme_AppCompat_Light)
    private val displayMetrics = themedContext.resources.displayMetrics
    private val inflater = LayoutInflater.from(themedContext)
    private val textColor = Color.WHITE
    private val lineColor = Color.parseColor("#FF9800")
    private val lineFill = Color.parseColor("#33FF9800")
    private val highColor = Color.parseColor("#FF7043")
    private val lowColor = Color.parseColor("#29B6F6")
    private val tempValueFormatter = TemperatureValueFormatter()

    fun createThreeDayChart(threeDay: List<DailyForecast>): Bitmap? {
        if (threeDay.isEmpty()) return null
        val view = inflater.inflate(R.layout.item_chart_daily, null)
        val chart = view.findViewById<LineChart>(R.id.lineChart)
        val title = view.findViewById<android.widget.TextView>(R.id.chartTitle)

        chart.visibility = View.VISIBLE

        val displayItems = threeDay.take(3)
        val labels = displayItems.map { it.fxDate.substringAfterLast("-") }
        val summary = displayItems.joinToString("  ") {
            val max = it.tempMax.ifBlank { "--" }
            val min = it.tempMin.ifBlank { "--" }
            "${it.textDay} $max°/$min°"
        }.ifBlank { "3 日温度趋势" }
        title.text = "3 日温度趋势｜$summary"

        val highEntries = displayItems.mapIndexed { index, item ->
            Entry(index.toFloat(), item.tempMax.toFloatOrNull() ?: 0f)
        }
        val lowEntries = displayItems.mapIndexed { index, item ->
            Entry(index.toFloat(), item.tempMin.toFloatOrNull() ?: 0f)
        }

        val highSet = LineDataSet(highEntries, "最高温").apply {
            color = highColor
            lineWidth = 3.2f
            setDrawCircles(true)
            setCircleColor(highColor)
            circleRadius = 5f
            circleHoleRadius = 3f
            setDrawValues(true)
            valueTextColor = textColor
            valueTextSize = 12f
            valueFormatter = tempValueFormatter
            mode = LineDataSet.Mode.CUBIC_BEZIER
            setDrawFilled(false)
        }
        val lowSet = LineDataSet(lowEntries, "最低温").apply {
            color = lowColor
            lineWidth = 3.2f
            setDrawCircles(true)
            setCircleColor(lowColor)
            circleRadius = 5f
            circleHoleRadius = 3f
            setDrawValues(true)
            valueTextColor = textColor
            valueTextSize = 12f
            valueFormatter = tempValueFormatter
            mode = LineDataSet.Mode.CUBIC_BEZIER
            setDrawFilled(false)
        }

        setupLineChart(chart, labels, LineData(highSet, lowSet), showLegend = true, maxVisibleLabels = 3)
        return renderView(view, minHeightDp = 280)
    }

    fun createSevenDayChart(daily: List<DailyForecast>): Bitmap? {
        if (daily.isEmpty()) return null
        val view = inflater.inflate(R.layout.item_chart_daily, null)
        val chart = view.findViewById<LineChart>(R.id.lineChart)
        val title = view.findViewById<android.widget.TextView>(R.id.chartTitle)

        chart.visibility = View.VISIBLE

        val displayItems = daily.take(7)
        val labels = displayItems.map { it.fxDate.substringAfterLast("-") }
        val dateRange = listOfNotNull(labels.firstOrNull(), labels.lastOrNull())
            .joinToString(" - ")
            .ifBlank { "未来 7 天" }
        title.text = "7 日温度趋势｜$dateRange"

        val highEntries = displayItems.mapIndexed { index, item ->
            Entry(index.toFloat(), item.tempMax.toFloatOrNull() ?: 0f)
        }
        val lowEntries = displayItems.mapIndexed { index, item ->
            Entry(index.toFloat(), item.tempMin.toFloatOrNull() ?: 0f)
        }

        val highSet = LineDataSet(highEntries, "最高温").apply {
            color = highColor
            lineWidth = 3f
            setDrawCircles(true)
            setCircleColor(highColor)
            circleRadius = 4.5f
            circleHoleRadius = 2.5f
            setDrawValues(true)
            valueTextColor = textColor
            valueTextSize = 11f
            valueFormatter = tempValueFormatter
            mode = LineDataSet.Mode.CUBIC_BEZIER
            setDrawFilled(false)
        }
        val lowSet = LineDataSet(lowEntries, "最低温").apply {
            color = lowColor
            lineWidth = 3f
            setDrawCircles(true)
            setCircleColor(lowColor)
            circleRadius = 4.5f
            circleHoleRadius = 2.5f
            setDrawValues(true)
            valueTextColor = textColor
            valueTextSize = 11f
            valueFormatter = tempValueFormatter
            mode = LineDataSet.Mode.CUBIC_BEZIER
            setDrawFilled(false)
        }

        setupLineChart(chart, labels, LineData(highSet, lowSet), showLegend = true, maxVisibleLabels = 7)
        return renderView(view, minHeightDp = 300)
    }
    fun create24HourChart(hourly: List<HourlyForecast>): Bitmap? {
        if (hourly.isEmpty()) return null
        val view = inflater.inflate(R.layout.item_chart_24h, null)
        val chart = view.findViewById<LineChart>(R.id.lineChart)
        val title = view.findViewById<android.widget.TextView>(R.id.chartTitle)
        
        title.text = "24 小时逐小时预报"

        val displayItems = hourly.take(24)
        val labels = displayItems.map {
            it.fxTime.substringAfter("T").substringBefore("+").substringBefore(":00") + ":00"
        }
        if (displayItems.isNotEmpty()) {
            val first = labels.first()
            val last = labels.last()
            title.text = "24 小时逐小时预报｜$first - $last"
        }
        val entries = displayItems.mapIndexed { index, item ->
            Entry(index.toFloat(), item.temp.toFloatOrNull() ?: 0f)
        }

        val lineDataSet = LineDataSet(entries, "Temperature").apply {
            color = lineColor
            lineWidth = 3.5f
            setDrawCircles(false)
            setDrawValues(false)
            mode = LineDataSet.Mode.CUBIC_BEZIER
            setDrawFilled(true)
            fillColor = lineFill
            fillAlpha = 90
        }

        setupLineChart(
            chart,
            labels,
            LineData(lineDataSet),
            showLegend = false,
            maxVisibleLabels = 6,
            enableHorizontalScroll = true,
            visibleXRange = 6f
        )
        return renderView(view, minHeightDp = 360)
    }

    private fun setupLineChart(
        chart: LineChart,
        labels: List<String>,
        lineData: LineData,
        showLegend: Boolean = true,
        maxVisibleLabels: Int = labels.size,
        enableHorizontalScroll: Boolean = false,
        visibleXRange: Float = maxVisibleLabels.toFloat()
    ) {
        chart.apply {
            data = lineData
            axisRight.isEnabled = false
            axisLeft.apply {
                textColor = this@ChartRenderer.textColor
                textSize = 13f
                setDrawGridLines(false)
                setDrawAxisLine(false)
            }
            xAxis.apply {
                position = XAxis.XAxisPosition.BOTTOM
                textColor = this@ChartRenderer.textColor
                textSize = 12f
                valueFormatter = IndexAxisValueFormatter(labels)
                setLabelCount(min(labels.size, maxVisibleLabels), true)
                setDrawGridLines(false)
                setDrawAxisLine(false)
                granularity = 1f
            }
            legend.isEnabled = showLegend
            legend.textColor = textColor
            legend.textSize = 12f
            description.isEnabled = false
            setDrawBorders(false)
            setDrawGridBackground(false)
            setTouchEnabled(enableHorizontalScroll)
            isDragEnabled = enableHorizontalScroll
            setScaleEnabled(false)
            setPinchZoom(false)
            setDoubleTapToZoomEnabled(false)
            if (enableHorizontalScroll) {
                setVisibleXRangeMaximum(max(visibleXRange, 1f))
                moveViewToX(0f)
            } else {
                setVisibleXRangeMaximum(labels.size.toFloat())
            }
            setNoDataTextColor(textColor)
            setBackgroundColor(Color.TRANSPARENT)
            extraBottomOffset = 16f
            setViewPortOffsets(40f, 36f, 32f, 44f)
            data?.notifyDataChanged()
            notifyDataSetChanged()
            invalidate()
        }
    }

    private fun renderView(view: View, minHeightDp: Int = 320): Bitmap {
        // Force a predictable large rendering area for better readability in the ListTemplate.
        val width = 800
        val height = max(400, dp(minHeightDp))

        view.measure(
            View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY)
        )
        view.layout(0, 0, width, height)

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        
        view.draw(canvas)
        return bitmap
    }

    private fun dp(value: Int): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value.toFloat(), displayMetrics).toInt()
}

private class TemperatureValueFormatter : ValueFormatter() {
    override fun getFormattedValue(value: Float): String = "${value.toInt()}°"
}
