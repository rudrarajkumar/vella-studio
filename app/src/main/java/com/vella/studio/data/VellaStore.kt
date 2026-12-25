package com.vella.studio.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

object VellaStore {
    private const val PREF = "vella_studio_prefs_v1"
    private const val KEY_SETTINGS = "settings_json"
    private const val KEY_OUTLIERS = "outliers_json"
    private const val KEY_PROJECTS = "projects_json"

    fun loadSettings(context: Context, defaultRepo: String): StudioSettings {
        val raw = context.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString(KEY_SETTINGS, null)
            ?: return StudioSettings(githubRepo = defaultRepo)
        return runCatching {
            val o = JSONObject(raw)
            StudioSettings(
                githubRepo = o.optString("githubRepo", defaultRepo).ifBlank { defaultRepo },
                githubToken = o.optString("githubToken", ""),
                defaultVoice = o.optString("defaultVoice", "bm_george"),
                renderBackend = o.optString("renderBackend", "github_parallel")
            )
        }.getOrDefault(StudioSettings(githubRepo = defaultRepo))
    }

    fun saveSettings(context: Context, s: StudioSettings) {
        val o = JSONObject()
            .put("githubRepo", s.githubRepo.trim())
            .put("githubToken", s.githubToken.trim())
            .put("defaultVoice", s.defaultVoice)
            .put("renderBackend", s.renderBackend)
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
            .edit().putString(KEY_SETTINGS, o.toString()).apply()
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
            ).takeIf { it.title.isNotBlank() }
        }
    }.getOrDefault(emptyList())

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
                        pauseAfterMs = s.optInt("pauseAfterMs", 350)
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
                    audioEngineUsed = o.optString("audioEngineUsed", "")
                )
            }
        }.getOrDefault(emptyList())
    }
}
