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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.easyweather.shared.model.AppSettings
import com.easyweather.shared.model.HourlyPoint
import com.easyweather.shared.model.WeatherBundle
import com.easyweather.shared.util.Dates
import com.easyweather.shared.util.PlatformClock
import com.easyweather.shared.util.Units
import kotlinx.coroutines.flow.first

data class ChartDay(
    val date: String,
    val high: Double?,
    val low: Double?,
    val weatherCode: Int?,
    val isTrend: Boolean,
    val morningCode: Int? = null,
    val eveningCode: Int? = null,
    val morningTemp: Double? = null,
    val eveningTemp: Double? = null,
)

private val WarmColor = Color(0xFFE0703C)
private val ColdColor = Color(0xFF4A90E2)

@Composable
fun HourlyChartSection(points: List<HourlyPoint>, settings: AppSettings, currentTime: String?) {
    if (points.isEmpty()) return
    val step = 56.dp
    val dim = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)
    val accent = MaterialTheme.colorScheme.primary
    val scrollState = rememberScrollState()
    val currentIndex = remember(points, currentTime) {
        val prefix = currentTime?.take(13)
        val index = if (prefix == null) -1 else points.indexOfFirst { it.time.startsWith(prefix) }
        if (index >= 0) index else 0
    }
    val density = LocalDensity.current

    LaunchedEffect(currentIndex, points.size) {
        snapshotFlow { scrollState.maxValue }.first { it > 0 }
        val target = with(density) {
            (step * currentIndex.toFloat()).toPx() - 40.dp.toPx()
        }
        scrollState.scrollTo(target.toInt().coerceIn(0, scrollState.maxValue))
    }

    Card(
        modifier = Modifier.fillMaxWidth().padding(top = 20.dp),
        shape = RoundedCornerShape(16.dp),
    ) {
        Column(modifier = Modifier.padding(vertical = 14.dp)) {
            Text(
                text = "48 小时预报",
                modifier = Modifier.padding(horizontal = 16.dp),
                fontSize = 17.sp,
                fontWeight = FontWeight.Medium,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.horizontalScroll(scrollState)) {
                Column(modifier = Modifier.width(step * points.size.toFloat())) {
                    Row {
                        for ((index, point) in points.withIndex()) {
                            Text(
                                text = Units.temperature(point.temperature, settings.tempUnit),
                                modifier = Modifier.width(step),
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center,
                                color = if (index == currentIndex) accent else MaterialTheme.colorScheme.onSurface,
                                fontWeight = if (index == currentIndex) FontWeight.Bold else FontWeight.Normal,
                            )
                        }
                    }
                    Canvas(modifier = Modifier.fillMaxWidth().height(120.dp)) {
                        val count = points.size
                        val bandWidth = size.width / count
                        drawRoundRect(
                            color = accent.copy(alpha = 0.15f),
                            topLeft = Offset(xAt(currentIndex, count) - bandWidth / 2f, 0f),
                            size = Size(bandWidth, size.height),
                            cornerRadius = CornerRadius(10f, 10f),
                        )
                        val values = points.map { it.temperature }
                        val minValue = values.minOrNull() ?: 0.0
                        val maxValue = values.maxOrNull() ?: 1.0
                        drawSeries(values, minValue, maxValue, WarmColor, false)
                        points.forEachIndexed { index, point ->
                            if (point.precipitationProbability > 0) {
                                val barHeight = size.height * 0.2f * point.precipitationProbability / 100f
                                drawRect(
                                    color = Color(0x334A90E2),
                                    topLeft = Offset(xAt(index, count) - 7f, size.height - barHeight),
                                    size = Size(14f, barHeight),
                                )
                            }
                        }
                    }
                    Row {
                        for ((index, point) in points.withIndex()) {
                            Text(
                                text = if (index == currentIndex) "现在" else Units.hourText(point.time, settings.hour24),
                                modifier = Modifier.width(step),
                                fontSize = 11.sp,
                                textAlign = TextAlign.Center,
                                color = if (index == currentIndex) accent else dim,
                                fontWeight = if (index == currentIndex) FontWeight.Bold else FontWeight.Normal,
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
            add(
                ChartDay(
                    date = day.date,
                    high = day.tempMax,
                    low = day.tempMin,
                    weatherCode = day.weatherCode,
                    isTrend = false,
                    morningCode = day.morningCode,
                    eveningCode = day.eveningCode,
                    morningTemp = day.morningTemp,
                    eveningTemp = day.eveningTemp,
                ),
            )
        }
        for (point in bundle.trend?.points.orEmpty()) {
            add(ChartDay(point.date, point.tempMax, point.tempMin, null, true))
        }
    }
    if (days.isEmpty()) return
    val step = 62.dp
    val dim = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
    val accent = MaterialTheme.colorScheme.primary
    val scrollState = rememberScrollState()
    val today = PlatformClock.today()
    val todayIndex = remember(days) {
        val index = days.indexOfFirst { it.date.replace("-", "") == today }
        if (index >= 0) index else 0
    }
    val density = LocalDensity.current

    LaunchedEffect(todayIndex, days.size) {
        snapshotFlow { scrollState.maxValue }.first { it > 0 }
        val target = with(density) {
            (step * todayIndex.toFloat()).toPx() - 30.dp.toPx()
        }
        scrollState.scrollTo(target.toInt().coerceIn(0, scrollState.maxValue))
    }

    val trendError = bundle.trend?.error
    val note = when {
        trendError != null -> "趋势数据暂不可用：" + trendError
        bundle.trend?.points.isNullOrEmpty() -> "趋势数据暂不可用"
        else -> "17 天后为趋势数据（灰色虚线），非精确预报"
    }

    Card(
        modifier = Modifier.fillMaxWidth().padding(top = 20.dp),
        shape = RoundedCornerShape(16.dp),
    ) {
        Column(modifier = Modifier.padding(vertical = 14.dp)) {
            Text(
                text = "逐日预报与 16-40 天趋势",
                modifier = Modifier.padding(horizontal = 16.dp),
                fontSize = 17.sp,
                fontWeight = FontWeight.Medium,
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(modifier = Modifier.horizontalScroll(scrollState)) {
                Column(modifier = Modifier.width(step * days.size.toFloat())) {
                    Row {
                        for ((index, day) in days.withIndex()) {
                            val dayAccent = index == todayIndex
                            Column(
                                modifier = Modifier.width(step),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    text = Units.dateShort(day.date),
                                    fontSize = 11.sp,
                                    color = if (dayAccent) accent else dim,
                                    fontWeight = if (dayAccent) FontWeight.Bold else FontWeight.Normal,
                                )
                                Text(
                                    text = relativeDayLabel(day.date, today),
                                    fontSize = 10.sp,
                                    color = if (dayAccent) accent else MaterialTheme.colorScheme.onSurface,
                                    fontWeight = if (dayAccent) FontWeight.Bold else FontWeight.Normal,
                                )
                                WeatherSlice("早", day.morningCode, day.morningTemp, settings, true)
                                WeatherSlice("晚", day.eveningCode, day.eveningTemp, settings, false)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row {
                        for (day in days) {
                            Text(
                                text = day.high?.let { Units.temperature(it, settings.tempUnit) } ?: "—",
                                modifier = Modifier.width(step),
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center,
                                color = if (day.isTrend) dim else WarmColor,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                    Canvas(modifier = Modifier.fillMaxWidth().height(150.dp)) {
                        val bandWidth = size.width / days.size
                        drawRoundRect(
                            color = accent.copy(alpha = 0.15f),
                            topLeft = Offset(xAt(todayIndex, days.size) - bandWidth / 2f, 0f),
                            size = Size(bandWidth, size.height),
                            cornerRadius = CornerRadius(10f, 10f),
                        )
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
                                text = day.low?.let { Units.temperature(it, settings.tempUnit) } ?: "—",
                                modifier = Modifier.width(step),
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center,
                                color = if (day.isTrend) dim else ColdColor,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = note,
                modifier = Modifier.padding(horizontal = 16.dp),
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f),
            )
        }
    }
}

@Composable
private fun WeatherSlice(label: String, code: Int?, temp: Double?, settings: AppSettings, isDay: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = label,
            fontSize = 9.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f),
        )
        Text(
            text = code?.let { weatherSymbol(it, isDay) } ?: "·",
            fontSize = 14.sp,
            modifier = Modifier.padding(horizontal = 2.dp),
        )
        Text(
            text = temp?.let { Units.temperature(it, settings.tempUnit) } ?: "",
            fontSize = 9.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
        )
    }
}

private fun relativeDayLabel(date: String, today: String): String {
    val compact = date.replace("-", "")
    return when (compact) {
        Dates.addDays(today, -1) -> "昨天"
        today -> "今天"
        Dates.addDays(today, 1) -> "明天"
        Dates.addDays(today, 2) -> "后天"
        else -> Dates.weekdayText(compact)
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
    val top = 14.dp.toPx()
    val bottom = size.height - 14.dp.toPx()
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
            drawCircle(color = color, radius = 2.6.dp.toPx(), center = Offset(xAt(index, values.size), yAt(value)))
        }
    }
}
