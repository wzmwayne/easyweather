package com.easyweather.shared.settings

import java.util.prefs.Preferences

actual class KeyValueStore actual constructor() {

    private val prefs: Preferences by lazy {
        Preferences.userRoot().node("com/easyweather")
    }

    actual fun get(key: String): String? = prefs.get(key, null)

    actual fun put(key: String, value: String) {
        prefs.put(key, value)
    }

    actual fun remove(key: String) {
        prefs.remove(key)
    }
}
