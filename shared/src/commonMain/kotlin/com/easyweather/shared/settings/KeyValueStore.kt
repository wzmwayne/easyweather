package com.easyweather.shared.settings

expect class KeyValueStore() {
    fun get(key: String): String?
    fun put(key: String, value: String)
    fun remove(key: String)
}
