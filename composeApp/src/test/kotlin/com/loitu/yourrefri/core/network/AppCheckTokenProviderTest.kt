package com.loitu.yourrefri.core.network

import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class AppCheckTokenProviderTest {
    @Test
    fun `fetch token returns null without throwing when Firebase is not initialized`() {
        val token = runBlocking { fetchFirebaseAppCheckToken(timeoutMs = 200L) }
        assertNull(token)
    }

    @Test
    fun `authenticated client constructs cleanly`() {
        assertNotNull(createAuthenticatedHttpJsonClient())
    }
}
