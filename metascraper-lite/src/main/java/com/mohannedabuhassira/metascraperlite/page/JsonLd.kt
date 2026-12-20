package com.mohannedabuhassira.metascraperlite.page

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import org.jsoup.parser.Parser

/**
 * The page's `<script type="application/ld+json">` blocks, read the way metascraper-helpers'
 * jsonld.js reads them. Only what's in the <head> is here.
 */
internal class JsonLd private constructor(private val items: List<JsonElement>) {

    /**
     * metascraper `$jsonld(path)`, e.g. "publisher.name": the first item with a value at [path].
     * Failing that, a search of the first item that has [path] somewhere, matching its exact
     * nesting first ("a and b" for several), then at any depth. HTML entities are decoded.
     */
    fun value(path: String): String? {
        val text = when (val result = find(path)) {
            is String -> result
            is JsonPrimitive -> result.takeIf { it.isString }?.content
            else -> null
        }
        return text?.let { Parser.unescapeEntities(it, false) }
    }

    /** `$jsonld(path)` when its value is an object, e.g. a `{ url, width, height }` logo. */
    fun objectAt(path: String): JsonObject? = find(path) as? JsonObject

    /** The value at [path] (a [JsonElement]), or a [String] the search found, or null. */
    private fun find(path: String): Any? {
        val props = path.split('.')
        var value: JsonElement? = null
        var fallback: Any? = null

        for (item in items) {
            value = get(item, props)
            if (value.isPresent()) break
            if (value != null) continue
            if (fallback != null) continue
            val exact = search(item, props, isExact = true)
            fallback = if (exact.isNotEmpty()) {
                if (exact.size > 1) exact.joinToString(" and ") else exact.first()
            } else {
                search(item, props, isExact = false).firstOrNull()
            }
        }
        return value ?: fallback
    }

    /** lodash `get`. JSON null counts as missing. */
    private fun get(root: JsonElement, props: List<String>): JsonElement? =
        props.fold(root as JsonElement?) { node, prop ->
            when (node) {
                is JsonObject -> node[prop]
                is JsonArray -> prop.toIntOrNull()?.let { node.getOrNull(it) }
                else -> null
            }
        }.takeUnless { it is JsonNull }

    /** jsonld.js `searchSchemaResults`, returning strings (and numbers and booleans as text). */
    private fun search(data: JsonElement?, props: List<String>, isExact: Boolean): List<String> =
        when (data) {
            null, JsonNull -> emptyList()
            is JsonPrimitive -> if (props.isEmpty()) listOf(data.content) else emptyList()
            is JsonArray -> {
                val index = props.firstOrNull()?.let { ARRAY_INDEX.matchEntire(it) }?.groupValues?.get(1)
                when {
                    index != null ->
                        data.getOrNull(index.toInt())?.let { search(it, props.drop(1), isExact) }
                            ?: emptyList()
                    props.isEmpty() && data.all { it.isStringOrNumber() } -> data.map { (it as JsonPrimitive).content }
                    else -> data.flatMap { search(it, props, isExact) }
                }
            }
            is JsonObject -> {
                val current = props.firstOrNull()
                if (current == null) {
                    listOfNotNull((data["name"] as? JsonPrimitive)?.takeIf { it.isString }?.content)
                } else {
                    val result = if (current in data) search(data[current], props.drop(1), isExact) else emptyList()
                    when {
                        result.isNotEmpty() -> result
                        isExact -> emptyList()
                        else -> data.entries
                            .filterNot { (key, _) -> key.startsWith("@") }
                            .flatMap { (_, child) -> search(child, props, isExact = false) }
                    }
                }
            }
        }

    /** lodash: `!isEmpty(value) || isNumber(value) || isBoolean(value)`. */
    private fun JsonElement?.isPresent(): Boolean = when (this) {
        null, JsonNull -> false
        is JsonPrimitive -> if (isString) content.isNotEmpty() else doubleOrNull != null || booleanOrNull != null
        is JsonObject -> isNotEmpty()
        is JsonArray -> isNotEmpty()
    }

    private fun JsonElement.isStringOrNumber(): Boolean =
        this is JsonPrimitive && (isString || doubleOrNull != null)

    companion object {
        private val ARRAY_INDEX = Regex("^\\[(\\d+)]$")
        private val json = Json { isLenient = true }

        /**
         * jsonld.js `jsonld`: each block that parses, with an `@graph` block's items each merged
         * over its other properties. metascraper also repairs broken JSON; such blocks are skipped.
         */
        fun parse(scripts: List<String>): JsonLd = JsonLd(scripts.flatMap(::items))

        private fun items(script: String): List<JsonElement> {
            val element = runCatching { json.parseToJsonElement(script) }.getOrNull() ?: return emptyList()
            if (element !is JsonObject) return listOf(element).filterIsInstance<JsonArray>()

            val graph = element["@graph"]?.takeUnless { it is JsonNull } ?: return listOf(element)
            val props = element - "@graph"
            if (graph !is JsonArray) return listOf(JsonObject(props))
            return graph.filterIsInstance<JsonObject>().map { item -> JsonObject(props + item) }
        }
    }
}
