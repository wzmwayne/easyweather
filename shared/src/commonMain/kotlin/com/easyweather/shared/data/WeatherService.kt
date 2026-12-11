package com.easyweather.shared.data

import com.easyweather.shared.model.Place
import com.easyweather.shared.model.WeatherBundle
import com.easyweather.shared.net.NmcClient
import com.easyweather.shared.net.createHttpClient
import com.easyweather.shared.util.PlatformClock
import io.ktor.client.HttpClient
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

class WeatherService(private val http: HttpClient = createHttpClient()) {

    private val nmc = NmcClient(http)

    suspend fun load(place: Place, includeAir: Boolean): WeatherBundle = coroutineScope {
        if (place.nmcCode.isBlank()) {
            throw IllegalStateException("该地区没有中央气象台站点，暂不支持")
        }

        val snapshotJob = async { nmc.load(place.nmcCode) }
        val hourlyJob = async { runCatching { nmc.loadHourly(place.nmcCode) }.getOrNull() }

        val snapshot = snapshotJob.await() ?: throw IllegalStateException("中央气象台数据暂不可用")
        val hourly = hourlyJob.await().orEmpty()
        val firstHour = hourly.firstOrNull()
        val baseCurrent = snapshot.current

        val current = if (baseCurrent == null) {
            null
        } else {
            baseCurrent.copy(
                visibility = firstHour?.visibilityKm ?: baseCurrent.visibility,
                cloudCover = firstHour?.cloudCoverPct ?: baseCurrent.cloudCover,
            )
        }

        val daily = snapshot.daily.values.sortedBy { it.date }
        val notes = mutableListOf<String>()
        if (hourly.isEmpty()) notes.add("逐小时预报暂不可用")
        if (daily.isEmpty()) notes.add("逐日预报暂不可用")

        WeatherBundle(
            generatedAt = PlatformClock.nowMillis() / 1000,
            source = "nmc",
            place = place,
            current = current,
            hourly = hourly,
            daily = daily,
            trend = null,
            air = if (includeAir) snapshot.air else null,
            notes = notes,
        )
    }
}
