package com.easyweather.shared.settings

import android.content.Context
import com.easyweather.shared.AppContext

actual class KeyValueStore actual constructor() {

    private val prefs by lazy {
        AppContext.get().getSharedPreferences("easyweather", Context.MODE_PRIVATE)
    }

    actual fun get(key: String): String? = prefs.getString(key, null)

    actual fun put(key: String, value: String) {
        prefs.edit().putString(key, value).apply()
    }

    actual fun remove(key: String) {
        prefs.edit().remove(key).apply()
    }
}
