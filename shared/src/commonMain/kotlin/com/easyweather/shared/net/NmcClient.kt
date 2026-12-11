package com.easyweather.shared.net

import com.easyweather.shared.model.AirQuality
import com.easyweather.shared.model.CurrentWeather
import com.easyweather.shared.model.DailyPoint
import com.easyweather.shared.model.HourlyPoint
import com.easyweather.shared.util.Dates
import com.easyweather.shared.util.PlatformClock
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.header
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonPrimitive

data class NmcSnapshot(
    val current: CurrentWeather?,
    val daily: Map<String, DailyPoint>,
    val air: AirQuality?,
    val publishTime: String,
)

class NmcClient(private val http: HttpClient) {

    suspend fun load(code: String): NmcSnapshot? {
        if (code.isBlank()) return null
        val response: NmcResponse = http.get("https://www.nmc.cn/rest/weather") {
            header("Referer", "https://www.nmc.cn/")
            header("User-Agent", "Mozilla/5.0 (Linux; Android 10) AppleWebKit/537.36 Chrome/120 Mobile Safari/537.36")
            installParam(code)
        }.body()
        val data = response.data ?: return null
        val publish = data.real?.publish_time ?: ""
        return NmcSnapshot(
            current = data.real?.toCurrent(),
            daily = data.predict?.detail.orEmpty().mapNotNull { it.toDaily() }.associateBy { it.date },
            air = data.air?.toAirQuality(),
            publishTime = publish,
        )
    }

    suspend fun loadHourly(code: String): List<HourlyPoint>? {
        if (code.isBlank()) return null
        val response: NmcHourlyResponse = http.get("https://www.nmc.cn/rest/hourly") {
            header("Referer", "https://www.nmc.cn/")
            header("User-Agent", "Mozilla/5.0 (Linux; Android 10) AppleWebKit/537.36 Chrome/120 Mobile Safari/537.36")
            installParam(code)
        }.body()
        val raw = response.data?.hourly.orEmpty().mapNotNull { point ->
            val minute = parseNmcTime(point.time) ?: return@mapNotNull null
            val temp = point.temperature ?: return@mapNotNull null
            ParsedHour(
                minute = minute,
                temp = temp,
                code = nmcIconToWmo(point.code),
                precip = point.precipitation ?: 0.0,
                visibility = point.visibility ?: 0.0,
                cloud = point.totalCloudCover ?: 0.0,
            )
        }.sortedBy { it.minute }
        if (raw.size < 2) return null

        val nowMinute = PlatformClock.nowMillis() / 60000L
        val start = nowMinute / 60L * 60L
        val result = ArrayList<HourlyPoint>(48)
        for (i in 0 until 48) {
            val target = start + i * 60L
            val index = raw.indexOfLast { it.minute <= target }
            val a = raw.getOrNull(index) ?: raw.first()
            val b = raw.getOrNull(index + 1) ?: a
            val ratio = if (b.minute == a.minute) {
                0.0
            } else {
                ((target - a.minute).toDouble() / (b.minute - a.minute)).coerceIn(0.0, 1.0)
            }
            val temp = a.temp + (b.temp - a.temp) * ratio
            val code = if (ratio < 0.5) a.code else b.code
            val precip = if (ratio < 0.5) a.precip else b.precip
            val local = target + 480L
            val hour = ((local % 1440L) / 60L).toInt()
            result.add(
                HourlyPoint(
                    time = isoFromMinutes(local),
                    temperature = temp,
                    precipitationProbability = 0,
                    weatherCode = code,
                    isDay = hour in 6..18,
                    precipitationMm = precip.takeIf { it > 0.0 },
                    visibilityKm = (if (ratio < 0.5) a.visibility else b.visibility).takeIf { it > 0.0 },
                    cloudCoverPct = (if (ratio < 0.5) a.cloud else b.cloud).toInt(),
                ),
            )
        }
        return result
    }

    private fun io.ktor.client.request.HttpRequestBuilder.installParam(code: String) {
        url.parameters.append("stationid", code)
    }
}

private data class ParsedHour(
    val minute: Long,
    val temp: Double,
    val code: Int,
    val precip: Double,
    val visibility: Double,
    val cloud: Double,
)

private fun parseNmcTime(text: String): Long? {
    val parts = text.split(' ', '/', ':')
    if (parts.size < 5) return null
    val year = parts[0].toIntOrNull() ?: return null
    val month = parts[1].toIntOrNull() ?: return null
    val day = parts[2].toIntOrNull() ?: return null
    val hour = parts[3].toIntOrNull() ?: return null
    val minute = parts[4].toIntOrNull() ?: return null
    return Dates.epochDay(year, month, day) * 1440L + hour * 60L + minute - 480L
}

private fun isoFromMinutes(localMinutes: Long): String {
    val dayIndex = if (localMinutes >= 0) localMinutes / 1440L else (localMinutes - 1439L) / 1440L
    val minuteOfDay = (localMinutes - dayIndex * 1440L).toInt()
    val date = Dates.fromEpochDay(dayIndex)
    val hour = minuteOfDay / 60
    val minute = minuteOfDay % 60
    return date.substring(0, 4) + "-" + date.substring(4, 6) + "-" + date.substring(6, 8) +
        "T" + Dates.pad(hour.toLong(), 2) + ":" + Dates.pad(minute.toLong(), 2)
}

@Serializable
data class NmcHourlyResponse(val msg: String = "", val code: Int = 0, val data: NmcHourlyData? = null)

@Serializable
data class NmcHourlyData(val hourly: List<NmcHourPoint> = emptyList(), val lastUpdate: String = "")

@Serializable
data class NmcHourPoint(
    val time: String = "",
    val text: String = "",
    val code: String = "",
    val temperature: Double? = null,
    val precipitation: Double? = null,
    val humidity: Double? = null,
    val windDirectionDegree: Double? = null,
    val windSpeed: Double? = null,
    val pressure: Double? = null,
    val visibility: Double? = null,
    val totalCloudCover: Double? = null,
)

private fun Double?.valid(): Double? = if (this == null || this >= 9999.0 || this <= -9999.0) null else this

private fun CurrentWeather?.orFallback(fallback: CurrentWeather): CurrentWeather = this ?: fallback

@Serializable
data class NmcResponse(val msg: String = "", val code: Int = 0, val data: NmcData? = null)

@Serializable
data class NmcData(
    val real: NmcReal? = null,
    val predict: NmcPredict? = null,
    val air: NmcAir? = null,
)

@Serializable
data class NmcReal(
    @SerialName("publish_time") val publish_time: String = "",
    val weather: NmcWeather? = null,
    val wind: NmcWind? = null,
    val sunriseSunset: NmcSun? = null,
)

@Serializable
data class NmcWeather(
    val temperature: JsonPrimitive? = null,
    val humidity: Double? = null,
    val airpressure: Double? = null,
    val rain: Double? = null,
    val info: String = "",
    val img: String = "",
    val feelst: Double? = null,
)

@Serializable
data class NmcWind(
    val direct: String = "",
    val degree: Double? = null,
    val power: String = "",
    val speed: Double? = null,
)

@Serializable
data class NmcSun(val sunrise: String = "", val sunset: String = "")

@Serializable
data class NmcPredict(val detail: List<NmcDay> = emptyList())

@Serializable
data class NmcDay(
    val date: String = "",
    val day: NmcPeriod? = null,
    val night: NmcPeriod? = null,
    val precipitation: Double? = null,
)

@Serializable
data class NmcPeriod(val weather: NmcWeather? = null, val wind: NmcWind? = null)

@Serializable
data class NmcAir(
    val aqi: Int? = null,
    val text: String = "",
    @SerialName("forecasttime") val forecastTime: String = "",
)

private fun NmcReal.toCurrent(): CurrentWeather? {
    val w = weather ?: return null
    val temp = w.temperature?.content?.toDoubleOrNull() ?: return null
    val speed = wind?.speed
    val degree = wind?.degree
    return CurrentWeather(
        time = publish_time.replace(" ", "T"),
        temperature = temp,
        apparentTemperature = w.feelst.valid() ?: temp,
        humidity = (w.humidity.valid() ?: 0.0).toInt(),
        precipitation = w.rain.valid() ?: 0.0,
        weatherCode = nmcIconToWmo(w.img),
        isDay = isDaytime(sunriseSunset),
        cloudCover = 0,
        pressure = w.airpressure.valid() ?: 0.0,
        windSpeed = (speed.valid() ?: 0.0) * 3.6,
        windDirection = (degree.valid() ?: 0.0).toInt(),
        windGust = 0.0,
    )
}

private fun isDaytime(sun: NmcSun?): Boolean {
    if (sun == null || sun.sunrise.isBlank() || sun.sunset.isBlank()) return true
    val hour = PlatformClock.localHm(PlatformClock.nowMillis()).take(2).toIntOrNull() ?: 12
    val sunrise = sun.sunrise.substringAfter(' ').take(2).toIntOrNull() ?: 6
    val sunset = sun.sunset.substringAfter(' ').take(2).toIntOrNull() ?: 18
    return hour in sunrise..sunset
}

private fun NmcDay.toDaily(): DailyPoint? {
    val dayTemp = day?.weather?.temperature?.content?.toDoubleOrNull()
    val nightTemp = night?.weather?.temperature?.content?.toDoubleOrNull()
    if (dayTemp == null || nightTemp == null) return null
    if (dayTemp >= 9999 || nightTemp >= 9999) return null
    val dayCode = nmcIconToWmo(day?.weather?.img ?: "")
    val nightCode = nmcIconToWmo(night?.weather?.img ?: "")
    return DailyPoint(
        date = date.replace("-", ""),
        weatherCode = dayCode,
        tempMax = dayTemp,
        tempMin = nightTemp,
        precipitationProbability = 0,
        morningCode = dayCode,
        eveningCode = nightCode,
        morningTemp = dayTemp,
        eveningTemp = nightTemp,
        precipitationMm = precipitation,
    )
}

private fun NmcAir.toAirQuality(): AirQuality? {
    val value = aqi ?: return null
    return AirQuality(aqi = value, level = text)
}

// 中国天气网/nmc 使用的图标编码 → WMO 近似码
fun nmcIconToWmo(icon: String): Int {
    val code = icon.toIntOrNull() ?: 99
    return when (code) {
        0 -> 0
        1 -> 2
        2 -> 3
        3 -> 80
        4 -> 95
        5 -> 96
        6 -> 68
        7 -> 61
        8 -> 63
        9 -> 65
        10 -> 65
        11 -> 65
        12 -> 65
        13 -> 85
        14 -> 71
        15 -> 73
        16 -> 75
        17 -> 75
        18 -> 45
        19 -> 66
        20 -> 45
        21 -> 61
        22 -> 63
        23 -> 65
        24 -> 65
        25 -> 65
        26 -> 71
        27 -> 73
        28 -> 75
        29 -> 45
        30 -> 45
        31 -> 45
        53 -> 45
        else -> 3
    }
}
