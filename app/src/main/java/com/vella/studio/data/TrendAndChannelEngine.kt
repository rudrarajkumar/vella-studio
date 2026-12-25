package com.vella.studio.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit

object TrendAndChannelEngine {
    private val http = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(18, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private const val UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

    private val weatherRegex = Regex("""\b(storm|blizzard|hurricane|cyclone|typhoon|flood|flooding|snowstorm|heatwave|monsoon|tornado)\b""", RegexOption.IGNORE_CASE)
    private val spaceRegex = Regex("""\b(eclipse|asteroid|comet|meteor|mars|nasa|isro|spacex|black hole|supermoon|solar flare|rocket launch)\b""", RegexOption.IGNORE_CASE)
    private val quakeOceanRegex = Regex("""\b(earthquake|volcano|tsunami|eruption|ocean|shark|whale|titanic)\b""", RegexOption.IGNORE_CASE)
    private val wealthRegex = Regex("""\b(gold price|gold rate|billionaire|trillionaire|bitcoin|recession|bank crash)\b""", RegexOption.IGNORE_CASE)
    private val schoolSwapRegex = Regex("""\b(board exam|cbse|jee|neet|school holiday|japan travel|south korea|tokyo|seoul|shinkansen)\b""", RegexOption.IGNORE_CASE)
    private val techPowerRegex = Regex("""\b(blackout|power outage|internet outage|cyberattack|humanoid robot|chatgpt|gemini|openai)\b""", RegexOption.IGNORE_CASE)

    suspend fun fetchCloudTrends(repo: String): List<TrendSignal> = withContext(Dispatchers.IO) {
        if (repo.isBlank() || "/" !in repo) return@withContext emptyList()
        val body = getUrl("https://raw.githubusercontent.com/$repo/main/cloud/data/daily_trends.json")
            ?: return@withContext emptyList()
        VellaStore.parseTrendsJson(body)
    }

    suspend fun scanUpcomingTrendsLive(): List<TrendSignal> = withContext(Dispatchers.IO) {
        val out = mutableListOf<TrendSignal>()
        out += buildCalendarLookaheadSignals()

        val rssUrls = listOf(
            "US" to "https://trends.google.com/trending/rss?geo=US",
            "IN" to "https://trends.google.com/trending/rss?geo=IN"
        )
        for ((geo, url) in rssUrls) {
            val xml = getUrl(url) ?: continue
            val items = Regex("""<item>(.*?)</item>""", setOf(RegexOption.DOT_MATCHES_ALL)).findAll(xml).take(15)
            for (m in items) {
                val block = m.groupValues[1]
                val kw = extractXmlTag(block, "title").trim()
                val traffic = extractXmlTag(block, "ht:approx_traffic").ifBlank { "Rising" }
                if (kw.length !in 3..48) continue
                val converted = convertKeywordToHybridAngle(kw, geo, traffic)
                if (converted != null) out.add(converted)
            }
        }
        out.distinctBy { it.suggestedTitle.lowercase(Locale.US) }.take(16)
    }

    private fun buildCalendarLookaheadSignals(): List<TrendSignal> {
        val cal = Calendar.getInstance()
        val month = cal.get(Calendar.MONTH) + 1
        val nextYear = cal.get(Calendar.YEAR) + 1
        return when (month) {
            12 -> listOf(
                TrendSignal(
                    id = "cal_newyear_clock",
                    keyword = "New Year $nextYear Midnight Freeze",
                    source = "30-Day Calendar Radar",
                    trafficLabel = "Peak: Dec 29 – Jan 3",
                    suggestedTitle = "What If Time Froze Worldwide at 11:59 PM on New Year's Eve?",
                    suggestedThumbText = "23:59:59 FOREVER",
                    suggestedMinutes = 13,
                    formatLabel = "Hybrid Mode 2+1 • Cinema Epic",
                    peakWindow = "Post 3–5 days before Jan 1"
                ),
                TrendSignal(
                    id = "cal_winter_swap",
                    keyword = "Extreme Cold vs Heat Swap",
                    source = "30-Day Calendar Radar",
                    trafficLabel = "Peak: Jan Winter Wave",
                    suggestedTitle = "An Indian Kid and a Siberian Kid SWAP Winter School Days (-50°C vs 20°C)",
                    suggestedThumbText = "-50°C SCHOOL WALK",
                    suggestedMinutes = 10,
                    formatLabel = "Hybrid Mode 2+1 • Two-Worlds Swap",
                    peakWindow = "Peak throughout January"
                ),
                TrendSignal(
                    id = "cal_earth_orbit",
                    keyword = "Earth Perihelion (Closest to Sun • Early Jan)",
                    source = "Astronomy Lookahead",
                    trafficLabel = "Peak: Early January",
                    suggestedTitle = "What If Earth Kept Getting 1% Closer to the Sun Every Morning?",
                    suggestedThumbText = "DAY 20: OCEANS BOIL",
                    suggestedMinutes = 14,
                    formatLabel = "Hybrid Mode 2+1 • Physics Escalation",
                    peakWindow = "Peak Jan 2 – Jan 15"
                )
            )
            1, 2 -> listOf(
                TrendSignal(
                    id = "cal_exam_swap",
                    keyword = "Global Board Exam Season",
                    source = "30-Day Calendar Radar",
                    trafficLabel = "Peak: Feb – Mar",
                    suggestedTitle = "An Indian Student and a Finnish Student SWAP Exam Week (1 Rule: No Quitting)",
                    suggestedThumbText = "0 HOMEWORK VS 14 HRS",
                    suggestedMinutes = 10,
                    formatLabel = "Hybrid Mode 2+1 • Two-Worlds Swap",
                    peakWindow = "Peak Feb – Mar"
                ),
                TrendSignal(
                    id = "cal_gravity_zero",
                    keyword = "Universal Evergreen Escalation",
                    source = "Algorithm Evergreen Wave",
                    trafficLabel = "High All-IQ Demand",
                    suggestedTitle = "What If Every Step You Took Was Twice as Heavy?",
                    suggestedThumbText = "STEP 28: EARTH CRACKS",
                    suggestedMinutes = 14,
                    formatLabel = "Hybrid Mode 2+1 • Physics Escalation",
                    peakWindow = "Evergreen High-CTR"
                )
            )
            else -> listOf(
                TrendSignal(
                    id = "cal_rain_scale",
                    keyword = "Seasonal Extreme Weather Wave",
                    source = "30-Day Calendar Radar",
                    trafficLabel = "Seasonal Spike",
                    suggestedTitle = "What If Every Drop of Rain Weighed as Much as a Car?",
                    suggestedThumbText = "1 RAINDROP = 2 TONS",
                    suggestedMinutes = 13,
                    formatLabel = "Hybrid Mode 2+1 • Physics Escalation",
                    peakWindow = "Next 14 days"
                ),
                TrendSignal(
                    id = "cal_commute_swap",
                    keyword = "Global School & Daily Life Curiosity",
                    source = "30-Day Calendar Radar",
                    trafficLabel = "High Dual-Audience CTR",
                    suggestedTitle = "An Indian Teen and a South Korean Teen SWAP One Full Day (1 Rule)",
                    suggestedThumbText = "MIDNIGHT STUDY ROOM",
                    suggestedMinutes = 10,
                    formatLabel = "Hybrid Mode 2+1 • Two-Worlds Swap",
                    peakWindow = "Evergreen Breakout"
                )
            )
        }
    }

    private fun convertKeywordToHybridAngle(kw: String, geo: String, traffic: String): TrendSignal? {
        val angle: Triple<String, String, Int>? = when {
            weatherRegex.containsMatchIn(kw) ->
                Triple("What If One Single Mega-Storm Never Stopped Growing?", "DAY 10: BURIED", 13)
            spaceRegex.containsMatchIn(kw) ->
                Triple("What If You Sat in One Folding Chair While an Asteroid Approached Earth?", "10 SEC TO IMPACT", 14)
            quakeOceanRegex.containsMatchIn(kw) ->
                Triple("What If Every Ocean Wave Doubled in Height Every Hour?", "WAVE 14: OVER EVEREST", 13)
            wealthRegex.containsMatchIn(kw) ->
                Triple("What If Everything You Touched Turned to Gold—Including the Air?", "1 BREATH = SOLID GOLD", 12)
            schoolSwapRegex.containsMatchIn(kw) ->
                Triple("Two 12-Year-Olds From India & Japan SWAP Lives for 48 Hours (1 Rule)", "FIRST TO QUIT LOSES", 10)
            techPowerRegex.containsMatchIn(kw) ->
                Triple("What If Every Screen and Battery on Earth Died for 7 Days?", "HOUR 48: TOTAL SILENCE", 12)
            else -> null
        }
        val (title, thumb, mins) = angle ?: return null
        return TrendSignal(
            id = "gt_${geo}_${kw.lowercase(Locale.US).hashCode()}",
            keyword = "Trigger: $kw ($geo)",
            source = "Google Trends $geo",
            trafficLabel = traffic,
            suggestedTitle = title,
            suggestedThumbText = thumb,
            suggestedMinutes = mins,
            formatLabel = if (mins <= 11) "Hybrid Mode 2+1 • 1-Rule Swap" else "Hybrid Mode 2+1 • Physics Epic",
            peakWindow = "Live Rising Signal"
        )
    }

    private fun extractXmlTag(block: String, tag: String): String {
        val m = Regex("""<$tag[^>]*>(?:<!\[CDATA\[)?(.*?)(?:\]\]>)?</$tag>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)).find(block)
        return m?.groupValues?.getOrNull(1)
            ?.replace("&amp;", "&")
            ?.replace("&quot;", "\"")
            ?.replace("&#39;", "'")
            ?.replace("&apos;", "'")
            ?.replace("&lt;", "<")
            ?.replace("&gt;", ">")
            ?.trim().orEmpty()
    }

    suspend fun fetchChannelSnapshot(handleOrUrl: String): Result<ChannelSnapshot> = withContext(Dispatchers.IO) {
        runCatching {
            val raw = handleOrUrl.trim()
            require(raw.isNotBlank()) { "Enter your YouTube @handle or channel URL first." }
            val normalized = when {
                raw.startsWith("http://") || raw.startsWith("https://") -> raw
                raw.contains("youtube.com/", ignoreCase = true) -> "https://${raw.removePrefix("//")}"
                raw.startsWith("@") -> "https://www.youtube.com/$raw"
                raw.startsWith("UC") && raw.length >= 20 -> "https://www.youtube.com/channel/$raw"
                else -> "https://www.youtube.com/@${raw.removePrefix("/")}"
            }.trimEnd('/').replace(Regex("/(videos|shorts|about|streams|featured)$", RegexOption.IGNORE_CASE), "")

            val aboutHtml = getUrl("$normalized/about") ?: getUrl(normalized)
                ?: throw IllegalStateException("Could not reach YouTube channel page ($normalized).")
            val videosHtml = getUrl("$normalized/videos") ?: ""

            var name = ""
            var subs = 0L
            var vidCount = 0
            var joined = ""

            extractYtInitialData(aboutHtml)?.let { jsonStr ->
                runCatching {
                    val root = JSONObject(jsonStr)
                    name = root.optJSONObject("metadata")
                        ?.optJSONObject("channelMetadataRenderer")
                        ?.optString("title", "").orEmpty()
                    val aboutVm = findFirstObject(root, "aboutChannelViewModel")
                    if (aboutVm != null) {
                        aboutVm.optString("subscriberCountText", "").takeIf { it.isNotBlank() }?.let { subs = parseCompact(it) }
                        aboutVm.optString("videoCountText", "").takeIf { it.isNotBlank() }?.let { vidCount = parseCompact(it).toInt() }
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
                                listOf(
                                    part.optJSONObject("text")?.optString("content", "").orEmpty(),
                                    part.optString("accessibilityLabel", "")
                                ).forEach { txt ->
                                    val low = txt.lowercase(Locale.US)
                                    if (subs <= 0L && "subscriber" in low) {
                                        Regex("""([0-9]+(?:\.[0-9]+)?\s*[KMB]?)\s+subscriber""", RegexOption.IGNORE_CASE)
                                            .find(txt)?.groupValues?.getOrNull(1)?.let { subs = parseCompact(it) }
                                    }
                                    if (vidCount <= 0 && "video" in low) {
                                        Regex("""([0-9,]+(?:\.[0-9]+)?\s*[KMB]?)\s+video""", RegexOption.IGNORE_CASE)
                                            .find(txt)?.groupValues?.getOrNull(1)?.let { vidCount = parseCompact(it).toInt() }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (subs <= 0L) {
                Regex("""(?:subscriberCountText|accessibilityLabel|content|simpleText)"\s*:\s*"[^"]*?([0-9]+(?:\.[0-9]+)?\s*[KMB]?)\s+subscribers?""", RegexOption.IGNORE_CASE)
                    .find(aboutHtml)?.groupValues?.getOrNull(1)?.let { subs = parseCompact(it) }
            }
            if (joined.isBlank()) {
                Regex("""Joined\s+([A-Z][a-z]{2}\s+\d{1,2},\s+\d{4}|\d{1,2}\s+[A-Z][a-z]{2}\s+\d{4})""")
                    .find(aboutHtml)?.value?.let { joined = it }
            }

            val recent = mutableListOf<ChannelVideoStat>()
            extractYtInitialData(videosHtml)?.let { vJson ->
                runCatching { collectChannelVideos(JSONObject(vJson), recent) }
            }

            ChannelSnapshot(
                channelName = name.ifBlank { normalized.substringAfterLast("/") },
                handleOrUrl = normalized,
                subscribers = subs,
                videoCount = if (vidCount > 0) vidCount else recent.size,
                joinedDate = joined.replace("Joined", "", ignoreCase = true).trim(),
                recentVideos = recent.distinctBy { it.videoId }.take(12),
                lastCheckedMs = System.currentTimeMillis()
            )
        }
    }

    private fun collectChannelVideos(node: Any?, out: MutableList<ChannelVideoStat>) {
        if (out.size >= 15) return
        when (node) {
            is JSONObject -> {
                val vr = node.optJSONObject("videoRenderer") ?: node.optJSONObject("gridVideoRenderer")
                if (vr != null) {
                    val id = vr.optString("videoId", "").trim()
                    val title = readText(vr.optJSONObject("title"))
                    val views = parseCompact(readText(vr.optJSONObject("viewCountText")))
                    val pub = readText(vr.optJSONObject("publishedTimeText"))
                    var dur = parseDur(readText(vr.optJSONObject("lengthText")))
                    if (dur == 0) {
                        val overlays = vr.optJSONArray("thumbnailOverlays")
                        if (overlays != null) {
                            for (i in 0 until overlays.length()) {
                                val t = overlays.optJSONObject(i)
                                    ?.optJSONObject("thumbnailOverlayTimeStatusRenderer")
                                    ?.optJSONObject("text")
                                val parsed = parseDur(readText(t))
                                if (parsed > 0) { dur = parsed; break }
                            }
                        }
                    }
                    if (id.length == 11 && title.isNotBlank()) {
                        out.add(ChannelVideoStat(id, title, views, pub, dur))
                    }
                } else {
                    val it = node.keys()
                    while (it.hasNext()) {
                        val k = it.next()
                        if (k == "thumbnails" || k == "trackingParams") continue
                        collectChannelVideos(node.opt(k), out)
                    }
                }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) {
                    collectChannelVideos(node.opt(i), out)
                }
            }
        }
    }

    private fun findFirstObject(node: Any?, targetKey: String): JSONObject? {
        when (node) {
            is JSONObject -> {
                if (node.has(targetKey)) node.optJSONObject(targetKey)?.let { return it }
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

    private fun readText(obj: JSONObject?): String {
        if (obj == null) return ""
        val simple = obj.optString("simpleText", "").trim()
        if (simple.isNotBlank()) return simple
        val runs = obj.optJSONArray("runs") ?: return ""
        return buildString {
            for (i in 0 until runs.length()) append(runs.optJSONObject(i)?.optString("text", "").orEmpty())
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

    private fun parseCompact(raw: String): Long {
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

    private fun parseDur(raw: String): Int {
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
