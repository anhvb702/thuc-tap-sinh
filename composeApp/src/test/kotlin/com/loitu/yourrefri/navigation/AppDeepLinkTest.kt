package com.loitu.yourrefri.navigation

import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AppDeepLinkTest {

    @AfterTest
    fun reset() { DeepLinkRequest.consume() }

    // --- round-trip: parse → toUri → parse ---

    @Test fun homeRoundTrip() = assertRoundTrip(AppRoute.Home, "yourrefri://home")
    @Test fun pantryRoundTrip() = assertRoundTrip(AppRoute.Pantry, "yourrefri://pantry")
    @Test fun recipesRoundTrip() = assertRoundTrip(AppRoute.Recipes, "yourrefri://recipes")
    @Test fun settingsRoundTrip() = assertRoundTrip(AppRoute.Settings, "yourrefri://settings")
    @Test fun weeklyRoundTrip() = assertRoundTrip(AppRoute.WeeklyPlan, "yourrefri://weekly")
    @Test fun shoppingRoundTrip() = assertRoundTrip(AppRoute.Shopping, "yourrefri://shopping")
    @Test fun historyRoundTrip() = assertRoundTrip(AppRoute.CookHistory, "yourrefri://history")
    @Test fun recipeDetailRoundTrip() = assertRoundTrip(AppRoute.RecipeDetail("thit-kho-trung"), "yourrefri://recipe/thit-kho-trung")
    @Test fun handsFreeCookRoundTrip() = assertRoundTrip(AppRoute.HandsFreeCook("pho-bo"), "yourrefri://cook/pho-bo")

    private fun assertRoundTrip(route: AppRoute, expectedUri: String) {
        val uri = AppDeepLink.toUri(route)
        assertEquals(expectedUri, uri)
        assertEquals(route, AppDeepLink.parse(uri))
    }

    // --- showsBottomBar ---

    @Test fun tabRoutesShowBottomBar() {
        assertTrue(AppRoute.Home.showsBottomBar)
        assertTrue(AppRoute.Pantry.showsBottomBar)
        assertTrue(AppRoute.Recipes.showsBottomBar)
        assertTrue(AppRoute.Settings.showsBottomBar)
    }

    @Test fun fullscreenRoutesHideBottomBar() {
        assertFalse(AppRoute.WeeklyPlan.showsBottomBar)
        assertFalse(AppRoute.Shopping.showsBottomBar)
        assertFalse(AppRoute.CookHistory.showsBottomBar)
        assertFalse(AppRoute.RecipeDetail("x").showsBottomBar)
        assertFalse(AppRoute.HandsFreeCook("x").showsBottomBar)
    }

    // --- case-insensitive scheme and host ---

    @Test fun upperCaseSchemeIsParsed() {
        assertEquals(AppRoute.Home, AppDeepLink.parse("YOURREFRI://home"))
    }

    @Test fun upperCaseHostIsParsed() {
        assertEquals(AppRoute.Pantry, AppDeepLink.parse("yourrefri://PANTRY"))
    }

    @Test fun mixedCaseSchemeAndHostIsParsed() {
        assertEquals(AppRoute.WeeklyPlan, AppDeepLink.parse("YourRefri://Weekly"))
    }

    // --- trailing slash and query params ---

    @Test fun trailingSlashIsIgnored() {
        assertEquals(AppRoute.Home, AppDeepLink.parse("yourrefri://home/"))
    }

    @Test fun queryParamsAreIgnored() {
        assertEquals(AppRoute.Recipes, AppDeepLink.parse("yourrefri://recipes?tab=favorites"))
    }

    @Test fun recipeIdWithQueryIsStripped() {
        assertEquals(AppRoute.RecipeDetail("pho-bo"), AppDeepLink.parse("yourrefri://recipe/pho-bo?source=widget"))
    }

    // --- invalid / malformed URIs ---

    @Test fun nullUriReturnsNull() = assertNull(AppDeepLink.parse(null))
    @Test fun emptyUriReturnsNull() = assertNull(AppDeepLink.parse(""))
    @Test fun blankUriReturnsNull() = assertNull(AppDeepLink.parse("   "))
    @Test fun missingSchemeReturnsNull() = assertNull(AppDeepLink.parse("//home"))
    @Test fun httpSchemeReturnsNull() = assertNull(AppDeepLink.parse("https://home"))
    @Test fun unknownHostReturnsNull() = assertNull(AppDeepLink.parse("yourrefri://unknown"))
    @Test fun recipeWithNoIdReturnsNull() = assertNull(AppDeepLink.parse("yourrefri://recipe"))
    @Test fun cookWithNoIdReturnsNull() = assertNull(AppDeepLink.parse("yourrefri://cook"))

    // --- path-traversal rejection ---

    @Test fun recipeIdWithDotDotIsRejected() {
        assertNull(AppDeepLink.parse("yourrefri://recipe/../secret"))
    }

    @Test fun recipeIdWithSlashIsRejected() {
        assertNull(AppDeepLink.parse("yourrefri://recipe/abc/bad"))
    }

    @Test fun recipeIdWithWhitespaceIsRejected() {
        assertNull(AppDeepLink.parse("yourrefri://recipe/id with space"))
    }

    @Test fun cookIdWithDotDotIsRejected() {
        assertNull(AppDeepLink.parse("yourrefri://cook/../etc"))
    }

    @Test fun recipeIdBareDotsRejected() = assertNull(AppDeepLink.parse("yourrefri://recipe/.."))
    @Test fun cookIdEmbeddedDotsRejected() = assertNull(AppDeepLink.parse("yourrefri://cook/a..b"))

    // --- DeepLinkRequest ---

    @Test fun requestUriThenConsumeReturnsRoute() {
        DeepLinkRequest.requestUri("yourrefri://weekly")
        assertEquals(AppRoute.WeeklyPlan, DeepLinkRequest.pending.value)
        val consumed = DeepLinkRequest.consume()
        assertEquals(AppRoute.WeeklyPlan, consumed)
        assertNull(DeepLinkRequest.pending.value)
    }

    @Test fun requestRouteThenConsumeReturnsRoute() {
        DeepLinkRequest.requestRoute(AppRoute.RecipeDetail("bun-bo"))
        assertEquals(AppRoute.RecipeDetail("bun-bo"), DeepLinkRequest.consume())
        assertNull(DeepLinkRequest.pending.value)
    }

    @Test fun invalidUriDoesNotUpdatePending() {
        DeepLinkRequest.requestUri("https://evil.com")
        assertNull(DeepLinkRequest.pending.value)
    }

    @Test fun nullUriDoesNotUpdatePending() {
        DeepLinkRequest.requestUri(null)
        assertNull(DeepLinkRequest.pending.value)
    }

    @Test fun consumeOnEmptyReturnsNull() {
        assertNull(DeepLinkRequest.consume())
    }

    @Test fun secondConsumeReturnsNull() {
        DeepLinkRequest.requestRoute(AppRoute.Home)
        DeepLinkRequest.consume()
        assertNull(DeepLinkRequest.consume())
    }
}
