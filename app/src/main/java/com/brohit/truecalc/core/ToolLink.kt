package com.brohit.truecalc.core

import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder

/**
 * Shareable tool links: `https://truecalc.klabs.in/t/<toolId>?<inputs>`.
 *
 * Links carry inputs only (the same keys a history entry stores in `restorationJson`); the app
 * recomputes the result, so links stay short, can't show a forged result and survive maths fixes.
 * Pure Kotlin so it is unit-testable without Android.
 */
object ToolLink {
    const val HOST = "truecalc.klabs.in"
    const val PATH_PREFIX = "/t/"

    /** Link format version, so a future format can still read old links. */
    private const val VERSION_KEY = "v"
    private const val VERSION = "1"

    private val TOOL_ID = Regex("^[a-z][a-z0-9_]{0,39}$")
    private const val MAX_INPUTS = 24
    private const val MAX_VALUE_LENGTH = 200

    data class Target(val toolId: String, val inputs: Map<String, String>)

    fun build(toolId: String, inputs: Map<String, String>): String {
        require(TOOL_ID.matches(toolId)) { "Invalid tool id: $toolId" }
        val query = (inputs.filterValues { it.isNotEmpty() } + (VERSION_KEY to VERSION))
            .entries.joinToString("&") { (k, v) -> "${encode(k)}=${encode(v)}" }
        return "https://$HOST$PATH_PREFIX$toolId?$query"
    }

    /** The tool and inputs a link points to, or null when it isn't a TrueCalc tool link. */
    fun parse(link: String): Target? {
        val uri = runCatching { URI(link.trim()) }.getOrNull() ?: return null
        if (uri.scheme?.lowercase() !in setOf("https", "http")) return null
        if (uri.host?.lowercase() != HOST) return null
        val path = uri.rawPath ?: return null
        if (!path.startsWith(PATH_PREFIX)) return null
        val toolId = path.removePrefix(PATH_PREFIX).trimEnd('/')
        if (!TOOL_ID.matches(toolId)) return null

        val inputs = linkedMapOf<String, String>()
        uri.rawQuery?.split('&')?.forEach { pair ->
            if (pair.isEmpty() || inputs.size >= MAX_INPUTS) return@forEach
            val i = pair.indexOf('=')
            val key = decode(if (i < 0) pair else pair.substring(0, i)) ?: return@forEach
            val value = decode(if (i < 0) "" else pair.substring(i + 1)) ?: return@forEach
            if (key.isEmpty() || key == VERSION_KEY || value.length > MAX_VALUE_LENGTH) return@forEach
            inputs[key] = value
        }
        return Target(toolId, inputs)
    }

    private fun encode(s: String): String = URLEncoder.encode(s, "UTF-8").replace("+", "%20")

    private fun decode(s: String): String? = runCatching { URLDecoder.decode(s, "UTF-8") }.getOrNull()
}
