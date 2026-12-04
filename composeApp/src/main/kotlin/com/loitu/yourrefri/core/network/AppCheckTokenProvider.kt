package com.loitu.yourrefri.core.network

import com.google.firebase.appcheck.FirebaseAppCheck
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.cancellation.CancellationException
import kotlin.coroutines.resume

/** Lấy token App Check; trả null khi Firebase chưa khởi tạo, lỗi hoặc quá [timeoutMs]. Không bao giờ ném lỗi (trừ hủy coroutine). */
internal suspend fun fetchFirebaseAppCheckToken(timeoutMs: Long = 2_500L): String? {
    val appCheck = runCatching { FirebaseAppCheck.getInstance() }.getOrNull() ?: return null
    return try {
        withTimeoutOrNull(timeoutMs) {
            suspendCancellableCoroutine<String?> { cont ->
                val task = runCatching { appCheck.getAppCheckToken(false) }.getOrNull()
                if (task == null) {
                    if (cont.isActive) cont.resume(null)
                } else {
                    task.addOnSuccessListener { result ->
                        if (cont.isActive) cont.resume(result.token.takeIf { it.isNotBlank() })
                    }
                    task.addOnFailureListener {
                        if (cont.isActive) cont.resume(null)
                    }
                }
            }
        }
    } catch (e: CancellationException) {
        throw e
    } catch (_: Throwable) {
        null
    }
}

internal fun createAuthenticatedHttpJsonClient(): HttpJsonClient =
    DefaultHttpJsonClient(appCheckTokenProvider = { fetchFirebaseAppCheckToken() })
