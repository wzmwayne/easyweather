package com.easyweather.app

data class GeoPoint(val lat: Double, val lon: Double)

interface PlatformServices {
    val platformName: String
    suspend fun locate(): GeoPoint?
    suspend fun exportFile(fileName: String, content: String): Boolean
    suspend fun importFile(): String?
}

object NoopServices : PlatformServices {
    override val platformName: String = "desktop"

    override suspend fun locate(): GeoPoint? = null

    override suspend fun exportFile(fileName: String, content: String): Boolean = false

    override suspend fun importFile(): String? = null
}
