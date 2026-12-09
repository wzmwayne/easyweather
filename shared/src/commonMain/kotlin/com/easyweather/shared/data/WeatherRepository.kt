package com.easyweather.shared.data

import com.easyweather.shared.AppJson
import com.easyweather.shared.model.AppSettings
import com.easyweather.shared.model.Place
import com.easyweather.shared.model.WeatherBundle
import com.easyweather.shared.net.createHttpClient
import com.easyweather.shared.settings.KeyValueStore
import com.easyweather.shared.util.PlatformClock
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.put

class WeatherRepository(
    private val store: KeyValueStore = KeyValueStore(),
    private val service: WeatherService = WeatherService(),
    private val http: HttpClient = createHttpClient(),
) {

    suspend fun loadLocal(place: Place, includeAir: Boolean): WeatherBundle {
        val bundle = service.load(place, includeAir)
        saveCache(bundle)
        return bundle
    }

    suspend fun loadOnline(serverUrl: String, place: Place, includeAir: Boolean): WeatherBundle {
        val base = serverUrl.trim().trimEnd('/')
        if (base.isEmpty()) throw IllegalStateException("请先在设置中填写在线服务器地址")
        return try {
            val bundle: WeatherBundle = http.get(base + "/v1/weather") {
                parameter("lat", place.lat)
                parameter("lon", place.lon)
                parameter("id", place.id)
                parameter("name", place.name)
                parameter("admin1", place.admin1)
                parameter("admin2", place.admin2)
                parameter("timezone", place.timezone)
                parameter("cma", place.cmaCode)
                parameter("nmc", place.nmcCode)
                parameter("air", includeAir)
            }.body()
            saveCache(bundle)
            bundle
        } catch (e: Throwable) {
            val cached = cache(place)
            if (cached != null) {
                cached.copy(
                    cachedAt = PlatformClock.nowMillis() / 1000,
                    notes = cached.notes + "当前网络异常，显示上次缓存",
                )
            } else {
                throw e
            }
        }
    }

    fun cache(place: Place): WeatherBundle? {
        val raw = store.get(CACHE_PREFIX + place.id) ?: return null
        return runCatching { AppJson.decodeFromString<WeatherBundle>(raw) }.getOrNull()
    }

    suspend fun searchOnline(query: String): List<Place> {
        if (query.isBlank()) return emptyList()
        val response: GeoResponse = http.get("https://geocoding-api.open-meteo.com/v1/search") {
            parameter("name", query)
            parameter("count", 10)
            parameter("language", "zh")
            parameter("format", "json")
        }.body()
        return response.results.map { item ->
            Place(
                id = "geo:" + item.id,
                name = item.name,
                admin1 = item.admin1 ?: "",
                admin2 = item.admin2 ?: "",
                lat = item.latitude,
                lon = item.longitude,
                timezone = item.timezone,
                level = 3,
            )
        }
    }

    fun exportJson(settings: AppSettings): String {
        val root = buildJsonObject {
            put("app", "easyweather")
            put("schemaVersion", JsonPrimitive(1))
            put("exportedAt", JsonPrimitive(PlatformClock.nowMillis() / 1000))
            put("settings", AppJson.encodeToJsonElement(settings))
        }
        return root.toString()
    }

    fun importJson(text: String): AppSettings? {
        return runCatching {
            val root = AppJson.parseToJsonElement(text)
            val settingsJson = root.asObjectField("settings") ?: return null
            AppJson.decodeFromJsonElement<AppSettings>(settingsJson)
        }.getOrNull()
    }

    private fun saveCache(bundle: WeatherBundle) {
        store.put(CACHE_PREFIX + bundle.place.id, AppJson.encodeToString(bundle))
    }

    companion object {
        private const val CACHE_PREFIX = "cache:"
    }
}

private fun kotlinx.serialization.json.JsonElement.asObjectField(name: String): kotlinx.serialization.json.JsonObject? {
    val obj = this as? kotlinx.serialization.json.JsonObject ?: return null
    return obj[name] as? kotlinx.serialization.json.JsonObject
}

@kotlinx.serialization.Serializable
data class GeoResponse(val results: List<GeoResult> = emptyList())

@kotlinx.serialization.Serializable
data class GeoResult(
    val id: Long = 0,
    val name: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val timezone: String = "Asia/Shanghai",
    val admin1: String? = null,
    val admin2: String? = null,
)
