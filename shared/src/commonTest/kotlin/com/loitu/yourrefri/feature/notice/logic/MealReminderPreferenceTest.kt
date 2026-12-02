package com.loitu.yourrefri.feature.notice.logic

import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

@OptIn(ExperimentalTime::class)
class MealReminderPreferenceTest {
    private val utc = TimeZone.UTC

    @Test
    fun nextMealReminderTriggerIsTodayWhenTargetNotReached() {
        val now = Instant.parse("2026-06-10T09:00:00Z")
        assertEquals(Instant.parse("2026-06-10T10:30:00Z"), nextMealReminderTrigger(10, 30, now, utc))
    }

    @Test
    fun nextMealReminderTriggerIsTomorrowWhenTargetPassed() {
        val now = Instant.parse("2026-06-10T11:00:00Z")
        assertEquals(Instant.parse("2026-06-11T10:30:00Z"), nextMealReminderTrigger(10, 30, now, utc))
    }

    @Test
    fun nextMealReminderTriggerIsTomorrowWhenExactlyAtTarget() {
        val now = Instant.parse("2026-06-10T10:30:00Z")
        assertEquals(Instant.parse("2026-06-11T10:30:00Z"), nextMealReminderTrigger(10, 30, now, utc))
    }

    @Test
    fun nextMealReminderTriggerClampsOutOfRangeHourAndMinute() {
        val now = Instant.parse("2026-06-10T09:00:00Z")
        assertEquals(Instant.parse("2026-06-10T23:59:00Z"), nextMealReminderTrigger(25, 75, now, utc))
    }

    @Test
    fun nextMealReminderTriggerClampsNegativeHourAndMinute() {
        val now = Instant.parse("2026-06-10T09:00:00Z")
        assertEquals(Instant.parse("2026-06-11T00:00:00Z"), nextMealReminderTrigger(-1, -5, now, utc))
    }

    @Test
    fun customLunchAndDinnerTimesSurviveRoundTrip() {
        val config = MealReminderConfig(
            lunchEnabled = true,
            lunchHour = 11,
            lunchMinute = 15,
            dinnerEnabled = true,
            dinnerHour = 17,
            dinnerMinute = 45,
        )
        assertEquals(config, parseMealReminderConfig(serializeMealReminderConfig(config)))
    }

    @Test
    fun defaultConfigHasOneActiveNotification() {
        assertEquals(1, activeMealNotificationCount(MealReminderConfig()))
    }

    @Test
    fun bothEnabledGivesTwo() {
        assertEquals(2, activeMealNotificationCount(MealReminderConfig(lunchEnabled = true, dinnerEnabled = true)))
    }

    @Test
    fun bothDisabledGivesZero() {
        assertEquals(0, activeMealNotificationCount(MealReminderConfig(lunchEnabled = false, dinnerEnabled = false)))
    }

    @Test
    fun suggestsAtThreshold() {
        assertTrue(shouldSuggestEatOutBreak(5, suggestEatOutEnabled = true, dismissedRecently = false))
        assertTrue(shouldSuggestEatOutBreak(9, suggestEatOutEnabled = true, dismissedRecently = false))
    }

    @Test
    fun doesNotSuggestWhenBelowDisabledOrDismissed() {
        assertFalse(shouldSuggestEatOutBreak(4, true, false))
        assertFalse(shouldSuggestEatOutBreak(6, false, false))
        assertFalse(shouldSuggestEatOutBreak(6, true, true))
    }

    @Test
    fun roundTripCustomConfig() {
        val config = MealReminderConfig(
            lunchEnabled = true,
            lunchHour = 11,
            lunchMinute = 45,
            dinnerEnabled = false,
            dinnerHour = 17,
            dinnerMinute = 20,
            lunchMode = MealPreferenceMode.EAT_OUT,
            dinnerMode = MealPreferenceMode.EAT_OUT,
            suggestEatOutEnabled = false,
        )
        assertEquals(config, parseMealReminderConfig(serializeMealReminderConfig(config)))
    }

    @Test
    fun roundTripKeepsModesDistinct() {
        val config = MealReminderConfig(lunchMode = MealPreferenceMode.EAT_OUT, dinnerMode = MealPreferenceMode.COOK_AT_HOME)
        assertEquals(config, parseMealReminderConfig(serializeMealReminderConfig(config)))
    }

    @Test
    fun invalidInputFallsBackToDefault() {
        assertEquals(MealReminderConfig(), parseMealReminderConfig(null))
        assertEquals(MealReminderConfig(), parseMealReminderConfig("corrupted"))
        assertEquals(MealReminderConfig(), parseMealReminderConfig("true|99|0|true|16|0|COOK_AT_HOME|COOK_AT_HOME|true"))
        assertEquals(MealReminderConfig(), parseMealReminderConfig("true|10|30|true|16|0|NOPE|COOK_AT_HOME|true"))
    }
}
