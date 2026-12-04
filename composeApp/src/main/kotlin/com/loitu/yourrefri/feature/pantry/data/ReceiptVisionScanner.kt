package com.loitu.yourrefri.feature.pantry.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.loitu.yourrefri.feature.pantry.ui.MAX_QUICK_ADD_QUANTITY
import com.loitu.yourrefri.feature.pantry.ui.parseVoiceItems
import java.io.ByteArrayOutputStream
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// Prompt tiếng Việt: chỉ liệt kê tên nguyên liệu thấy trên hóa đơn / giỏ đồ, không giải thích.
internal const val RECEIPT_VISION_PROMPT =
    "Đây là ảnh hóa đơn siêu thị hoặc giỏ đồ ăn. Chỉ liệt kê tên các nguyên liệu, thực phẩm thấy được bằng tiếng Việt, cách nhau bằng dấu phẩy (nếu thấy số lượng rõ thì ghi dạng 'tên x2'). Không giải thích thêm."

internal const val MAX_RECEIPT_IMAGE_BYTES = 2 * 1024 * 1024
internal const val MAX_RECEIPT_IMAGE_SIDE = 1280

internal const val RECEIPT_SCAN_LOADING = "Đang đọc ảnh..."
internal const val RECEIPT_SCAN_EMPTY = "Chưa nhận ra món nào từ ảnh, bạn chọn nhanh bên dưới nhé"
internal const val RECEIPT_SCAN_BUTTON = "Quét ảnh"
internal const val RECEIPT_SOURCE_TITLE = "Quét hóa đơn / giỏ đồ"
internal const val RECEIPT_SOURCE_CAMERA = "Chụp ảnh"
internal const val RECEIPT_SOURCE_GALLERY = "Chọn ảnh từ máy"

internal fun receiptFoundLabel(count: Int): String = "Đã nhận $count món từ ảnh"

// Hậu tố số lượng cuối đoạn: "x2", "x 3", "×2", ":2".
private val RECEIPT_QUANTITY_SUFFIX = Regex("(?i)(?:\\s*[x×:]\\s*(\\d+))\\s*$")

/**
 * Tách chữ Gemini đọc được thành món + số lượng, khớp với danh mục bằng [parseVoiceItems].
 * Món lặp được cộng dồn, tối đa [MAX_QUICK_ADD_QUANTITY]. Không khớp món nào thì trả map rỗng.
 */
internal fun parseScannedReceiptItems(rawText: String, ingredients: List<Ingredient>): Map<String, Int> {
    if (rawText.isBlank()) return emptyMap()
    val totals = LinkedHashMap<String, Int>()
    rawText.split(',', '\n', ';').forEach { segment ->
        if (segment.isBlank()) return@forEach
        val match = RECEIPT_QUANTITY_SUFFIX.find(segment)
        val qty = match?.groupValues?.get(1)?.toIntOrNull()?.coerceIn(1, MAX_QUICK_ADD_QUANTITY) ?: 1
        val cleanSegment = if (match != null) segment.substring(0, match.range.first) else segment
        parseVoiceItems(cleanSegment, ingredients).forEach { id ->
            totals[id] = minOf((totals[id] ?: 0) + qty, MAX_QUICK_ADD_QUANTITY)
        }
    }
    return totals
}

/** Cổng đọc ảnh hóa đơn / giỏ đồ; UI chỉ phụ thuộc interface này. */
internal interface ReceiptVisionGateway {
    suspend fun scanJpeg(jpegBytes: ByteArray): String?
}

/**
 * Gửi ảnh JPEG tới Gemini qua Firebase AI Logic. Không có khóa API trong mã.
 * Firebase chưa khởi tạo hoặc lỗi mạng thì trả null, không làm app crash.
 */
internal class FirebaseReceiptVisionGateway(private val context: Context) : ReceiptVisionGateway {
    override suspend fun scanJpeg(jpegBytes: ByteArray): String? {
        if (jpegBytes.isEmpty() || jpegBytes.size > MAX_RECEIPT_IMAGE_BYTES) return null
        val model = try {
            if (!isCloudAiReady(context)) return null
            Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
                modelName = "gemini-2.5-flash-lite",
                generationConfig = generationConfig {
                    temperature = 0f
                    maxOutputTokens = 128
                },
            )
        } catch (_: IllegalStateException) {
            return null
        }
        return try {
            val response = model.generateContent(
                content {
                    inlineData(jpegBytes, "image/jpeg")
                    text(RECEIPT_VISION_PROMPT)
                },
            )
            response.text?.trim()?.takeIf { it.isNotEmpty() }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }
}

/** Thu nhỏ ảnh chụp (giữ tỉ lệ nếu cạnh dài hơn [maxSide]) rồi nén JPEG chất lượng 80. Không lưu ra đĩa. */
internal fun bitmapToCompactJpeg(bitmap: Bitmap, maxSide: Int = 1024): ByteArray {
    val longest = maxOf(bitmap.width, bitmap.height)
    val scaled = if (longest > maxSide) {
        val ratio = maxSide.toFloat() / longest
        val w = (bitmap.width * ratio).roundToInt().coerceAtLeast(1)
        val h = (bitmap.height * ratio).roundToInt().coerceAtLeast(1)
        Bitmap.createScaledBitmap(bitmap, w, h, true)
    } else {
        bitmap
    }
    val out = ByteArrayOutputStream()
    scaled.compress(Bitmap.CompressFormat.JPEG, 80, out)
    if (scaled !== bitmap) scaled.recycle()
    return out.toByteArray()
}

/** Đọc ảnh từ Photo Picker, thu nhỏ và nén JPEG trên Dispatchers.IO. Lỗi đọc thì trả null. */
internal suspend fun uriToCompactJpeg(context: Context, uri: Uri, maxSide: Int = 1024): ByteArray? =
    withContext(Dispatchers.IO) {
        try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
                ?: return@withContext null
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null
            var sample = 1
            val longest = maxOf(bounds.outWidth, bounds.outHeight)
            while (longest / sample > MAX_RECEIPT_IMAGE_SIDE) sample *= 2
            val options = BitmapFactory.Options().apply { inSampleSize = sample }
            val bitmap = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
                ?: return@withContext null
            try {
                bitmapToCompactJpeg(bitmap, maxSide)
            } finally {
                bitmap.recycle()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }
