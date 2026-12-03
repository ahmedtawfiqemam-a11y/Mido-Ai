package com.mido.ai.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class SearchCitation(
    val title: String,
    val url: String,
    val snippet: String
)

data class WebSearchBundle(
    val query: String,
    val citations: List<SearchCitation>,
    val geminiGroundingSummary: String = ""
)

object WebSearchHelper {

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()

    private val freshSignalRegex = Regex(
        pattern = """(\b202[4-9]\b|اليوم|الآن|دلوقتي|حالياً|حاليا|آخر\s+\S+|أحدث|تحديث|سعر|أسعار|الدولار|الذهب|أخبار|خبر|نتيجة|مباراة|طقس|إصدار|نسخة|من\s+هو\s+رئيس|\btoday\b|\bnow\b|\bcurrent\b|\blatest\b|\brecent\b|\bnews\b|\bprice\b|\bversion\b|\brelease\b|\bweather\b|\bscore\b|https?://)""",
        option = RegexOption.IGNORE_CASE
    )

    fun shouldAutoSearch(prompt: String): Boolean {
        val clean = prompt.trim()
        if (clean.length < 4) return false
        return freshSignalRegex.containsMatchIn(clean)
    }

    /**
     * Runs a multi-source live web search combining Gemini native Google Search Grounding (if keyed),
     * DuckDuckGo HTML SERP results, and Arabic/English Wikipedia summaries.
     */
    suspend fun deepSearch(
        query: String,
        geminiApiKeys: List<String> = emptyList()
    ): WebSearchBundle = withContext(Dispatchers.IO) {
        val cleanQuery = query.trim().take(240)
        if (cleanQuery.isBlank()) {
            return@withContext WebSearchBundle(cleanQuery, emptyList())
        }

        coroutineScope {
            val ddgDeferred = async { runCatching { searchDuckDuckGoHtml(cleanQuery) }.getOrDefault(emptyList()) }
            val wikiDeferred = async { runCatching { searchWikipedia(cleanQuery) }.getOrDefault(emptyList()) }
            val geminiDeferred = if (geminiApiKeys.isNotEmpty()) {
                async { runCatching { searchWithGeminiGrounding(cleanQuery, geminiApiKeys.first()) }.getOrNull() }
            } else {
                null
            }

            val ddg = ddgDeferred.await()
            val wiki = wikiDeferred.await()
            val geminiRes = geminiDeferred?.await()

            val merged = (geminiRes?.second.orEmpty() + ddg + wiki)
                .filter { it.title.isNotBlank() && it.url.startsWith("http") }
                .distinctBy { it.url.substringBefore('#') }
                .take(7)

            WebSearchBundle(
                query = cleanQuery,
                citations = merged,
                geminiGroundingSummary = geminiRes?.first.orEmpty()
            )
        }
    }

    private fun searchWithGeminiGrounding(
        query: String,
        apiKey: String
    ): Pair<String, List<SearchCitation>>? {
        val bodyJson = JSONObject().apply {
            put(
                "contents",
                JSONArray().put(
                    JSONObject().put(
                        "parts",
                        JSONArray().put(
                            JSONObject().put(
                                "text",
                                "Find the most recent, verified factual data about: $query. Be concise and factual."
                            )
                        )
                    )
                )
            )
            put("tools", JSONArray().put(JSONObject().put("google_search", JSONObject())))
        }

        val req = Request.Builder()
            .url("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.8-flash:generateContent")
            .header("x-goog-api-key", apiKey)
            .header("Content-Type", "application/json")
            .post(bodyJson.toString().toRequestBody(JSON_MEDIA))
            .build()

        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val raw = resp.body?.string().orEmpty()
            val root = JSONObject(raw)
            val cand = root.optJSONArray("candidates")?.optJSONObject(0) ?: return null

            val parts = cand.optJSONObject("content")?.optJSONArray("parts")
            val textBuf = StringBuilder()
            if (parts != null) {
                for (i in 0 until parts.length()) {
                    val t = parts.getJSONObject(i).optString("text", "")
                    if (t.isNotBlank()) textBuf.append(t)
                }
            }

            val citations = mutableListOf<SearchCitation>()
            val chunks = cand.optJSONObject("groundingMetadata")?.optJSONArray("groundingChunks")
            if (chunks != null) {
                for (i in 0 until chunks.length()) {
                    val web = chunks.getJSONObject(i).optJSONObject("web") ?: continue
                    val url = web.optString("uri", "")
                    val title = web.optString("title", url)
                    if (url.startsWith("http")) {
                        citations.add(SearchCitation(title = title, url = url, snippet = ""))
                    }
                }
            }
            return textBuf.toString().trim() to citations
        }
    }

    private fun searchDuckDuckGoHtml(query: String): List<SearchCitation> {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val req = Request.Builder()
            .url("https://html.duckduckgo.com/html/?q=$encoded")
            .header(
                "User-Agent",
                "Mozilla/5.0 (Linux; Android 15; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
            )
            .header("Accept-Language", "ar,en-US;q=0.9,en;q=0.8")
            .get()
            .build()

        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return emptyList()
            val html = resp.body?.string().orEmpty()
            if (html.isBlank()) return emptyList()

            val titleLinkRegex = Regex(
                """<a[^>]*class="[^"]*result__a[^"]*"[^>]*href="([^"]+)"[^>]*>(.*?)</a>""",
                setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
            )
            val snippetRegex = Regex(
                """<(?:a|div)[^>]*class="[^"]*result__snippet[^"]*"[^>]*>(.*?)</(?:a|div)>""",
                setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
            )

            val links = titleLinkRegex.findAll(html).toList()
            val snippets = snippetRegex.findAll(html).toList()

            val results = mutableListOf<SearchCitation>()
            for (i in links.indices) {
                val rawHref = links[i].groupValues[1]
                val resolvedUrl = unwrapDuckDuckGoUrl(rawHref)
                if (!resolvedUrl.startsWith("http")) continue
                val title = cleanHtmlText(links[i].groupValues[2])
                val snippet = if (i < snippets.size) cleanHtmlText(snippets[i].groupValues[1]) else ""
                if (title.isNotBlank()) {
                    results.add(SearchCitation(title = title, url = resolvedUrl, snippet = snippet))
                }
                if (results.size >= 5) break
            }
            return results
        }
    }

    private fun searchWikipedia(query: String): List<SearchCitation> {
        val isArabic = query.any { it in '\u0600'..'\u06FF' }
        val lang = if (isArabic) "ar" else "en"
        val encoded = URLEncoder.encode(query, "UTF-8")
        val url = "https://$lang.wikipedia.org/w/api.php?action=query&list=search&srsearch=$encoded&srlimit=3&utf8=&format=json"

        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "MidoAiAndroid/1.0")
            .get()
            .build()

        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return emptyList()
            val raw = resp.body?.string().orEmpty()
            val searchArr = JSONObject(raw)
                .optJSONObject("query")
                ?.optJSONArray("search") ?: return emptyList()

            val list = mutableListOf<SearchCitation>()
            for (i in 0 until searchArr.length()) {
                val item = searchArr.getJSONObject(i)
                val title = item.optString("title", "").trim()
                val snippet = cleanHtmlText(item.optString("snippet", ""))
                if (title.isNotBlank()) {
                    val pageUrl = "https://$lang.wikipedia.org/wiki/${URLEncoder.encode(title.replace(' ', '_'), "UTF-8")}"
                    list.add(SearchCitation(title = "$title — Wikipedia", url = pageUrl, snippet = snippet))
                }
            }
            return list
        }
    }

    private fun unwrapDuckDuckGoUrl(rawHref: String): String {
        val decodedHref = rawHref.replace("&amp;", "&")
        val uddgMarker = "uddg="
        val idx = decodedHref.indexOf(uddgMarker)
        if (idx != -1) {
            val encodedPart = decodedHref.substring(idx + uddgMarker.length).substringBefore('&')
            return runCatching { URLDecoder.decode(encodedPart, "UTF-8") }.getOrDefault(decodedHref)
        }
        return if (decodedHref.startsWith("//")) "https:$decodedHref" else decodedHref
    }

    private fun cleanHtmlText(raw: String): String {
        return raw
            .replace(Regex("<[^>]+>"), " ")
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&nbsp;", " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }
}
