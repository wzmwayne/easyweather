package com.easyweather.shared.net

import com.easyweather.shared.AppJson
import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json

expect fun createHttpClient(): HttpClient

fun HttpClientConfig<*>.installDefaults() {
    expectSuccess = false
    install(ContentNegotiation) {
        json(AppJson)
    }
    install(HttpTimeout) {
        requestTimeoutMillis = 15000
        connectTimeoutMillis = 10000
        socketTimeoutMillis = 15000
    }
}
