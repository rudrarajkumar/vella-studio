package com.vella.studio.data

data class OutlierTopic(
    val videoId: String,
    val title: String,
    val channelName: String,
    val channelUrl: String,
    val views: Long,
    val subscribers: Long,
    val durationSec: Int,
    val publishedLabel: String,
    val outlierScore: Double,
    val niche: String,
    val videoCount: Int = 0,
    val joinedDate: String = "",
    val channelAgeDays: Int = -1,
    val isNewChannel: Boolean = false,
    val allIqScore: Int = 0
)

data class ViralBlueprint(
    val id: String,
    val title: String,
    val thumbnailText: String,
    val thumbnailFrame: String,
    val openingHook: String,
    val archetype: String,
    val niche: String
)

data class ScriptScene(
    val sceneNumber: Int,
    val chapter: String,
    val escalationLevel: String,
    val narration: String,
    val visualSummary: String,
    val cameraMove: String,
    val sfxCue: String,
    val assetsNeeded: List<String>,
    val pauseAfterMs: Int = 350
)

data class SceneAudioTiming(
    val sceneNumber: Int,
    val startMs: Long,
    val endMs: Long,
    val durationMs: Long
)

data class VellaProject(
    val id: String,
    val createdAtMs: Long,
    val niche: String,
    val sourceOutlierTitle: String,
    val title: String,
    val thumbnailText: String,
    val thumbnailConcept: String,
    val hooks: List<String>,
    val selectedHookIndex: Int = 0,
    val scenes: List<ScriptScene>,
    val voiceId: String = "bm_george",
    val voiceSpeed: Float = 1.0f,
    val rawScriptJson: String = "",
    val audioTimeline: List<SceneAudioTiming> = emptyList(),
    val audioDownloadUrl: String = "",
    val audioEngineUsed: String = ""
)

data class CloudRunInfo(
    val runId: Long,
    val status: String,
    val conclusion: String,
    val htmlUrl: String
)

data class StudioSettings(
    val githubRepo: String = "",
    val githubToken: String = "",
    val defaultVoice: String = "bm_george",
    val renderBackend: String = "github_parallel"
)
