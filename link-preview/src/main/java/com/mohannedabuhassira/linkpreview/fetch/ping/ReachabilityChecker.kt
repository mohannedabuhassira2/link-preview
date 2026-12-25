package com.mohannedabuhassira.linkpreview.fetch.ping

import com.mohannedabuhassira.linkpreview.fetch.await
import kotlinx.coroutines.CancellationException
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * Checks whether a URL loads: a GET for the first byte only, with redirects followed, reachable when
 * the final status is 2xx. Any failure means it isn't. Each check times out after [timeout].
 */
internal class ReachabilityChecker(
    httpClient: OkHttpClient,
    timeout: Duration = 3.seconds
) {
    private val httpClient = httpClient.newBuilder()
        .callTimeout(timeout.inWholeMilliseconds, TimeUnit.MILLISECONDS)
        .build()

    suspend fun isReachable(url: String): Boolean {
        val httpUrl = url.toHttpUrlOrNull() ?: return false
        val request = Request.Builder()
            .url(httpUrl)
            .header("Range", FIRST_BYTE)
            .build()

        return try {
            httpClient.newCall(request).await().use { response ->
                response.isSuccessful
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    private companion object {
        const val FIRST_BYTE = "bytes=0-0"
    }
}
