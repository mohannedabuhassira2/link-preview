package com.mohannedabuhassira.linkpreview.benchmark

/** A sheet any spreadsheet app opens: each cell on one line, quoted when it holds a comma or a quote. */
internal class Csv(private val header: List<String>, private val lines: List<List<String>>) {
    override fun toString(): String =
        (listOf(header) + lines).joinToString("\n", postfix = "\n") { cells -> cells.joinToString(",", transform = ::cell) }

    private fun cell(value: String): String {
        val oneLine = value.replace(WHITESPACE, " ").trim()
        return if (oneLine.any { it == ',' || it == '"' }) "\"${oneLine.replace("\"", "\"\"")}\"" else oneLine
    }

    private companion object {
        val WHITESPACE = Regex("\\s+")
    }
}
