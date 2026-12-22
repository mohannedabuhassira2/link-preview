package com.mohannedabuhassira.linkpreview.testing

import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody

/**
 * A client that serves [images] as JPEGs, and [pages] by URL or the page [pageFor] gives each
 * request. Every other URL is a 404. Each request is passed to [onRequest] first.
 */
internal fun fakeWeb(
    pages: Map<String, String> = emptyMap(),
    images: Set<String> = emptySet(),
    onRequest: (Request) -> Unit = {},
    pageFor: (Request) -> String? = { pages[it.url.toString()] },
): OkHttpClient =
    OkHttpClient.Builder()
        .addInterceptor(Interceptor { chain ->
            val request = chain.request()
            onRequest(request)
            if (request.url.toString() in images) {
                return@Interceptor Response.Builder()
                    .request(request)
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("")
                    .body(byteArrayOf(0).toResponseBody(JPEG))
                    .build()
            }

            val html = pageFor(request)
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
private val JPEG = "image/jpeg".toMediaType()
