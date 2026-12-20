package com.mohannedabuhassira.metascraperlite.testing

import com.mohannedabuhassira.metascraperlite.clean.DateCleaner
import com.mohannedabuhassira.metascraperlite.clean.ImageUrlCleaner
import com.mohannedabuhassira.metascraperlite.clean.TextCleaner
import com.mohannedabuhassira.metascraperlite.clean.UrlCleaner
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
    every { publisher(any()) } answers { firstArg() }
    every { author(any()) } answers { firstArg() }
    every { lang(any()) } answers { firstArg() }
}

internal fun DateCleaner.passValuesThrough() {
    every { date(any()) } answers { firstArg() }
}

internal fun UrlCleaner.passValuesThrough() {
    every { clean(any(), any()) } answers { firstArg() }
}

internal fun ImageUrlCleaner.passValuesThrough() {
    every { clean(any(), any()) } answers { firstArg() }
}

/** Stubs [UrlCleaner.resolve] to accept absolute web URLs as they are and reject everything else. */
internal fun UrlCleaner.resolveAbsoluteUrls() {
    every { resolve(any(), any()) } answers { firstArg<String?>()?.toHttpUrlOrNull() }
}
