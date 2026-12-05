package com.miori.plugin.cli

import com.miori.core.model.PageRequest
import com.miori.core.model.PluginCapability
import com.miori.plugin.engine.HostAppInfo
import com.miori.plugin.engine.QuickJsPluginSession
import kotlinx.coroutines.runBlocking
import java.io.File
import kotlin.system.exitProcess

fun main(args: Array<String>) {
    if (args.size < 2) {
        printUsage()
        exitProcess(1)
    }

    val command = args[0]
    val pluginFile = File(args[1])
    if (!pluginFile.isFile) {
        System.err.println("[ERROR] Plugin file not found: ${pluginFile.absolutePath}")
        exitProcess(1)
    }

    val query = args.indexOf("--query").takeIf { it >= 0 && it + 1 < args.size }?.let { args[it + 1] } ?: "demo"
    val scriptCode = pluginFile.readText(Charsets.UTF_8)

    runBlocking {
        when (command) {
            "validate" -> runValidate(scriptCode, pluginFile.name)
            "test" -> runSmokeTest(scriptCode, pluginFile.name, query)
            else -> {
                System.err.println("[ERROR] Unknown command: $command")
                printUsage()
                exitProcess(1)
            }
        }
    }
}

private suspend fun runValidate(scriptCode: String, fileName: String) {
    QuickJsPluginSession.load(
        scriptCode = scriptCode,
        scriptName = fileName,
        appInfo = HostAppInfo(platform = "desktop"),
    ).use { session ->
        val m = session.manifest
        println("[PASS] Manifest validated successfully")
        println("  id           : ${m.id}")
        println("  name         : ${m.name} v${m.version} (apiVersion=${m.apiVersion})")
        println("  lang / nsfw  : ${m.lang} / nsfw=${m.nsfw}")
        println("  mediaTypes   : ${m.mediaTypes.joinToString(", ")}")
        println("  capabilities : ${m.capabilities.joinToString(", ")}")
        m.rateLimit?.let { println("  rateLimit    : ${it.permits} req / ${it.periodMs} ms") }
    }
}

private suspend fun runSmokeTest(scriptCode: String, fileName: String, query: String) {
    QuickJsPluginSession.load(
        scriptCode = scriptCode,
        scriptName = fileName,
        appInfo = HostAppInfo(platform = "desktop"),
    ).use { session ->
        val m = session.manifest
        println("=== Plugin Contract Smoke Test: ${m.name} (${m.id} v${m.version}) ===")
        session.init()
        println("[1/5] init() OK")

        var sampleItemId: String? = null
        var sampleMediaType = m.mediaTypes.first()

        if (PluginCapability.POPULAR in m.capabilities) {
            val pop = session.getPopular(PageRequest(page = 1))
            println("[2/5] getPopular(1) OK -> ${pop.items.size} items, hasNext=${pop.hasNext}")
            pop.items.firstOrNull()?.let {
                sampleItemId = it.id
                sampleMediaType = it.mediaType
                println("      sample: [${it.id}] ${it.title}")
            }
        } else {
            println("[2/5] getPopular() skipped (not declared in capabilities)")
        }

        if (PluginCapability.SEARCH in m.capabilities) {
            val filters = runCatching { session.getSearchFilters() }.getOrDefault(emptyList())
            val search = session.search(query = query, req = PageRequest(page = 1))
            println("[3/5] search('$query') OK -> ${search.items.size} items, filters=${filters.size}")
            if (sampleItemId == null) {
                search.items.firstOrNull()?.let {
                    sampleItemId = it.id
                    sampleMediaType = it.mediaType
                }
            }
        } else {
            println("[3/5] search() skipped (not declared in capabilities)")
        }

        val targetId = sampleItemId ?: error("No sample media ID returned from popular/search to verify getDetail()")
        val detail = session.getDetail(targetId, sampleMediaType)
        println("[4/5] getDetail('$targetId') OK -> title='${detail.title}', chapters=${detail.chapters.size}, tagGroups=${detail.tagGroups.keys}")

        val firstChapter = detail.chapters.firstOrNull()
        if (firstChapter != null) {
            val pages = session.getComicPages(targetId, firstChapter.id)
            println("[5/5] getComicPages('${firstChapter.id}') OK -> ${pages.size} pages")
            pages.firstOrNull()?.let { p ->
                val resolved = if (p.image != null) p.image else session.resolveComicPage(p, attempt = 0)
                println("      first page: url=${resolved?.url}, transforms=${resolved?.transforms?.size ?: 0}")
            }
        } else {
            println("[5/5] getComicPages() skipped (detail returned 0 chapters)")
        }

        if (PluginCapability.COMMENTS in m.capabilities) {
            val comments = session.getComments(targetId, sampleMediaType, PageRequest(page = 1))
            println("[EXTRA] getComments() OK -> ${comments.items.size} comments")
        }

        println("=== ALL CONTRACT CHECKS PASSED ===")
    }
}

private fun printUsage() {
    println(
        """
        Plugin Contract CLI
        Usage:
          plugin-cli validate <path/to/plugin.js>
          plugin-cli test <path/to/plugin.js> [--query <keyword>]
        """.trimIndent(),
    )
}
