package com.easyweather.server

import com.easyweather.shared.AppJson
import com.easyweather.shared.data.WeatherService
import com.easyweather.shared.model.Place
import com.easyweather.shared.model.WeatherBundle
import com.easyweather.shared.util.PlatformClock
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.plugins.cors.routing.CORS
import io.ktor.server.response.header
import io.ktor.server.response.respond
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.routing
import java.util.concurrent.ConcurrentHashMap
import kotlinx.serialization.Serializable

private const val CACHE_TTL_SECONDS = 600L

@Serializable
data class ErrorResponse(val error: String, val detail: String? = null)

@Serializable
data class HealthResponse(val status: String, val time: Long)

fun main() {
    val port = System.getenv("PORT")?.toIntOrNull() ?: 8080
    embeddedServer(Netty, port = port, host = "0.0.0.0") {
        module()
    }.start(wait = true)
}

fun Application.module() {
    install(ContentNegotiation) {
        json(AppJson)
    }
    install(CORS) {
        anyHost()
        allowHeader(HttpHeaders.ContentType)
    }

    val service = WeatherService()
    val cache = ConcurrentHashMap<String, Pair<Long, WeatherBundle>>()

    routing {
        get("/healthz") {
            call.respondText("ok")
        }

        get("/v1/weather") {
            val lat = call.parameters["lat"]?.toDoubleOrNull()
            val lon = call.parameters["lon"]?.toDoubleOrNull()
            if (lat == null || lon == null) {
                call.respond(HttpStatusCode.BadRequest, ErrorResponse("lat 与 lon 为必填参数"))
                return@get
            }
            val air = call.parameters["air"]?.toBoolean() ?: true
            val place = Place(
                id = call.parameters["id"] ?: ("geo:" + lat + "," + lon),
                name = call.parameters["name"] ?: "当前位置",
                admin1 = call.parameters["admin1"] ?: "",
                admin2 = call.parameters["admin2"] ?: "",
                lat = lat,
                lon = lon,
                timezone = call.parameters["timezone"] ?: "Asia/Shanghai",
                cmaCode = call.parameters["cma"] ?: "",
                nmcCode = call.parameters["nmc"] ?: "",
            )
            val key = place.id + "|" + air
            val now = PlatformClock.nowMillis() / 1000
            val cached = cache[key]
            if (cached != null && now - cached.first < CACHE_TTL_SECONDS) {
                call.response.header(HttpHeaders.CacheControl, "public, max-age=" + CACHE_TTL_SECONDS)
                call.respond(cached.second)
                return@get
            }
            try {
                val bundle = service.load(place, air)
                cache[key] = Pair(now, bundle)
                call.response.header(HttpHeaders.CacheControl, "public, max-age=" + CACHE_TTL_SECONDS)
                call.respond(bundle)
            } catch (t: Throwable) {
                call.respond(
                    HttpStatusCode.BadGateway,
                    ErrorResponse("上游数据获取失败", t.message ?: "unknown"),
                )
            }
        }

        get("/v1/health") {
            call.respond(HealthResponse("ok", PlatformClock.nowMillis() / 1000))
        }
    }
}
