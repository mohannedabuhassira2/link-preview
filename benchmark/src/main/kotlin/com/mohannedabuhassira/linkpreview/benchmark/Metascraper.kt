package com.mohannedabuhassira.linkpreview.benchmark

import com.mohannedabuhassira.linkpreview.UserAgents
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import kotlinx.serialization.json.put
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong
import kotlin.concurrent.thread
import kotlin.time.Duration.Companion.seconds

/**
 * metascraper, as its README sets it up: the whole page is downloaded, then handed to metascraper
 * with its title, description and image rules and its site rules. The page is downloaded here, on
 * the benchmark's client, so its requests and bytes are counted like the other libraries'; the
 * reading runs in metascraper/extract.js, in one Node process for the whole benchmark.
 *
 * metascraper doesn't fetch pages, so which user agent asks for one is up to whoever uses it. To
 * give it every chance, the page is asked for as each of link-preview's default user agents in
 * turn, and read each time, until one gives a title, a description and an image; failing that, the
 * answer with the most of them wins, the earliest user agent's on a tie. Every attempt is timed and
 * counted. metascraper's YouTube and Spotify rules make requests of their own from Node, which are
 * timed but not counted.
 *
 * A page metascraper hasn't read within [READ_LIMIT], or was reading when Node stopped, counts as
 * nothing found, and a stopped Node process is started again. Node's errors go to [LOG].
 */
internal object Metascraper {
    private val READ_LIMIT = 30.seconds
    private val LOG = File("build/metascraper.log")
    private val NOTHING = Found(null, null, null)
    private const val PREVIEW_FIELDS = 3

    private var running: Process? = null
    private val nextId = AtomicLong()
    /** Each page's answer still to come, with the Node process reading it. */
    private val waiting = ConcurrentHashMap<Long, Pair<Process, CompletableDeferred<Found>>>()

    /** The Node process, started again when it has stopped. */
    @Synchronized
    private fun process(): Process {
        running?.takeIf { it.isAlive }?.let { return it }

        LOG.parentFile.mkdirs()
        val process = ProcessBuilder("node", "metascraper/extract.js")
            .redirectError(ProcessBuilder.Redirect.appendTo(LOG))
            .start()
        Runtime.getRuntime().addShutdownHook(thread(start = false) { process.destroy() })
        thread(isDaemon = true) { readAnswers(process) }
        running = process
        return process
    }

    suspend fun fetch(client: OkHttpClient, url: String): Found {
        val answers = mutableListOf<Found>()
        for (userAgent in UserAgents.DEFAULT) {
            val page = download(client, url, userAgent) ?: continue
            val found = read(page.first, page.second)
            if (found.fields() == PREVIEW_FIELDS) {
                return found
            }
            answers += found
        }

        return answers.maxByOrNull { it.fields() } ?: NOTHING
    }

    /** How many of a title, a description and an image it found. */
    private fun Found.fields(): Int = listOf(title, description, image).count { !it.isNullOrBlank() }

    /** The page's URL after redirects and its HTML, or null when the answer isn't an HTML page. */
    private suspend fun download(client: OkHttpClient, url: String, userAgent: String): Pair<String, String>? =
        withContext(Dispatchers.IO) {
            try {
                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", userAgent)
                    .header("Accept", "text/html")
                    // The same as link-preview sends, so both get the page in the same language.
                    .header("Accept-Language", "en-US,en;q=0.5")
                    .build()
                client.newCall(request).execute().use { response ->
                    val type = response.body.contentType()
                    if (response.isSuccessful && type?.type == "text" && type.subtype == "html") {
                        response.request.url.toString() to response.body.string()
                    } else {
                        null
                    }
                }
            } catch (e: Exception) {
                null
            }
        }

    private suspend fun read(url: String, html: String): Found {
        val id = nextId.incrementAndGet()
        val answer = CompletableDeferred<Found>()

        val line = buildJsonObject {
            put("id", id)
            put("url", url)
            put("html", html)
        }.toString()
            // Node's readline ends a line at U+2028 and U+2029 too, which JSON leaves unescaped.
            .replace("\u2028", "\\u2028")
            .replace("\u2029", "\\u2029")
        try {
            synchronized(this) {
                val process = process()
                waiting[id] = process to answer
                val input = process.outputStream
                input.write((line + "\n").toByteArray())
                input.flush()
            }
        } catch (e: java.io.IOException) {
            waiting.remove(id)
            return NOTHING
        }

        val found = withTimeoutOrNull(READ_LIMIT) { answer.await() }
        waiting.remove(id)
        return found ?: NOTHING
    }

    /** Completes each page's answer as Node sends it. Once Node stops, the pages it had get nothing. */
    private fun readAnswers(process: Process) {
        try {
            process.inputStream.bufferedReader().forEachLine { line ->
                val answer = Json.parseToJsonElement(line).jsonObject
                val id = answer.getValue("id").jsonPrimitive.long
                waiting.remove(id)?.second?.complete(
                    Found(answer.text("title"), answer.text("description"), answer.text("image"))
                )
            }
        } finally {
            process.waitFor()
            LOG.appendText("node stopped with exit code ${process.exitValue()}\n")
            waiting.filterValues { it.first == process }.keys
                .forEach { id -> waiting.remove(id)?.second?.complete(NOTHING) }
        }
    }

    private fun JsonObject.text(key: String): String? = (this[key] as? JsonPrimitive)?.contentOrNull

    /** Whether metascraper's packages are installed in metascraper/node_modules. */
    fun isInstalled(): Boolean = File("metascraper/node_modules").isDirectory
}
