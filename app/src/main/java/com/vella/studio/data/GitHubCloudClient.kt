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

    suspend fun triggerReal3DStage(
        repo: String,
        token: String,
        project: VellaProject,
        stage: String,
        quality: String,
        motionFps: String,
        maxScenes: Int,
        directScriptPy: String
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
            putRepoFile(repo, token, "projects/${project.id}/script.json", enriched, "Sync script.json for ${project.id}")

            if (stage != "scout_assets" && directScriptPy.isNotBlank()) {
                putRepoFile(repo, token, "projects/${project.id}/direct_scenes.py", directScriptPy, "Update 3D direct_scenes.py for ${project.id}")
            }

            val dispatchBody = JSONObject()
                .put("ref", "main")
                .put(
                    "inputs",
                    JSONObject()
                        .put("project_id", project.id)
                        .put("stage", stage)
                        .put("voice", project.voiceId)
                        .put("quality", quality)
                        .put("motion_fps", motionFps)
                        .put("max_scenes", maxScenes.toString())
                )
            dispatchWorkflow(repo, token, "cloud-real3d-pipeline.yml", dispatchBody)
            when (stage) {
                "scout_assets" -> "Step 1 started: Scouting real Sketchfab 3D models + Dual-Voice audio (~2-4 min)..."
                "qa_sheet" -> "Step 3 started: Kaggle Cloud GPU rendering Visual QA Contact Sheet (~4-7 min)..."
                else -> "Step 4 started: Kaggle Cloud GPU rendering $quality (${motionFps}fps, max $maxScenes scenes) 3D MP4..."
            }
        }
    }

    suspend fun triggerDailyScout(repo: String, token: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            require(repo.contains("/") && token.isNotBlank()) { "Tap Studio -> Restore Config to load your GitHub Token first." }
            dispatchWorkflow(repo, token, "daily-outlier-scout.yml", JSONObject().put("ref", "main"))
            "Cloud Breakout & Trend Radar triggered!"
        }
    }

    suspend fun fetchLatestReal3DRun(repo: String, token: String): CloudRunInfo? = withContext(Dispatchers.IO) {
        if (!repo.contains("/")) return@withContext null
        runCatching {
            val b = Request.Builder()
                .url("https://api.github.com/repos/$repo/actions/workflows/cloud-real3d-pipeline.yml/runs?per_page=1")
                .header("Accept", "application/vnd.github+json")
            if (token.isNotBlank()) b.header("Authorization", "Bearer $token")
            val r = http.newCall(b.build()).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching null
                JSONObject(resp.body?.string().orEmpty()).optJSONArray("workflow_runs")?.optJSONObject(0)
            } ?: return@runCatching null

            val runId = r.optLong("id", 0L)
            val status = r.optString("status", "")
            val conclusion = r.optString("conclusion", "").takeUnless { it == "null" }.orEmpty()
            var activeStep = ""
            if (status != "completed" && runId > 0L) {
                activeStep = fetchActiveStepName(repo, token, runId)
            }
            CloudRunInfo(
                runId = runId,
                status = status,
                conclusion = conclusion,
                htmlUrl = r.optString("html_url", ""),
                activeStep = activeStep
            )
        }.getOrNull()
    }

    private fun fetchActiveStepName(repo: String, token: String, runId: Long): String = runCatching {
        val b = Request.Builder()
            .url("https://api.github.com/repos/$repo/actions/runs/$runId/jobs")
            .header("Accept", "application/vnd.github+json")
        if (token.isNotBlank()) b.header("Authorization", "Bearer $token")
        http.newCall(b.build()).execute().use { resp ->
            if (!resp.isSuccessful) return@runCatching ""
            val jobs = JSONObject(resp.body?.string().orEmpty()).optJSONArray("jobs") ?: return@runCatching ""
            val steps = jobs.optJSONObject(0)?.optJSONArray("steps") ?: return@runCatching ""
            for (i in 0 until steps.length()) {
                val st = steps.optJSONObject(i) ?: continue
                if (st.optString("status") == "in_progress") return@runCatching st.optString("name", "")
            }
            ""
        }
    }.getOrDefault("")

    suspend fun fetchReal3DResult(repo: String, projectId: String): RenderSyncResult? = withContext(Dispatchers.IO) {
        if (!repo.contains("/")) return@withContext null
        val base = "https://github.com/$repo/releases/download/real3d-$projectId"
        val rawManifestUrl = "https://raw.githubusercontent.com/$repo/main/projects/$projectId/assets_manifest.json"
        runCatching {
            val manifestRaw = getText(rawManifestUrl) ?: getText("$base/assets_manifest.json").orEmpty()
            val credits = parseCreditsFromManifest(manifestRaw)

            val reportRaw = getText("$base/render_report.json")
            val report = reportRaw?.let { runCatching { JSONObject(it) }.getOrNull() }

            val timings = runCatching {
                val tRaw = getText("$base/audio_timeline.json") ?: return@runCatching emptyList()
                val arr = JSONObject(tRaw).optJSONArray("scenes") ?: JSONArray()
                (0 until arr.length()).mapNotNull { i ->
                    val s = arr.optJSONObject(i) ?: return@mapNotNull null
                    SceneAudioTiming(
                        sceneNumber = s.optInt("sceneNumber", i + 1),
                        startMs = s.optLong("startMs", 0L),
                        endMs = s.optLong("endMs", 0L),
                        durationMs = s.optLong("durationMs", 0L)
                    )
                }
            }.getOrDefault(emptyList())

            if (report == null && manifestRaw.isBlank() && timings.isEmpty()) return@runCatching null

            val hasQa = report?.optBoolean("hasQaSheet", false) ?: false
            val hasVid = report?.optBoolean("hasVideo", false) ?: false
            val hasThumb = report?.optBoolean("hasThumbnail", false) ?: false
            val hasAudio = (report?.optBoolean("hasAudio", false) ?: false) || timings.isNotEmpty()
            val summary = report?.optString("summary", "")?.ifBlank {
                "Synced ${credits.size} real Sketchfab 3D models & ${timings.size} voice scenes"
            } ?: "Synced ${credits.size} real Sketchfab 3D models & ${timings.size} voice scenes"

            RenderSyncResult(
                qaSheetUrl = if (hasQa) "$base/qa_contact_sheet.png" else "",
                videoDownloadUrl = if (hasVid) "$base/final_video.mp4" else "",
                thumbnailPreviewUrl = if (hasThumb) "$base/thumbnail_preview.png" else "",
                audioDownloadUrl = if (hasAudio) "$base/narration.mp3" else "",
                audioTimeline = timings,
                assetsManifestJson = manifestRaw,
                sketchfabCredits = credits,
                summary = summary,
                syncedAtMs = System.currentTimeMillis()
            )
        }.getOrNull()
    }

    private fun parseCreditsFromManifest(raw: String): List<String> = runCatching {
        if (raw.isBlank()) return emptyList()
        val arr = JSONObject(raw).optJSONArray("credits") ?: return emptyList()
        (0 until arr.length()).map { arr.optString(it) }.filter { it.isNotBlank() }
    }.getOrDefault(emptyList())

    private fun getText(url: String): String? = runCatching {
        val req = Request.Builder().url(url).header("Cache-Control", "no-cache").build()
        http.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) null else resp.body?.string()
        }
    }.getOrNull()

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
