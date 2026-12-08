package com.easyweather.app

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.easyweather.shared.data.WeatherRepository
import com.easyweather.shared.model.AppSettings
import com.easyweather.shared.model.DataMode
import com.easyweather.shared.model.Place
import com.easyweather.shared.model.WeatherBundle
import com.easyweather.shared.settings.SettingsRepository
import kotlinx.coroutines.isActive

@Composable
fun App(services: PlatformServices = NoopServices) {
    val settingsRepository = remember { SettingsRepository() }
    val weatherRepository = remember { WeatherRepository() }
    var settings by remember { mutableStateOf(settingsRepository.state.value) }
    var bundle by remember { mutableStateOf<WeatherBundle?>(null) }
    var loading by remember { mutableStateOf(true) }
    var refreshing by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var showSettings by remember { mutableStateOf(false) }
    var refreshToken by remember { mutableStateOf(0) }

    LaunchedEffect(Unit) {
        settingsRepository.state.collect { settings = it }
    }

    val place = settings.cities.firstOrNull { it.id == settings.selectedId } ?: settings.cities.first()

    LaunchedEffect(place.id, settings.mode, settings.aqiEnabled, refreshToken) {
        val cached = weatherRepository.cache(place)
        bundle = cached?.let { if (it.cachedAt != null) it else it.copy(cachedAt = it.generatedAt) }
        error = null
        loading = bundle == null
        refreshing = true
        try {
            val fresh = if (settings.mode == DataMode.LOCAL) {
                weatherRepository.loadLocal(place, settings.aqiEnabled)
            } else {
                weatherRepository.loadOnline(settings.serverUrl, place, settings.aqiEnabled)
            }
            if (isActive) bundle = fresh
        } catch (t: Throwable) {
            if (isActive) {
                if (bundle == null) {
                    error = t.message ?: "加载失败"
                } else {
                    error = "刷新失败：" + (t.message ?: "网络异常")
                }
            }
        } finally {
            if (isActive) {
                loading = false
                refreshing = false
            }
        }
    }

    EasyWeatherTheme(mode = settings.theme) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        if (showSettings) {
            SettingsScreen(
                settings = settings,
                onChange = { transform -> settingsRepository.update(transform) },
                onBack = { showSettings = false },
                repository = weatherRepository,
                services = services,
            )
        } else {
            WeatherScreen(
                settings = settings,
                bundle = bundle,
                loading = loading,
                error = error,
                onSelectCity = { city: Place -> settingsRepository.update { it.copy(selectedId = city.id) } },
                onRefresh = { refreshToken = refreshToken + 1 },
                refreshing = refreshing,
                onOpenSettings = { showSettings = true },
            )
        }
        }
    }
}
