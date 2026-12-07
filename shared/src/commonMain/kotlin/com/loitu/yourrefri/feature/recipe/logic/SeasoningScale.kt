package com.loitu.yourrefri.feature.recipe.logic

import kotlin.math.floor
import kotlin.math.roundToInt

private const val QUANTITY = """\d+(?:[.,]\d+)?(?:/\d+)?"""

// Nhóm: 1 = số đầu, 2 = dấu nối khoảng (kèm khoảng trắng), 3 = số cuối khoảng, 4 = hậu tố (đơn vị, chữ).
private val LEADING_QUANTITY = Regex("""^($QUANTITY)(?:(\s*[-–]\s*)($QUANTITY))?(.*)$""")

/**
 * Quy đổi định lượng gia vị theo khẩu phần. Không có số ở đầu (ví dụ "vừa miệng") hoặc khẩu phần không hợp lệ
 * thì trả nguyên văn. Hậu tố đơn vị và dấu nối khoảng được giữ nguyên.
 */
fun scaleSeasoningAmount(amountText: String, baseServings: Int, targetServings: Int): String {
    if (amountText.isBlank() || baseServings <= 0 || targetServings <= 0 || baseServings == targetServings) {
        return amountText
    }
    val trimmed = amountText.trim()
    val match = LEADING_QUANTITY.matchEntire(trimmed) ?: return amountText
    val groups = match.groupValues
    val low = parseSeasoningNumber(groups[1]) ?: return amountText
    val separator = groups[2]
    val highText = groups[3]
    val suffix = groups[4]
    val high = if (highText.isEmpty()) null else parseSeasoningNumber(highText) ?: return amountText

    val ratio = targetServings.toDouble() / baseServings.toDouble()
    val isGramOrMl = suffix.trim().substringBefore(' ').lowercase() in GRAM_OR_ML_UNITS
    val scaledLow = formatKitchenNumber(low * ratio, isGramOrMl)
    val scaled = if (high == null) {
        scaledLow
    } else {
        scaledLow + separator + formatKitchenNumber(high * ratio, isGramOrMl)
    }
    return scaled + suffix
}

private val GRAM_OR_ML_UNITS = setOf("g", "ml")

// Chỉ nhân các định lượng gia vị/chất lỏng/nguyên liệu trong câu bước nấu;
// tuyệt đối không nhân thời gian (phút/giây), kích thước cắt (cm/mm) hay nhiệt độ (°C).
private val STEP_INLINE_AMOUNT = Regex(
    """(?<![\d.,/])($QUANTITY(?:\s*[-–]\s*$QUANTITY)?)(\s*(?:muỗng\s+canh|muỗng\s+cà\s+phê|thìa\s+cà\s+phê|thìa\s+canh|ml|lít|kg|g|tép|củ|quả|trái|nhánh|bát|chén|bó|bìa|vắt))(?![\p{L}\d])""",
    RegexOption.IGNORE_CASE,
)

/**
 * Quy đổi các định lượng gia vị/nước nằm trực tiếp trong câu hướng dẫn từng bước theo khẩu phần mới.
 * Thời gian (phút), kích thước cắt (cm) và nhiệt độ (°C) luôn được giữ nguyên.
 */
fun scaleStepTextAmounts(stepText: String, baseServings: Int, targetServings: Int): String {
    if (stepText.isBlank() || baseServings <= 0 || targetServings <= 0 || baseServings == targetServings) {
        return stepText
    }
    return STEP_INLINE_AMOUNT.replace(stepText) { match ->
        scaleSeasoningAmount(match.value, baseServings, targetServings)
    }
}

/** Đọc một số: nguyên, thập phân dấu chấm hoặc phẩy (`1,5`), hoặc phân số `a/b` với b khác 0. */
internal fun parseSeasoningNumber(token: String): Double? {
    val trimmed = token.trim()
    if (trimmed.contains('/')) {
        val parts = trimmed.split('/')
        if (parts.size != 2) return null
        val numerator = parseDecimal(parts[0]) ?: return null
        val denominator = parseDecimal(parts[1]) ?: return null
        if (denominator == 0.0) return null
        return numerator / denominator
    }
    return parseDecimal(trimmed)
}

private fun parseDecimal(text: String): Double? =
    text.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() }

/**
 * Định dạng số theo cách nấu ăn Việt Nam. g/ml: số nguyên tối thiểu 1.
 * Đơn vị muỗng/thìa/củ: dưới 1 làm tròn tới 1/4 (`1/4`, `1/2`, `3/4`), từ 1 trở lên làm tròn tới 1/2 (`1,5`).
 */
internal fun formatKitchenNumber(value: Double, isGramOrMl: Boolean): String {
    if (isGramOrMl) {
        return value.roundToInt().coerceAtLeast(1).toString()
    }
    if (value < 1.0) {
        val quarters = (value * 4).roundToInt()
        return when {
            quarters <= 1 -> "1/4"
            quarters == 2 -> "1/2"
            quarters == 3 -> "3/4"
            else -> "1"
        }
    }
    val halves = (value * 2).roundToInt()
    val whole = floor(halves / 2.0).toInt()
    return if (halves % 2 == 0) whole.toString() else "$whole,5"
}
