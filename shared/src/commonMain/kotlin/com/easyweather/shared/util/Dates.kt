package com.easyweather.shared.util

object Dates {

    fun epochDay(year: Int, month: Int, day: Int): Long {
        val y = if (month <= 2) year - 1 else year
        val era = if (y >= 0) y / 400 else (y - 399) / 400
        val yoe = y - era * 400
        val mp = (month + 9) % 12
        val doy = (153 * mp + 2) / 5 + day - 1
        val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
        return era.toLong() * 146097L + doe - 719468L
    }

    fun ymd(text: String): Triple<Int, Int, Int>? {
        val compact = text.replace("-", "")
        if (compact.length < 8) return null
        val y = compact.substring(0, 4).toIntOrNull() ?: return null
        val m = compact.substring(4, 6).toIntOrNull() ?: return null
        val d = compact.substring(6, 8).toIntOrNull() ?: return null
        return Triple(y, m, d)
    }

    fun addDays(text: String, days: Int): String {
        val t = ymd(text) ?: return text
        return fromEpochDay(epochDay(t.first, t.second, t.third) + days)
    }

    fun fromEpochDay(epochDay: Long): String {
        var z = epochDay + 719468L
        val era = if (z >= 0) z / 146097L else (z - 146096L) / 146097L
        val doe = z - era * 146097L
        val yoe = (doe - doe / 1460L + doe / 36524L - doe / 146096L) / 365L
        val y = yoe + era * 400L
        val doy = doe - (365L * yoe + yoe / 4L - yoe / 100L)
        val mp = (5L * doy + 2L) / 153L
        val d = doy - (153L * mp + 2L) / 5L + 1L
        val m = mp + if (mp < 10L) 3L else -9L
        val year = if (m <= 2L) y + 1L else y
        return pad(year, 4) + pad(m, 2) + pad(d, 2)
    }

    fun weekdayText(text: String): String {
        val t = ymd(text) ?: return ""
        val epoch = epochDay(t.first, t.second, t.third)
        val idx = ((epoch + 3L) % 7L + 7L).toInt() % 7
        return listOf("周一", "周二", "周三", "周四", "周五", "周六", "周日")[idx]
    }

    fun monthOf(text: String): Pair<Int, Int> {
        val t = ymd(text) ?: return Pair(1970, 1)
        return Pair(t.first, t.second)
    }

    fun addMonths(year: Int, month: Int, delta: Int): Pair<Int, Int> {
        val total = year * 12 + (month - 1) + delta
        return Pair(total / 12, total % 12 + 1)
    }

    fun pad(value: Long, width: Int): String {
        var s = value.toString()
        while (s.length < width) s = "0" + s
        return s
    }
}
