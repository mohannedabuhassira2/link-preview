package com.mohannedabuhassira.metascraperlite.fetch

import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * The reachable-url package, which metascraper-youtube uses: a GET for the first byte only, with
 * redirects followed, reachable when the final status is 2xx.
 *
 * Differs:
 * - No retry; reachable-url retries once without the `Range` header.
 * - Each check times out after [timeout]; reachable-url has no timeout unless given one.
 */
internal class ReachableUrl(
    httpClient: OkHttpClient,
    timeout: Duration = 3.seconds,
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
        } catch (_: IOException) {
            false
        }
    }

    private companion object {
        const val FIRST_BYTE = "bytes=0-0"
    }
}
