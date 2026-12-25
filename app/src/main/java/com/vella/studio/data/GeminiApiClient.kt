package com.vella.studio.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.concurrent.TimeUnit

object GeminiApiClient {
    private val http = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(150, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()

    // Verified active Free-Tier Gemini API models (Dec 2026 — deprecated 2.5-flash / 2.5-pro / 2.0-flash / 3.1-flash-lite-preview excluded)
    private val VERIFIED_FREE_MODELS = listOf(
        "gemini-4-hydrogen",
        "gemini-3.8-flash",
        "gemini-3.6-flash",
        "gemini-3-flash-preview",
        "gemini-3.5-flash-lite",
        "gemini-3.1-flash-lite",
        "gemini-2.5-flash-lite"
    )

    private val EXCLUDED_MODEL_TOKENS = listOf(
        "embedding", "tts", "image", "vision", "aqa", "robotics", "computer-use",
        "live", "transcribe", "omni", "genie", "nano-banana",
        "neon", "carbon", "argon", "helium", "cyber", "-pro",
        "gemini-1.", "gemini-2.0", "3.1-flash-lite-preview"
    )

    suspend fun testApiKey(rawKey: String): Result<String> = withContext(Dispatchers.IO) {
        val key = cleanKey(rawKey)
        if (key.isBlank()) return@withContext Result.failure(IllegalArgumentException("Enter your Gemini API key first."))
        callGenerateContent(
            key = key,
            prompt = "Reply with ONLY the word READY.",
            expectJson = false,
            maxTokens = 32
        ).map { (text, meta) ->
            "Key verified! Connected via $meta (reply: ${text.trim().take(20)})"
        }
    }

    suspend fun generateScriptJson(rawKey: String, prompt: String): Result<Pair<String, String>> =
        withContext(Dispatchers.IO) {
            val key = cleanKey(rawKey)
            if (key.isBlank()) {
                return@withContext Result.failure(
                    IllegalArgumentException("Add your Gemini API key in Studio tab (or Restore Config) first.")
                )
            }
            callGenerateContent(
                key = key,
                prompt = prompt,
                expectJson = true,
                maxTokens = null
            )
        }

    private fun cleanKey(raw: String): String =
        raw.trim().removePrefix("\"").removeSuffix("\"").removePrefix("'").removeSuffix("'").trim()

    private fun discoverLiveFreeModels(key: String): List<String> = runCatching {
        val req = Request.Builder()
            .url("https://generativelanguage.googleapis.com/v1beta/models?pageSize=100")
            .header("x-goog-api-key", key)
            .build()
        http.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@runCatching emptyList()
            val arr = JSONObject(resp.body?.string().orEmpty()).optJSONArray("models") ?: return@runCatching emptyList()
            val liveSet = mutableSetOf<String>()
            val extras = mutableListOf<String>()
            for (i in 0 until arr.length()) {
                val m = arr.optJSONObject(i) ?: continue
                val methods = m.optJSONArray("supportedGenerationMethods") ?: continue
                val supportsGen = (0 until methods.length()).any { methods.optString(it) == "generateContent" }
                if (!supportsGen) continue
                val id = m.optString("name", "").removePrefix("models/").trim()
                val low = id.lowercase(Locale.US)
                if (!low.startsWith("gemini-")) continue
                if (low == "gemini-2.5-flash") continue
                if (EXCLUDED_MODEL_TOKENS.any { it in low }) continue
                liveSet.add(id)
                if (id !in VERIFIED_FREE_MODELS && ("hydrogen" in low || "flash" in low)) {
                    extras.add(id)
                }
            }
            // Prefer verified free-tier models confirmed live first, then newly released Flash/Hydrogen models
            val confirmed = VERIFIED_FREE_MODELS.filter { it in liveSet }
            (confirmed + extras.sortedDescending()).distinct().take(8)
        }
    }.getOrDefault(emptyList())

    private fun callGenerateContent(
        key: String,
        prompt: String,
        expectJson: Boolean,
        maxTokens: Int?
    ): Result<Pair<String, String>> {
        // Google AI Studio keys (both AQ. and AIza) target generativelanguage.googleapis.com FIRST via x-goog-api-key.
        // Vertex/Agent Platform endpoints are only tried as fallback if Gemini API returns 401/403.
        val gateways = listOf(
            "Gemini API" to "https://generativelanguage.googleapis.com/v1beta/models",
            "Vertex Express v1" to "https://aiplatform.googleapis.com/v1/publishers/google/models",
            "Vertex Express v1beta1" to "https://aiplatform.googleapis.com/v1beta1/publishers/google/models"
        )

        val genCfg = JSONObject().put("temperature", if (expectJson) 0.8 else 0.2)
        if (maxTokens != null) genCfg.put("maxOutputTokens", maxTokens)
        if (expectJson) genCfg.put("responseMimeType", "application/json")

        val bodyJson = JSONObject()
            .put(
                "contents",
                JSONArray().put(
                    JSONObject()
                        .put("role", "user")
                        .put("parts", JSONArray().put(JSONObject().put("text", prompt)))
                )
            )
            .put("generationConfig", genCfg)
            .toString()

        var lastError = "No reachable Gemini model responded."

        for ((gwName, baseUrl) in gateways) {
            val modelsToTry = if (gwName == "Gemini API") {
                val live = discoverLiveFreeModels(key)
                (live + VERIFIED_FREE_MODELS).distinct()
            } else {
                VERIFIED_FREE_MODELS
            }

            for (model in modelsToTry) {
                val url = "$baseUrl/$model:generateContent"
                val req = Request.Builder()
                    .url(url)
                    .header("x-goog-api-key", key)
                    .header("Content-Type", "application/json")
                    .post(bodyJson.toRequestBody(JSON_MEDIA))
                    .build()

                val outcome = runCatching {
                    http.newCall(req).execute().use { resp ->
                        Triple(resp.code, resp.body?.string().orEmpty(), resp.isSuccessful)
                    }
                }
                if (outcome.isFailure) {
                    lastError = "Network error ($gwName): ${outcome.exceptionOrNull()?.message}"
                    continue
                }

                val (code, raw, ok) = outcome.getOrThrow()
                if (ok) {
                    val text = extractCandidateText(raw)
                    if (text.isNotBlank()) return Result.success(text to "$gwName / $model")
                    lastError = "$gwName / $model returned empty response."
                    continue
                }

                val errMsg = parseGoogleError(raw)
                lastError = "$gwName / $model (HTTP $code): $errMsg"
                if (code == 401 || code == 403 || "API_KEY_SERVICE_BLOCKED" in raw || "API_KEY_INVALID" in raw) {
                    break
                }
            }
        }
        return Result.failure(IllegalStateException(lastError))
    }

    private fun extractCandidateText(raw: String): String = runCatching {
        val root = JSONObject(raw)
        val cands = root.optJSONArray("candidates") ?: return ""
        val parts = cands.optJSONObject(0)?.optJSONObject("content")?.optJSONArray("parts") ?: return ""
        buildString {
            for (i in 0 until parts.length()) append(parts.optJSONObject(i)?.optString("text", "").orEmpty())
        }.trim()
    }.getOrDefault("")

    private fun parseGoogleError(raw: String): String = runCatching {
        JSONObject(raw).optJSONObject("error")?.optString("message", "")?.take(160)
    }.getOrNull()?.ifBlank { raw.take(160) } ?: raw.take(160)
}
