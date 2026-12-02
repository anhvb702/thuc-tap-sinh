package com.loitu.yourrefri.feature.home.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import androidx.core.content.ContextCompat
import com.loitu.yourrefri.feature.home.domain.model.RecommendedPlace
import com.loitu.yourrefri.feature.home.domain.model.buildDiningWorkerRequestBody as buildSharedRequestBody
import com.loitu.yourrefri.feature.home.domain.model.isValidCoordinate
import com.loitu.yourrefri.feature.home.domain.model.parseDiningWorkerJson as parseSharedDiningWorkerJson
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlin.coroutines.cancellation.CancellationException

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
