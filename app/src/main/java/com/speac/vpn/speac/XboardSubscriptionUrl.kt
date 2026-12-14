package com.speac.vpn.speac

import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

/** Normalizes XBoard client links for the Meta-compatible Clash YAML response. */
internal object XboardSubscriptionUrl {
    private const val SUBSCRIBE_PATH = "/api/v1/client/subscribe"

    fun normalize(url: String): String {
        val uri = URI(url)
        if (!uri.path.orEmpty().trimEnd('/').endsWith(SUBSCRIBE_PATH, ignoreCase = true)) return url

        val query = parseQuery(uri.rawQuery)
            .filterNot { (key, _) -> key.equals("flag", ignoreCase = true) || key.equals("types", ignoreCase = true) }
            .toMutableList()
        query += "flag" to "meta"
        query += "types" to "all"

        val encodedQuery = query.joinToString("&") { (key, value) -> "${encode(key)}=${encode(value)}" }
        return buildString {
            append(uri.scheme)
            append(':')
            uri.rawAuthority?.let { append("//").append(it) }
            append(uri.rawPath.orEmpty())
            if (encodedQuery.isNotEmpty()) append('?').append(encodedQuery)
            uri.rawFragment?.let { append('#').append(it) }
        }
    }

    private fun parseQuery(rawQuery: String?): List<Pair<String, String>> =
        rawQuery.orEmpty().split('&')
            .filter(String::isNotEmpty)
            .map { part ->
                val separator = part.indexOf('=')
                val key = if (separator < 0) part else part.substring(0, separator)
                val value = if (separator < 0) "" else part.substring(separator + 1)
                decode(key) to decode(value)
            }

    private fun encode(value: String): String =
        URLEncoder.encode(value, StandardCharsets.UTF_8.name())

    private fun decode(value: String): String =
        URLDecoder.decode(value, StandardCharsets.UTF_8.name())
}
