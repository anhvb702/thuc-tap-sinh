package com.loitu.yourrefri.telemetry

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AppRemoteConfigTest {

    @Test
    fun `parseAppConfigValues returns defaults when given defaults`() {
        val result = parseAppConfigValues(
            rawVoiceQuota = DEFAULT_VOICE_DAILY_QUOTA.toLong(),
            rawNearbyEnabled = true,
            rawFlyAnimEnabled = true,
        )
        assertEquals(AppConfigValues(), result)
    }

    @Test
    fun `parseAppConfigValues valid quota passes through`() {
        val result = parseAppConfigValues(50L, true, false)
        assertEquals(50, result.voiceDailyQuota)
        assertFalse(result.flyToFridgeAnimEnabled)
    }

    @Test
    fun `parseAppConfigValues zero quota falls back to DEFAULT`() {
        val result = parseAppConfigValues(0L, true, true)
        assertEquals(DEFAULT_VOICE_DAILY_QUOTA, result.voiceDailyQuota)
    }

    @Test
    fun `parseAppConfigValues negative quota falls back to DEFAULT`() {
        val result = parseAppConfigValues(-5L, true, true)
        assertEquals(DEFAULT_VOICE_DAILY_QUOTA, result.voiceDailyQuota)
    }

    @Test
    fun `parseAppConfigValues quota above MAX clamped to 100`() {
        val result = parseAppConfigValues(999L, true, true)
        assertEquals(MAX_VOICE_DAILY_QUOTA, result.voiceDailyQuota)
    }

    @Test
    fun `parseAppConfigValues boolean flags forwarded correctly`() {
        val result = parseAppConfigValues(25L, false, false)
        assertFalse(result.nearbyFallbackEnabled)
        assertFalse(result.flyToFridgeAnimEnabled)
    }

    @Test
    fun `remoteConfigFetchIntervalSeconds returns 60 for debug`() {
        assertEquals(60L, remoteConfigFetchIntervalSeconds(isDebug = true))
    }

    @Test
    fun `remoteConfigFetchIntervalSeconds returns 3600 for release`() {
        assertEquals(3600L, remoteConfigFetchIntervalSeconds(isDebug = false))
    }

    @Test
    fun `AppRemoteConfig defaults contains all three keys with correct values`() {
        val defaults = AppRemoteConfig.defaults
        assertEquals(DEFAULT_VOICE_DAILY_QUOTA, defaults[KEY_VOICE_DAILY_QUOTA])
        assertEquals(true, defaults[KEY_NEARBY_FALLBACK_ENABLED])
        assertEquals(true, defaults[KEY_FLY_ANIM_ENABLED])
    }
}
