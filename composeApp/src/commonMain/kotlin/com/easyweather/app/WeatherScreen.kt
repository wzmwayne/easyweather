package com.easyweather.app

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.easyweather.shared.model.AppSettings
import com.easyweather.shared.model.AirQuality
import com.easyweather.shared.model.DailyPoint
import com.easyweather.shared.model.Place
import com.easyweather.shared.model.TrendBlock
import com.easyweather.shared.model.TrendPoint
import com.easyweather.shared.model.WeatherBundle
import com.easyweather.shared.util.Dates
import com.easyweather.shared.util.PlatformClock
import com.easyweather.shared.util.Units

@Composable
fun WeatherScreen(
    settings: AppSettings,
    bundle: WeatherBundle?,
    loading: Boolean,
    error: String?,
    onSelectCity: (Place) -> Unit,
    onRefresh: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val place = settings.cities.firstOrNull { it.id == settings.selectedId } ?: settings.cities.first()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
    ) {
        CityBar(settings = settings, selected = place, onSelectCity = onSelectCity, onOpenSettings = onOpenSettings)
        if (loading && bundle == null) {
            Box(modifier = Modifier.fillMaxWidth().height(240.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (bundle == null && error != null) {
            ErrorCard(settings = settings, message = error, onRefresh = onRefresh, onOpenSettings = onOpenSettings)
        } else if (bundle != null) {
            if (error != null) {
                Text(
                    text = "刷新失败：" + error,
                    color = Color(0xFFE0A030),
                    fontSize = 12.sp,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }
            CurrentCard(bundle = bundle, settings = settings)
            val air = bundle.air
            if (settings.aqiEnabled && air != null) {
                AirCard(air = air)
            }
            HourlySection(bundle = bundle, settings = settings)
            DailySection(bundle = bundle, settings = settings)
            TrendSection(trend = bundle.trend)
            Footer(bundle = bundle)
        }
        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun CityBar(settings: AppSettings, selected: Place, onSelectCity: (Place) -> Unit, onOpenSettings: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            for (city in settings.cities) {
                FilterChip(
                    selected = city.id == selected.id,
                    onClick = { onSelectCity(city) },
                    label = { Text(text = city.name, fontSize = 13.sp) },
                )
            }
        }
        TextButton(onClick = onOpenSettings) {
            Text(text = "设置")
        }
    }
}

@Composable
private fun ErrorCard(settings: AppSettings, message: String, onRefresh: () -> Unit, onOpenSettings: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth().padding(top = 24.dp)) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(text = "无法获取天气", fontWeight = FontWeight.Medium, fontSize = 18.sp)
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = message, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = if (settings.mode == com.easyweather.shared.model.DataMode.LOCAL) {
                    "本地模式需要直接访问上游数据源，请检查网络；也可以切换到在线模式。"
                } else {
                    "在线模式需要可用的服务器地址，可在设置中修改。"
                },
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
            )
            Spacer(modifier = Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TextButton(onClick = onRefresh) { Text(text = "重试") }
                TextButton(onClick = onOpenSettings) { Text(text = "打开设置") }
            }
        }
    }
}

@Composable
private fun CurrentCard(bundle: WeatherBundle, settings: AppSettings) {
    val current = bundle.current ?: return
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = bundle.place.displayName,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = Units.temperature(current.temperature, settings.tempUnit),
                    fontSize = 64.sp,
                    fontWeight = FontWeight.Light,
                )
                Spacer(modifier = Modifier.width(16.dp))
                Text(text = weatherSymbol(current.weatherCode, current.isDay), fontSize = 44.sp)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = weatherText(current.weatherCode), fontSize = 16.sp)
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "体感 " + Units.temperature(current.apparentTemperature, settings.tempUnit),
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
            Spacer(modifier = Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                Metric("湿度", current.humidity.toString() + "%", Modifier.weight(1f))
                Metric("风", Units.wind(current.windSpeed, settings.windUnit) + " " + Units.windDirectionText(current.windDirection), Modifier.weight(1.4f))
                Metric("气压", Units.round1(current.pressure) + " hPa", Modifier.weight(1f))
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                Metric("能见度", current.visibility?.let { Units.round1(it) + " km" } ?: "—", Modifier.weight(1f))
                Metric("紫外线", current.uvIndex?.let { Units.round1(it) } ?: "—", Modifier.weight(1f))
                Metric("露点", current.dewPoint?.let { Units.temperature(it, settings.tempUnit) } ?: "—", Modifier.weight(1f))
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "云量 " + current.cloudCover.toString() + "%" + (if (current.windGust > 0) " · 阵风 " + Units.wind(current.windGust, settings.windUnit) else ""),
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f),
            )
        }
    }
}

@Composable
private fun Metric(label: String, value: String, modifier: Modifier) {
    Column(modifier = modifier) {
        Text(text = label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
        Text(text = value, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}

@Composable
private fun AirCard(air: AirQuality) {
    Card(modifier = Modifier.fillMaxWidth().padding(top = 10.dp), shape = RoundedCornerShape(14.dp)) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(modifier = Modifier.size(8.dp).background(aqiColor(air.aqi), CircleShape))
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = "空气质量", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
            Spacer(modifier = Modifier.width(10.dp))
            Text(text = "AQI " + (air.aqi?.toString() ?: "—"), fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = air.level, fontSize = 13.sp, color = aqiColor(air.aqi))
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = primaryText(air),
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
            )
        }
    }
}

private fun primaryText(air: AirQuality): String {
    val name = air.primary ?: return "国标 AQI"
    val value = when (name) {
        "PM2.5" -> air.pm25
        "PM10" -> air.pm10
        "O3" -> air.o3
        "NO2" -> air.no2
        "SO2" -> air.so2
        else -> air.co
    }
    return name + " " + (value?.let { Units.round1(it) } ?: "—") + " μg/m³"
}

private fun aqiColor(aqi: Int?): Color {
    val v = aqi ?: return Color(0xFF9E9E9E)
    return when {
        v <= 50 -> Color(0xFF4CAF50)
        v <= 100 -> Color(0xFFCDDC39)
        v <= 150 -> Color(0xFFFF9800)
        v <= 200 -> Color(0xFFF44336)
        v <= 300 -> Color(0xFF9C27B0)
        else -> Color(0xFF7B1FA2)
    }
}

@Composable
private fun HourlySection(bundle: WeatherBundle, settings: AppSettings) {
    Column(modifier = Modifier.padding(top = 20.dp)) {
        Text(text = "48 小时预报", fontSize = 15.sp, fontWeight = FontWeight.Medium)
        Spacer(modifier = Modifier.height(10.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            items(bundle.hourly) { point ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = Units.hourText(point.time, settings.hour24),
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(text = weatherSymbol(point.weatherCode, point.isDay), fontSize = 20.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(text = Units.temperature(point.temperature, settings.tempUnit), fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (point.precipitationProbability > 0) point.precipitationProbability.toString() + "%" else " ",
                        fontSize = 10.sp,
                        color = Color(0xFF4A90E2),
                    )
                }
            }
        }
    }
}

@Composable
private fun DailySection(bundle: WeatherBundle, settings: AppSettings) {
    val today = PlatformClock.today()
    val tomorrow = Dates.addDays(today, 1)
    Column(modifier = Modifier.padding(top = 22.dp)) {
        Text(text = "16 天预报", fontSize = 15.sp, fontWeight = FontWeight.Medium)
        Spacer(modifier = Modifier.height(8.dp))
        for (day in bundle.daily) {
            DailyRow(day = day, settings = settings, today = today, tomorrow = tomorrow)
            HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f))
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
        modifier = Modifier.fillMaxWidth().padding(vertical = 9.dp),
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
            color = Color(0xFF4A90E2),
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

@Composable
private fun TrendSection(trend: TrendBlock?) {
    Card(modifier = Modifier.fillMaxWidth().padding(top = 22.dp), shape = RoundedCornerShape(16.dp)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = "16-40 天趋势", fontSize = 15.sp, fontWeight = FontWeight.Medium)
            Spacer(modifier = Modifier.height(10.dp))
            if (trend == null || trend.points.isEmpty()) {
                Text(
                    text = "趋势数据暂不可用：" + (trend?.error ?: "上游未返回数据"),
                    fontSize = 12.sp,
                    color = Color(0xFFE0A030),
                )
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    items(trend.points) { point ->
                        TrendItem(point)
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = trend?.note ?: "趋势数据，非精确预报",
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f),
            )
        }
    }
}

@Composable
private fun TrendItem(point: TrendPoint) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(56.dp)) {
        Text(
            text = Units.dateShort(point.date),
            fontSize = 10.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = point.tempMax?.let { Units.round1(it) + "°" } ?: "—",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
        )
        Text(
            text = point.tempMin?.let { Units.round1(it) + "°" } ?: "—",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
        )
        Spacer(modifier = Modifier.height(6.dp))
        val anomaly = point.anomaly
        val text = if (anomaly == null) "—" else (if (anomaly >= 0) "偏暖 " else "偏冷 ") + Units.round1(kotlin.math.abs(anomaly)) + "°"
        Text(
            text = text,
            fontSize = 10.sp,
            color = when {
                anomaly == null -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                anomaly > 0.5 -> Color(0xFFE0703C)
                anomaly < -0.5 -> Color(0xFF4A90E2)
                else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
            },
        )
        Spacer(modifier = Modifier.height(4.dp))
        val strength = if (anomaly == null) 0f else (kotlin.math.abs(anomaly) / 5.0).coerceAtMost(1.0).toFloat()
        Box(
            modifier = Modifier
                .height(3.dp)
                .width((strength * 40 + 2).dp)
                .background(
                    if (anomaly != null && anomaly > 0.5) Color(0xFFE0703C) else if (anomaly != null && anomaly < -0.5) Color(0xFF4A90E2) else Color(0xFF9E9E9E),
                    RoundedCornerShape(2.dp),
                ),
        )
    }
}

@Composable
private fun Footer(bundle: WeatherBundle) {
    val cachedText = bundle.cachedAt?.let { " · 缓存于 " + PlatformClock.localHm(it * 1000) } ?: ""
    Column(modifier = Modifier.padding(top = 18.dp)) {
        for (note in bundle.notes) {
            Text(text = note, fontSize = 11.sp, color = Color(0xFFE0A030))
        }
        Text(
            text = "数据：Open-Meteo（CC BY 4.0）· 趋势：中国天气网" + cachedText,
            fontSize = 10.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f),
        )
    }
}
