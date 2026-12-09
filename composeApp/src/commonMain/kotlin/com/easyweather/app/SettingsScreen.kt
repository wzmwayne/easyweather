package com.easyweather.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.easyweather.shared.city.CityCatalog
import com.easyweather.shared.data.WeatherRepository
import com.easyweather.shared.model.AppSettings
import com.easyweather.shared.model.DataMode
import com.easyweather.shared.model.Place
import com.easyweather.shared.model.TempUnit
import com.easyweather.shared.model.ThemeMode
import com.easyweather.shared.model.WindUnit
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    settings: AppSettings,
    onChange: ((AppSettings) -> AppSettings) -> Unit,
    onBack: () -> Unit,
    repository: WeatherRepository,
    services: PlatformServices,
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = onBack) { Text(text = "返回") }
            Text(text = "设置", fontSize = 18.sp, fontWeight = FontWeight.Medium)
        }

        Section("数据模式") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = settings.mode == DataMode.LOCAL,
                    onClick = { onChange { it.copy(mode = DataMode.LOCAL) } },
                    label = { Text(text = "本地模式") },
                )
                FilterChip(
                    selected = settings.mode == DataMode.ONLINE,
                    onClick = { onChange { it.copy(mode = DataMode.ONLINE) } },
                    label = { Text(text = "在线模式") },
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = if (settings.mode == DataMode.LOCAL) {
                    "直接从上游获取并在此设备上归一化，不需要自建服务器。"
                } else {
                    "通过在线服务器获取，适合老设备、弱网或不想直连上游的场景。"
                },
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
            )
            if (settings.mode == DataMode.ONLINE) {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = settings.serverUrl,
                    onValueChange = { text -> onChange { it.copy(serverUrl = text) } },
                    label = { Text(text = "服务器地址") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        Section("城市管理") {
            for ((index, city) in settings.cities.withIndex()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = city.displayName,
                            fontSize = 14.sp,
                            fontWeight = if (city.id == settings.selectedId) FontWeight.Medium else FontWeight.Normal,
                        )
                        Text(text = levelText(city.level), fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f))
                    }
                    TextButton(onClick = { onChange { moveCity(it, index, -1) } }, enabled = index > 0) { Text(text = "↑") }
                    TextButton(onClick = { onChange { moveCity(it, index, 1) } }, enabled = index < settings.cities.size - 1) { Text(text = "↓") }
                    TextButton(
                        onClick = { onChange { removeCity(it, city.id) } },
                        enabled = settings.cities.size > 1,
                    ) { Text(text = "删") }
                    TextButton(onClick = { onChange { it.copy(selectedId = city.id) } }) { Text(text = "选") }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f))
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { showAddDialog = true },
                    enabled = settings.cities.size < 10,
                ) { Text(text = "添加城市") }
                Text(text = settings.cities.size.toString() + " / 10", fontSize = 12.sp, modifier = Modifier.padding(top = 12.dp))
            }
        }

        Section("单位与显示") {
            Text(text = "温度", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = settings.tempUnit == TempUnit.C, onClick = { onChange { it.copy(tempUnit = TempUnit.C) } }, label = { Text("°C") })
                FilterChip(selected = settings.tempUnit == TempUnit.F, onClick = { onChange { it.copy(tempUnit = TempUnit.F) } }, label = { Text("°F") })
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(text = "风速", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = settings.windUnit == WindUnit.KMH, onClick = { onChange { it.copy(windUnit = WindUnit.KMH) } }, label = { Text("km/h") })
                FilterChip(selected = settings.windUnit == WindUnit.MS, onClick = { onChange { it.copy(windUnit = WindUnit.MS) } }, label = { Text("m/s") })
                FilterChip(selected = settings.windUnit == WindUnit.MPH, onClick = { onChange { it.copy(windUnit = WindUnit.MPH) } }, label = { Text("mph") })
                FilterChip(selected = settings.windUnit == WindUnit.LEVEL, onClick = { onChange { it.copy(windUnit = WindUnit.LEVEL) } }, label = { Text("级") })
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = "24 小时制", fontSize = 13.sp, modifier = Modifier.weight(1f))
                Switch(checked = settings.hour24, onCheckedChange = { value -> onChange { it.copy(hour24 = value) } })
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = "显示空气质量", fontSize = 13.sp, modifier = Modifier.weight(1f))
                Switch(checked = settings.aqiEnabled, onCheckedChange = { value -> onChange { it.copy(aqiEnabled = value) } })
            }
        }

        Section("主题") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeChip("跟随系统", settings.theme == ThemeMode.SYSTEM) { onChange { it.copy(theme = ThemeMode.SYSTEM) } }
                ThemeChip("浅色", settings.theme == ThemeMode.LIGHT) { onChange { it.copy(theme = ThemeMode.LIGHT) } }
                ThemeChip("深色", settings.theme == ThemeMode.DARK) { onChange { it.copy(theme = ThemeMode.DARK) } }
                ThemeChip("纯黑", settings.theme == ThemeMode.BLACK) { onChange { it.copy(theme = ThemeMode.BLACK) } }
            }
        }

        Section("数据导出 / 导入") {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = {
                    scope.launch {
                        val ok = services.exportFile("easyweather-backup.json", repository.exportJson(settings))
                        message = if (ok) "已导出" else "导出失败或暂不支持"
                    }
                }) { Text(text = "导出 JSON") }
                OutlinedButton(onClick = {
                    scope.launch {
                        val text = services.importFile()
                        if (text == null) {
                            message = "未选择文件或不支持"
                        } else {
                            val imported = repository.importJson(text)
                            if (imported != null && imported.cities.isNotEmpty()) {
                                onChange { imported }
                                message = "导入成功"
                            } else {
                                message = "文件格式不正确"
                            }
                        }
                    }
                }) { Text(text = "导入 JSON") }
            }
            if (message.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(text = message, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
            }
        }

        Section("关于") {
            Text(text = "轻天气 0.1.0", fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Spacer(modifier = Modifier.height(6.dp))
            Text(text = "许可证：AGPL-3.0", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
            Text(text = "源码：github.com/wzmwayne/easyweather", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
            Text(text = "数据：中央气象台 nmc.cn、Open-Meteo（CC BY 4.0）、中国天气网趋势", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
            Text(text = "不收集任何数据，无第三方统计组件。", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
            Spacer(modifier = Modifier.height(6.dp))
            Text(text = "趋势数据为统计参考，非精确预报。", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f))
        }

        Spacer(modifier = Modifier.height(28.dp))
    }

    if (showAddDialog) {
        AddCityDialog(
            existingIds = settings.cities.map { it.id }.toSet(),
            repository = repository,
            services = services,
            onDismiss = { showAddDialog = false },
            onPick = { city ->
                onChange { current ->
                    if (current.cities.size >= 10 || current.cities.any { it.id == city.id }) current
                    else current.copy(cities = current.cities + city, selectedId = city.id)
                }
                showAddDialog = false
            },
        )
    }
}

private fun levelText(level: Int): String {
    return when (level) {
        1 -> "省级"
        2 -> "城市"
        else -> "区县"
    }
}

private fun moveCity(settings: AppSettings, index: Int, delta: Int): AppSettings {
    val target = index + delta
    if (target < 0 || target >= settings.cities.size) return settings
    val list = settings.cities.toMutableList()
    val tmp = list[index]
    list[index] = list[target]
    list[target] = tmp
    return settings.copy(cities = list)
}

private fun removeCity(settings: AppSettings, id: String): AppSettings {
    if (settings.cities.size <= 1) return settings
    val list = settings.cities.filter { it.id != id }
    val selected = if (settings.selectedId == id) list.first().id else settings.selectedId
    return settings.copy(cities = list, selectedId = selected)
}

@Composable
private fun ThemeChip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(selected = selected, onClick = onClick, label = { Text(text = label) })
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(modifier = Modifier.padding(vertical = 8.dp)) {
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(text = title, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                Spacer(modifier = Modifier.height(10.dp))
                content()
            }
        }
    }
}

@Composable
private fun AddCityDialog(
    existingIds: Set<String>,
    repository: WeatherRepository,
    services: PlatformServices,
    onDismiss: () -> Unit,
    onPick: (Place) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var onlineResults by remember { mutableStateOf<List<Place>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }
    var hint by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val localResults = remember(query) { CityCatalog.search(query, 40) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = "添加城市") },
        text = {
            Column {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text(text = "省 / 市 / 区县，如 湖北-武汉-汉阳") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = {
                        scope.launch {
                            searching = true
                            hint = ""
                            try {
                                onlineResults = repository.searchOnline(query)
                                if (onlineResults.isEmpty()) hint = "在线搜索无结果"
                            } catch (t: Throwable) {
                                hint = "在线搜索失败：" + (t.message ?: "网络异常")
                            }
                            searching = false
                        }
                    }) { Text(text = if (searching) "搜索中…" else "在线搜索") }
                    TextButton(onClick = {
                        scope.launch {
                            hint = ""
                            val point = services.locate()
                            if (point == null) {
                                hint = "定位不可用，请检查权限或手动搜索"
                            } else {
                                onPick(CityCatalog.nearest(point.lat, point.lon))
                            }
                        }
                    }) { Text(text = "定位添加") }
                }
                if (hint.isNotEmpty()) {
                    Text(text = hint, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f))
                }
                Spacer(modifier = Modifier.height(4.dp))
                val results = if (onlineResults.isNotEmpty()) onlineResults else localResults
                LazyColumn(modifier = Modifier.heightIn(max = 300.dp)) {
                    items(results) { place ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = place.displayName, fontSize = 14.sp)
                                Text(
                                    text = levelText(place.level) + (if (place.id.startsWith("geo:")) " · 在线检索" else ""),
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f),
                                )
                            }
                            if (existingIds.contains(place.id)) {
                                Text(text = "已添加", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f))
                            } else {
                                TextButton(onClick = { onPick(place) }) { Text(text = "添加") }
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(text = "关闭") } },
    )
}
