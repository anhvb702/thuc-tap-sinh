package com.loitu.yourrefri.feature.pantry.ui

import com.loitu.yourrefri.feature.pantry.logic.PantryCell
import com.loitu.yourrefri.feature.pantry.logic.Urgency

/** Một chip lọc trên Tab Tủ lạnh; chỉ chọn đúng một chip tại một thời điểm. */
internal enum class PantryTabFilter(val labelVi: String) {
    ALL("Tất cả"),
    USE_SOON("Dùng sớm"),
    CHILLED("Ngăn mát"),
    FROZEN("Ngăn đông"),
    LEFTOVER("Đồ thừa"),
    SEASONING("Gia vị"),
}

/** Món đang có và hạn ước tính sắp đến (0..2 ngày) hoặc đã qua. */
internal fun isUseSoonCell(cell: PantryCell): Boolean =
    cell.have && (cell.urgency == Urgency.SOON || cell.urgency == Urgency.EXPIRED)

internal fun countUseSoon(cells: List<PantryCell>): Int = cells.count(::isUseSoonCell)

internal fun filterPantryCells(cells: List<PantryCell>, filter: PantryTabFilter): List<PantryCell> {
    val have = cells.filter { it.have }
    return when (filter) {
        PantryTabFilter.ALL -> have
        PantryTabFilter.USE_SOON -> have.filter(::isUseSoonCell)
        PantryTabFilter.CHILLED -> have.filter {
            !isFreezerItem(it.ingredientId) && it.kind != "seasoning" && it.group != "gia-vi" &&
                it.kind != "ready" && it.group != "do-thua"
        }
        PantryTabFilter.FROZEN -> have.filter { isFreezerItem(it.ingredientId) }
        PantryTabFilter.LEFTOVER -> have.filter { it.kind == "ready" || it.group == "do-thua" }
        PantryTabFilter.SEASONING -> have.filter { it.kind == "seasoning" || it.group == "gia-vi" }
    }
}

/** Nhãn chip: "Tất cả (n)" luôn có số; "Dùng sớm (n)" chỉ khi n > 0. */
internal fun pantryTabChipLabel(filter: PantryTabFilter, haveCount: Int, useSoonCount: Int): String = when (filter) {
    PantryTabFilter.ALL -> "${filter.labelVi} ($haveCount)"
    PantryTabFilter.USE_SOON -> if (useSoonCount > 0) "${filter.labelVi} ($useSoonCount)" else filter.labelVi
    else -> filter.labelVi
}

internal const val ADD_SHEET_TITLE = "Thêm vào tủ lạnh"
internal const val ADD_SHEET_INGREDIENT_TITLE = "Chọn nguyên liệu"
internal const val ADD_SHEET_INGREDIENT_SUBTITLE = "Tìm nhanh, hay mua hoặc quét ảnh"
internal const val ADD_SHEET_VOICE_TITLE = "Nói bằng Mic"
internal const val ADD_SHEET_VOICE_SUBTITLE = "Đọc tên món khi đang bận tay"
internal const val ADD_SHEET_LEFTOVER_TITLE = "Cất món ăn thừa"
internal const val ADD_SHEET_LEFTOVER_SUBTITLE = "Lưu đồ chín còn dư (1–3 ngày)"
internal const val ADD_SHEET_OTHER_TITLE = "Tự tạo món mới"
internal const val ADD_SHEET_OTHER_SUBTITLE = "Thêm đồ đặc thù ngoài danh mục"
