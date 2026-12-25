package com.vella.studio.data

import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.UUID

object PromptBridge {

    val allIqBlueprints: List<ViralBlueprint> = listOf(
        ViralBlueprint(
            id = "bp_heavy_step",
            title = "What If Every Step You Took Was Twice as Heavy?",
            thumbnailText = "STEP 28: EARTH CRACKS",
            thumbnailFrame = "Regular commuter taking one casual step on a crosswalk as the asphalt erupts downward and yellow taxis launch into the air",
            openingHook = "Step one is normal. Step twelve puts you straight through the floor. By step forty, there is no Earth left to stand on.",
            archetype = "Exponential Escalation",
            niche = "Physics Escalation"
        ),
        ViralBlueprint(
            id = "bp_raindrop_car",
            title = "What If Every Drop of Rain Weighed as Much as a Car?",
            thumbnailText = "1 RAINDROP = 2 TONS",
            thumbnailFrame = "Single crystal-clear raindrop smashing clean through the roof of a city bus in crisp mid-day slow motion",
            openingHook = "It starts with one single drop on a quiet street. Before the first puddle forms, every roof in the city is gone.",
            archetype = "Ordinary Object • Extreme Scale",
            niche = "Impossible Scale"
        ),
        ViralBlueprint(
            id = "bp_blink_shrink",
            title = "What If You Shrank by Half Every Time You Blinked?",
            thumbnailText = "BLINK 20: MICROSCOPIC",
            thumbnailFrame = "Tiny human standing on the rim of a white coffee mug staring up at a housefly the size of a jumbo jet",
            openingHook = "You blink fifteen times a minute. By blink ten you are fighting ants. By blink forty, you fall straight through solid steel.",
            archetype = "Exponential Escalation",
            niche = "Cosmic & Dimensions"
        ),
        ViralBlueprint(
            id = "bp_giant_ant",
            title = "What If One Ant Grew Twice as Big Every Minute?",
            thumbnailText = "MINUTE 18: CITY-SIZED",
            thumbnailFrame = "Photoreal black ant towering over the Golden Gate Bridge, calmly stepping over tiny yellow buses in coastal fog",
            openingHook = "Minute one, you step over it. Minute twelve, it flips your car. At minute twenty-five, the army runs out of missiles.",
            archetype = "Ordinary Object • Extreme Scale",
            niche = "Impossible Scale"
        ),
        ViralBlueprint(
            id = "bp_midas_air",
            title = "What If Everything You Touched Turned to Gold—Including Air?",
            thumbnailText = "1 BREATH = SOLID GOLD",
            thumbnailFrame = "Person trying to exhale in a sunlit room as the air around their mouth erupts into jagged shattering golden crystal",
            openingHook = "Everyone knows the story of King Midas. Nobody ever asks what happens the very first second he takes a breath.",
            archetype = "Rule-Breaking Constraint",
            niche = "Rule-Breaking Powers"
        ),
        ViralBlueprint(
            id = "bp_unstoppable_coin",
            title = "What If You Threw a Coin That Never Slowed Down?",
            thumbnailText = "LAP 40: SKY ON FIRE",
            thumbnailFrame = "White-hot glowing coin slicing a clean molten tunnel straight through a glass skyscraper leaving a plasma trail",
            openingHook = "You flick a quarter off a rooftop. Air cannot stop it. Concrete cannot stop it. Three minutes later, it comes back from behind you.",
            archetype = "Ordinary Object • Extreme Scale",
            niche = "Physics Escalation"
        ),
        ViralBlueprint(
            id = "bp_sideways_gravity",
            title = "What If Gravity Pulled Sideways for 24 Hours?",
            thumbnailText = "EVERYTHING FALLS EAST",
            thumbnailFrame = "Manhattan skyscrapers turned into sheer cliffs as buses, trees, and ocean water pour sideways across the open sky",
            openingHook = "At 9:00 AM, down becomes east. Every wall becomes a floor—and if you are outside, you have nothing left to grab.",
            archetype = "Physics Inversion",
            niche = "Cosmic & Dimensions"
        ),
        ViralBlueprint(
            id = "bp_doubling_second",
            title = "What If One Second Lasted Twice as Long Every Second?",
            thumbnailText = "SECOND 30 = 1,000 YEARS",
            thumbnailFrame = "Person walking calmly past frozen rain and a suspended speeding train while a digital stopwatch glows 00:00:09",
            openingHook = "You check your watch. One second passes. Then two. By second thirty, you walk across a frozen ocean while empires turn to dust.",
            archetype = "Exponential Escalation",
            niche = "Rule-Breaking Powers"
        ),
        ViralBlueprint(
            id = "bp_steal_gravity",
            title = "What If You Stole 1% of Earth's Gravity Every Hour?",
            thumbnailText = "HOUR 40: OCEANS LEAVE",
            thumbnailFrame = "Regular person floating calmly above a city while the entire Atlantic Ocean rises into giant silver spheres drifting into space",
            openingHook = "Hour one, you jump a little higher. Hour twenty, cars drift off highways. Hour sixty, the sky itself floats away.",
            archetype = "Physics Inversion",
            niche = "Cosmic & Dimensions"
        ),
        ViralBlueprint(
            id = "bp_never_stop_growing",
            title = "What If You Could Never Stop Growing Taller?",
            thumbnailText = "DAY 15: ABOVE CLOUDS",
            thumbnailFrame = "Giant human sitting awkwardly on Mount Everest with tiny commercial airliners buzzing past their shoulders",
            openingHook = "Day one, you hit your head on the doorframe. Day ten, you step over Manhattan. Day thirty, you touch the Moon—and crack it.",
            archetype = "Microscopic-to-Cosmic",
            niche = "Impossible Scale"
        )
    )

    fun buildStage1ScriptPrompt(
        outlier: OutlierTopic?,
        blueprint: ViralBlueprint?,
        customIdea: String,
        targetMinutes: Int = 12
    ): String {
        val targetWords = targetMinutes * 155
        val sceneCount = (targetMinutes * 3).coerceIn(18, 48)
        val inspiration = when {
            blueprint != null -> {
                "ENGINEERED ALL-IQ VIRAL BLUEPRINT:\n" +
                    "- Title: \"${blueprint.title}\"\n" +
                    "- Archetype: ${blueprint.archetype}\n" +
                    "- Thumbnail Text Target: \"${blueprint.thumbnailText}\"\n" +
                    "- Thumbnail Frame Target: ${blueprint.thumbnailFrame}\n" +
                    "- Seed Hook Idea: \"${blueprint.openingHook}\"\n" +
                    "TASK: Expand this original blueprint into an unforgettable, binge-worthy 3D film script."
            }
            outlier != null -> {
                val ageInfo = if (outlier.channelAgeDays >= 0) "${outlier.channelAgeDays} days old" else "small channel"
                val vidInfo = if (outlier.videoCount > 0) "${outlier.videoCount} total uploads" else ""
                "PROVEN SMALL-CHANNEL BREAKOUT REFERENCE (DO NOT COPY DIRECTLY):\n" +
                    "- Breakout Title: \"${outlier.title}\"\n" +
                    "- Small Channel: ${outlier.channelName} (${formatCompact(outlier.subscribers)} subs, $ageInfo ${if (vidInfo.isNotBlank()) "• $vidInfo" else ""})\n" +
                    "- Video Performance: ${formatCompact(outlier.views)} views (${outlier.outlierScore}x bigger than the channel!)\n" +
                    "TASK: Extract WHY this small channel's video blew up, then ALTER the core mechanic into a sharper, 100% original 'What If' angle with higher physical stakes so it beats the original without copying it."
            }
            else -> {
                "USER PREMISE: \"${customIdea.ifBlank { "What If Every Step You Took Was Twice as Heavy?" }}\""
            }
        }

        return """
You are the Head Director & Retention Scriptwriter for Vella Studio, a viral 3D long-form 'What If' YouTube channel (Slot Studio documentary-cinematic style).

$inspiration

THE ALL-IQ RETENTION & ALGORITHM FORMULA (STRICT — EVERY RULE REQUIRED):
1. ZERO-JARGON TITLE (< 1.2s comprehension): Must use everyday physical words anyone (educated, uneducated, young, old) instantly feels—NO academic words (no entropy, relativity, quantum, thermodynamics). Format: "What If [One Simple Impossible Rule]?"
2. DUAL-BRAIN HOOK TRAP:
   - Casual viewers click & stay for immediate visceral 3D chaos (cars flipping, streets splitting, oceans lifting).
   - Analytical / educated viewers stay because the physics math & edge-case loopholes actually make sense (mention real concrete numbers: mph, tons, meters, minutes, real landmarks).
3. THUMBNAIL TEXT: 2 to 5 ULTRA-BOLD UPPERCASE WORDS showing an instant scale or physics shock (examples: "STEP 28: EARTH CRACKS", "1 RAINDROP = 2 TONS", "MACH 1 ON FOOT", "PUNCH 20 OF 228"). Single dramatic 3D physics-impact frame with one clean empty corner for the text.
4. 5 COLD-OPEN HOOK DRAFTS: Write 5 distinct 15-second openings. Hook #1 (index 0) MUST be the strongest: immediate visual payoff in second 1, crystal-clear rule by second 8, and a shocking escalation tease by second 15. Zero "Hey guys", zero channel intros.
5. ESCALATION LADDER (DEFEATS MID-VIDEO DROP-OFF): Target ~$targetMinutes minutes (~$targetWords words) across $sceneCount scenes. Escalate physical scale every 60-90 seconds:
   Body/Room -> Street/Vehicle -> Skyscraper/City -> Mountain/Ocean -> Moon/Earth -> Sun/Galaxy -> Mind-Bending Quiet Ending Twist.
6. HUMAN EMOTIONAL ANCHOR (HIGH SATISFACTION & SHARES): Include ONE small recurring human detail throughout the chaos (e.g. a stray dog, a spilled coffee cup, a commuter's wristwatch, a kid's paper plane) and resolve it cleanly in the final 30 seconds so it feels like a real short film.
7. PURE SPOKEN NARRATION: Crisp, rhythmic, short sentences. Active verbs. ZERO stage directions or bracketed sound notes inside the "narration" field.
8. BUILDABLE 3D ASSETS: Every scene must list concrete 3D props buildable in Blender / Poly Haven (e.g., "city_street", "yellow_taxi", "skyscraper", "earth_globe", "shockwave_ring", "human_character").

OUTPUT FORMAT — RETURN ONLY VALID RAW JSON (no text outside the JSON):
{
  "title": "What If ...?",
  "thumbnailText": "2 TO 5 WORDS",
  "thumbnailConcept": "Single dramatic 3D physics-impact frame with clean corner for bold text",
  "hooks": [
    "Hook 1 (strongest 15-second cold open, ~35 words)",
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
      "assetsNeeded": ["city_street", "yellow_taxi", "human_character"],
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

    fun formatAgeLabel(ageDays: Int): String = when {
        ageDays < 0 -> ""
        ageDays < 30 -> "${ageDays}d old"
        ageDays < 365 -> "${ageDays / 30}mo old"
        else -> "${String.format(Locale.US, "%.1f", ageDays / 365.0)}y old"
    }
}
