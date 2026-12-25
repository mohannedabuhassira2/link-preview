package com.mohannedabuhassira.linkpreview.benchmark

internal fun List<Long>.percentile(percent: Int): Long = sorted()[(size * percent / 100).coerceAtMost(lastIndex)]

internal fun List<Long>.median(): Long = percentile(50)
