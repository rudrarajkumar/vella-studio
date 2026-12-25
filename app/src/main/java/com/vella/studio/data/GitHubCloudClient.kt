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

object GitHubCloudClient {
    private val http = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()

    private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()

    suspend fun uploadAndTriggerFullCinemaVideo(
        repo: String,
        token: String,
        project: VellaProject,
        backend: String,
        quality: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            require(repo.contains("/")) { "Set your GitHub repo in Studio tab first." }
            require(token.isNotBlank()) { "Tap Studio -> Restore Config (vella_config.json) to load your GitHub Token first." }

            val scriptJson = PromptBridge.exportProjectScriptJson(
                title = project.title,
                thumbnailText = project.thumbnailText,
                thumbnailConcept = project.thumbnailConcept,
                voiceId = project.voiceId,
                voiceSpeed = project.voiceSpeed,
                visualMode = project.visualMode,
                scenes = project.scenes
            )
            val enriched = JSONObject(scriptJson).put("mascotAnchor", project.mascotAnchor).toString(2)
            putRepoFile(repo, token, "projects/${project.id}/script.json", enriched, "Queue full cinema video ${project.id}")

            val dispatchBody = JSONObject()
                .put("ref", "main")
                .put(
                    "inputs",
                    JSONObject()
                        .put("project_id", project.id)
                        .put("voice", project.voiceId)
                        .put("visual_mode", project.visualMode)
                        .put("backend", backend)
                        .put("quality", quality)
                )
            dispatchWorkflow(repo, token, "cloud-cinema-pipeline.yml", dispatchBody)
            "Full Cinema Pipeline started for ${project.id}! Waiting for new cloud runner..."
        }
    }

    suspend fun triggerDailyScout(repo: String, token: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            require(repo.contains("/") && token.isNotBlank()) { "Tap Studio -> Restore Config to load your GitHub Token first." }
            dispatchWorkflow(repo, token, "daily-outlier-scout.yml", JSONObject().put("ref", "main"))
            "Cloud Breakout & Trend Radar triggered!"
        }
    }

    suspend fun fetchLatestCinemaRun(repo: String, token: String): CloudRunInfo? = withContext(Dispatchers.IO) {
        if (!repo.contains("/")) return@withContext null
        runCatching {
            val b = Request.Builder()
                .url("https://api.github.com/repos/$repo/actions/workflows/cloud-cinema-pipeline.yml/runs?per_page=1")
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

    suspend fun fetchFullVideoResult(repo: String, projectId: String): RenderSyncResult? = withContext(Dispatchers.IO) {
        if (!repo.contains("/")) return@withContext null
        val base = "https://github.com/$repo/releases/download/cinema-$projectId"
        runCatching {
            val req = Request.Builder().url("$base/render_report.json").header("Cache-Control", "no-cache").build()
            http.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching null
                val root = JSONObject(resp.body?.string().orEmpty())
                val hasVid = root.optBoolean("hasVideo", false)
                val hasThumb = root.optBoolean("hasThumbnail", false)
                val hasAudio = root.optBoolean("hasAudio", false)
                val summary = root.optString("summary", "Cinema render complete")

                val timings = runCatching {
                    val tReq = Request.Builder().url("$base/audio_timeline.json").header("Cache-Control", "no-cache").build()
                    http.newCall(tReq).execute().use { tr ->
                        if (!tr.isSuccessful) return@runCatching emptyList()
                        val arr = JSONObject(tr.body?.string().orEmpty()).optJSONArray("scenes") ?: JSONArray()
                        (0 until arr.length()).mapNotNull { i ->
                            val s = arr.optJSONObject(i) ?: return@mapNotNull null
                            SceneAudioTiming(
                                sceneNumber = s.optInt("sceneNumber", i + 1),
                                startMs = s.optLong("startMs", 0L),
                                endMs = s.optLong("endMs", 0L),
                                durationMs = s.optLong("durationMs", 0L)
                            )
                        }
                    }
                }.getOrDefault(emptyList())

                RenderSyncResult(
                    qaSheetUrl = "",
                    videoDownloadUrl = if (hasVid) "$base/final_video.mp4" else "",
                    thumbnailPreviewUrl = if (hasThumb) "$base/thumbnail_preview.png" else "",
                    audioDownloadUrl = if (hasAudio) "$base/narration.mp3" else "",
                    audioTimeline = timings,
                    summary = summary,
                    syncedAtMs = System.currentTimeMillis()
                )
            }
        }.getOrNull()
    }

    suspend fun downloadBytes(url: String): ByteArray? = withContext(Dispatchers.IO) {
        if (url.isBlank()) return@withContext null
        runCatching {
            val req = Request.Builder().url(url).header("Cache-Control", "no-cache").build()
            http.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) null else resp.body?.bytes()
            }
        }.getOrNull()
    }

    private fun dispatchWorkflow(repo: String, token: String, workflowFile: String, body: JSONObject) {
        val req = Request.Builder()
            .url("https://api.github.com/repos/$repo/actions/workflows/$workflowFile/dispatches")
            .header("Authorization", "Bearer $token")
            .header("Accept", "application/vnd.github+json")
            .post(body.toString().toRequestBody(JSON_MEDIA))
            .build()
        http.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw IllegalStateException("Workflow dispatch failed (HTTP ${resp.code}): ${resp.body?.string().orEmpty().take(200)}")
            }
        }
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
