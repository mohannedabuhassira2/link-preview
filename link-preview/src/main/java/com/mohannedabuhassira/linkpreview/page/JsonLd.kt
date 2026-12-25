package com.mohannedabuhassira.linkpreview.page

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.jsoup.parser.Parser

/**
 * The page's JSON-LD: the objects in its `<script type="application/ld+json">` blocks, which sites
 * add to describe the page, such as its headline, authors and publisher.
 */
internal class JsonLd private constructor(
    private val objects: List<JsonObject>
) {
    /**
     * The text at [path], like "publisher.name", with HTML entities decoded.
     *
     * Lists on the way are stepped into, so "author.name" gives "Jane Doe and John Roe" for two
     * authors. When no object has the path at its top, it's looked for deeper inside them, such as
     * under "mainEntity".
     */
    fun text(path: String): String? {
        val keys = path.split('.')
        val text = textAtTop(keys) ?: textDeeper(keys) ?: return null
        return Parser.unescapeEntities(text, false)
    }

    /** The object at [path], like a `{ url, width, height }` logo, from the first object with one. */
    fun objectAt(path: String): JsonObject? {
        val keys = path.split('.')
        for (jsonObject in objects) {
            val found = elementAt(jsonObject, keys)
            if (found is JsonObject && found.isNotEmpty()) {
                return found
            }
        }
        return null
    }

    /** The texts at [keys] in the first object that has any, joined with " and ". */
    private fun textAtTop(keys: List<String>): String? {
        for (jsonObject in objects) {
            val texts = textsAt(jsonObject, keys)
            if (texts.isNotEmpty()) {
                return texts.joinToString(" and ")
            }
        }
        return null
    }

    /** The first text at [keys] when they start somewhere inside an object, not at its top. */
    private fun textDeeper(keys: List<String>): String? {
        for (jsonObject in objects) {
            val text = firstTextInside(jsonObject, keys)
            if (text != null) {
                return text
            }
        }
        return null
    }

    /**
     * The texts at [keys], starting from [element]. A list on the way is stepped into: by index
     * when the key is a number, otherwise every item in it.
     */
    private fun textsAt(element: JsonElement?, keys: List<String>): List<String> {
        if (keys.isEmpty()) {
            return textsOf(element)
        }

        val key = keys.first()
        val rest = keys.drop(1)
        return when (element) {
            is JsonObject -> textsAt(element[key], rest)
            is JsonArray -> {
                val index = key.toIntOrNull()
                if (index != null) {
                    textsAt(element.getOrNull(index), rest)
                } else {
                    element.flatMap { textsAt(it, keys) }
                }
            }
            else -> emptyList()
        }
    }

    /** The first text at [keys], starting from [element] or from anywhere inside it. */
    private fun firstTextInside(element: JsonElement, keys: List<String>): String? {
        textsAt(element, keys).firstOrNull()?.let { return it }

        val children = when (element) {
            is JsonObject -> element.filterKeys { !it.startsWith("@") }.values
            is JsonArray -> element
            else -> return null
        }
        for (child in children) {
            firstTextInside(child, keys)?.let { return it }
        }
        return null
    }

    /** The texts [element] is: a string, the strings in a list, or an object's "name". */
    private fun textsOf(element: JsonElement?): List<String> =
        when (element) {
            is JsonPrimitive -> if (element.isString && element.content.isNotBlank()) {
                listOf(element.content)
            } else {
                emptyList()
            }
            is JsonArray -> element.flatMap(::textsOf)
            is JsonObject -> textsOf(element["name"])
            else -> emptyList()
        }

    /** The element at [keys], starting from [element], with numbers for list indexes. */
    private fun elementAt(element: JsonElement, keys: List<String>): JsonElement? {
        var current: JsonElement? = element
        for (key in keys) {
            current = when (current) {
                is JsonObject -> current[key]
                is JsonArray -> key.toIntOrNull()?.let { current.getOrNull(it) }
                else -> null
            }
        }
        return current
    }

    companion object {
        private val json = Json { isLenient = true }

        /** The objects in [scripts]. Blocks that aren't valid JSON are skipped. */
        fun parse(scripts: List<String>): JsonLd = JsonLd(scripts.flatMap(::objectsIn))

        /** A block's objects: the block itself, or each object when it's a list. */
        private fun objectsIn(script: String): List<JsonObject> =
            when (val element = runCatching { json.parseToJsonElement(script) }.getOrNull()) {
                is JsonObject -> withoutGraph(element)
                is JsonArray -> element.filterIsInstance<JsonObject>().flatMap(::withoutGraph)
                else -> emptyList()
            }

        /**
         * An object whose "@graph" lists several objects becomes those objects, each keeping the
         * outer object's other keys, like "@context".
         */
        private fun withoutGraph(jsonObject: JsonObject): List<JsonObject> {
            val graph = jsonObject["@graph"]
            if (graph == null || graph is JsonNull) {
                return listOf(jsonObject)
            }

            val outerKeys = jsonObject - "@graph"
            if (graph !is JsonArray) {
                return listOf(JsonObject(outerKeys))
            }
            return graph.filterIsInstance<JsonObject>().map { item -> JsonObject(outerKeys + item) }
        }
    }
}
