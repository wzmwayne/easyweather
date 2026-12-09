package com.easyweather.shared.net

import com.easyweather.shared.model.AirQuality
import com.easyweather.shared.model.CurrentWeather
import com.easyweather.shared.model.DailyPoint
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

    private fun io.ktor.client.request.HttpRequestBuilder.installParam(code: String) {
        url.parameters.append("stationid", code)
    }
}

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
        time = publish_time,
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
