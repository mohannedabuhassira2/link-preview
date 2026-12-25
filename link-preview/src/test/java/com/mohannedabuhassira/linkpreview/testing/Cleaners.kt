package com.mohannedabuhassira.linkpreview.testing

import com.mohannedabuhassira.linkpreview.clean.date.DateCleaner
import com.mohannedabuhassira.linkpreview.clean.text.TextCleaner
import com.mohannedabuhassira.linkpreview.clean.url.ImageUrlCleaner
import com.mohannedabuhassira.linkpreview.clean.url.UrlCleaner
import io.mockk.every
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

/*
 * Stubs every call of a cleaner mock to keep the value as it is, so a rule's test is only about
 * which value it picks. To have a cleaner reject a value, stub that call to return null:
 * `every { textCleaner.title("Rejected") } returns null`.
 */

internal fun TextCleaner.passValuesThrough() {
    every { title(any()) } answers { firstArg() }
    every { description(any()) } answers { firstArg() }
    every { siteName(any()) } answers { firstArg() }
    every { author(any()) } answers { firstArg() }
    every { language(any()) } answers { firstArg() }
}

internal fun DateCleaner.passValuesThrough() {
    every { date(any()) } answers { firstArg() }
}

/** Accepts absolute web URLs as they are and rejects everything else, as [UrlCleaner] gives an [okhttp3.HttpUrl]. */
internal fun UrlCleaner.passValuesThrough() {
    every { clean(any(), any()) } answers { firstArg<String?>()?.toHttpUrlOrNull() }
}

internal fun ImageUrlCleaner.passValuesThrough() {
    every { clean(any(), any()) } answers { firstArg() }
}
