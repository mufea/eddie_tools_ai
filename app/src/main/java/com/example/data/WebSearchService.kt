package com.example.data

import com.example.data.BackendProxyClient.withProxyAuth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.URLDecoder
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

data class SearchSnippet(
    val title: String,
    val link: String,
    val snippet: String,
    val source: String,
    val date: String = WebSearchService.todayDisplayDate()
)

object WebSearchService {

    private const val MAX_BODY_BYTES = 900_000
    private const val DEFAULT_USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"

    private val searchClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(7, TimeUnit.SECONDS)
        .readTimeout(9, TimeUnit.SECONDS)
        .writeTimeout(7, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val proxySearchClient: OkHttpClient = OkHttpClient.Builder()
        .addInterceptor(BackendProxyClient.proxyAuthInterceptor())
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(6, TimeUnit.SECONDS)
        .writeTimeout(4, TimeUnit.SECONDS)
        .build()

    fun todayDisplayDate(): String {
        return try {
            SimpleDateFormat("MMM dd, yyyy", Locale.US).format(Date())
        } catch (_: Exception) {
            ""
        }
    }

    suspend fun search(
        query: String,
        proxyBaseUrl: String? = null,
        maxResults: Int = 5
    ): List<SearchSnippet> = withContext(Dispatchers.IO) {
        val cleanQuery = query.trim().replace(Regex("\\s+"), " ").take(300)
        if (cleanQuery.isBlank()) return@withContext emptyList()
        val limit = maxResults.coerceIn(1, 10)

        // 1. Optional backend proxy /api/search if configured on proxy server
        if (!proxyBaseUrl.isNullOrBlank()) {
            val proxyResults = runCatching {
                searchViaBackendProxy(cleanQuery, proxyBaseUrl, limit)
            }.getOrDefault(emptyList())
            if (proxyResults.isNotEmpty()) {
                return@withContext proxyResults.take(limit)
            }
        }

        // 2. Live real-time client search (DuckDuckGo HTML + Lite + Wikipedia factual fallback)
        coroutineScope {
            val ddgDeferred = async {
                runCatching { searchDuckDuckGoHtml(cleanQuery, limit) }.getOrDefault(emptyList())
            }
            val wikiDeferred = async {
                runCatching { searchWikipedia(cleanQuery, 3) }.getOrDefault(emptyList())
            }

            val ddgResults = ddgDeferred.await()
            val primaryResults = if (ddgResults.isNotEmpty()) {
                ddgResults
            } else {
                runCatching { searchDuckDuckGoLite(cleanQuery, limit) }.getOrDefault(emptyList())
            }
            val wikiResults = wikiDeferred.await()

            val merged = LinkedHashMap<String, SearchSnippet>()
            (primaryResults + wikiResults).forEach { item ->
                val normalizedKey = item.link.trim().lowercase(Locale.ROOT)
                if (normalizedKey.isNotBlank() && !merged.containsKey(normalizedKey)) {
                    merged[normalizedKey] = item
                }
            }
            merged.values.take(limit)
        }
    }

    private suspend fun searchViaBackendProxy(
        query: String,
        proxyBaseUrl: String,
        limit: Int
    ): List<SearchSnippet> {
        val endpoint = BackendProxyClient.resolveEndpoint(proxyBaseUrl, "/api/search")
        val firebaseToken = BackendProxyClient.getFirebaseIdToken()
        val payload = JSONObject().apply {
            put("query", query)
            put("q", query)
            put("maxResults", limit)
        }.toString()

        val request = Request.Builder()
            .url(endpoint)
            .withProxyAuth("Bearer", firebaseToken)
            .header("Accept", "application/json")
            .post(payload.toRequestBody("application/json; charset=utf-8".toMediaTypeOrNull()))
            .build()

        proxySearchClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return emptyList()
            val body = readBoundedBody(response)
            if (body.isBlank()) return emptyList()

            val root = runCatching { JSONObject(body) }.getOrNull() ?: return emptyList()
            val array: JSONArray = root.optJSONArray("results")
                ?: root.optJSONArray("items")
                ?: root.optJSONArray("organic")
                ?: root.optJSONArray("data")
                ?: return emptyList()

            val dateLabel = todayDisplayDate()
            val list = mutableListOf<SearchSnippet>()
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val title = cleanText(obj.optString("title"))
                val rawUrl = (obj.optString("url").ifBlank { obj.optString("link") }).trim()
                val snippet = cleanText(
                    obj.optString("snippet")
                        .ifBlank { obj.optString("content") }
                        .ifBlank { obj.optString("description") }
                )
                val validUrl = rawUrl.toHttpUrlOrNull()?.takeIf { it.scheme == "http" || it.scheme == "https" }
                    ?: continue
                if (title.isBlank() && snippet.isBlank()) continue
                val source = obj.optString("source").trim().ifBlank { validUrl.host }
                val date = obj.optString("date").trim().ifBlank { dateLabel }
                list.add(
                    SearchSnippet(
                        title = title.ifBlank { validUrl.host },
                        link = validUrl.toString(),
                        snippet = snippet.ifBlank { title },
                        source = source,
                        date = date
                    )
                )
            }
            return list.take(limit)
        }
    }

    private fun searchDuckDuckGoHtml(query: String, limit: Int): List<SearchSnippet> {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val url = "https://html.duckduckgo.com/html/?q=$encoded"
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", DEFAULT_USER_AGENT)
            .header("Accept", "text/html,application/xhtml+xml;q=0.9,*/*;q=0.8")
            .header("Accept-Language", "en-US,en;q=0.9,id;q=0.8")
            .get()
            .build()

        val html = searchClient.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) return emptyList()
            readBoundedBody(resp)
        }
        if (html.isBlank()) return emptyList()

        val linkRegex = Regex(
            """<a[^>]*class=["'][^"']*result__a[^"']*["'][^>]*href=["']([^"']+)["'][^>]*>(.*?)</a>""",
            setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
        )
        val snippetRegex = Regex(
            """<(?:a|div)[^>]*class=["'][^"']*result__snippet[^"']*["'][^>]*>(.*?)</(?:a|div)>""",
            setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
        )

        val linkMatches = linkRegex.findAll(html).toList()
        if (linkMatches.isEmpty()) return emptyList()

        val today = todayDisplayDate()
        val results = mutableListOf<SearchSnippet>()
        for (idx in linkMatches.indices) {
            val match = linkMatches[idx]
            val nextStart = if (idx + 1 < linkMatches.size) linkMatches[idx + 1].range.first else html.length
            val chunk = html.substring(match.range.first, minOf(nextStart, match.range.first + 4500))

            val resolvedUrl = resolveDuckDuckGoHref(match.groupValues[1]) ?: continue
            val host = resolvedUrl.toHttpUrlOrNull()?.host?.removePrefix("www.") ?: continue
            val title = cleanText(stripHtml(match.groupValues[2]))
            val snippetHtml = snippetRegex.find(chunk)?.groupValues?.getOrNull(1).orEmpty()
            val snippet = cleanText(stripHtml(snippetHtml))

            if (title.isBlank() || (snippet.isBlank() && title.length < 4)) continue
            results.add(
                SearchSnippet(
                    title = title.take(180),
                    link = resolvedUrl,
                    snippet = snippet.ifBlank { title }.take(500),
                    source = host,
                    date = today
                )
            )
            if (results.size >= limit) break
        }
        return results
    }

    private fun searchDuckDuckGoLite(query: String, limit: Int): List<SearchSnippet> {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val url = "https://lite.duckduckgo.com/lite/?q=$encoded"
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", DEFAULT_USER_AGENT)
            .header("Accept", "text/html,application/xhtml+xml;q=0.9,*/*;q=0.8")
            .get()
            .build()

        val html = searchClient.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) return emptyList()
            readBoundedBody(resp)
        }
        if (html.isBlank()) return emptyList()

        val linkRegex = Regex(
            """<a[^>]*href=["']([^"']+)["'][^>]*class=["'][^"']*result-link[^"']*["'][^>]*>(.*?)</a>|<a[^>]*class=["'][^"']*result-link[^"']*["'][^>]*href=["']([^"']+)["'][^>]*>(.*?)</a>""",
            setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
        )
        val snippetRegex = Regex(
            """<td[^>]*class=["'][^"']*result-snippet[^"']*["'][^>]*>(.*?)</td>""",
            setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
        )

        val linkMatches = linkRegex.findAll(html).toList()
        if (linkMatches.isEmpty()) return emptyList()

        val today = todayDisplayDate()
        val results = mutableListOf<SearchSnippet>()
        for (idx in linkMatches.indices) {
            val match = linkMatches[idx]
            val rawHref = match.groupValues[1].ifBlank { match.groupValues[3] }
            val rawTitle = match.groupValues[2].ifBlank { match.groupValues[4] }
            val nextStart = if (idx + 1 < linkMatches.size) linkMatches[idx + 1].range.first else html.length
            val chunk = html.substring(match.range.first, minOf(nextStart, match.range.first + 4500))

            val resolvedUrl = resolveDuckDuckGoHref(rawHref) ?: continue
            val host = resolvedUrl.toHttpUrlOrNull()?.host?.removePrefix("www.") ?: continue
            val title = cleanText(stripHtml(rawTitle))
            val snippetHtml = snippetRegex.find(chunk)?.groupValues?.getOrNull(1).orEmpty()
            val snippet = cleanText(stripHtml(snippetHtml))
            if (title.isBlank()) continue

            results.add(
                SearchSnippet(
                    title = title.take(180),
                    link = resolvedUrl,
                    snippet = snippet.ifBlank { title }.take(500),
                    source = host,
                    date = today
                )
            )
            if (results.size >= limit) break
        }
        return results
    }

    private fun searchWikipedia(query: String, limit: Int): List<SearchSnippet> {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val url =
            "https://en.wikipedia.org/w/api.php?action=query&list=search&format=json&utf8=1&srlimit=$limit&srsearch=$encoded"
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "ProfEddieAI/1.0 (Android)")
            .header("Accept", "application/json")
            .get()
            .build()

        val jsonStr = searchClient.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) return emptyList()
            readBoundedBody(resp)
        }
        if (jsonStr.isBlank()) return emptyList()

        val root = runCatching { JSONObject(jsonStr) }.getOrNull() ?: return emptyList()
        val items = root.optJSONObject("query")?.optJSONArray("search") ?: return emptyList()
        val today = todayDisplayDate()
        val results = mutableListOf<SearchSnippet>()
        for (i in 0 until items.length()) {
            val item = items.optJSONObject(i) ?: continue
            val title = cleanText(item.optString("title"))
            val snippet = cleanText(stripHtml(item.optString("snippet")))
            if (title.isBlank()) continue
            val slug = URLEncoder.encode(title.replace(' ', '_'), "UTF-8")
            results.add(
                SearchSnippet(
                    title = title,
                    link = "https://en.wikipedia.org/wiki/$slug",
                    snippet = snippet.ifBlank { title },
                    source = "en.wikipedia.org",
                    date = today
                )
            )
        }
        return results
    }

    private fun resolveDuckDuckGoHref(rawHref: String): String? {
        var href = decodeHtmlEntities(rawHref).trim()
        if (href.isBlank()) return null
        if (href.startsWith("//")) {
            href = "https:$href"
        } else if (href.startsWith("/")) {
            href = "https://duckduckgo.com$href"
        }
        val parsed = href.toHttpUrlOrNull() ?: return null
        val uddg = parsed.queryParameter("uddg")
        val candidate = if (!uddg.isNullOrBlank()) {
            runCatching { URLDecoder.decode(uddg, "UTF-8") }.getOrDefault(uddg)
        } else {
            href
        }
        val finalUrl = candidate.toHttpUrlOrNull() ?: return null
        if (finalUrl.scheme != "http" && finalUrl.scheme != "https") return null
        if (finalUrl.host.contains("duckduckgo.com", ignoreCase = true) && finalUrl.encodedPath.startsWith("/y.js")) {
            return null
        }
        return finalUrl.toString()
    }

    private fun readBoundedBody(response: okhttp3.Response): String {
        val body = response.body ?: return ""
        val buffer = ByteArrayOutputStream()
        body.byteStream().use { input ->
            val chunk = ByteArray(8192)
            var total = 0
            while (total < MAX_BODY_BYTES) {
                val read = input.read(chunk, 0, minOf(chunk.size, MAX_BODY_BYTES - total))
                if (read <= 0) break
                buffer.write(chunk, 0, read)
                total += read
            }
        }
        val charset = body.contentType()?.charset(Charsets.UTF_8) ?: Charsets.UTF_8
        return String(buffer.toByteArray(), charset)
    }

    private fun stripHtml(raw: String): String {
        if (raw.isBlank()) return ""
        val withoutTags = raw.replace(Regex("<[^>]*>"), " ")
        return decodeHtmlEntities(withoutTags)
    }

    private fun decodeHtmlEntities(text: String): String {
        return text
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .replace("&nbsp;", " ")
            .replace("&#x27;", "'")
            .replace("&#x2F;", "/")
            .replace(Regex("""&#(\d+);""")) { m ->
                m.groupValues[1].toIntOrNull()?.toChar()?.toString() ?: ""
            }
    }

    private fun cleanText(text: String): String {
        return text.replace(Regex("\\s+"), " ").trim()
    }
}
