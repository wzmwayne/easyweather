package com.easyweather.shared.util

expect object PlatformClock {
    fun nowMillis(): Long
    fun today(): String
    fun localHm(millis: Long): String
}
