package com.easyweather.shared.data

import com.easyweather.shared.model.AirQuality
import kotlin.math.roundToInt

object Aqi {

    private val pm25Bp = doubleArrayOf(0.0, 35.0, 75.0, 115.0, 150.0, 250.0, 350.0, 500.0)
    private val pm10Bp = doubleArrayOf(0.0, 50.0, 150.0, 250.0, 350.0, 420.0, 500.0, 600.0)
    private val so2Bp = doubleArrayOf(0.0, 50.0, 150.0, 475.0, 800.0, 1600.0, 2100.0, 2620.0)
    private val no2Bp = doubleArrayOf(0.0, 40.0, 80.0, 180.0, 280.0, 565.0, 750.0, 940.0)
    private val coBp = doubleArrayOf(0.0, 2.0, 4.0, 14.0, 24.0, 36.0, 48.0, 60.0)
    private val o3Bp = doubleArrayOf(0.0, 100.0, 160.0, 215.0, 265.0, 800.0)
    private val iaqiBp = doubleArrayOf(0.0, 50.0, 100.0, 150.0, 200.0, 300.0, 400.0, 500.0)

    fun compute(
        pm25: Double?,
        pm10: Double?,
        so2: Double?,
        no2: Double?,
        o3: Double?,
        co: Double?,
        usAqi: Int? = null,
    ): AirQuality? {
        if (pm25 == null && pm10 == null && so2 == null && no2 == null && o3 == null && co == null) {
            return null
        }
        val values = linkedMapOf<String, Int?>(
            "PM2.5" to iaqiOf(pm25, pm25Bp),
            "PM10" to iaqiOf(pm10, pm10Bp),
            "SO2" to iaqiOf(so2, so2Bp),
            "NO2" to iaqiOf(no2, no2Bp),
            "O3" to iaqiOf(o3, o3Bp),
            "CO" to iaqiOf(co?.div(1000.0), coBp),
        )
        val aqi = values.values.filterNotNull().maxOrNull()
        val primary = if ((aqi ?: 0) > 50) {
            values.entries.filter { it.value != null }.maxByOrNull { it.value ?: 0 }?.key
        } else {
            null
        }
        return AirQuality(
            aqi = aqi,
            level = levelText(aqi),
            pm25 = pm25,
            pm10 = pm10,
            o3 = o3,
            no2 = no2,
            so2 = so2,
            co = co,
            primary = primary,
            usAqi = usAqi,
        )
    }

    private fun iaqiOf(concentration: Double?, breakpoints: DoubleArray): Int? {
        if (concentration == null || concentration < 0) return null
        for (i in 1 until breakpoints.size) {
            if (concentration <= breakpoints[i]) {
                val low = breakpoints[i - 1]
                val high = breakpoints[i]
                val lowIndex = iaqiBp[i - 1]
                val highIndex = iaqiBp[i]
                val ratio = if (high - low == 0.0) 0.0 else (concentration - low) / (high - low)
                return (lowIndex + (highIndex - lowIndex) * ratio).roundToInt()
            }
        }
        return 500
    }

    fun levelText(aqi: Int?): String {
        val v = aqi ?: return "未知"
        return when {
            v <= 50 -> "优"
            v <= 100 -> "良"
            v <= 150 -> "轻度污染"
            v <= 200 -> "中度污染"
            v <= 300 -> "重度污染"
            else -> "严重污染"
        }
    }
}
