package com.loitu.yourrefri.feature.notice.logic

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MealReminderPreferenceTest {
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
