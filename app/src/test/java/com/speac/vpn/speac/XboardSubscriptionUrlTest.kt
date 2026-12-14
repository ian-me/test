package com.speac.vpn.speac

import org.junit.Assert.assertEquals
import org.junit.Test
import java.net.URI
import java.net.URLDecoder
import java.nio.charset.StandardCharsets

class XboardSubscriptionUrlTest {
    @Test
    fun `sets Meta and all types while preserving token and filter`() {
        val normalized = XboardSubscriptionUrl.normalize(
            "https://panel.example/api/v1/client/subscribe?token=abc123&types=vless&filter=Japan&flag=clash#keep",
        )
        val uri = URI(normalized)
        val params = queryParams(uri.rawQuery)

        assertEquals("https", uri.scheme)
        assertEquals("panel.example", uri.host)
        assertEquals(listOf("abc123"), params["token"])
        assertEquals(listOf("Japan"), params["filter"])
        assertEquals(listOf("meta"), params["flag"])
        assertEquals(listOf("all"), params["types"])
        assertEquals("keep", uri.rawFragment)
    }

    @Test
    fun `adds required parameters when absent`() {
        val normalized = XboardSubscriptionUrl.normalize(
            "https://panel.example/api/v1/client/subscribe?token=abc123",
        )
        val params = queryParams(URI(normalized).rawQuery)

        assertEquals(listOf("abc123"), params["token"])
        assertEquals(listOf("meta"), params["flag"])
        assertEquals(listOf("all"), params["types"])
    }

    @Test
    fun `does not modify a non-XBoard subscription URL`() {
        val url = "https://panel.example/subscription?token=abc123"
        assertEquals(url, XboardSubscriptionUrl.normalize(url))
    }

    @Test
    fun `replaces duplicated format parameters without duplicating them`() {
        val normalized = XboardSubscriptionUrl.normalize(
            "https://panel.example/api/v1/client/subscribe?token=abc123&flag=clash&flag=singbox&types=ss",
        )
        val params = queryParams(URI(normalized).rawQuery)

        assertEquals(listOf("meta"), params.getValue("flag"))
        assertEquals(listOf("all"), params.getValue("types"))
    }

    private fun queryParams(rawQuery: String?): Map<String, List<String>> =
        rawQuery.orEmpty().split('&').filter(String::isNotEmpty).map { pair ->
            val separator = pair.indexOf('=')
            val key = if (separator < 0) pair else pair.substring(0, separator)
            val value = if (separator < 0) "" else pair.substring(separator + 1)
            URLDecoder.decode(key, StandardCharsets.UTF_8.name()) to
                URLDecoder.decode(value, StandardCharsets.UTF_8.name())
        }.groupBy({ it.first }, { it.second })
}
