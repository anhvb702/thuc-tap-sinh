package com.loitu.yourrefri.feature.notice.logic

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

enum class MealPreferenceMode(val labelVi: String) {
    COOK_AT_HOME("Nấu ở nhà"),
    EAT_OUT("Ra ngoài ăn"),
}

data class MealReminderConfig(
    val lunchEnabled: Boolean = false,
    val lunchHour: Int = 10,
    val lunchMinute: Int = 30,
    val dinnerEnabled: Boolean = true,
    val dinnerHour: Int = 16,
    val dinnerMinute: Int = 0,
    val lunchMode: MealPreferenceMode = MealPreferenceMode.COOK_AT_HOME,
    val dinnerMode: MealPreferenceMode = MealPreferenceMode.COOK_AT_HOME,
    val suggestEatOutEnabled: Boolean = true,
)

const val EAT_OUT_SUGGESTION_THRESHOLD = 5
const val EAT_OUT_SUGGESTION_COPY = "Đổi gió ra ngoài ăn nhé?"

fun activeMealNotificationCount(config: MealReminderConfig): Int =
    (if (config.lunchEnabled) 1 else 0) + (if (config.dinnerEnabled) 1 else 0)

fun shouldSuggestEatOutBreak(
    recentHomeCookCount: Int,
    suggestEatOutEnabled: Boolean,
    dismissedRecently: Boolean,
): Boolean = suggestEatOutEnabled && !dismissedRecently && recentHomeCookCount >= EAT_OUT_SUGGESTION_THRESHOLD

/**
 * Lần nhắc bữa ăn kế tiếp sau [now] theo giờ [hour]:[minute] (đã kẹp về hợp lệ).
 * Đúng bằng giờ nhắc hiện tại thì đẩy sang ngày mai để không bắn lặp ngay.
 */
@OptIn(ExperimentalTime::class)
fun nextMealReminderTrigger(hour: Int, minute: Int, now: Instant, tz: TimeZone): Instant {
    val h = hour.coerceIn(0, 23)
    val m = minute.coerceIn(0, 59)
    val todayDate = now.toLocalDateTime(tz).date
    val candidate = LocalDateTime(todayDate, LocalTime(h, m)).toInstant(tz)
    return if (candidate > now) candidate
    else LocalDateTime(todayDate.plus(1, DateTimeUnit.DAY), LocalTime(h, m)).toInstant(tz)
}

fun serializeMealReminderConfig(config: MealReminderConfig): String = listOf(
    config.lunchEnabled,
    config.lunchHour,
    config.lunchMinute,
    config.dinnerEnabled,
    config.dinnerHour,
    config.dinnerMinute,
    config.lunchMode.name,
    config.dinnerMode.name,
    config.suggestEatOutEnabled,
).joinToString("|")

fun parseMealReminderConfig(raw: String?): MealReminderConfig {
    val parts = raw?.split("|") ?: return MealReminderConfig()
    if (parts.size != 9) return MealReminderConfig()
    return try {
        val config = MealReminderConfig(
            lunchEnabled = parseStrictBoolean(parts[0]),
            lunchHour = parts[1].toInt(),
            lunchMinute = parts[2].toInt(),
            dinnerEnabled = parseStrictBoolean(parts[3]),
            dinnerHour = parts[4].toInt(),
            dinnerMinute = parts[5].toInt(),
            lunchMode = MealPreferenceMode.valueOf(parts[6]),
            dinnerMode = MealPreferenceMode.valueOf(parts[7]),
            suggestEatOutEnabled = parseStrictBoolean(parts[8]),
        )
        val timesValid = listOf(config.lunchHour, config.dinnerHour).all { it in 0..23 } &&
            listOf(config.lunchMinute, config.dinnerMinute).all { it in 0..59 }
        if (timesValid) config else MealReminderConfig()
    } catch (_: IllegalArgumentException) {
        MealReminderConfig()
    }
}

private fun parseStrictBoolean(value: String): Boolean = when (value) {
    "true" -> true
    "false" -> false
    else -> throw IllegalArgumentException("bad boolean")
}
