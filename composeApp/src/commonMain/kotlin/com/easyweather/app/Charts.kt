package com.easyweather.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.easyweather.shared.model.AppSettings
import com.easyweather.shared.model.DailyPoint
import com.easyweather.shared.model.HourlyPoint
import com.easyweather.shared.model.WeatherBundle
import com.easyweather.shared.util.Dates
import com.easyweather.shared.util.PlatformClock
import com.easyweather.shared.util.Units

data class ChartDay(
    val date: String,
    val high: Double?,
    val low: Double?,
    val isTrend: Boolean,
)

private val WarmColor = Color(0xFFE0703C)
private val ColdColor = Color(0xFF4A90E2)

@Composable
fun HourlyChartSection(points: List<HourlyPoint>, settings: AppSettings) {
    if (points.isEmpty()) return
    val step = 44.dp
    val dim = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
    Card(
        modifier = Modifier.fillMaxWidth().padding(top = 20.dp),
        shape = RoundedCornerShape(16.dp),
    ) {
        Column(modifier = Modifier.padding(vertical = 14.dp)) {
            Text(
                text = "48 小时预报",
                modifier = Modifier.padding(horizontal = 16.dp),
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                Column(modifier = Modifier.width(step * points.size.toFloat())) {
                    Row {
                        for (point in points) {
                            Text(
                                text = Units.temperature(point.temperature, settings.tempUnit),
                                modifier = Modifier.width(step),
                                fontSize = 10.sp,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                    Canvas(modifier = Modifier.fillMaxWidth().height(86.dp)) {
                        val values = points.map { it.temperature }
                        val minValue = values.minOrNull() ?: 0.0
                        val maxValue = values.maxOrNull() ?: 1.0
                        drawSeries(values, minValue, maxValue, WarmColor, false)
                        points.forEachIndexed { index, point ->
                            if (point.precipitationProbability > 0) {
                                val barHeight = size.height * 0.24f * point.precipitationProbability / 100f
                                val x = xAt(index, points.size)
                                drawRect(
                                    color = Color(0x334A90E2),
                                    topLeft = Offset(x - 5f, size.height - barHeight),
                                    size = Size(10f, barHeight),
                                )
                            }
                        }
                    }
                    Row {
                        for (point in points) {
                            Text(
                                text = Units.hourText(point.time, settings.hour24),
                                modifier = Modifier.width(step),
                                fontSize = 9.sp,
                                textAlign = TextAlign.Center,
                                color = dim,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ForecastChartSection(bundle: WeatherBundle, settings: AppSettings) {
    val days = buildList {
        for (day in bundle.daily) {
            add(ChartDay(day.date, day.tempMax, day.tempMin, false))
        }
        for (point in bundle.trend?.points.orEmpty()) {
            add(ChartDay(point.date, point.tempMax, point.tempMin, true))
        }
    }
    if (days.isEmpty()) return
    val step = 36.dp
    val dim = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
    val trend = bundle.trend
    val trendError = trend?.error
    val note = when {
        trendError != null -> "趋势数据暂不可用：" + trendError
        trend?.points.isNullOrEmpty() -> "趋势数据暂不可用"
        else -> "17 天后为趋势数据（灰色虚线），非精确预报"
    }

    Card(
        modifier = Modifier.fillMaxWidth().padding(top = 20.dp),
        shape = RoundedCornerShape(16.dp),
    ) {
        Column(modifier = Modifier.padding(vertical = 14.dp)) {
            Text(
                text = "16 天预报与 40 天趋势",
                modifier = Modifier.padding(horizontal = 16.dp),
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                Column(modifier = Modifier.width(step * days.size.toFloat())) {
                    Row {
                        for (day in days) {
                            Text(
                                text = day.high?.let { Units.temperature(it, settings.tempUnit) } ?: "—",
                                modifier = Modifier.width(step),
                                fontSize = 10.sp,
                                textAlign = TextAlign.Center,
                                color = if (day.isTrend) dim else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                    Canvas(modifier = Modifier.fillMaxWidth().height(96.dp)) {
                        val all = days.flatMap { listOfNotNull(it.high, it.low) }
                        val minValue = all.minOrNull() ?: 0.0
                        val maxValue = all.maxOrNull() ?: 1.0
                        val trendStart = days.indexOfFirst { it.isTrend }
                        val preciseHigh = days.mapIndexed { index, day -> if (index < trendStart) day.high else null }
                        val preciseLow = days.mapIndexed { index, day -> if (index < trendStart) day.low else null }
                        drawSeries(preciseHigh, minValue, maxValue, WarmColor, false)
                        drawSeries(preciseLow, minValue, maxValue, ColdColor, false)
                        if (trendStart >= 0) {
                            val trendHigh = days.mapIndexed { index, day -> if (index + 1 >= trendStart) day.high else null }
                            val trendLow = days.mapIndexed { index, day -> if (index + 1 >= trendStart) day.low else null }
                            drawSeries(trendHigh, minValue, maxValue, dim, true)
                            drawSeries(trendLow, minValue, maxValue, dim, true)
                        }
                    }
                    Row {
                        for (day in days) {
                            Text(
                                text = Units.dateShort(day.date),
                                modifier = Modifier.width(step),
                                fontSize = 9.sp,
                                textAlign = TextAlign.Center,
                                color = dim,
                            )
                        }
                    }
                    Row {
                        for (day in days) {
                            Text(
                                text = day.low?.let { Units.temperature(it, settings.tempUnit) } ?: "—",
                                modifier = Modifier.width(step),
                                fontSize = 10.sp,
                                textAlign = TextAlign.Center,
                                color = if (day.isTrend) dim else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = note,
                modifier = Modifier.padding(horizontal = 16.dp),
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f),
            )
            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f))
            val today = PlatformClock.today()
            val tomorrow = Dates.addDays(today, 1)
            for (day in bundle.daily) {
                DailyRow(day = day, settings = settings, today = today, tomorrow = tomorrow)
                HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f))
            }
        }
    }
}

@Composable
private fun DailyRow(day: DailyPoint, settings: AppSettings, today: String, tomorrow: String) {
    val label = when (day.date) {
        today -> "今天"
        tomorrow -> "明天"
        else -> Dates.weekdayText(day.date)
    }
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label, fontSize = 13.sp, modifier = Modifier.width(44.dp))
        Text(
            text = Units.dateShort(day.date),
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f),
            modifier = Modifier.width(46.dp),
        )
        Text(text = weatherSymbol(day.weatherCode, true), fontSize = 16.sp, modifier = Modifier.width(28.dp))
        Text(text = weatherText(day.weatherCode), fontSize = 12.sp, modifier = Modifier.weight(1f))
        Text(
            text = if (day.precipitationProbability > 0) day.precipitationProbability.toString() + "%" else "",
            fontSize = 11.sp,
            color = ColdColor,
            modifier = Modifier.width(40.dp),
        )
        Text(
            text = Units.temperature(day.tempMin, settings.tempUnit),
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
            modifier = Modifier.width(44.dp),
        )
        Text(
            text = Units.temperature(day.tempMax, settings.tempUnit),
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.width(44.dp),
        )
    }
}

private fun DrawScope.xAt(index: Int, count: Int): Float {
    if (count <= 1) return size.width / 2f
    val pad = 10.dp.toPx()
    return pad + (size.width - 2 * pad) * index / (count - 1f)
}

private fun DrawScope.drawSeries(
    values: List<Double?>,
    minValue: Double,
    maxValue: Double,
    color: Color,
    dashed: Boolean,
) {
    if (values.size < 2) return
    val top = 12.dp.toPx()
    val bottom = size.height - 12.dp.toPx()
    val span = if (maxValue - minValue < 0.1) 0.1 else maxValue - minValue

    fun yAt(value: Double): Float {
        val ratio = ((value - minValue) / span).toFloat()
        return bottom - ratio * (bottom - top)
    }

    val path = Path()
    var started = false
    values.forEachIndexed { index, value ->
        if (value == null) {
            started = false
            return@forEachIndexed
        }
        val x = xAt(index, values.size)
        val y = yAt(value)
        if (!started) {
            path.moveTo(x, y)
            started = true
        } else {
            path.lineTo(x, y)
        }
    }
    val effect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(8f, 7f), 0f) else null
    drawPath(path = path, color = color, style = Stroke(width = 2.dp.toPx(), pathEffect = effect))
    values.forEachIndexed { index, value ->
        if (value != null) {
            drawCircle(color = color, radius = 2.4.dp.toPx(), center = Offset(xAt(index, values.size), yAt(value)))
        }
    }
}
