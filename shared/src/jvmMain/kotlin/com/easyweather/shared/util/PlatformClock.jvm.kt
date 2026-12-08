package com.easyweather.shared.util

import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

actual object PlatformClock {
    actual fun nowMillis(): Long = System.currentTimeMillis()

    actual fun today(): String {
        val now = LocalDateTime.now()
        return Dates.pad(now.year.toLong(), 4) + Dates.pad(now.monthValue.toLong(), 2) +
            Dates.pad(now.dayOfMonth.toLong(), 2)
    }

    actual fun localHm(millis: Long): String {
        return DateTimeFormatter.ofPattern("HH:mm")
            .format(LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(millis), ZoneId.systemDefault()))
    }
}
