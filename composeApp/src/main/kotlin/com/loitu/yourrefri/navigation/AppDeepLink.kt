package com.loitu.yourrefri.navigation

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface AppRoute {
    val showsBottomBar: Boolean

    data object Home : AppRoute { override val showsBottomBar = true }
    data object Pantry : AppRoute { override val showsBottomBar = true }
    data object Recipes : AppRoute { override val showsBottomBar = true }
    data object Settings : AppRoute { override val showsBottomBar = true }
    data object WeeklyPlan : AppRoute { override val showsBottomBar = false }
    data object Shopping : AppRoute { override val showsBottomBar = false }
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
            "pantry" -> if (pathSegment.isEmpty()) AppRoute.Pantry else null
            "recipes" -> if (pathSegment.isEmpty()) AppRoute.Recipes else null
            "settings" -> if (pathSegment.isEmpty()) AppRoute.Settings else null
            "weekly" -> if (pathSegment.isEmpty()) AppRoute.WeeklyPlan else null
            "shopping" -> if (pathSegment.isEmpty()) AppRoute.Shopping else null
            "history" -> if (pathSegment.isEmpty()) AppRoute.CookHistory else null
            "recipe" -> if (pathSegment.isNotEmpty() && isValidId(pathSegment)) AppRoute.RecipeDetail(pathSegment) else null
            "cook" -> if (pathSegment.isNotEmpty() && isValidId(pathSegment)) AppRoute.HandsFreeCook(pathSegment) else null
            else -> null
        }
    }

    fun toUri(route: AppRoute): String = when (route) {
        AppRoute.Home -> "$SCHEME://home"
        AppRoute.Pantry -> "$SCHEME://pantry"
        AppRoute.Recipes -> "$SCHEME://recipes"
        AppRoute.Settings -> "$SCHEME://settings"
        AppRoute.WeeklyPlan -> "$SCHEME://weekly"
        AppRoute.Shopping -> "$SCHEME://shopping"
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

object DeepLinkRequest {
    private val _pending = MutableStateFlow<AppRoute?>(null)
    val pending: StateFlow<AppRoute?> = _pending.asStateFlow()

    fun requestUri(uri: String?) {
        AppDeepLink.parse(uri)?.let { _pending.value = it }
    }

    fun requestRoute(route: AppRoute) {
        _pending.value = route
    }

    fun consume(): AppRoute? {
        val current = _pending.value
        _pending.value = null
        return current
    }
}
