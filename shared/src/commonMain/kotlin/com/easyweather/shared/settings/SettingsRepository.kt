package com.easyweather.shared.settings

import com.easyweather.shared.AppJson
import com.easyweather.shared.model.AppSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.encodeToString

class SettingsRepository(private val store: KeyValueStore = KeyValueStore()) {

    private val _state = MutableStateFlow(load())
    val state: StateFlow<AppSettings> = _state

    fun update(block: (AppSettings) -> AppSettings) {
        val next = block(_state.value)
        _state.value = next
        store.put(KEY, AppJson.encodeToString(next))
    }

    private fun load(): AppSettings {
        val raw = store.get(KEY) ?: return AppSettings()
        return runCatching { AppJson.decodeFromString<AppSettings>(raw) }.getOrDefault(AppSettings())
    }

    companion object {
        private const val KEY = "settings"
    }
}
