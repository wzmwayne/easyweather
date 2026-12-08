package com.easyweather.shared.net

import com.easyweather.shared.model.TrendBlock
import com.easyweather.shared.model.TrendPoint
import com.easyweather.shared.util.Dates
import com.easyweather.shared.util.PlatformClock
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class CmaTrendClient(private val http: HttpClient) {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    suspend fun load(cmaCode: String): TrendBlock {
        if (cmaCode.length != 9 || !cmaCode.all { it.isDigit() }) {
            return TrendBlock(error = "该城市通过在线检索添加，暂无中国天气网趋势代码")
        }
        val today = PlatformClock.today()
        val startDate = Dates.addDays(today, 17)
        val endDate = Dates.addDays(today, 40)
        val (year, month) = Dates.monthOf(today)

        val collected = mutableMapOf<String, TrendPoint>()
        var reached = 0
        for (offset in 0..2) {
            val (y, m) = Dates.addMonths(year, month, offset)
            val url = "https://d1.weather.com.cn/calendar_new/" + y + "/" + cmaCode + "_" +
                Dates.pad(y.toLong(), 4) + Dates.pad(m.toLong(), 2) + ".html"
            val text = runCatching {
                http.get(url) {
                    header("Referer", "https://www.weather.com.cn/")
                    header(
                        "User-Agent",
                        "Mozilla/5.0 (Linux; Android 10) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120 Mobile Safari/537.36",
                    )
                }.bodyAsText()
            }.getOrNull() ?: continue
            reached++
            val start = text.indexOf('[')
            val end = text.lastIndexOf(']')
            if (start < 0 || end <= start) continue
            val array = runCatching { json.parseToJsonElement(text.substring(start, end + 1)).jsonArray }.getOrNull() ?: continue
            for (element in array) {
                val obj = element.jsonObject
                val date = obj["date"]?.jsonPrimitive?.content ?: continue
                if (date.length != 8) continue
                if (date < startDate || date > endDate) continue
                val max = obj["max"]?.jsonPrimitive?.content?.toDoubleOrNull()
                val min = obj["min"]?.jsonPrimitive?.content?.toDoubleOrNull()
                val hmax = obj["hmax"]?.jsonPrimitive?.content?.toDoubleOrNull()
                val hmin = obj["hmin"]?.jsonPrimitive?.content?.toDoubleOrNull()
                val prob = obj["hgl"]?.jsonPrimitive?.content?.removeSuffix("%")?.toIntOrNull()
                val anomaly = if (max != null && min != null && hmax != null && hmin != null) {
                    (max + min) / 2.0 - (hmax + hmin) / 2.0
                } else {
                    null
                }
                collected[date] = TrendPoint(
                    date = date,
                    tempMax = max,
                    tempMin = min,
                    anomaly = anomaly,
                    precipProbability = prob,
                )
            }
        }

        if (collected.isEmpty()) {
            val reason = if (reached == 0) "趋势接口暂时无法访问" else "上游暂未返回 17-40 天数据"
            return TrendBlock(error = reason)
        }
        val points = collected.values.sortedBy { it.date }
        return TrendBlock(points = points, note = "趋势数据来自中国天气网，仅供参考，非精确预报")
    }
}
