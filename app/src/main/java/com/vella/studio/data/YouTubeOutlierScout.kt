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
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.concurrent.TimeUnit

object YouTubeOutlierScout {
    private val http = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(18, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private const val UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

    private data class ChannelStats(
        val subscribers: Long = 0L,
        val videoCount: Int = 0,
        val joinedDate: String = "",
        val channelAgeDays: Int = -1
    )

    val nicheQueries: Map<String, List<String>> = linkedMapOf(
        "Physics Escalation" to listOf(
            "what if every twice as 3d",
            "what if you kept speeding up 3d",
            "what if every step punch jump twice",
            "what if you dropped from space 3d simulation"
        ),
        "Cosmic & Dimensions" to listOf(
            "what if you were dimensional being 3d",
            "what if you absorbed percent of the sun 3d",
            "what if you shrunk every second 3d",
            "what if gravity pulled sideways 3d"
        ),
        "Rule-Breaking Powers" to listOf(
            "what if nobody could say no to you",
            "what if everything you touched 3d",
            "what if you had 1 hp in real life",
            "what if one second lasted twice as long"
        ),
        "Impossible Scale" to listOf(
            "what if one ant grew twice as big",
            "what if every raindrop weighed",
            "what if you never stopped growing 3d",
            "what if you threw a coin never slowed down"
        )
    )

    private val blockedChannelTerms = listOf(
        "peekaboo", "binocs", "infographics", "kurzgesagt", "bright side",
        "ridddle", "watchmojo", "mrbeast", "cocomelon", "pinkfong", "t-series",
        "ted-ed", "veritasium", "vsauce", "reallifelore", "be amazed",
        "brainy dose", "dhar mann", "film theory", "game theory", "kyle hill",
        "meet arnold", "zack d", "corridor crew", "minutephysics", "pbs space"
    )

    private val blockedExactChannels = setOf("what if", "what if show", "in a nutshell", "science insider", "insider")

    private val blockedTitleTerms = listOf(
        "roblox", "minecraft", "fortnite", "gta ", "gameplay", "playthrough",
        "reaction", "reacts to", "official trailer", "teaser trailer", "full movie",
        "kids song", "nursery", "for kids", "dr. binocs", "peekaboo kidz",
        "compilation", "top 100", "podcast", "interview", "live stream", "#shorts"
    )

    private val universalHookTokens = listOf(
        "what if", "every", "twice", "double", "1%", "never", "without", "always",
        "step", "jump", "punch", "sneeze", "blink", "drop", "rain", "coin", "ant",
        "gold", "gravity", "speed", "light", "earth", "sun", "moon", "ocean",
        "second", "minute", "hour", "shrink", "grow", "heavy", "dimension",
        "black hole", "freeze", "invisible", "say no", "touch", "weight", "fall"
    )

    private val jargonPenalties = listOf(
        "lecture", "explained in detail", "quantum mechanics course", "thermodynamics",
        "documentary full", "episode ", "ep.", "part 1", "part 2", "chapter "
    )

    suspend fun fetchCloudDailyOutliers(repo: String): List<OutlierTopic> = withContext(Dispatchers.IO) {
        if (repo.isBlank() || "/" !in repo) return@withContext emptyList()
        val url = "https://raw.githubusercontent.com/$repo/main/cloud/data/daily_outliers.json"
        val body = getUrl(url) ?: return@withContext emptyList()
        VellaStore.parseOutliersJson(body)
    }

    suspend fun scanLiveOutliers(
        niche: String,
        strictNewSmallOnly: Boolean = true
    ): List<OutlierTopic> = withContext(Dispatchers.IO) {
        val queries = nicheQueries[niche] ?: nicheQueries.values.first()
        val rawItems = coroutineScope {
            queries.map { q -> async { searchYouTubePublic(q, niche) } }.awaitAll().flatten()
        }
            .distinctBy { it.videoId }
            .filter { item ->
                item.durationSec in 300..2100 &&
                    item.views >= 15_000L &&
                    !isBlockedChannelOrTitle(item.channelName, item.title)
            }
            .sortedByDescending { it.views }
            .take(22)

        val enriched = coroutineScope {
            rawItems.map { item ->
                async {
                    val stats = fetchChannelStats(item.channelUrl)
                    // NEVER fake subscribers: drop if subscriber count could not be verified
                    if (stats.subscribers <= 0L) return@async null

                    val maxSubs = if (strictNewSmallOnly) 60_000L else 120_000L
                    val maxVideos = if (strictNewSmallOnly) 80 else 180
                    if (stats.subscribers > maxSubs) return@async null
                    if (stats.videoCount > maxVideos) return@async null

                    val ratio = Math.round((item.views.toDouble() / stats.subscribers.toDouble()) * 10.0) / 10.0
                    if (ratio < 2.5) return@async null

                    val isNew = (stats.channelAgeDays in 0..365) || (stats.videoCount in 1..25)
                    if (strictNewSmallOnly && !isNew && stats.subscribers > 25_000L && ratio < 6.0) {
                        return@async null
                    }

                    val iq = computeAllIqScore(item.title, item.durationSec)
                    item.copy(
                        subscribers = stats.subscribers,
                        videoCount = stats.videoCount,
                        joinedDate = stats.joinedDate,
                        channelAgeDays = stats.channelAgeDays,
                        isNewChannel = isNew,
                        outlierScore = ratio,
                        allIqScore = iq
                    )
                }
            }.awaitAll().filterNotNull()
        }

        enriched.sortedByDescending { compositeBreakoutRank(it) }
    }

    fun compositeBreakoutRank(t: OutlierTopic): Double {
        val ratioScore = t.outlierScore.coerceAtMost(200.0) * 1.4
        val ageBonus = when {
            t.channelAgeDays in 0..120 -> 55.0
            t.channelAgeDays in 121..365 -> 35.0
            t.channelAgeDays in 366..730 -> 12.0
            else -> 0.0
        }
        val lowVidBonus = when {
            t.videoCount in 1..15 -> 35.0
            t.videoCount in 16..35 -> 18.0
            else -> 0.0
        }
        val tinySubBonus = when {
            t.subscribers in 1..10_000L -> 30.0
            t.subscribers in 10_001..30_000L -> 18.0
            else -> 0.0
        }
        return ratioScore + ageBonus + lowVidBonus + tinySubBonus + (t.allIqScore * 0.6)
    }

    private fun isBlockedChannelOrTitle(channel: String, title: String): Boolean {
        val cLow = channel.lowercase(Locale.US).trim()
        val tLow = title.lowercase(Locale.US).trim()
        if (cLow in blockedExactChannels) return true
        if (blockedChannelTerms.any { it in cLow }) return true
        if (blockedTitleTerms.any { it in tLow }) return true
        return false
    }

    private fun computeAllIqScore(title: String, durationSec: Int): Int {
        val low = title.lowercase(Locale.US)
        var score = 45
        if (low.startsWith("what if")) score += 20
        val hits = universalHookTokens.count { it in low }
        score += (hits * 7).coerceAtMost(28)
        if (Regex("""\b\d+(?:%|x| mph| tons| years| seconds| minutes| hours)?\b""", RegexOption.IGNORE_CASE).containsMatchIn(low)) {
            score += 8
        }
        if (durationSec in 540..1320) score += 8
        if (title.length in 24..68) score += 6
        if (jargonPenalties.any { it in low }) score -= 22
        return score.coerceIn(10, 99)
    }

    private fun searchYouTubePublic(query: String, niche: String): List<OutlierTopic> {
        val enc = URLEncoder.encode(query, "UTF-8")
        val primary = parseSearchHtml(getUrl("https://www.youtube.com/results?search_query=$enc&sp=EgIYAw%3D%3D"), niche)
        if (primary.size >= 4) return primary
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

    private fun fetchChannelStats(channelUrl: String): ChannelStats {
        if (channelUrl.isBlank()) return ChannelStats()
        val base = channelUrl.trimEnd('/')
        val aboutHtml = getUrl("$base/about") ?: getUrl(base) ?: return ChannelStats()

        var subs = 0L
        var vids = 0
        var joined = ""

        val jsonStr = extractYtInitialData(aboutHtml)
        if (!jsonStr.isNullOrBlank()) {
            runCatching {
                val root = JSONObject(jsonStr)
                val aboutVm = findFirstObject(root, "aboutChannelViewModel")
                if (aboutVm != null) {
                    val subStr = aboutVm.optString("subscriberCountText", "")
                    if (subStr.isNotBlank()) subs = parseCompactNumber(subStr)
                    val vidStr = aboutVm.optString("videoCountText", "")
                    if (vidStr.isNotBlank()) vids = parseCompactNumber(vidStr).toInt()
                    val jObj = aboutVm.optJSONObject("joinedDateText")
                    joined = jObj?.optString("content", "")?.ifBlank { readText(jObj) }
                        ?: aboutVm.optString("joinedDateText", "")
                }

                val metaVm = findFirstObject(root, "contentMetadataViewModel")
                val rows = metaVm?.optJSONArray("metadataRows")
                if (rows != null) {
                    for (r in 0 until rows.length()) {
                        val parts = rows.optJSONObject(r)?.optJSONArray("metadataParts") ?: continue
                        for (p in 0 until parts.length()) {
                            val part = parts.optJSONObject(p) ?: continue
                            val candidates = listOf(
                                part.optJSONObject("text")?.optString("content", "").orEmpty(),
                                part.optString("accessibilityLabel", "")
                            )
                            for (txt in candidates) {
                                val low = txt.lowercase(Locale.US)
                                if (subs <= 0L && "subscriber" in low) {
                                    Regex("""([0-9]+(?:\.[0-9]+)?\s*[KMB]?)\s+subscriber""", RegexOption.IGNORE_CASE)
                                        .find(txt)?.groupValues?.getOrNull(1)?.let { subs = parseCompactNumber(it) }
                                }
                                if (vids <= 0 && "video" in low) {
                                    Regex("""([0-9]+(?:\.[0-9]+)?\s*[KMB]?)\s+video""", RegexOption.IGNORE_CASE)
                                        .find(txt)?.groupValues?.getOrNull(1)?.let { vids = parseCompactNumber(it).toInt() }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (subs <= 0L) {
            Regex("""(?:subscriberCountText|accessibilityLabel|content|simpleText)"\s*:\s*"[^"]*?([0-9]+(?:\.[0-9]+)?\s*[KMB]?)\s+subscribers?""", RegexOption.IGNORE_CASE)
                .find(aboutHtml)?.groupValues?.getOrNull(1)?.let { subs = parseCompactNumber(it) }
        }
        if (vids <= 0) {
            Regex("""(?:videoCountText|accessibilityLabel|content|simpleText)"\s*:\s*"[^"]*?([0-9,]+(?:\.[0-9]+)?\s*[KMB]?)\s+videos?""", RegexOption.IGNORE_CASE)
                .find(aboutHtml)?.groupValues?.getOrNull(1)?.let { vids = parseCompactNumber(it).toInt() }
        }
        if (joined.isBlank()) {
            Regex("""Joined\s+([A-Z][a-z]{2}\s+\d{1,2},\s+\d{4}|\d{1,2}\s+[A-Z][a-z]{2}\s+\d{4})""")
                .find(aboutHtml)?.value?.let { joined = it }
        }

        val ageDays = parseChannelAgeDays(joined)
        return ChannelStats(
            subscribers = subs,
            videoCount = vids,
            joinedDate = joined.removePrefix("Joined").trim(),
            channelAgeDays = ageDays
        )
    }

    private fun findFirstObject(node: Any?, targetKey: String): JSONObject? {
        when (node) {
            is JSONObject -> {
                if (node.has(targetKey)) {
                    node.optJSONObject(targetKey)?.let { return it }
                }
                val keys = node.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    if (k == "thumbnails" || k == "trackingParams") continue
                    findFirstObject(node.opt(k), targetKey)?.let { return it }
                }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) {
                    findFirstObject(node.opt(i), targetKey)?.let { return it }
                }
            }
        }
        return null
    }

    private fun parseChannelAgeDays(rawJoined: String): Int {
        val clean = rawJoined.replace("Joined", "", ignoreCase = true).trim()
        if (clean.isBlank()) return -1
        val patterns = listOf("MMM d, yyyy", "d MMM yyyy", "MMMM d, yyyy")
        for (pat in patterns) {
            val d = runCatching { SimpleDateFormat(pat, Locale.US).parse(clean) }.getOrNull()
            if (d != null) {
                val diffMs = System.currentTimeMillis() - d.time
                return (diffMs / 86_400_000L).toInt().coerceAtLeast(0)
            }
        }
        return -1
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
        val clean = raw.uppercase(Locale.US).replace(",", "").replace("VIEWS", "").replace("SUBSCRIBERS", "").replace("VIDEOS", "").trim()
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
