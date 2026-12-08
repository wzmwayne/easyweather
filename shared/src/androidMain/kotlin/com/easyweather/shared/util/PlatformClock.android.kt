package com.easyweather.shared.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

actual object PlatformClock {
    actual fun nowMillis(): Long = System.currentTimeMillis()

    actual fun today(): String {
        val calendar = Calendar.getInstance()
        val year = calendar.get(Calendar.YEAR).toLong()
        val month = (calendar.get(Calendar.MONTH) + 1).toLong()
        val day = calendar.get(Calendar.DAY_OF_MONTH).toLong()
        return Dates.pad(year, 4) + Dates.pad(month, 2) + Dates.pad(day, 2)
    }

    actual fun localHm(millis: Long): String {
        return SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(millis))
    }
}
