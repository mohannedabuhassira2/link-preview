package com.mohannedabuhassira.metascraperlite.testing

import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody

/**
 * A client that serves [pages] by URL. Every other URL is a 404. Each request is passed to
 * [onRequest] first.
 */
internal fun fakeWeb(
    pages: Map<String, String> = emptyMap(),
    onRequest: (Request) -> Unit = {}
): OkHttpClient =
    OkHttpClient.Builder()
        .addInterceptor(Interceptor { chain ->
            val request = chain.request()
            onRequest(request)
            val url = request.url.toString()
            val html = pages[url]
            val code = if (html != null) 200 else 404
            Response.Builder()
                .request(request)
                .protocol(Protocol.HTTP_1_1)
                .code(code)
                .message("")
                .body(html.orEmpty().toResponseBody(HTML))
                .build()
        })
        .build()

/** A page whose `<head>` holds [head], with a body after it as real pages have. */
internal fun htmlPage(head: String): String = "<html><head>$head</head><body><h1>Body title</h1></body></html>"

private val HTML = "text/html; charset=utf-8".toMediaType()
