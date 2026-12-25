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

data class TrendSignal(
    val id: String,
    val keyword: String,
    val source: String,
    val trafficLabel: String,
    val suggestedTitle: String,
    val suggestedThumbText: String,
    val suggestedMinutes: Int,
    val formatLabel: String,
    val peakWindow: String
)

data class ViralBlueprint(
    val id: String,
    val title: String,
    val thumbnailText: String,
    val thumbnailFrame: String,
    val openingHook: String,
    val archetype: String,
    val niche: String,
    val recommendedMinutes: Int = 13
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
    val pauseAfterMs: Int = 350,
    val speaker: String = "narrator",
    val hudCounter: String = "",
    val thoughtBubble: String = "",
    val popCaption: String = ""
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
    val audioEngineUsed: String = "",
    val visualMode: String = "hybrid_m2_m1",
    val targetMinutes: Int = 12,
    val mascotAnchor: String = "",
    val commentWarPrompt: String = "",
    val sources: List<String> = emptyList(),
    val hookSummary: String = "",
    val sceneBlueprintJson: String = "",
    val directScriptPy: String = "",
    val assetsManifestJson: String = "",
    val sketchfabCredits: List<String> = emptyList(),
    val qaSheetUrl: String = "",
    val videoDownloadUrl: String = "",
    val thumbnailPreviewUrl: String = "",
    val renderSummary: String = "",
    val renderSyncedAtMs: Long = 0L
)

data class RenderSyncResult(
    val qaSheetUrl: String = "",
    val videoDownloadUrl: String = "",
    val thumbnailPreviewUrl: String = "",
    val audioDownloadUrl: String = "",
    val audioTimeline: List<SceneAudioTiming> = emptyList(),
    val assetsManifestJson: String = "",
    val sketchfabCredits: List<String> = emptyList(),
    val summary: String = "",
    val syncedAtMs: Long = System.currentTimeMillis()
)

data class ChannelVideoStat(
    val videoId: String,
    val title: String,
    val views: Long,
    val publishedLabel: String,
    val durationSec: Int
)

data class ChannelSnapshot(
    val channelName: String = "",
    val handleOrUrl: String = "",
    val subscribers: Long = 0L,
    val videoCount: Int = 0,
    val joinedDate: String = "",
    val recentVideos: List<ChannelVideoStat> = emptyList(),
    val lastCheckedMs: Long = 0L
)

data class CloudRunInfo(
    val runId: Long,
    val status: String,
    val conclusion: String,
    val htmlUrl: String,
    val activeStep: String = ""
)

data class StudioSettings(
    val githubRepo: String = "",
    val githubToken: String = "",
    val geminiApiKey: String = "",
    val defaultVoice: String = "bm_george",
    val renderBackend: String = "kaggle_dual_t4",
    val visualMode: String = "hybrid_m2_m1",
    val channelBrandName: String = "Rulorium",
    val channelHandleOrUrl: String = ""
)
