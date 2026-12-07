package com.loitu.yourrefri.feature.recipe.ui

import com.loitu.yourrefri.feature.recipe.data.Recipe

private val StepMinutesPattern = Regex("(\\d+)\\s*phút", RegexOption.IGNORE_CASE)

// Logic thuần cho chế độ nấu rảnh tay, không phụ thuộc Compose.
// Recipe.required chỉ chứa id nguyên liệu (chưa có tên hiển thị) nên không có trang "Chuẩn bị"; bước 0 là bước nấu đầu tiên.

object HandsFreeCopy {
    const val EMPTY_TITLE = "Món này chưa có các bước"
    const val EMPTY_BACK = "Quay lại công thức"
    const val BACK = "Quay lại"
    const val NEXT = "Tiếp"
    const val DONE = "Xong, mình nấu xong rồi"
    const val CLOSE_DESCRIPTION = "Thoát chế độ nấu rảnh tay"
}

/** Returns the optional countdown for a step, preferring structured recipe data. */
fun stepTimerSeconds(recipe: Recipe, stepIndex: Int): Int? {
    recipe.stepMinutes.getOrNull(stepIndex)?.takeIf { it > 0 }?.let { return it * 60 }
    return recipe.steps.getOrNull(stepIndex)
        ?.let { StepMinutesPattern.find(it)?.groupValues?.get(1)?.toIntOrNull() }
        ?.takeIf { it > 0 }
        ?.times(60)
}

/** Hướng trượt khi đổi giá trị: +1 tiến, -1 lùi, 0 không đổi. Dùng cho bước rảnh tay và bộ chọn khẩu phần. */
internal fun slideDirection(from: Int, to: Int): Int = to.compareTo(from).coerceIn(-1, 1)

/** Thang bắt đầu của hiệu ứng bật lên ở màn nấu xong; tắt animation hệ thống thì hiện đủ cỡ ngay. */
internal fun celebrationPopStartScale(animatorsEnabled: Boolean): Float = if (animatorsEnabled) 0.6f else 1f

/** Vị trí bước hiện tại; luôn nằm trong [0, totalSteps - 1] khi tạo bằng [of]. */
data class HandsFreeState(val stepIndex: Int, val totalSteps: Int) {
    val isEmpty: Boolean get() = totalSteps <= 0
    val isFirst: Boolean get() = stepIndex <= 0
    val isLast: Boolean get() = stepIndex >= totalSteps - 1
    val label: String get() = "Bước ${stepIndex + 1}/$totalSteps"
    val progress: Float get() = if (isEmpty) 0f else (stepIndex + 1).toFloat() / totalSteps
    val nextLabel: String get() = if (isLast) HandsFreeCopy.DONE else HandsFreeCopy.NEXT

    fun next(): HandsFreeState = if (isEmpty || isLast) this else copy(stepIndex = stepIndex + 1)

    fun previous(): HandsFreeState = if (isEmpty || isFirst) this else copy(stepIndex = stepIndex - 1)

    /** Câu TalkBack đọc khi đổi bước. */
    fun announcement(stepText: String): String = "Bước ${stepIndex + 1} trên $totalSteps: $stepText"

    companion object {
        fun of(stepIndex: Int, totalSteps: Int): HandsFreeState {
            val total = totalSteps.coerceAtLeast(0)
            return HandsFreeState(stepIndex.coerceIn(0, (total - 1).coerceAtLeast(0)), total)
        }
    }
}

internal enum class SlideSegmentState { COMPLETED, CURRENT, UPCOMING }

internal fun slideSegmentStates(currentIndex: Int, totalSteps: Int): List<SlideSegmentState> {
    if (totalSteps <= 0) return emptyList()
    val current = currentIndex.coerceIn(0, totalSteps - 1)
    return List(totalSteps) { index ->
        when {
            index < current -> SlideSegmentState.COMPLETED
            index == current -> SlideSegmentState.CURRENT
            else -> SlideSegmentState.UPCOMING
        }
    }
}

internal fun slideStepPillLabel(pageIndex: Int, totalSteps: Int): String {
    val state = HandsFreeState.of(pageIndex, totalSteps)
    val stepNumber = if (state.isEmpty) 0 else state.stepIndex + 1
    return "Bước $stepNumber / ${state.totalSteps}"
}

internal fun slideTimerDialDp(fontScale: Float): Int = if (fontScale >= 1.35f) 112 else 132

/** Chỉ hiện khung tổng hợp gia vị ở bước đầu (page 0) khi món có gia vị; các bước sau đã có định lượng ngay trong bước. */
internal fun shouldShowSeasoningSummary(pageIndex: Int, seasoningCount: Int): Boolean =
    pageIndex == 0 && seasoningCount > 0
