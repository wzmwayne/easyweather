package com.easyweather.shared.net

import com.easyweather.shared.model.CurrentWeather
import com.easyweather.shared.model.DailyPoint
import com.easyweather.shared.model.HourlyPoint
import com.easyweather.shared.model.Place
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

data class ForecastData(
    val current: CurrentWeather,
    val hourly: List<HourlyPoint>,
    val daily: List<DailyPoint>,
)

class OpenMeteoClient(private val http: HttpClient) {

    suspend fun forecast(place: Place): ForecastData {
        val url = "https://api.open-meteo.com/v1/forecast"
        val response: OmResponse = http.get(url) {
            parameter("latitude", place.lat)
            parameter("longitude", place.lon)
            parameter("timezone", "auto")
            parameter("past_days", 1)
            parameter("forecast_days", 16)
            parameter(
                "current",
                "temperature_2m,relative_humidity_2m,apparent_temperature,is_day,precipitation," +
                    "weather_code,cloud_cover,pressure_msl,wind_speed_10m,wind_direction_10m,wind_gusts_10m",
            )
            parameter(
                "hourly",
                "temperature_2m,precipitation_probability,weather_code,is_day,dew_point_2m,visibility,uv_index",
            )
            parameter(
                "daily",
                "weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max,sunrise,sunset,uv_index_max",
            )
        }.body()

        val hourly = response.hourly
        val daily = response.daily
        val current = response.current
        val currentHourIndex = if (hourly == null || current == null) -1 else {
            val prefix = current.time.take(13)
            hourly.time.indexOfFirst { it.startsWith(prefix) }
        }

        val currentWeather = CurrentWeather(
            time = current?.time ?: "",
            temperature = current?.temperature ?: 0.0,
            apparentTemperature = current?.apparent ?: 0.0,
            humidity = current?.humidity ?: 0,
            precipitation = current?.precipitation ?: 0.0,
            weatherCode = current?.weatherCode ?: 0,
            isDay = (current?.isDay ?: 1) == 1,
            cloudCover = current?.cloudCover ?: 0,
            pressure = current?.pressure ?: 0.0,
            windSpeed = current?.windSpeed ?: 0.0,
            windDirection = current?.windDirection ?: 0,
            windGust = current?.windGust ?: 0.0,
            dewPoint = hourly?.dewPoint?.getOrNull(currentHourIndex),
            visibility = hourly?.visibility?.getOrNull(currentHourIndex)?.let { it / 1000.0 },
            uvIndex = hourly?.uvIndex?.getOrNull(currentHourIndex),
        )

        val hourlyStart = if (hourly == null || current == null) 0 else {
            val prefix = current.time.take(13)
            val index = hourly.time.indexOfFirst { it.startsWith(prefix) }
            if (index >= 0) index else 0
        }

        val hourlyPoints = mutableListOf<HourlyPoint>()
        if (hourly != null) {
            for (i in hourlyStart until hourly.time.size) {
                if (hourlyPoints.size >= 48) break
                hourlyPoints.add(
                    HourlyPoint(
                        time = hourly.time[i],
                        temperature = hourly.temperature.getOrNull(i) ?: continue,
                        precipitationProbability = hourly.precipProb.getOrNull(i) ?: 0,
                        weatherCode = hourly.weatherCode.getOrNull(i) ?: 0,
                        isDay = (hourly.isDay.getOrNull(i) ?: 1) == 1,
                    ),
                )
            }
        }

        val hourlyByDay = HashMap<String, MutableMap<Int, Pair<Int, Double?>>>()
        if (hourly != null) {
            hourly.time.forEachIndexed { index, time ->
                if (time.length < 16) return@forEachIndexed
                val dayKey = time.substring(0, 10).replace("-", "")
                val hour = time.substring(11, 13).toIntOrNull() ?: return@forEachIndexed
                val code = hourly.weatherCode.getOrNull(index) ?: return@forEachIndexed
                hourlyByDay.getOrPut(dayKey) { HashMap() }[hour] = Pair(code, hourly.temperature.getOrNull(index))
            }
        }

        val dailyPoints = mutableListOf<DailyPoint>()
        if (daily != null) {
            for (i in daily.time.indices) {
                if (dailyPoints.size >= 17) break
                val dayKey = daily.time[i].replace("-", "")
                dailyPoints.add(
                    DailyPoint(
                        date = dayKey,
                        weatherCode = daily.weatherCode.getOrNull(i) ?: 0,
                        tempMax = daily.tempMax.getOrNull(i) ?: continue,
                        tempMin = daily.tempMin.getOrNull(i) ?: continue,
                        precipitationProbability = daily.precipProb.getOrNull(i) ?: 0,
                        sunrise = daily.sunrise.getOrNull(i) ?: "",
                        sunset = daily.sunset.getOrNull(i) ?: "",
                        uvIndex = daily.uvIndex.getOrNull(i),
                        morningCode = hourlyByDay[dayKey]?.get(8)?.first,
                        morningTemp = hourlyByDay[dayKey]?.get(8)?.second,
                        eveningCode = hourlyByDay[dayKey]?.get(20)?.first,
                        eveningTemp = hourlyByDay[dayKey]?.get(20)?.second,
                    ),
                )
            }
        }

        return ForecastData(currentWeather, hourlyPoints, dailyPoints)
    }
}

@Serializable
data class OmResponse(
    val current: OmCurrent? = null,
    val hourly: OmHourly? = null,
    val daily: OmDaily? = null,
)

@Serializable
data class OmCurrent(
    val time: String = "",
    @SerialName("temperature_2m") val temperature: Double? = null,
    @SerialName("relative_humidity_2m") val humidity: Int? = null,
    @SerialName("apparent_temperature") val apparent: Double? = null,
    @SerialName("is_day") val isDay: Int? = null,
    val precipitation: Double? = null,
    @SerialName("weather_code") val weatherCode: Int? = null,
    @SerialName("cloud_cover") val cloudCover: Int? = null,
    @SerialName("pressure_msl") val pressure: Double? = null,
    @SerialName("wind_speed_10m") val windSpeed: Double? = null,
    @SerialName("wind_direction_10m") val windDirection: Int? = null,
    @SerialName("wind_gusts_10m") val windGust: Double? = null,
)

@Serializable
data class OmHourly(
    val time: List<String> = emptyList(),
    @SerialName("temperature_2m") val temperature: List<Double?> = emptyList(),
    @SerialName("precipitation_probability") val precipProb: List<Int?> = emptyList(),
    @SerialName("weather_code") val weatherCode: List<Int?> = emptyList(),
    @SerialName("is_day") val isDay: List<Int?> = emptyList(),
    @SerialName("dew_point_2m") val dewPoint: List<Double?> = emptyList(),
    val visibility: List<Double?> = emptyList(),
    @SerialName("uv_index") val uvIndex: List<Double?> = emptyList(),
)

@Serializable
data class OmDaily(
    val time: List<String> = emptyList(),
    @SerialName("weather_code") val weatherCode: List<Int?> = emptyList(),
    @SerialName("temperature_2m_max") val tempMax: List<Double?> = emptyList(),
    @SerialName("temperature_2m_min") val tempMin: List<Double?> = emptyList(),
    @SerialName("precipitation_probability_max") val precipProb: List<Int?> = emptyList(),
    val sunrise: List<String> = emptyList(),
    val sunset: List<String> = emptyList(),
    @SerialName("uv_index_max") val uvIndex: List<Double?> = emptyList(),
)
