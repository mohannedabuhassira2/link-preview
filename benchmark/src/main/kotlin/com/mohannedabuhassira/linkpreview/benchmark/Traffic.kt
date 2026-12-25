package com.mohannedabuhassira.linkpreview.benchmark

import okhttp3.Call
import okhttp3.EventListener
import okhttp3.OkHttpClient
import okhttp3.Response
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong

/** Counts every request a client makes, and the bytes it receives: headers, and bodies as sent. */
internal class Traffic : EventListener() {
    val requests = AtomicLong()
    val bytes = AtomicLong()

    /** A new client that reports to this traffic, so no run reuses another's connections or cache. */
    fun client(): OkHttpClient =
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .eventListener(this)
            .build()

    override fun requestHeadersStart(call: Call) {
        requests.incrementAndGet()
    }

    override fun responseHeadersEnd(call: Call, response: Response) {
        bytes.addAndGet(response.headers.byteCount())
    }

    override fun responseBodyEnd(call: Call, byteCount: Long) {
        bytes.addAndGet(byteCount)
    }
}
