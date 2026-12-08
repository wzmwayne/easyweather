package com.easyweather.shared.data

import com.easyweather.shared.model.WeatherBundle
import com.easyweather.shared.model.Place
import com.easyweather.shared.net.AirQualityClient
import com.easyweather.shared.net.CmaTrendClient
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

    suspend fun load(place: Place, includeAir: Boolean): WeatherBundle = coroutineScope {
        val forecastJob = async { meteo.forecast(place) }
        val airJob = if (includeAir) async { runCatching { air.load(place) }.getOrNull() } else null
        val trendJob = async { trend.load(place.cmaCode) }

        val forecast = forecastJob.await()
        val airValue = airJob?.await()
        val trendValue = trendJob.await()

        val notes = mutableListOf<String>()
        if (includeAir && airValue == null) notes.add("空气质量数据暂不可用")

        WeatherBundle(
            generatedAt = PlatformClock.nowMillis() / 1000,
            source = "open-meteo",
            place = place,
            current = forecast.current,
            hourly = forecast.hourly,
            daily = forecast.daily,
            trend = trendValue,
            air = airValue,
            notes = notes,
        )
    }
}
