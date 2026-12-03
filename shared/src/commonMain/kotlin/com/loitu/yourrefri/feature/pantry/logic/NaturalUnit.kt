package com.loitu.yourrefri.feature.pantry.logic

/** Các món hay mua nhất, hiện thành dải chip "Hay mua nhanh" ở đầu màn Chọn đồ có sẵn. */
val QUICK_ADD_STAPLE_IDS: List<String> = listOf(
    "thit-heo", "trung-ga", "ca-chua", "rau-muong", "hanh-la", "dau-phu", "toi", "thit-ga",
)

/** Đơn vị tự nhiên hiển thị cho món (chỉ hiển thị, không đổi dữ liệu tủ). */
fun naturalUnitFor(ingredientId: String, group: String): String = when {
    ingredientId == "dau-phu" -> "bìa"
    ingredientId == "sua-tuoi" || ingredientId == "sua-chua" -> "hộp"
    group == "rau-la" -> "bó"
    group == "thit" || group == "ca" -> "bữa"
    group == "gia-vi" -> "chai"
    else -> "phần"
}

/** Ví dụ "2 bó"; số lượng tối thiểu hiển thị là 1. */
fun formatQuantityWithUnit(quantity: Int, ingredientId: String, group: String): String =
    "${quantity.coerceAtLeast(1)} ${naturalUnitFor(ingredientId, group)}"
