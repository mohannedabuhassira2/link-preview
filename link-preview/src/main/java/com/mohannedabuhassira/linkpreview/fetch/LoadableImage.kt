package com.mohannedabuhassira.linkpreview.fetch

import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * Whether an image URL loads for any client, as an image loader asks for it: a GET for the first
 * byte only, with no link-preview bot's user agent, that answers 2xx with an image. Some sites send
 * their images only to the bot that read the page, and an HTML page to everyone else. Each check
 * times out after [timeout].
 */
internal class LoadableImage(
    httpClient: OkHttpClient,
    timeout: Duration = 3.seconds,
) {
    private val httpClient = httpClient.newBuilder()
        .callTimeout(timeout.inWholeMilliseconds, TimeUnit.MILLISECONDS)
        .build()

    suspend fun loads(url: String): Boolean {
        val httpUrl = url.toHttpUrlOrNull() ?: return false
        val request = Request.Builder()
            .url(httpUrl)
            .header("Range", FIRST_BYTE)
            .build()

        return try {
            httpClient.newCall(request).await().use { response ->
                response.isSuccessful && response.body.contentType()?.type == IMAGE
            }
        } catch (_: IOException) {
            false
        }
    }

    private companion object {
        const val FIRST_BYTE = "bytes=0-0"
        const val IMAGE = "image"
    }
}
