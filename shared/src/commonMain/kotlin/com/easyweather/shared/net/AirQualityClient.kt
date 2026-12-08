package com.easyweather.shared.net

import com.easyweather.shared.data.Aqi
import com.easyweather.shared.model.AirQuality
import com.easyweather.shared.model.Place
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

class AirQualityClient(private val http: HttpClient) {

    suspend fun load(place: Place): AirQuality? {
        val response: AqResponse = http.get("https://air-quality-api.open-meteo.com/v1/air-quality") {
            parameter("latitude", place.lat)
            parameter("longitude", place.lon)
            parameter("timezone", "auto")
            parameter("past_days", 1)
            parameter("forecast_days", 1)
            parameter("current", "pm10,pm2_5,carbon_monoxide,nitrogen_dioxide,sulphur_dioxide,ozone,us_aqi")
            parameter("hourly", "pm10,pm2_5,carbon_monoxide,nitrogen_dioxide,sulphur_dioxide,ozone")
        }.body()

        val current = response.current
        val hourly = response.hourly
        val end = current?.time ?: hourly?.time?.lastOrNull() ?: ""
        val count = if (hourly == null) 0 else hourly.time.count { it <= end }

        fun mean(values: List<Double?>): Double? {
            if (count <= 0) return null
            val from = maxOf(0, count - 24)
            val slice = values.subList(from, count).filterNotNull()
            if (slice.isEmpty()) return null
            return slice.sum() / slice.size
        }

        val pm25 = hourly?.pm25?.let { mean(it) } ?: current?.pm25
        val pm10 = hourly?.pm10?.let { mean(it) } ?: current?.pm10
        val so2 = hourly?.so2?.let { mean(it) } ?: current?.so2
        val no2 = hourly?.no2?.let { mean(it) } ?: current?.no2
        val o3 = hourly?.ozone?.let { mean(it) } ?: current?.ozone
        val co = hourly?.co?.let { mean(it) } ?: current?.co

        return Aqi.compute(pm25, pm10, so2, no2, o3, co, current?.usAqi)
    }
}

@Serializable
data class AqResponse(
    val current: AqCurrent? = null,
    val hourly: AqHourly? = null,
)

@Serializable
data class AqCurrent(
    val time: String = "",
    val pm10: Double? = null,
    @SerialName("pm2_5") val pm25: Double? = null,
    @SerialName("carbon_monoxide") val co: Double? = null,
    @SerialName("nitrogen_dioxide") val no2: Double? = null,
    @SerialName("sulphur_dioxide") val so2: Double? = null,
    val ozone: Double? = null,
    @SerialName("us_aqi") val usAqi: Int? = null,
)

@Serializable
data class AqHourly(
    val time: List<String> = emptyList(),
    val pm10: List<Double?> = emptyList(),
    @SerialName("pm2_5") val pm25: List<Double?> = emptyList(),
    @SerialName("carbon_monoxide") val co: List<Double?> = emptyList(),
    @SerialName("nitrogen_dioxide") val no2: List<Double?> = emptyList(),
    @SerialName("sulphur_dioxide") val so2: List<Double?> = emptyList(),
    val ozone: List<Double?> = emptyList(),
)
