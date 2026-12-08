package com.easyweather.shared.util

import com.easyweather.shared.model.AppSettings
import com.easyweather.shared.model.TempUnit
import com.easyweather.shared.model.WindUnit
import kotlin.math.round

object Units {

    fun temperature(celsius: Double, unit: TempUnit): String {
        val value = if (unit == TempUnit.F) celsius * 9.0 / 5.0 + 32.0 else celsius
        return (round(value * 10.0) / 10.0).toString().removeSuffix(".0") + "°"
    }

    fun temperatureValue(celsius: Double, unit: TempUnit): Double {
        return if (unit == TempUnit.F) celsius * 9.0 / 5.0 + 32.0 else celsius
    }

    fun beaufort(kmh: Double): Int {
        val limits = listOf(1.0, 5.0, 11.0, 19.0, 28.0, 38.0, 49.0, 61.0, 74.0, 88.0, 102.0, 117.0)
        return limits.indexOfFirst { kmh < it }.let { if (it < 0) 12 else it }
    }

    fun wind(kmh: Double, unit: WindUnit): String {
        return when (unit) {
            WindUnit.KMH -> round1(kmh) + " km/h"
            WindUnit.MS -> round1(kmh / 3.6) + " m/s"
            WindUnit.MPH -> round1(kmh / 1.609344) + " mph"
            WindUnit.LEVEL -> beaufort(kmh).toString() + " 级"
        }
    }

    fun round1(value: Double): String {
        return (round(value * 10.0) / 10.0).toString().removeSuffix(".0")
    }

    fun hourText(isoTime: String, hour24: Boolean): String {
        if (isoTime.length < 16) return isoTime
        var hour = isoTime.substring(11, 13).toIntOrNull() ?: return isoTime
        if (hour24) return isoTime.substring(11, 16)
        val suffix = if (hour < 12) "AM" else "PM"
        hour = hour % 12
        if (hour == 0) hour = 12
        return hour.toString() + isoTime.substring(13, 16) + suffix
    }

    fun dateShort(date: String): String {
        val compact = date.replace("-", "")
        if (compact.length != 8) return date
        return compact.substring(4, 6) + "-" + compact.substring(6, 8)
    }

    fun windDirectionText(degrees: Int): String {
        val names = listOf("北", "东北", "东", "东南", "南", "西南", "西", "西北")
        val idx = ((degrees + 22) / 45) % 8
        return names[idx] + "风"
    }

    fun useCelsius(settings: AppSettings): Boolean = settings.tempUnit == TempUnit.C
}
