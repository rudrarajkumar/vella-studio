package com.vella.studio.data

import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

object PromptBridge {

    val suggestedBrandNames: List<Pair<String, String>> = listOf(
        "Rulorium" to "0 YT matches • Lab of broken rules",
        "Vellascope" to "0 YT matches • Reality through a wild lens",
        "Scalevex" to "0 YT matches • Scale pushed past breaking"
    )

    val allIqBlueprints: List<ViralBlueprint> = listOf(
        ViralBlueprint(
            id = "bp_heavy_step",
            title = "What If Every Step You Took Was Twice as Heavy?",
            thumbnailText = "STEP 28: EARTH CRACKS",
            thumbnailFrame = "Regular commuter taking one casual step on a backlit hazy crosswalk as asphalt explodes downward and taxis lift off",
            openingHook = "Step one is normal. Step twelve puts you straight through the floor. By step forty, there is no Earth left to stand on.",
            archetype = "Exponential Escalation",
            niche = "Physics Escalation",
            recommendedMinutes = 14
        ),
        ViralBlueprint(
            id = "bp_swap_india_japan",
            title = "An Indian Kid and a Japanese Kid SWAP Lives for 48 Hours (1 Rule)",
            thumbnailText = "FIRST TO QUIT LOSES",
            thumbnailFrame = "Split-lighting cinematic 3D frame: one kid stepping out of shoes at a Japanese gate vs another squeezing into a bustling Indian auto-rickshaw",
            openingHook = "Two eleven-year-olds swap schools, homes, and rules. One rule: the first one who says 'I want to go home' loses. Pick your winner now.",
            archetype = "Two-Worlds 1-Rule Swap",
            niche = "Rule-Breaking Powers",
            recommendedMinutes = 10
        ),
        ViralBlueprint(
            id = "bp_raindrop_car",
            title = "What If Every Drop of Rain Weighed as Much as a Car?",
            thumbnailText = "1 RAINDROP = 2 TONS",
            thumbnailFrame = "Single crystal-clear backlit raindrop smashing clean through the roof of a city bus in crisp slow motion",
            openingHook = "It starts with one single drop on a quiet street. Before the first puddle forms, every roof in the city is gone.",
            archetype = "Ordinary Object • Extreme Scale",
            niche = "Impossible Scale",
            recommendedMinutes = 13
        ),
        ViralBlueprint(
            id = "bp_blink_shrink",
            title = "What If You Shrank by Half Every Time You Blinked?",
            thumbnailText = "BLINK 20: MICROSCOPIC",
            thumbnailFrame = "Tiny person standing on the rim of a coffee mug staring up at a housefly the size of a jumbo jet in golden morning mist",
            openingHook = "You blink fifteen times a minute. By blink ten you are fighting ants. By blink forty, you fall straight through solid steel.",
            archetype = "Exponential Escalation",
            niche = "Cosmic & Dimensions",
            recommendedMinutes = 13
        ),
        ViralBlueprint(
            id = "bp_giant_ant",
            title = "What If One Ant Grew Twice as Big Every Minute?",
            thumbnailText = "MINUTE 18: CITY-SIZED",
            thumbnailFrame = "Photoreal giant black ant towering over a foggy suspension bridge, calmly stepping over tiny yellow buses",
            openingHook = "Minute one, you step over it. Minute twelve, it flips your car. At minute twenty-five, the army runs out of missiles.",
            archetype = "Ordinary Object • Extreme Scale",
            niche = "Impossible Scale",
            recommendedMinutes = 14
        ),
        ViralBlueprint(
            id = "bp_midas_air",
            title = "What If Everything You Touched Turned to Gold—Including Air?",
            thumbnailText = "1 BREATH = SOLID GOLD",
            thumbnailFrame = "Person trying to exhale in a sunlit dusty room as the air around their mouth erupts into jagged shattering golden crystal",
            openingHook = "Everyone knows the story of King Midas. Nobody ever asks what happens the very first second he takes a breath.",
            archetype = "Rule-Breaking Constraint",
            niche = "Rule-Breaking Powers",
            recommendedMinutes = 12
        ),
        ViralBlueprint(
            id = "bp_unstoppable_coin",
            title = "What If You Threw a Coin That Never Slowed Down?",
            thumbnailText = "LAP 40: SKY ON FIRE",
            thumbnailFrame = "White-hot glowing coin slicing a clean molten tunnel straight through a glass skyscraper leaving a plasma trail",
            openingHook = "You flick a quarter off a rooftop. Air cannot stop it. Concrete cannot stop it. Three minutes later, it comes back from behind you.",
            archetype = "Ordinary Object • Extreme Scale",
            niche = "Physics Escalation",
            recommendedMinutes = 13
        ),
        ViralBlueprint(
            id = "bp_sideways_gravity",
            title = "What If Gravity Pulled Sideways for 24 Hours?",
            thumbnailText = "EVERYTHING FALLS EAST",
            thumbnailFrame = "Manhattan skyscrapers turned into sheer cliffs as buses, trees, and ocean water pour sideways across a misty sunset sky",
            openingHook = "At 9:00 AM, down becomes east. Every wall becomes a floor—and if you are outside, you have nothing left to grab.",
            archetype = "Physics Inversion",
            niche = "Cosmic & Dimensions",
            recommendedMinutes = 14
        ),
        ViralBlueprint(
            id = "bp_doubling_second",
            title = "What If One Second Lasted Twice as Long Every Second?",
            thumbnailText = "SECOND 30 = 1,000 YEARS",
            thumbnailFrame = "Person walking calmly past frozen rain and a suspended speeding train while a stopwatch glows 00:00:09",
            openingHook = "You check your watch. One second passes. Then two. By second thirty, you walk across a frozen ocean while empires turn to dust.",
            archetype = "Exponential Escalation",
            niche = "Rule-Breaking Powers",
            recommendedMinutes = 14
        ),
        ViralBlueprint(
            id = "bp_steal_gravity",
            title = "What If You Stole 1% of Earth's Gravity Every Hour?",
            thumbnailText = "HOUR 40: OCEANS LEAVE",
            thumbnailFrame = "Regular person sitting calmly on a rooftop while the entire Atlantic Ocean rises into giant silver spheres drifting into space",
            openingHook = "Hour one, you jump a little higher. Hour twenty, cars drift off highways. Hour sixty, the sky itself floats away.",
            archetype = "Physics Inversion",
            niche = "Cosmic & Dimensions",
            recommendedMinutes = 13
        )
    )

    fun autoDecideLengthAndFormat(title: String, niche: String): Pair<Int, String> {
        val low = "$title $niche".lowercase(Locale.US)
        return when {
            listOf("swap", "kid", "student", "school", "vs ", "country", "life", "24 hours", "day in").any { it in low } ->
                10 to "10m • 1-Rule Two-Worlds Duel (clears 8m mid-rolls at high completion)"
            listOf("history", "billion", "dimension", "universe", "galaxy", "every step", "every jump", "every punch", "twice").any { it in low } ->
                14 to "14m • Deep Escalation Cinema Epic (maximum session watch-time)"
            else ->
                12 to "12m • Hybrid Cinema-Diorama Feature"
        }
    }

    fun buildStage1ScriptPrompt(
        outlier: OutlierTopic?,
        blueprint: ViralBlueprint?,
        trend: TrendSignal?,
        customIdea: String,
        targetMinutes: Int,
        channelBrandName: String,
        visualMode: String
    ): String {
        val targetWords = targetMinutes * 155
        val sceneCount = (targetMinutes * 3).coerceIn(22, 48)
        val styleSpec = when (visualMode) {
            "mode1_toon" -> "MODE 1 TOON-3D DIORAMA: Clean cel-shaded 3D worlds with black outlines, comic thought bubbles, dashed sightlines, and 1-3 word bold pop-captions."
            "mode2_cinema" -> "MODE 2 CINEMA-3D ATMOSPHERIC: Realistic backlit PBR scenes, volumetric mist/embers, shallow depth-of-field, and clean top-center HUD counters."
            else -> "HYBRID MODE 2+1 (CINEMA-DIORAMA BLEND): Realistic backlit Mode-2 atmospheric 3D scenes (mist, embers, rim light, top-center HUD counters like 'STEP 28' or '4,500,000,000 YEARS AGO') BLENDED with Mode-1 visual clarity overlays (short comic thought-bubbles for internal reactions + punchy 1-3 word bold pop-captions on twist moments)."
        }

        val inspiration = when {
            trend != null -> {
                "UPCOMING TREND SIGNAL (${trend.source} • ${trend.trafficLabel} • ${trend.peakWindow}):\n" +
                    "- Signal Note: \"${trend.keyword}\"\n" +
                    "- Recommended Title: \"${trend.suggestedTitle}\"\n" +
                    "- Thumbnail Text Target: \"${trend.suggestedThumbText}\"\n" +
                    "TASK: Build an original, high-retention 3D script timed to catch this rising wave."
            }
            blueprint != null -> {
                "ENGINEERED ALL-IQ VIRAL BLUEPRINT:\n" +
                    "- Title: \"${blueprint.title}\"\n" +
                    "- Archetype: ${blueprint.archetype}\n" +
                    "- Thumbnail Text Target: \"${blueprint.thumbnailText}\"\n" +
                    "- Thumbnail Frame Target: ${blueprint.thumbnailFrame}\n" +
                    "- Seed Hook: \"${blueprint.openingHook}\""
            }
            outlier != null -> {
                val ageInfo = if (outlier.channelAgeDays >= 0) "${outlier.channelAgeDays}d old" else "small channel"
                "SMALL-CHANNEL BREAKOUT REFERENCE (DO NOT COPY DIRECTLY):\n" +
                    "- Breakout Title: \"${outlier.title}\"\n" +
                    "- Small Channel: ${outlier.channelName} (${formatCompact(outlier.subscribers)} subs, $ageInfo)\n" +
                    "- Video Performance: ${formatCompact(outlier.views)} views (${outlier.outlierScore}x breakout)\n" +
                    "TASK: Reverse-engineer WHY viewers clicked and stayed, then ALTER the mechanic into a fresher, higher-stakes 100% original concept."
            }
            else -> {
                "USER PREMISE: \"${customIdea.ifBlank { "What If Every Step You Took Was Twice as Heavy?" }}\""
            }
        }

        return """
You are the Head Director, Researcher & Retention Scriptwriter for "$channelBrandName", a breakout 3D long-form YouTube channel built with Vella Studio.

$inspiration

VISUAL STYLE LOCK:
$styleSpec

2026 ALGORITHM & ALL-IQ RETENTION RULES (EVERY RULE MANDATORY):
1. ZERO-JARGON TITLE (< 1.2s comprehension): Everyday physical words anyone (educated, uneducated, young, old) instantly feels—NO academic jargon in title or thumbnail.
2. FIRST 20s "1-RULE BET" HOOK: Deliver an instant visual shock in second 1, state the single unbreakable rule by second 8, and give viewers a mental bet/question by second 20 so they CANNOT click away.
3. 40-SECOND ATTENTION RESET + DUAL-VOICE ACTING:
   - Alternate a warm, calm documentary "narrator" with brief, witty 1-sentence "character" interjections (e.g. "ow, hot!", "hey, that's my shoe", "nope, nope, nope") every 3-5 scenes so it feels alive and human, never robotic AI slop.
4. ESCALATION LADDER (~$targetMinutes minutes / ~$targetWords words across $sceneCount scenes):
   Escalate stakes every 60-90 seconds from intimate human scale -> street/city -> national/ocean -> planetary/cosmic (or morning -> climax -> emotional twist for life swaps).
5. RECURRING EMOTIONAL MASCOT / PROP ANCHOR: Introduce ONE small, lovable recurring anchor (a patch of slime named Kevin, a stray dog, a folding chair, a cracked wristwatch, a tiffin box) and deliver a warm full-circle callback in the final 25 seconds to maximize 5-star viewer satisfaction and shares.
6. REAL FACT-CHECKED RESEARCH (NO FAKE CITATIONS): Include 3 to 6 real, verifiable scientific facts or real-world statistics as plain strings in the "sources" array (with honest uncertainty noted where science isn't settled). Never invent fake study names or fake URLs.
7. PACKAGING:
   - "thumbnailText": 2 to 5 ULTRA-BOLD UPPERCASE WORDS tucked cleanly in one empty sky/background corner.
   - "commentWarPrompt": One irresistible binary choice question (e.g., "Which side survives? Comment A or B").
   - "hookSummary": 3 punchy lines for the top of the YouTube description.
8. PURE SPOKEN NARRATION: Put ZERO stage directions or brackets inside "narration". Put visual overlays in "hudCounter", "thoughtBubble", and "popCaption".

OUTPUT FORMAT — RETURN ONLY VALID RAW JSON:
{
  "title": "What If ...?",
  "thumbnailText": "2 TO 5 WORDS",
  "thumbnailConcept": "Single dramatic 3D impact frame with clean empty corner for bold white text",
  "mascotAnchor": "e.g., Folding chair + tiny stray dog named Milo",
  "hookSummary": "3 crisp lines summarizing the 1-rule premise and stakes for the YouTube description.",
  "commentWarPrompt": "Who gives up first—or how far would YOU make it? Comment below!",
  "sources": [
    "Real physics/fact note 1 (verifiable source or physical constant)",
    "Real physics/fact note 2"
  ],
  "hooks": [
    "Hook 1 (strongest 20-second cold open with 1-rule bet)",
    "Hook 2",
    "Hook 3",
    "Hook 4",
    "Hook 5"
  ],
  "scenes": [
    {
      "sceneNumber": 1,
      "chapter": "The First Rule",
      "escalationLevel": "Level 1 - Street",
      "speaker": "narrator",
      "narration": "Pure spoken narration text only. Short punchy sentences.",
      "visualSummary": "Mode 2 atmospheric lighting + concrete 3D action + character pose",
      "cameraMove": "slow push-in / low-angle crane / orbital pan / whip-zoom",
      "sfxCue": "deep_bass_boom / sonic_crack / city_ambience / heartbeat_riser",
      "hudCounter": "STEP 1 • 75 KG",
      "thoughtBubble": "",
      "popCaption": "ONE RULE",
      "assetsNeeded": ["city_street", "yellow_taxi", "human_character"],
      "pauseAfterMs": 320
    }
  ]
}
        """.trimIndent()
    }

    fun buildYouTubeDescription(
        project: VellaProject,
        channelSnapshot: ChannelSnapshot?,
        brandName: String
    ): String {
        val todayStr = SimpleDateFormat("d MMMM yyyy", Locale.US).format(Date())
        val sb = StringBuilder()

        sb.appendLine(project.hookSummary.ifBlank { project.title })
        sb.appendLine()

        if (project.commentWarPrompt.isNotBlank()) {
            sb.appendLine("${project.commentWarPrompt} 👇")
            sb.appendLine()
        }

        val chapterLines = buildChapterLines(project)
        if (chapterLines.isNotEmpty()) {
            sb.appendLine("CHAPTERS")
            chapterLines.forEach { sb.appendLine(it) }
            sb.appendLine()
        }

        val related = channelSnapshot?.recentVideos.orEmpty().take(3)
        if (related.isNotEmpty()) {
            sb.appendLine("Watch next on $brandName:")
            related.forEach { v -> sb.appendLine("${v.title}: https://youtu.be/${v.videoId}") }
            sb.appendLine()
        }

        if (project.sketchfabCredits.isNotEmpty()) {
            sb.appendLine("3D Models (Sketchfab CC BY 4.0 / CC0):")
            sb.appendLine(project.sketchfabCredits.joinToString(", "))
            sb.appendLine()
        }

        if (project.sources.isNotEmpty()) {
            sb.appendLine("Research & Sources (checked $todayStr):")
            project.sources.forEach { src -> sb.appendLine("- $src") }
            sb.appendLine()
        }

        sb.appendLine("Note: Characters and scenarios are fictionalized thought experiments checked against real physics and public data; where science is uncertain, we state it clearly. All scenes are custom 3D animation (HDRIs & select CC0 props powered by Poly Haven: https://polyhaven.com). Narration: AI voice.")
        sb.appendLine()
        val cleanTag = brandName.lowercase(Locale.US).replace(Regex("[^a-z0-9]"), "")
        sb.append("#whatif #3danimation #$cleanTag")
        return sb.toString().trim()
    }

    private fun buildChapterLines(project: VellaProject): List<String> {
        val out = mutableListOf<String>()
        val timingByScene = project.audioTimeline.associateBy { it.sceneNumber }
        var estSec = 0L
        var lastChapter = ""
        project.scenes.forEach { sc ->
            val cleanChap = sc.chapter.replace(Regex("^\\d+:\\d+\\s*"), "").trim()
            val sec = timingByScene[sc.sceneNumber]?.startMs?.div(1000L) ?: estSec
            if (cleanChap.isNotBlank() && !cleanChap.equals(lastChapter, true)) {
                val ts = if (out.isEmpty()) 0L else sec
                out.add("${formatChapterSec(ts)} $cleanChap")
                lastChapter = cleanChap
            }
            val words = sc.narration.split(Regex("\\s+")).count { it.isNotBlank() }
            estSec += ((words / 2.6).toLong()).coerceAtLeast(4L)
        }
        return out.take(14)
    }

    private fun formatChapterSec(sec: Long): String {
        val m = sec / 60L
        val s = sec % 60L
        return String.format(Locale.US, "%d:%02d", m, s)
    }

    fun buildChannelAnalystPrompt(
        brandName: String,
        snapshot: ChannelSnapshot?,
        manualCtr: String,
        manualAvd: String,
        manualDropoff: String,
        topTrends: List<TrendSignal>,
        topBreakouts: List<OutlierTopic>
    ): String {
        val chanBlock = if (snapshot != null && snapshot.handleOrUrl.isNotBlank()) {
            val vidLines = snapshot.recentVideos.take(8).joinToString("\n") { v ->
                "- \"${v.title}\" | ${formatCompact(v.views)} views | ${v.durationSec / 60}m ${v.durationSec % 60}s | ${v.publishedLabel}"
            }
            """
LIVE CHANNEL SNAPSHOT ($brandName • ${snapshot.handleOrUrl}):
- Subscribers: ${formatCompact(snapshot.subscribers)} | Total Uploads: ${snapshot.videoCount} | Joined: ${snapshot.joinedDate.ifBlank { "Recent" }}
- Recent Uploads:
${vidLines.ifBlank { "(No public videos uploaded yet)" }}
            """.trimIndent()
        } else {
            "CHANNEL STATUS: Pre-launch ($brandName is brand new — 0 uploads so far). Design the optimal 3-video launch sequence to trigger YouTube's seed cohort expansion."
        }

        val studioBlock = buildString {
            if (manualCtr.isNotBlank()) appendLine("- Latest Video CTR: $manualCtr")
            if (manualAvd.isNotBlank()) appendLine("- Average View Duration: $manualAvd")
            if (manualDropoff.isNotBlank()) appendLine("- Main Retention Drop-Off / Notes: $manualDropoff")
        }.ifBlank { "- Private YouTube Studio metrics not entered yet." }

        val trendLines = topTrends.take(4).joinToString("\n") { "- ${it.suggestedTitle} (${it.source} • ${it.peakWindow})" }
        val breakoutLines = topBreakouts.take(4).joinToString("\n") { "- \"${it.title}\" (${it.outlierScore}x on ${formatCompact(it.subscribers)} subs)" }

        return """
You are the Chief Growth Strategist & Algorithm Analyst for "$brandName" (Hybrid Mode 2+1 3D Channel).

$chanBlock

PRIVATE YOUTUBE STUDIO METRICS (USER-REPORTED):
$studioBlock

RISING UPCOMING TRENDS:
${trendLines.ifBlank { "- None cached yet" }}

SMALL-CHANNEL BREAKOUT COMPETITORS:
${breakoutLines.ifBlank { "- None cached yet" }}

GIVE ME AN EXACT, ZERO-FLUFF ACTION PLAN (NO GENERIC YOUTUBER ADVICE):
1. DIAGNOSIS: Identify what is holding CTR or retention back (or for a brand-new channel, exact first-10-days launch rules).
2. RESCUE FIX (if videos exist): Give 2 sharper replacement titles + 2–5 word thumbnail texts for the weakest video.
3. NEXT 3 EXACT VIDEOS TO MAKE: For each video provide:
   - Exact zero-jargon Title
   - Optimal Runtime (9–11m Two-Worlds Swap vs 12–16m Physics Epic) and WHY
   - 2–5 word Thumbnail Text + single 3D frame
   - Recurring emotional mascot + 20-second 1-Rule Bet opening
4. POSTING CADENCE & BINGE LINK: Exact end-screen bridge connecting Video 1 -> Video 2 -> Video 3.
        """.trimIndent()
    }

    private fun extractStringListSafe(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val obj = arr.optJSONObject(i)
            val txt = if (obj != null) {
                val vals = mutableListOf<String>()
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val v = obj.optString(keys.next(), "").trim()
                    if (v.isNotBlank()) vals.add(v)
                }
                vals.joinToString(" — ")
            } else {
                arr.optString(i, "").trim()
            }
            txt.takeIf { it.isNotBlank() }
        }
    }

    fun parseStage1Response(
        rawText: String,
        niche: String,
        sourceOutlierTitle: String,
        voiceId: String,
        visualMode: String,
        targetMinutes: Int
    ): Result<VellaProject> = runCatching {
        val root = parseJsonLenient(rawText)
            ?: throw IllegalArgumentException("Could not find valid JSON in pasted text. Copy Gemini Pro's full JSON block.")
        val title = root.optString("title", "").trim()
        if (title.isBlank()) throw IllegalArgumentException("Missing 'title' field in JSON.")

        val thumbText = root.optString("thumbnailText", "").trim().ifBlank { title.take(24).uppercase(Locale.US) }
        val thumbConcept = root.optString("thumbnailConcept", "").trim()
        val mascot = root.optString("mascotAnchor", "").trim()
        val commentPrompt = root.optString("commentWarPrompt", "").trim()
        val hookSummary = root.optString("hookSummary", "").trim()

        val hooks = extractStringListSafe(root.optJSONArray("hooks"))
        val sources = extractStringListSafe(root.optJSONArray("sources"))

        val scenesArr = root.optJSONArray("scenes") ?: throw IllegalArgumentException("Missing 'scenes' array in JSON.")
        if (scenesArr.length() == 0) throw IllegalArgumentException("'scenes' array is empty.")

        val scenes = (0 until scenesArr.length()).mapNotNull { idx ->
            val s = scenesArr.optJSONObject(idx) ?: return@mapNotNull null
            val nar = s.optString("narration", "").trim()
            if (nar.isBlank()) return@mapNotNull null
            val assets = extractStringListSafe(s.optJSONArray("assetsNeeded"))
            val spk = s.optString("speaker", "narrator").lowercase(Locale.US).trim()
                .let { if (it == "character") "character" else "narrator" }
            ScriptScene(
                sceneNumber = s.optInt("sceneNumber", idx + 1),
                chapter = s.optString("chapter", "Scene ${idx + 1}").trim(),
                escalationLevel = s.optString("escalationLevel", "").trim(),
                narration = nar,
                visualSummary = s.optString("visualSummary", "").trim(),
                cameraMove = s.optString("cameraMove", "slow push-in").trim(),
                sfxCue = s.optString("sfxCue", "ambient_hum").trim(),
                assetsNeeded = assets,
                pauseAfterMs = s.optInt("pauseAfterMs", 350).coerceIn(100, 2000),
                speaker = spk,
                hudCounter = s.optString("hudCounter", "").trim(),
                thoughtBubble = s.optString("thoughtBubble", "").trim(),
                popCaption = s.optString("popCaption", "").trim()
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
            rawScriptJson = exportProjectScriptJson(title, thumbText, thumbConcept, voiceId, 1.0f, visualMode, scenes),
            visualMode = visualMode,
            targetMinutes = targetMinutes,
            mascotAnchor = mascot,
            commentWarPrompt = commentPrompt,
            sources = sources,
            hookSummary = hookSummary
        )
    }

    fun exportProjectScriptJson(
        title: String,
        thumbnailText: String,
        thumbnailConcept: String,
        voiceId: String,
        voiceSpeed: Float,
        visualMode: String = "hybrid_m2_m1",
        scenes: List<ScriptScene>
    ): String {
        val arr = JSONArray()
        scenes.forEach { s ->
            arr.put(
                JSONObject()
                    .put("sceneNumber", s.sceneNumber)
                    .put("chapter", s.chapter)
                    .put("escalationLevel", s.escalationLevel)
                    .put("speaker", s.speaker)
                    .put("narration", s.narration)
                    .put("visualSummary", s.visualSummary)
                    .put("cameraMove", s.cameraMove)
                    .put("sfxCue", s.sfxCue)
                    .put("hudCounter", s.hudCounter)
                    .put("thoughtBubble", s.thoughtBubble)
                    .put("popCaption", s.popCaption)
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
            .put("visualMode", visualMode)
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


    fun buildStage2BlueprintPrompt(project: VellaProject): String {
        val timings = project.audioTimeline.associateBy { it.sceneNumber }
        val sceneLines = project.scenes.take(36).joinToString("\n") { sc ->
            val durSec = timings[sc.sceneNumber]?.durationMs?.div(1000.0)
                ?: (sc.narration.split(Regex("\\s+")).count { it.isNotBlank() } / 2.6).coerceAtLeast(3.5)
            "Scene #${sc.sceneNumber} (${String.format(Locale.US, "%.1f", durSec)}s) | Speaker: ${sc.speaker} | HUD: \"${sc.hudCounter}\" | Pop: \"${sc.popCaption}\" | Bubble: \"${sc.thoughtBubble}\" | Shot: ${sc.visualSummary} | Assets: ${sc.assetsNeeded.joinToString()}"
        }
        return """
You are the 3D Cinematographer & Blender Scene Director for Vella Studio (Blender 4.2 LTS Hybrid Mode 2+1 Engine).
Do NOT write Python/bpy code. Return ONLY a strict declarative JSON blueprint that our verified Blender 4.2 LTS engine renders without version errors.

PROJECT: "${project.title}"
VISUAL MODE: ${project.visualMode}
THUMBNAIL TEXT: "${project.thumbnailText}"
MASCOT ANCHOR: "${project.mascotAnchor.ifBlank { "None" }}"

ALLOWED ENVIRONMENT TYPES:
"city_street", "desert_lava", "ocean_storm", "mountain_peak", "deep_space", "classroom_swap", "rooftop_skyline"

ALLOWED LIGHTING / MOOD PRESETS:
"backlit_embers", "golden_haze", "storm_blue", "cosmic_void", "daylight_crisp", "crimson_apocalypse"

ALLOWED PROCEDURAL HERO / PROP ARCHETYPES (all 16 implemented; optional Poly Haven query supported):
"human_standing", "human_running", "human_chair", "folding_chair", "yellow_taxi", "city_bus", "skyscraper_cluster", "shockwave_ring", "giant_raindrop", "giant_ant", "dinosaur_silhouette", "planet_earth", "glowing_moon", "asteroid_fireball", "school_desk", "tiffin_box"

ALLOWED CAMERA PRESETS:
"slow_push_in", "low_angle_crane", "orbital_pan", "whip_zoom", "static_dramatic", "dolly_right"

SCENES & EXACT TIMING:
$sceneLines

OUTPUT FORMAT — RETURN ONLY VALID RAW JSON:
{
  "projectId": "${project.id}",
  "visualMode": "${project.visualMode}",
  "fps": 24,
  "thumbnailScene": 1,
  "thumbnailText": "${project.thumbnailText}",
  "scenes": [
    {
      "sceneNumber": 1,
      "durationSec": 6.5,
      "environment": "city_street",
      "mood": "backlit_embers",
      "hdriQuery": "sunset urban",
      "polyHavenPropQuery": "wooden chair",
      "cameraPreset": "slow_push_in",
      "toonOutlines": true,
      "embersIntensity": 0.7,
      "hazeDensity": 0.45,
      "hudCounter": "STEP 1 • 75 KG",
      "popCaption": "ONE RULE",
      "thoughtBubble": "",
      "sfxCue": "deep_bass_boom",
      "objects": [
        {"type": "human_chair", "pos": [0.0, 0.0, 0.0], "scale": 1.0, "anim": "idle_bob"},
        {"type": "shockwave_ring", "pos": [0.0, 0.0, 0.2], "scale": 1.5, "anim": "expand_blast"}
      ]
    }
  ]
}
        """.trimIndent()
    }

    fun buildAutoStarterBlueprint(project: VellaProject): String {
        val timings = project.audioTimeline.associateBy { it.sceneNumber }
        val scenesArr = JSONArray()
        project.scenes.forEach { sc ->
            val low = "${sc.visualSummary} ${sc.narration} ${sc.assetsNeeded.joinToString()}".lowercase(Locale.US)
            val env = when {
                listOf("space", "moon", "sun", "galaxy", "universe", "planet", "black hole", "star").any { it in low } -> "deep_space"
                listOf("ocean", "sea", "wave", "whale", "water", "atlantic").any { it in low } -> "ocean_storm"
                listOf("mountain", "everest", "snow", "cliff", "peak").any { it in low } -> "mountain_peak"
                listOf("lava", "volcano", "fire", "asteroid", "desert").any { it in low } -> "desert_lava"
                listOf("school", "class", "desk", "tiffin", "japan", "india", "kid").any { it in low } -> "classroom_swap"
                else -> "city_street"
            }
            val mood = when (env) {
                "deep_space" -> "cosmic_void"
                "desert_lava" -> "backlit_embers"
                "ocean_storm" -> "storm_blue"
                "classroom_swap" -> "daylight_crisp"
                else -> "golden_haze"
            }
            val cam = when {
                "orbit" in sc.cameraMove.lowercase(Locale.US) -> "orbital_pan"
                "crane" in sc.cameraMove.lowercase(Locale.US) -> "low_angle_crane"
                "zoom" in sc.cameraMove.lowercase(Locale.US) -> "whip_zoom"
                else -> "slow_push_in"
            }
            val objs = JSONArray()
            if (env == "deep_space") {
                objs.put(JSONObject().put("type", "planet_earth").put("pos", JSONArray(listOf(0.0, 6.0, 0.0))).put("scale", 2.2).put("anim", "slow_spin"))
                objs.put(JSONObject().put("type", "glowing_moon").put("pos", JSONArray(listOf(-4.5, 9.0, 2.0))).put("scale", 0.9).put("anim", "slow_spin"))
            } else if (env == "classroom_swap") {
                objs.put(JSONObject().put("type", "human_standing").put("pos", JSONArray(listOf(-1.1, 0.2, 0.0))).put("scale", 0.85).put("anim", "idle_bob"))
                objs.put(JSONObject().put("type", "school_desk").put("pos", JSONArray(listOf(0.8, 0.6, 0.0))).put("scale", 1.0).put("anim", "idle_bob"))
                objs.put(JSONObject().put("type", "tiffin_box").put("pos", JSONArray(listOf(0.8, 0.6, 0.82))).put("scale", 1.0).put("anim", "idle_bob"))
            } else {
                val hero = when {
                    "chair" in low -> "human_chair"
                    "run" in low || "speed" in low -> "human_running"
                    else -> "human_standing"
                }
                objs.put(JSONObject().put("type", hero).put("pos", JSONArray(listOf(0.0, 0.0, 0.0))).put("scale", 1.0).put("anim", "idle_bob"))
                if ("dinosaur" in low || "t-rex" in low) {
                    objs.put(JSONObject().put("type", "dinosaur_silhouette").put("pos", JSONArray(listOf(2.8, 1.5, 0.0))).put("scale", 1.5).put("anim", "idle_bob"))
                } else if ("ant" in low) {
                    objs.put(JSONObject().put("type", "giant_ant").put("pos", JSONArray(listOf(2.2, 1.8, 0.0))).put("scale", 1.4).put("anim", "idle_bob"))
                } else if ("rain" in low || "drop" in low) {
                    objs.put(JSONObject().put("type", "giant_raindrop").put("pos", JSONArray(listOf(0.0, 1.5, 4.5))).put("scale", 1.4).put("anim", "drop_slam"))
                } else if ("taxi" in low || "car" in low || "bus" in low || env == "city_street") {
                    objs.put(JSONObject().put("type", "yellow_taxi").put("pos", JSONArray(listOf(2.6, 2.2, 0.0))).put("scale", 1.0).put("anim", "drive_past"))
                }
                if (listOf("shock", "crack", "boom", "explode", "punch", "step", "impact", "bomb").any { it in low }) {
                    objs.put(JSONObject().put("type", "shockwave_ring").put("pos", JSONArray(listOf(0.0, 0.0, 0.25))).put("scale", 1.6).put("anim", "expand_blast"))
                }
            }
            val durSec = timings[sc.sceneNumber]?.durationMs?.div(1000.0)
                ?: (sc.narration.split(Regex("\\s+")).count { it.isNotBlank() } / 2.6).coerceIn(3.5, 18.0)

            scenesArr.put(
                JSONObject()
                    .put("sceneNumber", sc.sceneNumber)
                    .put("durationSec", Math.round(durSec * 10.0) / 10.0)
                    .put("environment", env)
                    .put("mood", mood)
                    .put("hdriQuery", if (env == "deep_space") "" else "sunset")
                    .put("polyHavenPropQuery", "")
                    .put("cameraPreset", cam)
                    .put("toonOutlines", project.visualMode != "mode2_cinema")
                    .put("embersIntensity", if (mood == "backlit_embers" || env == "desert_lava") 0.85 else 0.35)
                    .put("hazeDensity", 0.45)
                    .put("hudCounter", sc.hudCounter)
                    .put("popCaption", sc.popCaption)
                    .put("thoughtBubble", sc.thoughtBubble)
                    .put("sfxCue", sc.sfxCue.ifBlank { "ambient_hum" })
                    .put("objects", objs)
            )
        }
        return JSONObject()
            .put("projectId", project.id)
            .put("visualMode", project.visualMode)
            .put("fps", 24)
            .put("thumbnailScene", 1)
            .put("thumbnailText", project.thumbnailText)
            .put("scenes", scenesArr)
            .toString(2)
    }

    fun validateStage2Blueprint(rawText: String, projectId: String): Result<String> = runCatching {
        val root = parseJsonLenient(rawText)
            ?: throw IllegalArgumentException("Could not find valid JSON in pasted Stage 2 blueprint.")
        val arr = root.optJSONArray("scenes")
            ?: throw IllegalArgumentException("Blueprint JSON is missing 'scenes' array.")
        if (arr.length() == 0) throw IllegalArgumentException("Blueprint 'scenes' array is empty.")
        root.put("projectId", projectId)
        root.toString(2)
    }

    fun buildQaReviewPrompt(project: VellaProject): String = """
I am attaching the 4x4 Visual QA Contact Sheet (qa_contact_sheet.png) rendered by Vella Studio's Blender 4.2 LTS Hybrid Mode 2+1 engine for "${project.title}".

INSPECT EVERY TILE CAREFULLY:
1. Check for dark/unreadable frames, camera clipping, or subjects too small/off-center.
2. Check HUD counter legibility, Mode-1 pop-caption contrast, and scale drama.
3. Return an updated, corrected Stage 2 scene_blueprint.json ONLY for the weak scenes (keeping the exact same schema) so I can re-render cleanly before final 1080p export.
    """.trimIndent()


    fun parseScoutedAssetKeys(manifestJson: String): List<Triple<String, String, String>> = runCatching {
        if (manifestJson.isBlank()) return emptyList()
        val assets = JSONObject(manifestJson).optJSONObject("assets") ?: return emptyList()
        val out = mutableListOf<Triple<String, String, String>>()
        val keys = assets.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            val m = assets.optJSONObject(k) ?: continue
            out.add(Triple(k, m.optString("name", k), m.optString("author", "Sketchfab")))
        }
        out
    }.getOrDefault(emptyList())

    fun buildNeon3DDirectorPrompt(project: VellaProject): String {
        val timings = project.audioTimeline.associateBy { it.sceneNumber }
        val scouted = parseScoutedAssetKeys(project.assetsManifestJson)
        val assetLines = if (scouted.isNotEmpty()) {
            scouted.joinToString("\n") { (k, name, author) -> "- \"$k\" -> Real Sketchfab GLB: $name (by $author)" }
        } else {
            "- Run Step 1 (Scout Real 3D Models) first so real Sketchfab asset keys appear here."
        }
        val sceneLines = project.scenes.joinToString("\n") { sc ->
            val durSec = timings[sc.sceneNumber]?.durationMs?.div(1000.0)
                ?: (sc.narration.split(Regex("\\s+")).count { it.isNotBlank() } / 2.6).coerceAtLeast(3.5)
            "Scene #${sc.sceneNumber} (${String.format(Locale.US, "%.1f", durSec)}s) | HUD: \"${sc.hudCounter}\" | Pop: \"${sc.popCaption}\" | Shot: ${sc.visualSummary} | Assets: ${sc.assetsNeeded.joinToString()}"
        }

        return """
You are the Lead 3D Blender 4.2 LTS Director for Vella Studio (Kaggle Cloud GPU Cycles CUDA Engine).
Write ONLY ONE complete, clean Python file named `direct_scenes.py` defining `def build_scene(stage, scene_num, total_frames):`.

DO NOT build stickmen or raw cubes for characters/vehicles—use ONLY the real downloaded Sketchfab 3D models below via `stage.spawn(...)`. Every Sketchfab model is automatically scale-normalized to `height_m` meters with its bottom snapped cleanly to `Z = 0`!

VERIFIED DOWNLOADED SKETCHFAB 3D ASSETS (use exact keys):
$assetLines

AVAILABLE `stage` API (100% Blender 4.2 LTS CUDA safe):
- `stage.set_environment(mood="golden_haze", hdri_query="sunset urban", ground="asphalt", haze=0.012)`
  moods: "golden_haze", "backlit_embers", "storm_blue", "cosmic_void", "daylight_crisp", "crimson_apocalypse", "warm_interior"
  grounds: "asphalt", "grass", "desert", "ocean", "wood_floor", "lava", "none"
- `obj = stage.spawn(asset_key, loc=(x, y, z), rot_deg=(rx, ry, rz), height_m=1.75)` -> returns root Blender object (or None if missing)
- `stage.animate_move(obj, end_loc=(x, y, z), start_frame=1, end_frame=total_frames)`
- `stage.animate_rotate(obj, end_rot_deg=(rx, ry, rz), start_frame=1, end_frame=total_frames)`
- `stage.animate_scale(obj, end_scale=2.0, start_frame=1, end_frame=total_frames)`
- `stage.add_glow_aura(loc=(x, y, z), radius=0.8, color=(1.0, 0.35, 0.05), strength=12.0, expand_to=3.0, total_frames=total_frames)`
- `stage.add_embers(count=35, color=(1.0, 0.55, 0.12), total_frames=total_frames)`
- `stage.add_melting_puddle(loc=(x, y, 0.02), radius=1.8, color=(1.0, 0.32, 0.04), total_frames=total_frames)`
- `stage.add_hero_light(loc=(x, y, z), energy=800.0, color=(1.0, 0.72, 0.45), size=3.0)`
- `stage.set_camera(start_loc=(x, y, z), end_loc=(x, y, z), target=(tx, ty, tz), lens=35.0, dof_fstop=2.8, total_frames=total_frames)`

PROJECT: "${project.title}"
MASCOT ANCHOR: "${project.mascotAnchor}"

SCENES TO DIRECT:
$sceneLines

RULES:
1. Handle EVERY scene number cleanly (`if scene_num == 1: ... elif scene_num == 2: ... else: ...`).
2. Frame hero subjects close and dramatic (camera 2.5m to 7m away, aimed at subject's chest/focal point, shallow DOF `dof_fstop=2.8`, warm rim backlight).
3. Never leave the camera inside a wall or looking at empty ground.
4. Return ONLY valid Python code (inside ```python ... ``` or raw).
        """.trimIndent()
    }

    fun buildStarterDirectScriptPy(project: VellaProject): String {
        val scouted = parseScoutedAssetKeys(project.assetsManifestJson).map { it.first }
        val fallbackKey = scouted.firstOrNull().orEmpty().replace("\"", "")
        val fbPy = if (fallbackKey.isNotBlank()) "\"$fallbackKey\"" else ""
        val sb = StringBuilder()
        sb.appendLine("# Auto-generated Vella Studio Real-3D Starter Choreography (uses real Sketchfab GLBs)")
        sb.appendLine("def build_scene(stage, scene_num, total_frames):")
        sb.appendLine("    scene_assets = {")
        project.scenes.forEach { sc ->
            val matched = sc.assetsNeeded.filter { it in scouted }.ifEmpty {
                if (fallbackKey.isNotBlank()) listOf(fallbackKey) else emptyList()
            }
            val pyList = matched.joinToString(", ") { "\"${it.replace("\"", "")}\"" }
            val low = "${sc.visualSummary} ${sc.narration}".lowercase(Locale.US)
            val (mood, hdri, ground) = when {
                listOf("space", "moon", "sun", "orbit", "galaxy").any { it in low } -> Triple("cosmic_void", "", "none")
                listOf("ocean", "sea", "water", "wave").any { it in low } -> Triple("storm_blue", "overcast", "ocean")
                listOf("kitchen", "room", "desk", "mug", "coffee", "indoor", "school", "class").any { it in low } -> Triple("warm_interior", "studio", "wood_floor")
                listOf("lava", "melt", "fire", "heat", "hot", "boiling", "plasma", "glow").any { it in low } -> Triple("backlit_embers", "sunset", "lava")
                else -> Triple("golden_haze", "sunset urban", "asphalt")
            }
            sb.appendLine("        ${sc.sceneNumber}: (\"$mood\", \"$hdri\", \"$ground\", [$pyList]),")
        }
        sb.appendLine("    }")
        sb.appendLine("    mood, hdri, ground, keys = scene_assets.get(scene_num, (\"golden_haze\", \"sunset\", \"asphalt\", [$fbPy]))")
        sb.appendLine("    stage.set_environment(mood=mood, hdri_query=hdri, ground=ground, haze=0.01)")
        sb.appendLine("    placements = [(0.0, 0.0, 0.0, 1.75), (2.2, 1.4, 0.0, 1.5), (-2.1, 1.6, 0.0, 1.4), (0.0, 3.8, 0.0, 3.2)]")
        sb.appendLine("    for idx, key in enumerate(keys[:4]):")
        sb.appendLine("        px, py, pz, hm = placements[idx]")
        sb.appendLine("        low_k = key.lower()")
        sb.appendLine("        if any(t in low_k for t in ('mug', 'cup', 'cube', 'pip', 'watch', 'phone', 'tiffin', 'coin', 'key')):")
        sb.appendLine("            hm = 0.35")
        sb.appendLine("        elif any(t in low_k for t in ('building', 'skyscraper', 'tower', 'house', 'bridge')):")
        sb.appendLine("            hm = 6.5")
        sb.appendLine("        elif any(t in low_k for t in ('car', 'taxi', 'truck', 'bus', 'tank', 'plane')):")
        sb.appendLine("            hm = 1.8")
        sb.appendLine("        obj = stage.spawn(key, loc=(px, py, pz), rot_deg=(0.0, 0.0, -25.0 + idx * 30.0), height_m=hm)")
        sb.appendLine("        if obj is not None and idx == 0:")
        sb.appendLine("            stage.animate_rotate(obj, end_rot_deg=(0.0, 0.0, -10.0), start_frame=1, end_frame=total_frames)")
        sb.appendLine("    if mood in ('backlit_embers', 'crimson_apocalypse'):")
        sb.appendLine("        stage.add_embers(count=36, total_frames=total_frames)")
        sb.appendLine("        stage.add_melting_puddle(loc=(0.0, 0.0, 0.02), radius=1.9, total_frames=total_frames)")
        sb.appendLine("    stage.add_hero_light(loc=(2.5, -3.0, 3.5), energy=900.0)")
        sb.appendLine("    cam_variants = [")
        sb.appendLine("        ((0.4, -5.2, 1.7), (0.1, -3.5, 1.5), (0.0, 0.0, 1.0)),")
        sb.appendLine("        ((-2.6, -4.6, 1.4), (1.8, -4.4, 1.6), (0.0, 0.3, 1.0)),")
        sb.appendLine("        ((1.8, -5.8, 0.7), (0.8, -4.0, 2.4), (0.0, 0.0, 1.1)),")
        sb.appendLine("    ]")
        sb.appendLine("    s_loc, e_loc, tgt = cam_variants[scene_num % len(cam_variants)]")
        sb.appendLine("    stage.set_camera(start_loc=s_loc, end_loc=e_loc, target=tgt, lens=35.0, dof_fstop=2.8, total_frames=total_frames)")
        return sb.toString()
    }

    fun cleanPythonFromLlm(raw: String): String {
        val m = Regex("```(?:python|py)?\\s*([\\s\\S]*?)```", RegexOption.IGNORE_CASE).find(raw)
        return (m?.groupValues?.getOrNull(1) ?: raw).trim()
    }

    fun buildNeonVisionQaPrompt(project: VellaProject): String = """
I am attaching the Kaggle Cloud GPU Visual QA Contact Sheet (`qa_contact_sheet.png`) rendered with our real Sketchfab 3D models in Blender 4.2 LTS for "${project.title}".

ACT AS MY SLOT-STUDIO VISUAL DIRECTOR:
1. Inspect every numbered tile for bad framing, clipped models, dark lighting, floating props, or boring angles.
2. Output the FULL improved `direct_scenes.py` file (`def build_scene(stage, scene_num, total_frames):`) fixing every weak scene so I can paste it back into Vella Studio and render the final 3D MP4!
    """.trimIndent()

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
