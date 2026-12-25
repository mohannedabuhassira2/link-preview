package com.mohannedabuhassira.linkpreview.benchmark

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Checks whether an image URL loads for an app's image loader: a GET for its first byte, with the
 * app's own user agent, that answers with an image. Some hosts, such as Wikimedia's, refuse HTTP
 * libraries' default user agents.
 */
internal object ImageChecker {
    private const val USER_AGENT = "LinkPreviewBenchmark/1.0"

    private val client = OkHttpClient.Builder().callTimeout(10, TimeUnit.SECONDS).build()

    suspend fun loads(url: String): Boolean {
        val httpUrl = url.toHttpUrlOrNull() ?: return false
        val request = Request.Builder()
            .url(httpUrl)
            .header("Range", "bytes=0-0")
            .header("User-Agent", USER_AGENT)
            .build()

        return withContext(Dispatchers.IO) {
            try {
                client.newCall(request).execute().use { response ->
                    response.isSuccessful && response.body.contentType()?.type == "image"
                }
            } catch (_: IOException) {
                false
            }
        }
    }
}
