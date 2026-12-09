package com.easyweather.shared.city

import com.easyweather.shared.model.Place

object CityCatalog {

    val all: List<Place> by lazy { parse() }

    private fun parse(): List<Place> {
        return CitiesData.DATA.lineSequence()
            .filter { it.isNotBlank() }
            .mapNotNull { line ->
                val parts = line.split('|')
                if (parts.size < 7) return@mapNotNull null
                val lat = parts[5].toDoubleOrNull() ?: return@mapNotNull null
                val lon = parts[6].toDoubleOrNull() ?: return@mapNotNull null
                val level = parts[4].toIntOrNull() ?: 3
                Place(
                    id = level.toString() + ":" + parts[0],
                    name = parts[1],
                    admin1 = parts[2],
                    admin2 = parts[3],
                    level = level,
                    lat = lat,
                    lon = lon,
                    timezone = "Asia/Shanghai",
                    cmaCode = parts.getOrNull(7) ?: parts[0],
                    nmcCode = parts.getOrNull(8) ?: "",
                )
            }
            .toList()
    }

    fun search(query: String, limit: Int = 80): List<Place> {
        val text = query.trim()
        if (text.isEmpty()) return all.take(limit)
        val parts = text.split('-', ' ', '/').filter { it.isNotBlank() }
        if (parts.isEmpty()) return all.take(limit)
        val result = mutableListOf<Place>()
        for (place in all) {
            var match = true
            for (part in parts) {
                if (!place.displayName.contains(part) && !place.name.contains(part)) {
                    match = false
                    break
                }
            }
            if (match) {
                result.add(place)
                if (result.size >= limit) break
            }
        }
        return result
    }

    fun nearest(lat: Double, lon: Double): Place {
        var best = all.first()
        var bestScore = Double.MAX_VALUE
        for (place in all) {
            if (place.level != 3) continue
            val dLat = place.lat - lat
            val dLon = (place.lon - lon) * kotlin.math.cos(lat * 3.141592653589793 / 180.0)
            val score = dLat * dLat + dLon * dLon
            if (score < bestScore) {
                bestScore = score
                best = place
            }
        }
        return best
    }
}
