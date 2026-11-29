package com.loitu.yourrefri.telemetry

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.perf.FirebasePerformance
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.google.firebase.remoteconfig.FirebaseRemoteConfigSettings

internal const val DEFAULT_VOICE_DAILY_QUOTA = 25
internal const val MIN_VOICE_DAILY_QUOTA = 1
internal const val MAX_VOICE_DAILY_QUOTA = 100
internal const val KEY_VOICE_DAILY_QUOTA = "voice_daily_quota"
internal const val KEY_NEARBY_FALLBACK_ENABLED = "nearby_fallback_enabled"
internal const val KEY_FLY_ANIM_ENABLED = "fly_to_fridge_anim_enabled"

data class AppConfigValues(
    val voiceDailyQuota: Int = DEFAULT_VOICE_DAILY_QUOTA,
    val nearbyFallbackEnabled: Boolean = true,
    val flyToFridgeAnimEnabled: Boolean = true,
)

internal fun parseAppConfigValues(
    rawVoiceQuota: Long,
    rawNearbyEnabled: Boolean,
    rawFlyAnimEnabled: Boolean,
): AppConfigValues {
    val quota = if (rawVoiceQuota <= 0L) DEFAULT_VOICE_DAILY_QUOTA
                else rawVoiceQuota.toInt().coerceIn(MIN_VOICE_DAILY_QUOTA, MAX_VOICE_DAILY_QUOTA)
    return AppConfigValues(
        voiceDailyQuota = quota,
        nearbyFallbackEnabled = rawNearbyEnabled,
        flyToFridgeAnimEnabled = rawFlyAnimEnabled,
    )
}

internal fun remoteConfigFetchIntervalSeconds(isDebug: Boolean): Long = if (isDebug) 60L else 3600L

object AppRemoteConfig {
    val defaults: Map<String, Any> = mapOf(
        KEY_VOICE_DAILY_QUOTA to DEFAULT_VOICE_DAILY_QUOTA,
        KEY_NEARBY_FALLBACK_ENABLED to true,
        KEY_FLY_ANIM_ENABLED to true,
    )

    fun initializeAndFetchAsync(context: Context, isDebug: Boolean) {
        runCatching {
            if (FirebaseApp.getApps(context).isEmpty()) return
            val config = FirebaseRemoteConfig.getInstance()
            config.setConfigSettingsAsync(
                FirebaseRemoteConfigSettings.Builder()
                    .setMinimumFetchIntervalInSeconds(remoteConfigFetchIntervalSeconds(isDebug))
                    .build()
            )
            config.setDefaultsAsync(defaults)
            config.fetchAndActivate()
            FirebasePerformance.getInstance().isPerformanceCollectionEnabled = true
        }
    }

    fun current(context: Context): AppConfigValues = runCatching {
        if (FirebaseApp.getApps(context).isEmpty()) return AppConfigValues()
        val config = FirebaseRemoteConfig.getInstance()
        parseAppConfigValues(
            rawVoiceQuota = config.getLong(KEY_VOICE_DAILY_QUOTA),
            rawNearbyEnabled = config.getBoolean(KEY_NEARBY_FALLBACK_ENABLED),
            rawFlyAnimEnabled = config.getBoolean(KEY_FLY_ANIM_ENABLED),
        )
    }.getOrElse { AppConfigValues() }
}
