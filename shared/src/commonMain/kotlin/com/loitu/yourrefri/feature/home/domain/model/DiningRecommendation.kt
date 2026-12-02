package com.loitu.yourrefri.feature.home.domain.model

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray

/** Quán ăn gợi ý từ Worker, đã chuẩn hóa để hiển thị và mở ghim bản đồ. */
data class RecommendedPlace(
    val name: String,
    val lat: Double,
    val lng: Double,
    val distanceM: Int,
    val address: String,
    val tag: String,
)

const val MAX_RECOMMENDED_PLACES = 3

private const val HEX_DIGITS = "0123456789ABCDEF"

/** Tọa độ hợp lệ: số hữu hạn, lat trong -90..90, lng trong -180..180. */
fun isValidCoordinate(lat: Double, lng: Double): Boolean =
    lat.isFinite() && lng.isFinite() && lat in -90.0..90.0 && lng in -180.0..180.0

/**
 * Làm sạch danh sách quán: cắt khoảng trắng, bỏ quán thiếu tên hoặc tọa độ lỗi,
 * kẹp khoảng cách về >= 0, bỏ trùng tên (không phân biệt hoa thường), giữ tối đa [MAX_RECOMMENDED_PLACES].
 */
fun sanitizeRecommendedPlaces(raw: List<RecommendedPlace>): List<RecommendedPlace> {
    val seenNames = HashSet<String>()
    val result = ArrayList<RecommendedPlace>(MAX_RECOMMENDED_PLACES)
    for (place in raw) {
        val name = place.name.trim()
        if (name.isBlank() || !isValidCoordinate(place.lat, place.lng)) continue
        if (!seenNames.add(name.lowercase())) continue
        result += place.copy(
            name = name,
            address = place.address.trim(),
            tag = place.tag.trim(),
            distanceM = place.distanceM.coerceAtLeast(0),
        )
        if (result.size >= MAX_RECOMMENDED_PLACES) break
    }
    return result
}

/**
 * Định dạng khoảng cách tiếng Việt: dưới 1 km -> "450 m"; từ 1 km -> "1,3 km" (làm tròn 1 chữ số thập phân, dấu phẩy).
 */
fun formatDistanceVi(distanceM: Int): String {
    val safe = distanceM.coerceAtLeast(0)
    if (safe < 1000) return "$safe m"
    // Long để tránh tràn Int khi distanceM gần Int.MAX_VALUE.
    val tenths = (safe.toLong() + 50L) / 100L
    return "${tenths / 10L},${tenths % 10L} km"
}

/** Body JSON gửi Worker: {"lat":..,"lng":..,"filters":[..]}. */
fun buildDiningWorkerRequestBody(lat: Double, lng: Double, filters: List<String>): String =
    buildJsonObject {
        put("lat", lat)
        put("lng", lng)
        putJsonArray("filters") {
            filters.forEach { add(JsonPrimitive(it)) }
        }
    }.toString()

/** Đọc JSON Worker; sai cú pháp hoặc thiếu mảng "places" -> danh sách rỗng. */
fun parseDiningWorkerJson(raw: String): List<RecommendedPlace> {
    if (raw.isBlank()) return emptyList()
    return runCatching {
        val places = Json.parseToJsonElement(raw).jsonObject["places"]?.jsonArray
            ?: return@runCatching emptyList()
        sanitizeRecommendedPlaces(places.mapNotNull { element ->
            val place = element as? JsonObject ?: return@mapNotNull null
            RecommendedPlace(
                name = place.text("name"),
                lat = place.primitive("lat")?.doubleOrNull ?: Double.NaN,
                lng = place.primitive("lng")?.doubleOrNull ?: Double.NaN,
                distanceM = place.primitive("distanceM")?.let { it.intOrNull ?: it.doubleOrNull?.toInt() } ?: 0,
                address = place.text("address"),
                tag = place.text("tag"),
            )
        })
    }.getOrElse { emptyList() }
}

private fun JsonObject.primitive(key: String): JsonPrimitive? = this[key] as? JsonPrimitive

/** Chỉ nhận chuỗi thật; số hoặc null -> rỗng (khớp hành vi cũ). */
private fun JsonObject.text(key: String): String =
    primitive(key)?.takeIf { it.isString }?.contentOrNull.orEmpty()

/** Mã hóa UTF-8 kiểu percent-encoding; giữ nguyên ký tự không dành riêng [A-Za-z0-9-_.~]. */
fun percentEncodeUtf8(value: String): String {
    val sb = StringBuilder()
    for (b in value.encodeToByteArray()) {
        val code = b.toInt() and 0xFF
        val c = code.toChar()
        if (c in 'A'..'Z' || c in 'a'..'z' || c in '0'..'9' || c == '-' || c == '_' || c == '.' || c == '~') {
            sb.append(c)
        } else {
            sb.append('%')
            sb.append(HEX_DIGITS[code shr 4])
            sb.append(HEX_DIGITS[code and 0xF])
        }
    }
    return sb.toString()
}

/** URI geo: ghim đỏ đúng tọa độ quán, kèm nhãn tên đã mã hóa. */
fun placePinGeoUri(place: RecommendedPlace): String =
    "geo:${place.lat},${place.lng}?q=${place.lat},${place.lng}(${percentEncodeUtf8(place.name.trim())})"

/** Đường dẫn web dự phòng khi thiết bị không có ứng dụng bản đồ nhận URI geo:. */
fun placePinWebFallbackUri(place: RecommendedPlace): String =
    "https://www.google.com/maps/search/?api=1&query=${place.lat},${place.lng}"
