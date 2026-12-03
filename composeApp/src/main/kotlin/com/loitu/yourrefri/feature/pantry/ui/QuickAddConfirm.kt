package com.loitu.yourrefri.feature.pantry.ui

import com.loitu.yourrefri.feature.pantry.logic.PantryGridAction
import com.loitu.yourrefri.feature.pantry.logic.PantryGridState
import com.loitu.yourrefri.feature.pantry.logic.customFoodId

internal fun quickAddConfirmActions(
    state: PantryGridState,
    selectedIds: Set<String>,
    query: String,
    days: Int?,
): List<PantryGridAction> {
    val normalized = normalizeFoodQuery(query)
    if (selectedIds.isEmpty() && normalized.isNotEmpty()) {
        val matches = state.ingredients.filter { matchesFoodQuery(it.nameVi, normalized) }
        val match = matches.singleOrNull()
        if (match != null && state.pantry[match.id]?.have == true) {
            return listOf(PantryGridAction.IncreaseQuantity(match.id))
        }
        // Không khớp danh mục: thêm như món ngoài danh mục, nếu tên hợp lệ.
        if (matches.isEmpty()) {
            val customId = customFoodId(query) ?: return emptyList()
            if (state.pantry[customId]?.have == true) return listOf(PantryGridAction.IncreaseQuantity(customId))
            return listOf(PantryGridAction.AddIngredient(customId, days))
        }
    }
    return quickAddIdsToSave(state, selectedIds, query).map { PantryGridAction.AddIngredient(it, days) }
}

internal fun quickAddConfirmLabelFor(selectedCount: Int, increasesExisting: Boolean): String =
    if (increasesExisting) "Thêm 1 nữa vào tủ" else quickAddConfirmLabel(selectedCount)

internal const val MAX_QUICK_ADD_QUANTITY = 20

/** Đặt số lượng chọn cho một món; từ 0 trở xuống thì bỏ món khỏi lựa chọn. */
internal fun setQuickAddQuantity(quantities: Map<String, Int>, id: String, quantity: Int): Map<String, Int> =
    if (quantity <= 0) quantities - id else quantities + (id to quantity.coerceIn(1, MAX_QUICK_ADD_QUANTITY))

/** Chạm lần đầu chọn món với số lượng 1; chạm lại thì bỏ chọn. */
internal fun toggleQuickAddQuantity(quantities: Map<String, Int>, id: String): Map<String, Int> =
    if (id in quantities) quantities - id else quantities + (id to 1)

/** Sinh action thêm món kèm số lượng: thêm 1 phần rồi đặt đúng số lượng nếu lớn hơn 1. */
internal fun quickAddActionsWithQuantities(quantities: Map<String, Int>, days: Int? = null): List<PantryGridAction> =
    quantities.flatMap { (id, qty) ->
        if (qty <= 0) {
            emptyList()
        } else {
            buildList {
                add(PantryGridAction.AddIngredient(id, days))
                if (qty > 1) add(PantryGridAction.SetQuantity(id, qty.coerceAtMost(MAX_QUICK_ADD_QUANTITY)))
            }
        }
    }

internal fun quickAddTotalSummaryLabel(quantities: Map<String, Int>): String =
    if (quantities.isEmpty()) "Chọn món để thêm" else "Thêm ${quantities.size} món vào tủ"
