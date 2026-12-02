package com.loitu.yourrefri.navigation

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

sealed interface AppRoute {
    val showsBottomBar: Boolean

    data object Home : AppRoute { override val showsBottomBar = true }
    data object Pantry : AppRoute { override val showsBottomBar = true }
    /** Màn "Chọn đồ có sẵn" toàn màn hình, thuộc tab Tủ lạnh. */
    data object PantryAdd : AppRoute { override val showsBottomBar = false }
    data object Recipes : AppRoute { override val showsBottomBar = true }
    data object Settings : AppRoute { override val showsBottomBar = true }
    data object WeeklyPlan : AppRoute { override val showsBottomBar = false }
    data object Shopping : AppRoute { override val showsBottomBar = false }
    /** Hộp nổi "Cần mua": mở chồng lên tab hiện tại, không đổi tab. */
    data object ShoppingQueue : AppRoute { override val showsBottomBar = true }
    /** Hộp gợi ý ăn ngoài: mở chồng lên tab hiện tại, không đổi tab. */
    data object Dining : AppRoute { override val showsBottomBar = true }
    data object CookHistory : AppRoute { override val showsBottomBar = false }
    data class RecipeDetail(val recipeId: String) : AppRoute { override val showsBottomBar = false }
    data class HandsFreeCook(val recipeId: String) : AppRoute { override val showsBottomBar = false }
}

object AppDeepLink {
    const val SCHEME = "yourrefri"

    fun parse(uri: String?): AppRoute? {
        if (uri.isNullOrBlank()) return null
        val schemeSep = "://"
        val schemeEnd = uri.indexOf(schemeSep)
        if (schemeEnd < 0) return null
        if (uri.substring(0, schemeEnd).lowercase() != SCHEME) return null

        val afterScheme = uri.substring(schemeEnd + schemeSep.length)
            .substringBefore("?")
            .trimEnd('/')

        val slashIdx = afterScheme.indexOf('/')
        val host = if (slashIdx < 0) afterScheme.lowercase() else afterScheme.substring(0, slashIdx).lowercase()
        val pathSegment = if (slashIdx < 0) "" else afterScheme.substring(slashIdx + 1)

        return when (host) {
            "home" -> if (pathSegment.isEmpty()) AppRoute.Home else null
            "pantry" -> when (pathSegment) {
                "" -> AppRoute.Pantry
                "add" -> AppRoute.PantryAdd
                else -> null
            }
            "recipes" -> if (pathSegment.isEmpty()) AppRoute.Recipes else null
            "settings" -> if (pathSegment.isEmpty()) AppRoute.Settings else null
            "weekly" -> if (pathSegment.isEmpty()) AppRoute.WeeklyPlan else null
            "shopping" -> when (pathSegment) {
                "" -> AppRoute.Shopping
                "queue" -> AppRoute.ShoppingQueue
                else -> null
            }
            "dining" -> if (pathSegment.isEmpty()) AppRoute.Dining else null
            "history" -> if (pathSegment.isEmpty()) AppRoute.CookHistory else null
            "recipe" -> if (pathSegment.isNotEmpty() && isValidId(pathSegment)) AppRoute.RecipeDetail(pathSegment) else null
            "cook" -> if (pathSegment.isNotEmpty() && isValidId(pathSegment)) AppRoute.HandsFreeCook(pathSegment) else null
            else -> null
        }
    }

    fun toUri(route: AppRoute): String = when (route) {
        AppRoute.Home -> "$SCHEME://home"
        AppRoute.Pantry -> "$SCHEME://pantry"
        AppRoute.PantryAdd -> "$SCHEME://pantry/add"
        AppRoute.Recipes -> "$SCHEME://recipes"
        AppRoute.Settings -> "$SCHEME://settings"
        AppRoute.WeeklyPlan -> "$SCHEME://weekly"
        AppRoute.Shopping -> "$SCHEME://shopping"
        AppRoute.ShoppingQueue -> "$SCHEME://shopping/queue"
        AppRoute.Dining -> "$SCHEME://dining"
        AppRoute.CookHistory -> "$SCHEME://history"
        is AppRoute.RecipeDetail -> "$SCHEME://recipe/${route.recipeId}"
        is AppRoute.HandsFreeCook -> "$SCHEME://cook/${route.recipeId}"
    }

    private fun isValidId(id: String): Boolean {
        if (id.isBlank()) return false
        if (id.contains('/')) return false
        if (id.contains("..")) return false
        if (id.any { it.isWhitespace() }) return false
        return true
    }
}

/** Hàng đợi liên kết: giao đủ và đúng thứ tự, không gộp (conflate) khi nhiều liên kết đến liên tiếp. */
object DeepLinkRequest {
    private val channel = Channel<AppRoute>(Channel.UNLIMITED)
    val routes: Flow<AppRoute> = channel.receiveAsFlow()

    fun requestUri(uri: String?) {
        AppDeepLink.parse(uri)?.let(::requestRoute)
    }

    fun requestRoute(route: AppRoute) {
        channel.trySend(route)
    }

    /** Lấy route kế tiếp nếu có, không chờ. Dùng trong test và nơi không chạy coroutine. */
    fun consume(): AppRoute? = channel.tryReceive().getOrNull()
}
