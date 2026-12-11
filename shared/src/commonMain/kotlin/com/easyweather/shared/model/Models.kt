package com.easyweather.shared.model

import kotlinx.serialization.Serializable

@Serializable
data class Place(
    val id: String,
    val name: String,
    val admin1: String = "",
    val admin2: String = "",
    val lat: Double,
    val lon: Double,
    val timezone: String = "Asia/Shanghai",
    val level: Int = 3,
    val cmaCode: String = "",
    val nmcCode: String = "",
) {
    val displayName: String
        get() {
            val parts = mutableListOf<String>()
            if (admin1.isNotEmpty() && admin1 != name) parts.add(admin1)
            if (admin2.isNotEmpty() && admin2 != name && admin2 != admin1) parts.add(admin2)
            parts.add(name)
            return parts.joinToString("-")
        }
}

@Serializable
data class CurrentWeather(
    val time: String = "",
    val temperature: Double = 0.0,
    val apparentTemperature: Double = 0.0,
    val humidity: Int = 0,
    val precipitation: Double = 0.0,
    val weatherCode: Int = 0,
    val isDay: Boolean = true,
    val cloudCover: Int = 0,
    val pressure: Double = 0.0,
    val windSpeed: Double = 0.0,
    val windDirection: Int = 0,
    val windGust: Double = 0.0,
    val dewPoint: Double? = null,
    val visibility: Double? = null,
    val uvIndex: Double? = null,
)

@Serializable
data class HourlyPoint(
    val time: String,
    val temperature: Double,
    val precipitationProbability: Int = 0,
    val weatherCode: Int = 0,
    val isDay: Boolean = true,
    val precipitationMm: Double? = null,
    val visibilityKm: Double? = null,
    val cloudCoverPct: Int? = null,
)

@Serializable
data class DailyPoint(
    val date: String,
    val weatherCode: Int = 0,
    val tempMax: Double,
    val tempMin: Double,
    val precipitationProbability: Int = 0,
    val sunrise: String = "",
    val sunset: String = "",
    val uvIndex: Double? = null,
    val morningCode: Int? = null,
    val eveningCode: Int? = null,
    val morningTemp: Double? = null,
    val eveningTemp: Double? = null,
    val precipitationMm: Double? = null,
)

@Serializable
data class TrendPoint(
    val date: String,
    val tempMax: Double? = null,
    val tempMin: Double? = null,
    val anomaly: Double? = null,
    val precipProbability: Int? = null,
)

@Serializable
data class TrendBlock(
    val points: List<TrendPoint> = emptyList(),
    val note: String = "趋势数据，非精确预报",
    val error: String? = null,
)

@Serializable
data class AirQuality(
    val aqi: Int? = null,
    val level: String = "",
    val pm25: Double? = null,
    val pm10: Double? = null,
    val o3: Double? = null,
    val no2: Double? = null,
    val so2: Double? = null,
    val co: Double? = null,
    val primary: String? = null,
    val usAqi: Int? = null,
)

@Serializable
data class WeatherBundle(
    val schemaVersion: Int = 1,
    val generatedAt: Long,
    val source: String,
    val place: Place,
    val current: CurrentWeather? = null,
    val hourly: List<HourlyPoint> = emptyList(),
    val daily: List<DailyPoint> = emptyList(),
    val trend: TrendBlock? = null,
    val air: AirQuality? = null,
    val cachedAt: Long? = null,
    val notes: List<String> = emptyList(),
)
