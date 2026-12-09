package com.easyweather.shared.model

import kotlinx.serialization.Serializable

@Serializable
enum class DataMode { LOCAL, ONLINE }

@Serializable
enum class ThemeMode { SYSTEM, LIGHT, DARK, BLACK }

@Serializable
enum class TempUnit { C, F }

@Serializable
enum class WindUnit { KMH, MS, MPH, LEVEL }

val DEFAULT_PLACE = Place(
    id = "1:101010100",
    name = "北京",
    admin1 = "北京",
    admin2 = "",
    lat = 39.9042,
    lon = 116.4074,
    timezone = "Asia/Shanghai",
    level = 1,
    cmaCode = "101010100",
    nmcCode = "Wqsps",
)

@Serializable
data class AppSettings(
    val cities: List<Place> = listOf(DEFAULT_PLACE),
    val selectedId: String = DEFAULT_PLACE.id,
    val mode: DataMode = DataMode.LOCAL,
    val serverUrl: String = "https://wzml.us.ci",
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val tempUnit: TempUnit = TempUnit.C,
    val windUnit: WindUnit = WindUnit.KMH,
    val hour24: Boolean = true,
    val aqiEnabled: Boolean = true,
)

@Serializable
data class CacheEntry(
    val placeId: String,
    val bundle: WeatherBundle,
    val savedAt: Long,
)
