package com.vella.studio.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

object YouTubeOutlierScout {
    private val http = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(18, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private const val UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

    val nicheQueries: Map<String, List<String>> = linkedMapOf(
        "Physics Escalation" to listOf(
            "what if every twice as strong 3d animation",
            "what if you kept speeding up couldnt stop 3d",
            "what if you dropped mount everest from space"
        ),
        "Cosmic & Dimensions" to listOf(
            "what if you were a fifth dimensional being",
            "what if you absorbed 1 percent of the sun",
            "what if you fell into a black hole 3d simulation"
        ),
        "Meme & Hero Battles" to listOf(
            "what if coughing baby fought hydrogen bomb 3d",
            "what if nobody could say no to you animation",
            "what if you had 1 hp in real life 3d"
        ),
        "Survival What-If" to listOf(
            "what if all humans disappeared 3d animation",
            "what if gravity stopped for 5 seconds 3d",
            "what if earth stopped spinning for 1 second"
        )
    )

    suspend fun fetchCloudDailyOutliers(repo: String): List<OutlierTopic> = withContext(Dispatchers.IO) {
        if (repo.isBlank() || "/" !in repo) return@withContext emptyList()
        val url = "https://raw.githubusercontent.com/$repo/main/cloud/data/daily_outliers.json"
        val body = getUrl(url) ?: return@withContext emptyList()
        VellaStore.parseOutliersJson(body)
    }

    suspend fun scanLiveOutliers(niche: String): List<OutlierTopic> = withContext(Dispatchers.IO) {
        val queries = nicheQueries[niche] ?: nicheQueries.values.first()
        val rawItems = coroutineScope {
            queries.map { q -> async { searchYouTubePublic(q, niche) } }.awaitAll().flatten()
        }
            .distinctBy { it.videoId }
            .filter { it.durationSec in 300..2400 && it.views >= 10_000L }
            .sortedByDescending { it.views }
            .take(14)

        val enriched = coroutineScope {
            rawItems.map { item ->
                async {
                    val subs = fetchChannelSubscribers(item.channelUrl)
                    val denom = subs.coerceAtLeast(1_500L).toDouble()
                    val ratio = item.views.toDouble() / denom
                    item.copy(
                        subscribers = subs,
                        outlierScore = Math.round(ratio * 10.0) / 10.0
                    )
                }
            }.awaitAll()
        }
        enriched.sortedWith(
            compareByDescending<OutlierTopic> { it.outlierScore }
                .thenByDescending { it.views }
        )
    }

    private fun searchYouTubePublic(query: String, niche: String): List<OutlierTopic> {
        val enc = URLEncoder.encode(query, "UTF-8")
        // sp=EgIYAw%3D%3D targets 4-20 minute videos (the 10-20m long-form sweet spot); fall back to unfiltered if sparse
        val primary = parseSearchHtml(getUrl("https://www.youtube.com/results?search_query=$enc&sp=EgIYAw%3D%3D"), niche)
        if (primary.size >= 3) return primary
        val broad = parseSearchHtml(getUrl("https://www.youtube.com/results?search_query=$enc"), niche)
        return (primary + broad).distinctBy { it.videoId }
    }

    private fun parseSearchHtml(html: String?, niche: String): List<OutlierTopic> {
        if (html.isNullOrBlank()) return emptyList()
        val jsonStr = extractYtInitialData(html) ?: return emptyList()
        val out = mutableListOf<OutlierTopic>()
        runCatching {
            val root = JSONObject(jsonStr)
            collectVideoRenderers(root, out, niche)
        }
        return out
    }

    private fun collectVideoRenderers(node: Any?, out: MutableList<OutlierTopic>, niche: String) {
        when (node) {
            is JSONObject -> {
                if (node.has("videoRenderer")) {
                    val vr = node.optJSONObject("videoRenderer")
                    if (vr != null) parseVideoRenderer(vr, niche)?.let { out.add(it) }
                } else {
                    val it = node.keys()
                    while (it.hasNext()) {
                        val k = it.next()
                        if (k == "thumbnails" || k == "trackingParams") continue
                        collectVideoRenderers(node.opt(k), out, niche)
                    }
                }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) {
                    collectVideoRenderers(node.opt(i), out, niche)
                }
            }
        }
    }

    private fun parseVideoRenderer(vr: JSONObject, niche: String): OutlierTopic? {
        val id = vr.optString("videoId", "").trim()
        if (id.length != 11) return null
        val title = readText(vr.optJSONObject("title"))
        if (title.isBlank()) return null
        val viewsText = readText(vr.optJSONObject("viewCountText"))
        val views = parseCompactNumber(viewsText)
        val durText = readText(vr.optJSONObject("lengthText"))
        val durSec = parseDurationSeconds(durText)
        val pubText = readText(vr.optJSONObject("publishedTimeText"))

        val ownerRuns = vr.optJSONObject("ownerText")?.optJSONArray("runs")
        val ownerObj = ownerRuns?.optJSONObject(0)
        val channelName = ownerObj?.optString("text", "")?.trim().orEmpty()
        val chanPath = ownerObj?.optJSONObject("navigationEndpoint")
            ?.optJSONObject("browseEndpoint")
            ?.optString("canonicalBaseUrl", "")
            ?.ifBlank {
                ownerObj.optJSONObject("navigationEndpoint")
                    ?.optJSONObject("commandMetadata")
                    ?.optJSONObject("webCommandMetadata")
                    ?.optString("url", "")
            }.orEmpty()
        val channelUrl = if (chanPath.startsWith("/")) "https://www.youtube.com$chanPath" else chanPath

        return OutlierTopic(
            videoId = id,
            title = title,
            channelName = channelName.ifBlank { "Unknown" },
            channelUrl = channelUrl,
            views = views,
            subscribers = 0L,
            durationSec = durSec,
            publishedLabel = pubText,
            outlierScore = 0.0,
            niche = niche
        )
    }

    private fun fetchChannelSubscribers(channelUrl: String): Long {
        if (channelUrl.isBlank()) return 0L
        val html = getUrl(channelUrl) ?: return 0L
        val strict = Regex("""(?:content|simpleText)"\s*:\s*"([0-9]+(?:\.[0-9]+)?\s*[KMB]?)\s+subscribers?""", RegexOption.IGNORE_CASE).find(html)
        if (strict != null) return parseCompactNumber(strict.groupValues[1])
        val loose = Regex("""([0-9]+(?:\.[0-9]+)?\s*[KMB]?)\s+subscribers?""", RegexOption.IGNORE_CASE).find(html)
        return loose?.groupValues?.getOrNull(1)?.let { parseCompactNumber(it) } ?: 0L
    }

    private fun readText(obj: JSONObject?): String {
        if (obj == null) return ""
        val simple = obj.optString("simpleText", "").trim()
        if (simple.isNotBlank()) return simple
        val runs = obj.optJSONArray("runs") ?: return ""
        return buildString {
            for (i in 0 until runs.length()) {
                append(runs.optJSONObject(i)?.optString("text", "").orEmpty())
            }
        }.trim()
    }

    private fun extractYtInitialData(html: String): String? {
        val marker = "var ytInitialData = "
        val start = html.indexOf(marker)
        if (start < 0) return null
        val jsonStart = html.indexOf('{', start + marker.length)
        if (jsonStart < 0) return null
        var depth = 0
        var inStr = false
        var esc = false
        for (i in jsonStart until html.length) {
            val c = html[i]
            if (inStr) {
                if (esc) esc = false
                else if (c == '\\') esc = true
                else if (c == '"') inStr = false
            } else {
                when (c) {
                    '"' -> inStr = true
                    '{' -> depth++
                    '}' -> {
                        depth--
                        if (depth == 0) return html.substring(jsonStart, i + 1)
                    }
                }
            }
        }
        return null
    }

    private fun parseCompactNumber(raw: String): Long {
        val clean = raw.uppercase().replace(",", "").replace("VIEWS", "").trim()
        val m = Regex("""([0-9]+(?:\.[0-9]+)?)\s*([KMB])?""").find(clean) ?: return 0L
        val num = m.groupValues[1].toDoubleOrNull() ?: return 0L
        val mult = when (m.groupValues[2]) {
            "K" -> 1_000.0
            "M" -> 1_000_000.0
            "B" -> 1_000_000_000.0
            else -> 1.0
        }
        return (num * mult).toLong()
    }

    private fun parseDurationSeconds(raw: String): Int {
        val parts = raw.trim().split(":").mapNotNull { it.toIntOrNull() }
        return when (parts.size) {
            2 -> parts[0] * 60 + parts[1]
            3 -> parts[0] * 3600 + parts[1] * 60 + parts[2]
            else -> 0
        }
    }

    private fun getUrl(url: String): String? = runCatching {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", UA)
            .header("Accept-Language", "en-US,en;q=0.9")
            .header("Cookie", "CONSENT=YES+cb; SOCS=CAI")
            .build()
        http.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) null else resp.body?.string()
        }
    }.getOrNull()
}
