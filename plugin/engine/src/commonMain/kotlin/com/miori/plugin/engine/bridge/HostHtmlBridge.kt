package com.miori.plugin.engine.bridge

import com.fleeksoft.ksoup.Ksoup
import com.fleeksoft.ksoup.nodes.Element
import com.miori.core.model.ContractJson
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString

@Serializable
data class HtmlNodeSnapshot(
    val tagName: String,
    val text: String,
    val ownText: String,
    val html: String,
    val attrs: Map<String, String>,
    val absAttrs: Map<String, String>,
)

/**
 * Stateless Ksoup-backed HTML query bridge: zero native DOM handle leaks in QuickJS.
 */
object HostHtmlBridge {

    fun selectJson(html: String, baseUrl: String, cssQuery: String): String {
        val doc = Ksoup.parse(html = html, baseUri = baseUrl)
        val nodes = doc.select(cssQuery).map { it.toSnapshot() }
        return ContractJson.encodeToString(nodes)
    }

    fun documentText(html: String, baseUrl: String): String {
        return Ksoup.parse(html = html, baseUri = baseUrl).text()
    }

    private fun Element.toSnapshot(): HtmlNodeSnapshot {
        val rawAttrs = attributes().associate { it.key to it.value }
        val resolvedAttrs = buildMap {
            for ((k, _) in rawAttrs) {
                val abs = absUrl(k)
                if (abs.isNotEmpty()) put(k, abs)
            }
        }
        return HtmlNodeSnapshot(
            tagName = tagName(),
            text = text(),
            ownText = ownText(),
            html = html(),
            attrs = rawAttrs,
            absAttrs = resolvedAttrs,
        )
    }
}
