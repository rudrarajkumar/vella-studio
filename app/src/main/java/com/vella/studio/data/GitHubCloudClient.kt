package com.vella.studio.data

import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class AudioSyncResult(
    val timings: List<SceneAudioTiming>,
    val audioUrl: String,
    val engineUsed: String
)

object GitHubCloudClient {
    private val http = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()

    private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()

    suspend fun uploadScriptAndTriggerAudio(
        repo: String,
        token: String,
        project: VellaProject
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            require(repo.contains("/")) { "Set your GitHub repo (owner/vella-studio) in Studio tab." }
            require(token.isNotBlank()) { "Add a GitHub Token in Studio tab to trigger Cloud Audio from your tablet." }

            val scriptJson = PromptBridge.exportProjectScriptJson(
                title = project.title,
                thumbnailText = project.thumbnailText,
                thumbnailConcept = project.thumbnailConcept,
                voiceId = project.voiceId,
                voiceSpeed = project.voiceSpeed,
                visualMode = project.visualMode,
                scenes = project.scenes
            )
            val path = "projects/${project.id}/script.json"
            putRepoFile(repo, token, path, scriptJson, "Add script.json for ${project.id}")

            val dispatchBody = JSONObject()
                .put("ref", "main")
                .put(
                    "inputs",
                    JSONObject()
                        .put("project_id", project.id)
                        .put("voice", project.voiceId)
                        .put("speed", project.voiceSpeed.toString())
                )
            val req = Request.Builder()
                .url("https://api.github.com/repos/$repo/actions/workflows/cloud-audio-pipeline.yml/dispatches")
                .header("Authorization", "Bearer $token")
                .header("Accept", "application/vnd.github+json")
                .post(dispatchBody.toString().toRequestBody(JSON_MEDIA))
                .build()
            http.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw IllegalStateException("Workflow dispatch failed (HTTP ${resp.code}): ${resp.body?.string().orEmpty().take(200)}")
                }
            }
            "Dual-Voice Cloud Audio started for ${project.id}! Tap Check & Sync in ~1-2 mins."
        }
    }

    suspend fun triggerDailyScout(repo: String, token: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            require(repo.contains("/") && token.isNotBlank()) { "Configure GitHub repo & token in Studio tab first." }
            val body = JSONObject().put("ref", "main")
            val req = Request.Builder()
                .url("https://api.github.com/repos/$repo/actions/workflows/daily-outlier-scout.yml/dispatches")
                .header("Authorization", "Bearer $token")
                .header("Accept", "application/vnd.github+json")
                .post(body.toString().toRequestBody(JSON_MEDIA))
                .build()
            http.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}")
            }
            "Cloud Breakout & Trend Radar triggered!"
        }
    }

    suspend fun fetchLatestAudioRun(repo: String, token: String): CloudRunInfo? = withContext(Dispatchers.IO) {
        if (!repo.contains("/")) return@withContext null
        runCatching {
            val b = Request.Builder()
                .url("https://api.github.com/repos/$repo/actions/workflows/cloud-audio-pipeline.yml/runs?per_page=1")
                .header("Accept", "application/vnd.github+json")
            if (token.isNotBlank()) b.header("Authorization", "Bearer $token")
            http.newCall(b.build()).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching null
                val arr = JSONObject(resp.body?.string().orEmpty()).optJSONArray("workflow_runs") ?: return@runCatching null
                val r = arr.optJSONObject(0) ?: return@runCatching null
                CloudRunInfo(
                    runId = r.optLong("id", 0L),
                    status = r.optString("status", ""),
                    conclusion = r.optString("conclusion", ""),
                    htmlUrl = r.optString("html_url", "")
                )
            }
        }.getOrNull()
    }

    suspend fun fetchProjectAudioResult(repo: String, projectId: String): AudioSyncResult? = withContext(Dispatchers.IO) {
        if (!repo.contains("/")) return@withContext null
        val timelineUrl = "https://github.com/$repo/releases/download/audio-$projectId/audio_timeline.json"
        val audioUrl = "https://github.com/$repo/releases/download/audio-$projectId/narration.mp3"
        runCatching {
            val req = Request.Builder()
                .url(timelineUrl)
                .header("Cache-Control", "no-cache")
                .build()
            http.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching null
                val root = JSONObject(resp.body?.string().orEmpty())
                val engine = root.optString("engine", "Cloud TTS")
                val arr = root.optJSONArray("scenes") ?: JSONArray()
                val timings = (0 until arr.length()).mapNotNull { i ->
                    val s = arr.optJSONObject(i) ?: return@mapNotNull null
                    SceneAudioTiming(
                        sceneNumber = s.optInt("sceneNumber", i + 1),
                        startMs = s.optLong("startMs", 0L),
                        endMs = s.optLong("endMs", 0L),
                        durationMs = s.optLong("durationMs", 0L)
                    )
                }
                if (timings.isEmpty()) null else AudioSyncResult(timings, audioUrl, engine)
            }
        }.getOrNull()
    }

    private fun putRepoFile(repo: String, token: String, path: String, content: String, message: String) {
        val getReq = Request.Builder()
            .url("https://api.github.com/repos/$repo/contents/$path")
            .header("Authorization", "Bearer $token")
            .header("Accept", "application/vnd.github+json")
            .build()
        val existingSha = runCatching {
            http.newCall(getReq).execute().use { r ->
                if (r.isSuccessful) JSONObject(r.body?.string().orEmpty()).optString("sha", "") else ""
            }
        }.getOrDefault("")

        val payload = JSONObject()
            .put("message", message)
            .put("content", Base64.encodeToString(content.toByteArray(Charsets.UTF_8), Base64.NO_WRAP))
            .put("branch", "main")
        if (existingSha.isNotBlank()) payload.put("sha", existingSha)

        val putReq = Request.Builder()
            .url("https://api.github.com/repos/$repo/contents/$path")
            .header("Authorization", "Bearer $token")
            .header("Accept", "application/vnd.github+json")
            .put(payload.toString().toRequestBody(JSON_MEDIA))
            .build()
        http.newCall(putReq).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw IllegalStateException("GitHub file upload failed (HTTP ${resp.code}): ${resp.body?.string().orEmpty().take(200)}")
            }
        }
    }
}
