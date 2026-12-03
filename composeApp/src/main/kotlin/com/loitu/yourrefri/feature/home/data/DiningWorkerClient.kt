package com.loitu.yourrefri.feature.home.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import com.loitu.yourrefri.feature.home.domain.model.RecommendedPlace
import com.loitu.yourrefri.feature.home.domain.model.buildDiningWorkerRequestBody as buildSharedRequestBody
import com.loitu.yourrefri.feature.home.domain.model.isValidCoordinate
import com.loitu.yourrefri.feature.home.domain.model.parseDiningWorkerJson as parseSharedDiningWorkerJson
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlin.coroutines.cancellation.CancellationException
import kotlin.coroutines.resume

/** Vị trí đã chọn để tìm quán; [usedFallbackCity] = true khi không có vị trí máy hợp lệ. */
internal data class ResolvedDiningLocation(val lat: Double, val lng: Double, val usedFallbackCity: Boolean)

internal fun resolveDiningLocation(
    deviceCoords: Pair<Double, Double>?,
    fallbackLat: Double,
    fallbackLng: Double,
): ResolvedDiningLocation =
    if (deviceCoords != null && isValidCoordinate(deviceCoords.first, deviceCoords.second)) {
        ResolvedDiningLocation(deviceCoords.first, deviceCoords.second, usedFallbackCity = false)
    } else {
        ResolvedDiningLocation(fallbackLat, fallbackLng, usedFallbackCity = true)
    }

/** Nhãn minh bạch khi đang tìm quanh thành phố thay vì vị trí máy; null khi dùng vị trí thật. */
internal fun fallbackCityHint(usedFallbackCity: Boolean, cityLabelVi: String): String? =
    if (usedFallbackCity && cityLabelVi.isNotBlank()) "Đang tìm quanh trung tâm ${cityLabelVi.trim()}" else null

/**
 * Lấy vị trí tươi (coarse) của máy; API 30+ dùng getCurrentLocation có timeout, lỗi/timeout thì đọc vị trí cũ.
 * Không có quyền thì trả null.
 */
internal suspend fun fetchFreshCoarseLocation(context: Context, timeoutMs: Long = 3_000L): Pair<Double, Double>? {
    if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) !=
        PackageManager.PERMISSION_GRANTED
    ) return null
    return requestFreshCoarseFix(context, timeoutMs) ?: readLastKnownCoarseLocation(context)
}

private suspend fun requestFreshCoarseFix(context: Context, timeoutMs: Long): Pair<Double, Double>? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
    val manager = context.getSystemService(LocationManager::class.java) ?: return null
    val provider = freshProviderCandidates().firstOrNull { p ->
        runCatching { manager.isProviderEnabled(p) }.getOrDefault(false)
    } ?: return null
    return try {
        withTimeoutOrNull(timeoutMs) {
            suspendCancellableCoroutine { cont ->
                val cancellation = CancellationSignal()
                cont.invokeOnCancellation { cancellation.cancel() }
                manager.getCurrentLocation(provider, cancellation, ContextCompat.getMainExecutor(context)) { location ->
                    if (cont.isActive) {
                        cont.resume(
                            location?.takeIf { isValidCoordinate(it.latitude, it.longitude) }
                                ?.let { it.latitude to it.longitude },
                        )
                    }
                }
            }
        }
    } catch (_: SecurityException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    }
}

private fun freshProviderCandidates(): List<String> = buildList {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) add(LocationManager.FUSED_PROVIDER)
    add(LocationManager.NETWORK_PROVIDER)
    add(LocationManager.GPS_PROVIDER)
}

internal const val DINING_WORKER_URL = "https://yourrefri-dining.yamihoshi15.workers.dev/"

/** Giới hạn đọc phản hồi Worker để không đọc vô hạn vào bộ nhớ. */
private const val MAX_RESPONSE_CHARS = 65536

internal fun buildDiningWorkerRequestBody(lat: Double, lng: Double, filters: List<String>): String =
    buildSharedRequestBody(lat, lng, filters)

internal fun parseDiningWorkerJson(raw: String): List<RecommendedPlace> = parseSharedDiningWorkerJson(raw)

interface DiningRecommendationRepository {
    suspend fun fetchNearby(lat: Double, lng: Double, filters: List<String>): Result<List<RecommendedPlace>>
}

class DiningWorkerClient(
    private val endpointUrl: String = DINING_WORKER_URL,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : DiningRecommendationRepository {
    override suspend fun fetchNearby(
        lat: Double,
        lng: Double,
        filters: List<String>,
    ): Result<List<RecommendedPlace>> = withContext(ioDispatcher) {
        try {
            Result.success(requestNearby(lat, lng, filters))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Result.failure(e)
        }
    }

    private fun requestNearby(lat: Double, lng: Double, filters: List<String>): List<RecommendedPlace> {
        val request = buildDiningWorkerRequestBody(lat, lng, filters).toByteArray(Charsets.UTF_8)
        val connection = URL(endpointUrl).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "POST"
            connection.connectTimeout = 5000
            connection.readTimeout = 8000
            connection.instanceFollowRedirects = false
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            connection.setRequestProperty("User-Agent", "YourRefri/1.0")
            connection.doOutput = true
            connection.outputStream.use { it.write(request) }
            val status = connection.responseCode
            if (status !in 200..299) throw IOException("Dining Worker HTTP $status")
            val body = connection.inputStream.use { readCappedBody(it) }
            return parseDiningWorkerJson(body)
        } finally {
            connection.disconnect()
        }
    }

    /** Đọc tối đa [MAX_RESPONSE_CHARS] ký tự; vượt quá thì báo lỗi thay vì cắt im lặng. */
    private fun readCappedBody(stream: InputStream): String {
        val reader = stream.bufferedReader(Charsets.UTF_8)
        val buffer = CharArray(MAX_RESPONSE_CHARS + 1)
        var total = 0
        while (total < buffer.size) {
            val read = reader.read(buffer, total, buffer.size - total)
            if (read == -1) break
            total += read
        }
        if (total > MAX_RESPONSE_CHARS) throw IOException("Dining Worker response too large")
        return String(buffer, 0, total)
    }
}

internal fun readLastKnownCoarseLocation(context: Context): Pair<Double, Double>? {
    if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) !=
        PackageManager.PERMISSION_GRANTED
    ) return null

    val manager = context.getSystemService(LocationManager::class.java) ?: return null
    val providers = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER, LocationManager.PASSIVE_PROVIDER)
    return providers.mapNotNull { provider ->
        runCatching { manager.getLastKnownLocation(provider) }.getOrNull()
    }.filter { isValidCoordinate(it.latitude, it.longitude) }
        .maxByOrNull { it.elapsedRealtimeNanos }
        ?.let { it.latitude to it.longitude }
}
