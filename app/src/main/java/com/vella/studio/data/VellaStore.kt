package com.vella.studio.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

object VellaStore {
    private const val PREF = "vella_studio_prefs_v1"
    private const val KEY_SETTINGS = "settings_json"
    private const val KEY_OUTLIERS = "outliers_json"
    private const val KEY_TRENDS = "trends_json"
    private const val KEY_CHANNEL = "channel_snapshot_json"
    private const val KEY_PROJECTS = "projects_json"

    fun loadSettings(context: Context, defaultRepo: String): StudioSettings {
        val raw = context.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString(KEY_SETTINGS, null)
            ?: return StudioSettings(githubRepo = defaultRepo)
        return parseSettingsJson(raw, defaultRepo)
    }

    fun parseSettingsJson(raw: String, defaultRepo: String): StudioSettings = runCatching {
        val o = JSONObject(raw)
        StudioSettings(
            githubRepo = o.optString("githubRepo", defaultRepo).ifBlank { defaultRepo },
            githubToken = o.optString("githubToken", "").trim(),
            geminiApiKey = o.optString("geminiApiKey", "").trim(),
            defaultVoice = o.optString("defaultVoice", "bm_george"),
            renderBackend = o.optString("renderBackend", "kaggle_dual_t4"),
            visualMode = o.optString("visualMode", "hybrid_m2_m1"),
            channelBrandName = o.optString("channelBrandName", "Rulorium").ifBlank { "Rulorium" },
            channelHandleOrUrl = o.optString("channelHandleOrUrl", "").trim()
        )
    }.getOrDefault(StudioSettings(githubRepo = defaultRepo))

    fun exportSettingsJson(s: StudioSettings): String = JSONObject()
        .put("githubRepo", s.githubRepo.trim())
        .put("githubToken", s.githubToken.trim())
        .put("geminiApiKey", s.geminiApiKey.trim())
        .put("defaultVoice", s.defaultVoice)
        .put("renderBackend", s.renderBackend)
        .put("visualMode", s.visualMode)
        .put("channelBrandName", s.channelBrandName.trim().ifBlank { "Rulorium" })
        .put("channelHandleOrUrl", s.channelHandleOrUrl.trim())
        .toString(2)

    fun saveSettings(context: Context, s: StudioSettings) {
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
            .edit().putString(KEY_SETTINGS, exportSettingsJson(s)).apply()
    }

    fun saveOutliers(context: Context, list: List<OutlierTopic>) {
        val arr = JSONArray()
        list.forEach { t ->
            arr.put(
                JSONObject()
                    .put("videoId", t.videoId)
                    .put("title", t.title)
                    .put("channelName", t.channelName)
                    .put("channelUrl", t.channelUrl)
                    .put("views", t.views)
                    .put("subscribers", t.subscribers)
                    .put("durationSec", t.durationSec)
                    .put("publishedLabel", t.publishedLabel)
                    .put("outlierScore", t.outlierScore)
                    .put("niche", t.niche)
                    .put("videoCount", t.videoCount)
                    .put("joinedDate", t.joinedDate)
                    .put("channelAgeDays", t.channelAgeDays)
                    .put("isNewChannel", t.isNewChannel)
                    .put("allIqScore", t.allIqScore)
            )
        }
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
            .edit().putString(KEY_OUTLIERS, arr.toString()).apply()
    }

    fun loadOutliers(context: Context): List<OutlierTopic> {
        val raw = context.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString(KEY_OUTLIERS, null)
            ?: return emptyList()
        return parseOutliersJson(raw)
    }

    fun parseOutliersJson(raw: String): List<OutlierTopic> = runCatching {
        val trimmed = raw.trim()
        val arr = if (trimmed.startsWith("[")) JSONArray(trimmed)
        else JSONObject(trimmed).optJSONArray("outliers") ?: JSONArray()
        (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val subs = o.optLong("subscribers", 0L)
            if (subs <= 0L) return@mapNotNull null
            OutlierTopic(
                videoId = o.optString("videoId", ""),
                title = o.optString("title", ""),
                channelName = o.optString("channelName", ""),
                channelUrl = o.optString("channelUrl", ""),
                views = o.optLong("views", 0L),
                subscribers = subs,
                durationSec = o.optInt("durationSec", 0),
                publishedLabel = o.optString("publishedLabel", ""),
                outlierScore = o.optDouble("outlierScore", 0.0),
                niche = o.optString("niche", "Physics Escalation"),
                videoCount = o.optInt("videoCount", 0),
                joinedDate = o.optString("joinedDate", ""),
                channelAgeDays = o.optInt("channelAgeDays", -1),
                isNewChannel = o.optBoolean("isNewChannel", false),
                allIqScore = o.optInt("allIqScore", 0)
            ).takeIf { YouTubeOutlierScout.isVerifiedBreakout(it, 120_000L) }
        }
    }.getOrDefault(emptyList())

    fun saveTrends(context: Context, list: List<TrendSignal>) {
        val arr = JSONArray()
        list.forEach { t ->
            arr.put(
                JSONObject()
                    .put("id", t.id)
                    .put("keyword", t.keyword)
                    .put("source", t.source)
                    .put("trafficLabel", t.trafficLabel)
                    .put("suggestedTitle", t.suggestedTitle)
                    .put("suggestedThumbText", t.suggestedThumbText)
                    .put("suggestedMinutes", t.suggestedMinutes)
                    .put("formatLabel", t.formatLabel)
                    .put("peakWindow", t.peakWindow)
            )
        }
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
            .edit().putString(KEY_TRENDS, arr.toString()).apply()
    }

    fun loadTrends(context: Context): List<TrendSignal> {
        val raw = context.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString(KEY_TRENDS, null)
            ?: return emptyList()
        return parseTrendsJson(raw)
    }

    fun parseTrendsJson(raw: String): List<TrendSignal> = runCatching {
        val trimmed = raw.trim()
        val arr = if (trimmed.startsWith("[")) JSONArray(trimmed)
        else JSONObject(trimmed).optJSONArray("trends") ?: JSONArray()
        (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val title = o.optString("suggestedTitle", "").trim()
            if (title.isBlank()) return@mapNotNull null
            TrendSignal(
                id = o.optString("id", "tr_$i"),
                keyword = o.optString("keyword", ""),
                source = o.optString("source", "Trend Signal"),
                trafficLabel = o.optString("trafficLabel", "Rising"),
                suggestedTitle = title,
                suggestedThumbText = o.optString("suggestedThumbText", ""),
                suggestedMinutes = o.optInt("suggestedMinutes", 11),
                formatLabel = o.optString("formatLabel", "Hybrid Mode 2+1"),
                peakWindow = o.optString("peakWindow", "Next 7-14 days")
            )
        }
    }.getOrDefault(emptyList())

    fun saveChannelSnapshot(context: Context, snap: ChannelSnapshot) {
        val vids = JSONArray()
        snap.recentVideos.take(15).forEach { v ->
            vids.put(
                JSONObject()
                    .put("videoId", v.videoId)
                    .put("title", v.title)
                    .put("views", v.views)
                    .put("publishedLabel", v.publishedLabel)
                    .put("durationSec", v.durationSec)
            )
        }
        val o = JSONObject()
            .put("channelName", snap.channelName)
            .put("handleOrUrl", snap.handleOrUrl)
            .put("subscribers", snap.subscribers)
            .put("videoCount", snap.videoCount)
            .put("joinedDate", snap.joinedDate)
            .put("recentVideos", vids)
            .put("lastCheckedMs", snap.lastCheckedMs)
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
            .edit().putString(KEY_CHANNEL, o.toString()).apply()
    }

    fun loadChannelSnapshot(context: Context): ChannelSnapshot? {
        val raw = context.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString(KEY_CHANNEL, null)
            ?: return null
        return runCatching {
            val o = JSONObject(raw)
            val vArr = o.optJSONArray("recentVideos") ?: JSONArray()
            val vids = (0 until vArr.length()).mapNotNull { i ->
                val v = vArr.optJSONObject(i) ?: return@mapNotNull null
                ChannelVideoStat(
                    videoId = v.optString("videoId", ""),
                    title = v.optString("title", ""),
                    views = v.optLong("views", 0L),
                    publishedLabel = v.optString("publishedLabel", ""),
                    durationSec = v.optInt("durationSec", 0)
                ).takeIf { it.title.isNotBlank() }
            }
            ChannelSnapshot(
                channelName = o.optString("channelName", ""),
                handleOrUrl = o.optString("handleOrUrl", ""),
                subscribers = o.optLong("subscribers", 0L),
                videoCount = o.optInt("videoCount", 0),
                joinedDate = o.optString("joinedDate", ""),
                recentVideos = vids,
                lastCheckedMs = o.optLong("lastCheckedMs", 0L)
            )
        }.getOrNull()
    }

    fun saveProjects(context: Context, projects: List<VellaProject>) {
        val arr = JSONArray()
        projects.take(30).forEach { p ->
            val scenesArr = JSONArray()
            p.scenes.forEach { s ->
                scenesArr.put(
                    JSONObject()
                        .put("sceneNumber", s.sceneNumber)
                        .put("chapter", s.chapter)
                        .put("escalationLevel", s.escalationLevel)
                        .put("narration", s.narration)
                        .put("visualSummary", s.visualSummary)
                        .put("cameraMove", s.cameraMove)
                        .put("sfxCue", s.sfxCue)
                        .put("assetsNeeded", JSONArray(s.assetsNeeded))
                        .put("pauseAfterMs", s.pauseAfterMs)
                        .put("speaker", s.speaker)
                        .put("hudCounter", s.hudCounter)
                        .put("thoughtBubble", s.thoughtBubble)
                        .put("popCaption", s.popCaption)
                )
            }
            val timingArr = JSONArray()
            p.audioTimeline.forEach { t ->
                timingArr.put(
                    JSONObject()
                        .put("sceneNumber", t.sceneNumber)
                        .put("startMs", t.startMs)
                        .put("endMs", t.endMs)
                        .put("durationMs", t.durationMs)
                )
            }
            arr.put(
                JSONObject()
                    .put("id", p.id)
                    .put("createdAtMs", p.createdAtMs)
                    .put("niche", p.niche)
                    .put("sourceOutlierTitle", p.sourceOutlierTitle)
                    .put("title", p.title)
                    .put("thumbnailText", p.thumbnailText)
                    .put("thumbnailConcept", p.thumbnailConcept)
                    .put("hooks", JSONArray(p.hooks))
                    .put("selectedHookIndex", p.selectedHookIndex)
                    .put("scenes", scenesArr)
                    .put("voiceId", p.voiceId)
                    .put("voiceSpeed", p.voiceSpeed.toDouble())
                    .put("rawScriptJson", p.rawScriptJson)
                    .put("audioTimeline", timingArr)
                    .put("audioDownloadUrl", p.audioDownloadUrl)
                    .put("audioEngineUsed", p.audioEngineUsed)
                    .put("visualMode", p.visualMode)
                    .put("targetMinutes", p.targetMinutes)
                    .put("mascotAnchor", p.mascotAnchor)
                    .put("commentWarPrompt", p.commentWarPrompt)
                    .put("sources", JSONArray(p.sources))
                    .put("hookSummary", p.hookSummary)
                    .put("sceneBlueprintJson", p.sceneBlueprintJson)
                    .put("directScriptPy", p.directScriptPy)
                    .put("assetsManifestJson", p.assetsManifestJson)
                    .put("sketchfabCredits", JSONArray(p.sketchfabCredits))
                    .put("qaSheetUrl", p.qaSheetUrl)
                    .put("videoDownloadUrl", p.videoDownloadUrl)
                    .put("thumbnailPreviewUrl", p.thumbnailPreviewUrl)
                    .put("renderSummary", p.renderSummary)
                    .put("renderSyncedAtMs", p.renderSyncedAtMs)
            )
        }
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
            .edit().putString(KEY_PROJECTS, arr.toString()).apply()
    }

    fun loadProjects(context: Context): List<VellaProject> {
        val raw = context.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString(KEY_PROJECTS, null)
            ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val hooksArr = o.optJSONArray("hooks") ?: JSONArray()
                val hooks = (0 until hooksArr.length()).map { hooksArr.optString(it) }.filter { it.isNotBlank() }
                val srcArr = o.optJSONArray("sources") ?: JSONArray()
                val sources = (0 until srcArr.length()).map { srcArr.optString(it) }.filter { it.isNotBlank() }
                val sfArr = o.optJSONArray("sketchfabCredits") ?: JSONArray()
                val sfCredits = (0 until sfArr.length()).map { sfArr.optString(it) }.filter { it.isNotBlank() }
                val sArr = o.optJSONArray("scenes") ?: JSONArray()
                val scenes = (0 until sArr.length()).mapNotNull { j ->
                    val s = sArr.optJSONObject(j) ?: return@mapNotNull null
                    val aArr = s.optJSONArray("assetsNeeded") ?: JSONArray()
                    ScriptScene(
                        sceneNumber = s.optInt("sceneNumber", j + 1),
                        chapter = s.optString("chapter", ""),
                        escalationLevel = s.optString("escalationLevel", ""),
                        narration = s.optString("narration", ""),
                        visualSummary = s.optString("visualSummary", ""),
                        cameraMove = s.optString("cameraMove", ""),
                        sfxCue = s.optString("sfxCue", ""),
                        assetsNeeded = (0 until aArr.length()).map { aArr.optString(it) }.filter { it.isNotBlank() },
                        pauseAfterMs = s.optInt("pauseAfterMs", 350),
                        speaker = s.optString("speaker", "narrator"),
                        hudCounter = s.optString("hudCounter", ""),
                        thoughtBubble = s.optString("thoughtBubble", ""),
                        popCaption = s.optString("popCaption", "")
                    )
                }
                val tArr = o.optJSONArray("audioTimeline") ?: JSONArray()
                val timings = (0 until tArr.length()).mapNotNull { j ->
                    val t = tArr.optJSONObject(j) ?: return@mapNotNull null
                    SceneAudioTiming(
                        sceneNumber = t.optInt("sceneNumber", j + 1),
                        startMs = t.optLong("startMs", 0L),
                        endMs = t.optLong("endMs", 0L),
                        durationMs = t.optLong("durationMs", 0L)
                    )
                }
                VellaProject(
                    id = o.optString("id"),
                    createdAtMs = o.optLong("createdAtMs"),
                    niche = o.optString("niche"),
                    sourceOutlierTitle = o.optString("sourceOutlierTitle"),
                    title = o.optString("title"),
                    thumbnailText = o.optString("thumbnailText"),
                    thumbnailConcept = o.optString("thumbnailConcept"),
                    hooks = hooks,
                    selectedHookIndex = o.optInt("selectedHookIndex", 0),
                    scenes = scenes,
                    voiceId = o.optString("voiceId", "bm_george"),
                    voiceSpeed = o.optDouble("voiceSpeed", 1.0).toFloat(),
                    rawScriptJson = o.optString("rawScriptJson", ""),
                    audioTimeline = timings,
                    audioDownloadUrl = o.optString("audioDownloadUrl", ""),
                    audioEngineUsed = o.optString("audioEngineUsed", ""),
                    visualMode = o.optString("visualMode", "hybrid_m2_m1"),
                    targetMinutes = o.optInt("targetMinutes", 12),
                    mascotAnchor = o.optString("mascotAnchor", ""),
                    commentWarPrompt = o.optString("commentWarPrompt", ""),
                    sources = sources,
                    hookSummary = o.optString("hookSummary", ""),
                    sceneBlueprintJson = o.optString("sceneBlueprintJson", ""),
                    directScriptPy = o.optString("directScriptPy", ""),
                    assetsManifestJson = o.optString("assetsManifestJson", ""),
                    sketchfabCredits = sfCredits,
                    qaSheetUrl = o.optString("qaSheetUrl", ""),
                    videoDownloadUrl = o.optString("videoDownloadUrl", ""),
                    thumbnailPreviewUrl = o.optString("thumbnailPreviewUrl", ""),
                    renderSummary = o.optString("renderSummary", ""),
                    renderSyncedAtMs = o.optLong("renderSyncedAtMs", 0L)
                )
            }
        }.getOrDefault(emptyList())
    }
}
