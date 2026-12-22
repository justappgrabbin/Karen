package com.example.rag

import com.example.model.RagResultItem
import com.example.model.RagSourceProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.UUID

/**
 * Live Internet RAG Engine querying Wikipedia, arXiv, and GitHub public APIs
 * using standard HttpURLConnection (zero API key required, Play-policy compliant).
 */
class LiveRagEngine {

    suspend fun searchAcrossProviders(
        query: String,
        providers: Set<RagSourceProvider> = RagSourceProvider.entries.toSet(),
    ): List<RagResultItem> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.isEmpty()) return@withContext emptyList()

        coroutineScope {
            val wikiDeferred = if (RagSourceProvider.WIKIPEDIA in providers) {
                async { runCatching { queryWikipedia(clean) }.getOrDefault(emptyList()) }
            } else null

            val arxivDeferred = if (RagSourceProvider.ARXIV in providers) {
                async { runCatching { queryArxiv(clean) }.getOrDefault(emptyList()) }
            } else null

            val githubDeferred = if (RagSourceProvider.GITHUB in providers) {
                async { runCatching { queryGitHub(clean) }.getOrDefault(emptyList()) }
            } else null

            buildList {
                addAll(wikiDeferred?.await().orEmpty())
                addAll(arxivDeferred?.await().orEmpty())
                addAll(githubDeferred?.await().orEmpty())
            }
        }
    }

    private fun queryWikipedia(query: String): List<RagResultItem> {
        val enc = URLEncoder.encode(query, "UTF-8")
        val endpoint = "https://en.wikipedia.org/w/api.php?action=query&list=search&format=json&utf8=1&srlimit=4&srsearch=$enc"
        val body = httpGet(endpoint) ?: return emptyList()
        val arr = JSONObject(body).optJSONObject("query")?.optJSONArray("search") ?: return emptyList()
        val items = mutableListOf<RagResultItem>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val title = obj.optString("title")
            val snippet = obj.optString("snippet").replace(Regex("<[^>]+>"), " ").replace(Regex("\\s+"), " ").trim()
            val urlTitle = URLEncoder.encode(title.replace(' ', '_'), "UTF-8")
            items.add(
                RagResultItem(
                    id = UUID.randomUUID().toString(),
                    provider = RagSourceProvider.WIKIPEDIA,
                    title = title,
                    summary = snippet,
                    url = "https://en.wikipedia.org/wiki/$urlTitle",
                    metadata = "Wikipedia Knowledge Entry",
                ),
            )
        }
        return items
    }

    private fun queryArxiv(query: String): List<RagResultItem> {
        val arxivIdMatch = Regex("""(\d{4}\.\d{4,5}(?:v\d+)?)""", RegexOption.IGNORE_CASE).find(query)
        val endpoint = if (arxivIdMatch != null) {
            val idClean = arxivIdMatch.groupValues[1]
            "https://export.arxiv.org/api/query?id_list=$idClean"
        } else {
            val enc = URLEncoder.encode(query, "UTF-8")
            "https://export.arxiv.org/api/query?search_query=all:$enc&start=0&max_results=4"
        }
        val xml = httpGet(endpoint) ?: return emptyList()
        val entryRegex = Regex("<entry>(.*?)</entry>", RegexOption.DOT_MATCHES_ALL)
        val titleRegex = Regex("<title>(.*?)</title>", RegexOption.DOT_MATCHES_ALL)
        val summaryRegex = Regex("<summary>(.*?)</summary>", RegexOption.DOT_MATCHES_ALL)
        val idRegex = Regex("<id>(.*?)</id>", RegexOption.DOT_MATCHES_ALL)
        val authorRegex = Regex("<author>\\s*<name>(.*?)</name>", RegexOption.DOT_MATCHES_ALL)

        return entryRegex.findAll(xml).take(4).map { m ->
            val block = m.groupValues[1]
            val title = titleRegex.find(block)?.groupValues?.get(1)?.replace(Regex("\\s+"), " ")?.trim().orEmpty()
            val summary = summaryRegex.find(block)?.groupValues?.get(1)?.replace(Regex("\\s+"), " ")?.trim().orEmpty()
            val url = idRegex.find(block)?.groupValues?.get(1)?.trim().orEmpty()
            val authors = authorRegex.findAll(block).take(2).map { it.groupValues[1].trim() }.joinToString(", ")
            RagResultItem(
                id = UUID.randomUUID().toString(),
                provider = RagSourceProvider.ARXIV,
                title = title.ifBlank { "arXiv Research Paper" },
                summary = summary.take(360),
                url = url,
                metadata = if (authors.isNotBlank()) "arXiv • $authors" else "arXiv Preprint",
            )
        }.toList()
    }

    private fun queryGitHub(query: String): List<RagResultItem> {
        val enc = URLEncoder.encode(query, "UTF-8")
        val endpoint = "https://api.github.com/search/repositories?q=$enc&sort=stars&per_page=4"
        val body = httpGet(endpoint, acceptHeader = "application/vnd.github+json") ?: return emptyList()
        val arr = JSONObject(body).optJSONArray("items") ?: return emptyList()
        val items = mutableListOf<RagResultItem>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val fullName = obj.optString("full_name")
            val desc = obj.optString("description", "No description provided.").let {
                if (it == "null") "GitHub open-source repository" else it
            }
            val stars = obj.optInt("stargazers_count", 0)
            val lang = obj.optString("language", "Mixed").let { if (it == "null") "Docs" else it }
            val htmlUrl = obj.optString("html_url")
            items.add(
                RagResultItem(
                    id = UUID.randomUUID().toString(),
                    provider = RagSourceProvider.GITHUB,
                    title = fullName,
                    summary = desc,
                    url = htmlUrl,
                    metadata = "GitHub • $lang • ★$stars",
                ),
            )
        }
        return items
    }

    private fun httpGet(urlStr: String, acceptHeader: String = "application/json"): String? {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8_000
            readTimeout = 8_000
            setRequestProperty("User-Agent", "KarenOS-YouNIVerse/1.0 (Android)")
            setRequestProperty("Accept", acceptHeader)
        }
        return try {
            val code = conn.responseCode
            if (code in 200..299) {
                conn.inputStream.bufferedReader().use { it.readText() }
            } else {
                null
            }
        } finally {
            conn.disconnect()
        }
    }
}
