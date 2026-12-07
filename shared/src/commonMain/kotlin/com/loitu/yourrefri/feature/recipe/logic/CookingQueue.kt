package com.loitu.yourrefri.feature.recipe.logic

/** Tối đa số món nấu cùng lúc trong hàng đợi. */
const val MAX_CONCURRENT_DISHES = 4

/** Một món đang nấu: bước hiện tại, khẩu phần đã chọn và mốc kết thúc hẹn giờ (epoch ms, null = không hẹn giờ). */
data class CookingQueueEntry(
    val recipeId: String,
    val title: String,
    val stepIndex: Int,
    val totalSteps: Int,
    val timerEndEpochMs: Long? = null,
    val targetServings: Int? = null,
)

data class CookingQueueState(
    val entries: List<CookingQueueEntry> = emptyList(),
    val activeRecipeId: String? = null,
)

/** Hàng đợi nhiều món: thuần, không đụng UI hay đồng hồ hệ thống. */
object CookingQueueReducer {

    /** Mở món: đã có thì chỉ chuyển sang (giữ nguyên khẩu phần đang nấu dở, chỉ gán nếu chưa có); chưa có thì thêm nếu chưa đủ [MAX_CONCURRENT_DISHES] món. */
    fun startOrFocus(
        state: CookingQueueState,
        recipeId: String,
        title: String,
        totalSteps: Int,
        targetServings: Int? = null,
    ): CookingQueueState {
        val validServings = targetServings?.takeIf { it > 0 }
        if (state.entries.any { it.recipeId == recipeId }) {
            val updated = if (validServings == null) state.entries else {
                state.entries.map {
                    if (it.recipeId == recipeId && it.targetServings == null) it.copy(targetServings = validServings) else it
                }
            }
            return state.copy(entries = updated, activeRecipeId = recipeId)
        }
        if (state.entries.size >= MAX_CONCURRENT_DISHES) return state
        val entry = CookingQueueEntry(recipeId, title.trim(), 0, totalSteps.coerceAtLeast(1), null, validServings)
        return state.copy(entries = state.entries + entry, activeRecipeId = recipeId)
    }

    /** Lưu bước đang nấu, kẹp vào khoảng hợp lệ của món. */
    fun updateStep(state: CookingQueueState, recipeId: String, stepIndex: Int): CookingQueueState {
        val entries = state.entries.map { entry ->
            if (entry.recipeId != recipeId) entry else {
                val maxStep = (entry.totalSteps - 1).coerceAtLeast(0)
                entry.copy(stepIndex = stepIndex.coerceIn(0, maxStep))
            }
        }
        return state.copy(entries = entries)
    }

    fun setTimerEnd(state: CookingQueueState, recipeId: String, endEpochMs: Long?): CookingQueueState =
        state.copy(entries = state.entries.map { if (it.recipeId == recipeId) it.copy(timerEndEpochMs = endEpochMs) else it })

    /** Hoàn tất món: bỏ khỏi hàng đợi; nếu đang mở món đó thì chuyển sang món còn lại cuối cùng. */
    fun finishOrRemove(state: CookingQueueState, recipeId: String): CookingQueueState {
        val remaining = state.entries.filterNot { it.recipeId == recipeId }
        val active = if (state.activeRecipeId == recipeId) remaining.lastOrNull()?.recipeId else state.activeRecipeId
        return state.copy(entries = remaining, activeRecipeId = active)
    }

    /** Giây còn lại làm tròn lên; null khi không hẹn giờ. */
    fun remainingSeconds(entry: CookingQueueEntry, nowEpochMs: Long): Int? {
        val end = entry.timerEndEpochMs ?: return null
        return ((end - nowEpochMs + 999L) / 1000L).toInt().coerceAtLeast(0)
    }

    fun isTimerDone(entry: CookingQueueEntry, nowEpochMs: Long): Boolean =
        entry.timerEndEpochMs != null && nowEpochMs >= entry.timerEndEpochMs

    fun hasAnyDoneTimer(state: CookingQueueState, nowEpochMs: Long): Boolean =
        state.entries.any { isTimerDone(it, nowEpochMs) }
}
