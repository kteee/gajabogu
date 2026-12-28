package com.kteee.triply.feature.trip.data

import com.google.android.gms.maps.model.LatLng
import com.kteee.triply.BuildConfig
import com.kteee.triply.feature.trip.domain.RouteRepository
import com.kteee.triply.feature.trip.domain.model.RouteSegment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject

class RouteRepositoryImpl @Inject constructor() : RouteRepository {

    private val memoryCache = ConcurrentHashMap<String, RouteSegment>()

    companion object {
        private const val MAX_RETRIES = 3
        private const val RETRY_DELAY_MS = 1_000L
    }

    override suspend fun getRouteSegment(from: LatLng, to: LatLng, mode: String): RouteSegment {
        val cacheKey = "%.5f,%.5f_%.5f,%.5f_$mode".format(from.latitude, from.longitude, to.latitude, to.longitude)

        // 같은 구간은 앱이 켜져 있는 동안만 재사용한다.
        // Google Maps Platform 약관상 경로·소요 시간은 서버에 보관할 수 없어 메모리에만 둔다.
        memoryCache[cacheKey]?.let { return it }

        val (encoded, duration) = fetchRouteData(from, to, mode)
            ?: return RouteSegment(listOf(from, to), fetchedMode = mode).also { memoryCache[cacheKey] = it }
        return RouteSegment(decodePolyline(encoded), duration, mode).also { memoryCache[cacheKey] = it }
    }

    private suspend fun fetchRouteData(from: LatLng, to: LatLng, mode: String): Pair<String, Int?>? =
        withContext(Dispatchers.IO) {
            for (attempt in 0 until MAX_RETRIES) {
                if (attempt > 0) delay(RETRY_DELAY_MS shl (attempt - 1))
                try {
                    return@withContext fetchOnce(from, to, mode)
                } catch (_: IOException) {
                    // 일시적 네트워크 오류 — 재시도
                } catch (_: Exception) {
                    return@withContext null
                }
            }
            null
        }

    private fun fetchOnce(from: LatLng, to: LatLng, mode: String): Pair<String, Int?>? {
        val url = "https://maps.googleapis.com/maps/api/directions/json" +
            "?origin=${from.latitude},${from.longitude}" +
            "&destination=${to.latitude},${to.longitude}" +
            "&mode=$mode" +
            "&key=${BuildConfig.MAPS_API_KEY}"
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 10_000
        conn.readTimeout = 10_000
        val body = conn.inputStream.bufferedReader().readText()
        conn.disconnect()
        val json = JSONObject(body)
        val routes = json.getJSONArray("routes")
        if (routes.length() == 0) return null
        val route = routes.getJSONObject(0)
        val encoded = route.getJSONObject("overview_polyline").getString("points")
        val durationSeconds = try {
            route.getJSONArray("legs")
                .getJSONObject(0)
                .getJSONObject("duration")
                .getInt("value")
        } catch (_: Exception) { null }
        return Pair(encoded, durationSeconds)
    }

    private fun decodePolyline(encoded: String): List<LatLng> {
        val result = mutableListOf<LatLng>()
        var i = 0
        var lat = 0
        var lng = 0
        while (i < encoded.length) {
            var shift = 0
            var chunk = 0
            var b: Int
            do {
                b = encoded[i++].code - 63
                chunk = chunk or (b and 0x1f shl shift)
                shift += 5
            } while (b >= 0x20)
            lat += if (chunk and 1 != 0) (chunk shr 1).inv() else chunk shr 1

            shift = 0
            chunk = 0
            do {
                b = encoded[i++].code - 63
                chunk = chunk or (b and 0x1f shl shift)
                shift += 5
            } while (b >= 0x20)
            lng += if (chunk and 1 != 0) (chunk shr 1).inv() else chunk shr 1

            result.add(LatLng(lat / 1e5, lng / 1e5))
        }
        return result
    }
}
