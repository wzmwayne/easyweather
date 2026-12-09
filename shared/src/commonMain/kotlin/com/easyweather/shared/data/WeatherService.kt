package com.easyweather.shared.data

import com.easyweather.shared.model.WeatherBundle
import com.easyweather.shared.model.Place
import com.easyweather.shared.net.AirQualityClient
import com.easyweather.shared.net.CmaTrendClient
import com.easyweather.shared.net.NmcClient
import com.easyweather.shared.net.OpenMeteoClient
import com.easyweather.shared.net.createHttpClient
import com.easyweather.shared.util.PlatformClock
import io.ktor.client.HttpClient
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

class WeatherService(private val http: HttpClient = createHttpClient()) {

    private val meteo = OpenMeteoClient(http)
    private val air = AirQualityClient(http)
    private val trend = CmaTrendClient(http)
    private val nmc = NmcClient(http)

    suspend fun load(place: Place, includeAir: Boolean): WeatherBundle = coroutineScope {
        val forecastJob = async { meteo.forecast(place) }
        val airJob = if (includeAir) async { runCatching { air.load(place) }.getOrNull() } else null
        val trendJob = async { trend.load(place.cmaCode) }
        val nmcJob = async {
            if (place.nmcCode.isBlank()) null else runCatching { nmc.load(place.nmcCode) }.getOrNull()
        }
        val nmcHourlyJob = async {
            if (place.nmcCode.isBlank()) null else runCatching { nmc.loadHourly(place.nmcCode) }.getOrNull()
        }

        val forecast = forecastJob.await()
        val airValue = airJob?.await()
        val trendValue = trendJob.await()
        val nmcValue = nmcJob.await()
        val nmcHourly = nmcHourlyJob.await()

        val notes = mutableListOf<String>()
        if (includeAir && airValue == null && nmcValue?.air == null) notes.add("空气质量数据暂不可用")

        val current = nmcValue?.current ?: forecast.current
        val daily = forecast.daily.map { day ->
            val nmcDay = nmcValue?.daily?.get(day.date)
            if (nmcDay == null) {
                day
            } else {
                val probability = day.precipitationProbability
                val floored = if ((nmcDay.precipitationMm ?: 0.0) > 0.0) maxOf(probability, 60) else probability
                nmcDay.copy(precipitationProbability = floored)
            }
        }
        val hourly = if (nmcHourly == null) {
            forecast.hourly
        } else {
            val probability = forecast.hourly.associateBy { it.time.take(13) }
            nmcHourly.map { point ->
                val base = probability[point.time.take(13)]?.precipitationProbability ?: 0
                val floored = if ((point.precipitationMm ?: 0.0) > 0.0) maxOf(base, 60) else base
                point.copy(precipitationProbability = floored)
            }
        }
        if (nmcValue != null) {
            notes.add("实况与 7 天预报来自中央气象台，其余来自 Open-Meteo")
        } else if (place.nmcCode.isNotBlank()) {
            notes.add("中央气象台数据暂不可用，已回退 Open-Meteo")
        }

        WeatherBundle(
            generatedAt = PlatformClock.nowMillis() / 1000,
            source = if (nmcValue != null) "nmc+open-meteo" else "open-meteo",
            place = place,
            current = current,
            hourly = hourly,
            daily = daily,
            trend = trendValue,
            air = nmcValue?.air ?: airValue,
            notes = notes,
        )
    }
}
