package com.vella.studio.data

import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.UUID

object PromptBridge {

    fun buildStage1ScriptPrompt(
        outlier: OutlierTopic?,
        customIdea: String,
        targetMinutes: Int = 12
    ): String {
        val targetWords = targetMinutes * 155
        val sceneCount = (targetMinutes * 3).coerceIn(18, 48)
        val inspiration = if (outlier != null) {
            "PROVEN YOUTUBE OUTLIER REFERENCE:\n" +
                "- Title: \"${outlier.title}\"\n" +
                "- Channel: ${outlier.channelName} (${formatCompact(outlier.subscribers)} subs -> ${formatCompact(outlier.views)} views, ${outlier.outlierScore}x outlier)\n" +
                "- Niche: ${outlier.niche}\n" +
                "TASK: Do NOT copy it. Alter the premise into a fresher, higher-stakes original 'What If' escalation angle that beats the original."
        } else {
            "USER PREMISE: \"${customIdea.ifBlank { "What If Every Step You Took Doubled Gravity Around You?" }}\""
        }

        return """
You are the Head Director & Retention Scriptwriter for Vella Studio, a viral 3D long-form 'What If' YouTube channel (like Slot Studio).

$inspiration

VIRAL LONG-FORM RULES (STRICT):
1. Title MUST follow the proven curiosity formula: "What If [Simple Impossible Rule / Escalation]?"
2. Thumbnail Text MUST be 2 to 5 ULTRA-BOLD UPPERCASE WORDS showing an instant scale or physics shock (examples: "MACH 1 ON FOOT", "PUNCH 20 OF 228", "1 SNEEZE AND JUPITER WAS GONE", "6,000 MPH", "HE'S 5D YOU'RE 3D").
3. Write 5 different 15-second cold-open HOOKS. Hook #1 (index 0) must be the strongest: instant visual shockwave + clear rule + zero fluff intro.
4. Target length: ~$targetMinutes minutes (~$targetWords words total) split into $sceneCount scenes.
5. Every 60-90 seconds MUST introduce a clear physical escalation (human -> street -> skyscraper -> mountain -> planet -> star -> galaxy -> cosmic twist) plus one small human/emotional recurring detail viewers remember.
6. Narration style: crisp, punchy, cinematic documentary sentences (short sentences, active verbs, zero "Hey guys welcome back", zero stage directions inside narration text).
7. Every scene MUST list simple concrete 3D assets buildable in Blender/Poly Haven (e.g. "city_street", "taxi", "skyscraper", "earth_globe", "shockwave_ring", "human_silhouette").

OUTPUT FORMAT — RETURN ONLY VALID RAW JSON (no commentary outside the JSON block):
{
  "title": "What If ...?",
  "thumbnailText": "2 TO 5 WORDS",
  "thumbnailConcept": "Single dramatic 3D physics-impact frame with clean empty corner for bold text",
  "hooks": [
    "Hook 1 (strongest cold open, ~35 words)",
    "Hook 2",
    "Hook 3",
    "Hook 4",
    "Hook 5"
  ],
  "scenes": [
    {
      "sceneNumber": 1,
      "chapter": "0:00 The First Rule",
      "escalationLevel": "Level 1 - Street",
      "narration": "Pure spoken narration text only. Short punchy sentences.",
      "visualSummary": "Exact 3D staging, subject position, lighting, and physical action",
      "cameraMove": "slow push-in / orbital pan / whip-zoom / low-angle crane",
      "sfxCue": "deep_bass_boom / sonic_crack / city_ambience / heartbeat_riser",
      "assetsNeeded": ["city_street", "taxi", "human_character"],
      "pauseAfterMs": 350
    }
  ]
}
        """.trimIndent()
    }

    fun parseStage1Response(
        rawText: String,
        niche: String,
        sourceOutlierTitle: String,
        voiceId: String
    ): Result<VellaProject> = runCatching {
        val root = parseJsonLenient(rawText)
            ?: throw IllegalArgumentException("Could not find valid JSON in pasted text. Copy Gemini Pro's full JSON block.")
        val title = root.optString("title", "").trim()
        if (title.isBlank()) throw IllegalArgumentException("Missing 'title' field in JSON.")

        val thumbText = root.optString("thumbnailText", "").trim().ifBlank { title.take(24).uppercase(Locale.US) }
        val thumbConcept = root.optString("thumbnailConcept", "").trim()

        val hooksArr = root.optJSONArray("hooks") ?: JSONArray()
        val hooks = (0 until hooksArr.length()).mapNotNull { i ->
            hooksArr.optString(i, "").trim().takeIf { it.isNotBlank() }
        }

        val scenesArr = root.optJSONArray("scenes") ?: throw IllegalArgumentException("Missing 'scenes' array in JSON.")
        if (scenesArr.length() == 0) throw IllegalArgumentException("'scenes' array is empty.")

        val scenes = (0 until scenesArr.length()).mapNotNull { idx ->
            val s = scenesArr.optJSONObject(idx) ?: return@mapNotNull null
            val nar = s.optString("narration", "").trim()
            if (nar.isBlank()) return@mapNotNull null
            val aArr = s.optJSONArray("assetsNeeded") ?: JSONArray()
            val assets = (0 until aArr.length()).mapNotNull { j ->
                aArr.optString(j, "").trim().takeIf { it.isNotBlank() }
            }
            ScriptScene(
                sceneNumber = s.optInt("sceneNumber", idx + 1),
                chapter = s.optString("chapter", "Scene ${idx + 1}").trim(),
                escalationLevel = s.optString("escalationLevel", "").trim(),
                narration = nar,
                visualSummary = s.optString("visualSummary", "").trim(),
                cameraMove = s.optString("cameraMove", "slow push-in").trim(),
                sfxCue = s.optString("sfxCue", "ambient_hum").trim(),
                assetsNeeded = assets,
                pauseAfterMs = s.optInt("pauseAfterMs", 350).coerceIn(100, 2000)
            )
        }
        if (scenes.isEmpty()) throw IllegalArgumentException("No valid scenes with narration found.")

        val cleanId = "proj_" + UUID.randomUUID().toString().take(8)
        VellaProject(
            id = cleanId,
            createdAtMs = System.currentTimeMillis(),
            niche = niche,
            sourceOutlierTitle = sourceOutlierTitle,
            title = title,
            thumbnailText = thumbText,
            thumbnailConcept = thumbConcept,
            hooks = hooks,
            selectedHookIndex = 0,
            scenes = scenes,
            voiceId = voiceId,
            rawScriptJson = exportProjectScriptJson(title, thumbText, thumbConcept, voiceId, 1.0f, scenes)
        )
    }

    fun exportProjectScriptJson(
        title: String,
        thumbnailText: String,
        thumbnailConcept: String,
        voiceId: String,
        voiceSpeed: Float,
        scenes: List<ScriptScene>
    ): String {
        val arr = JSONArray()
        scenes.forEach { s ->
            arr.put(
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
        return JSONObject()
            .put("title", title)
            .put("thumbnailText", thumbnailText)
            .put("thumbnailConcept", thumbnailConcept)
            .put("voiceId", voiceId)
            .put("voiceSpeed", voiceSpeed.toDouble())
            .put("scenes", arr)
            .toString(2)
    }

    private fun parseJsonLenient(raw: String): JSONObject? {
        val cleaned = raw
            .replace(Regex("```json", RegexOption.IGNORE_CASE), "")
            .replace("```", "")
            .trim()
        val first = cleaned.indexOf('{')
        val last = cleaned.lastIndexOf('}')
        if (first < 0 || last <= first) return null
        val slice = cleaned.substring(first, last + 1)
        runCatching { return JSONObject(slice) }
        val fixed = slice.replace(Regex(",\\s*([}\\]])"), "$1")
        return runCatching { JSONObject(fixed) }.getOrNull()
    }

    fun formatCompact(n: Long): String = when {
        n >= 1_000_000_000L -> String.format(Locale.US, "%.1fB", n / 1e9)
        n >= 1_000_000L -> String.format(Locale.US, "%.1fM", n / 1e6)
        n >= 1_000L -> String.format(Locale.US, "%.1fK", n / 1e3)
        n > 0L -> n.toString()
        else -> "?"
    }
}
