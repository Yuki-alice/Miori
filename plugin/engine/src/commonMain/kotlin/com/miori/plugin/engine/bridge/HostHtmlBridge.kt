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
        val doc = parseFragmentForSelect(html = html, baseUrl = baseUrl)
        val nodes = doc.select(cssQuery).map { it.toSnapshot() }
        return ContractJson.encodeToString(nodes)
    }

    fun documentText(html: String, baseUrl: String): String {
        return Ksoup.parse(html = html, baseUri = baseUrl).text()
    }

    private fun parseFragmentForSelect(html: String, baseUrl: String): Element {
        val trimmed = html.trimStart()
        val wrapped = when {
            trimmed.startsWith("<td", ignoreCase = true) || trimmed.startsWith("<th", ignoreCase = true) ->
                "<table><tbody><tr>$html</tr></tbody></table>"
            trimmed.startsWith("<tr", ignoreCase = true) ->
                "<table><tbody>$html</tbody></table>"
            trimmed.startsWith("<tbody", ignoreCase = true) ||
                trimmed.startsWith("<thead", ignoreCase = true) ||
                trimmed.startsWith("<tfoot", ignoreCase = true) ->
                "<table>$html</table>"
            else -> null
        }
        return if (wrapped != null) {
            Ksoup.parse(html = wrapped, baseUri = baseUrl).body()
        } else {
            Ksoup.parse(html = html, baseUri = baseUrl)
        }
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
