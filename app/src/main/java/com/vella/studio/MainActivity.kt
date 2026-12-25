package com.vella.studio

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vella.studio.data.*
import com.vella.studio.ui.*
import kotlinx.coroutines.launch

private const val DEFAULT_GITHUB_REPO = "rudrarajkumar/vella-studio"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            VellaStudioTheme {
                VellaStudioApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VellaStudioApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var tab by remember { mutableIntStateOf(0) }
    var settings by remember { mutableStateOf(VellaStore.loadSettings(context, DEFAULT_GITHUB_REPO)) }
    var outliers by remember { mutableStateOf(VellaStore.loadOutliers(context)) }
    var projects by remember { mutableStateOf(VellaStore.loadProjects(context)) }
    var selectedNiche by remember { mutableStateOf("Physics Escalation") }
    var selectedOutlier by remember { mutableStateOf<OutlierTopic?>(outliers.firstOrNull()) }
    var activeProjectId by remember { mutableStateOf(projects.firstOrNull()?.id) }
    var isScanning by remember { mutableStateOf(false) }
    var scoutNote by remember { mutableStateOf("") }

    val activeProject = remember(projects, activeProjectId) {
        projects.firstOrNull { it.id == activeProjectId } ?: projects.firstOrNull()
    }

    LaunchedEffect(settings.githubRepo) {
        val cloud = YouTubeOutlierScout.fetchCloudDailyOutliers(settings.githubRepo)
        if (cloud.isNotEmpty()) {
            outliers = cloud
            VellaStore.saveOutliers(context, cloud)
            if (selectedOutlier == null) selectedOutlier = cloud.firstOrNull()
            scoutNote = "Synced ${cloud.size} daily viral outliers from cloud."
        }
    }

    val tabs = remember {
        listOf(
            "Scout" to Icons.Rounded.Explore,
            "Script" to Icons.Rounded.EditNote,
            "Audio" to Icons.Rounded.GraphicEq,
            "Studio" to Icons.Rounded.Settings
        )
    }

    Scaffold(
        containerColor = VellaColors.Bg,
        topBar = {
            TopAppBar(
                title = {
                    Row {
                        Text("VELLA", color = VellaColors.Emerald, fontWeight = FontWeight.Black, fontSize = 19.sp, letterSpacing = 1.2.sp)
                        Spacer(Modifier.width(6.dp))
                        Text("STUDIO", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 19.sp, letterSpacing = 1.2.sp)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = VellaColors.Bg)
            )
        },
        bottomBar = {
            NavigationBar(containerColor = VellaColors.Surface) {
                tabs.forEachIndexed { idx, (label, icon) ->
                    NavigationBarItem(
                        selected = tab == idx,
                        onClick = { tab = idx },
                        icon = { Icon(icon, label) },
                        label = { Text(label, fontSize = 11.5.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Color.Black,
                            selectedTextColor = VellaColors.Emerald,
                            indicatorColor = VellaColors.Emerald,
                            unselectedIconColor = VellaColors.TextMuted,
                            unselectedTextColor = VellaColors.TextMuted
                        )
                    )
                }
            }
        }
    ) { inner ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(VellaColors.Bg)
                .padding(inner)
        ) {
            when (tab) {
                0 -> ScoutTabScreen(
                    outliers = outliers,
                    selectedNiche = selectedNiche,
                    isScanning = isScanning,
                    statusNote = scoutNote,
                    onSelectNiche = { selectedNiche = it },
                    onScanLive = {
                        scope.launch {
                            isScanning = true
                            scoutNote = "Scanning YouTube public outliers in $selectedNiche..."
                            val found = YouTubeOutlierScout.scanLiveOutliers(selectedNiche)
                            if (found.isNotEmpty()) {
                                val merged = (found + outliers.filter { it.niche != selectedNiche }).distinctBy { it.videoId }
                                outliers = merged
                                VellaStore.saveOutliers(context, merged)
                                scoutNote = "Found ${found.size} viral outliers! Top pick: ${found.first().outlierScore}x."
                            } else {
                                scoutNote = "No matches returned right now — try another niche or Sync Daily Cloud."
                            }
                            isScanning = false
                        }
                    },
                    onSyncCloud = {
                        scope.launch {
                            isScanning = true
                            val cloud = YouTubeOutlierScout.fetchCloudDailyOutliers(settings.githubRepo)
                            if (cloud.isNotEmpty()) {
                                outliers = cloud
                                VellaStore.saveOutliers(context, cloud)
                                scoutNote = "Loaded ${cloud.size} outliers from daily cloud run."
                            } else {
                                scoutNote = "Daily cloud feed not generated yet — tap Live Scan Now or Run Cloud Scout in Studio."
                            }
                            isScanning = false
                        }
                    },
                    onUseTopic = { topic ->
                        selectedOutlier = topic
                        tab = 1
                    }
                )
                1 -> ScriptBridgeTabScreen(
                    selectedOutlier = selectedOutlier,
                    activeProject = activeProject,
                    defaultVoice = settings.defaultVoice,
                    onClearOutlier = { selectedOutlier = null },
                    onProjectImported = { proj ->
                        val updated = listOf(proj) + projects.filterNot { it.id == proj.id }
                        projects = updated
                        activeProjectId = proj.id
                        VellaStore.saveProjects(context, updated)
                    },
                    onSelectHook = { idx ->
                        val cur = activeProject ?: return@ScriptBridgeTabScreen
                        val hookText = cur.hooks.getOrNull(idx) ?: return@ScriptBridgeTabScreen
                        val newScenes = cur.scenes.mapIndexed { i, sc ->
                            if (i == 0) sc.copy(narration = hookText) else sc
                        }
                        val updatedProj = cur.copy(
                            selectedHookIndex = idx,
                            scenes = newScenes,
                            rawScriptJson = PromptBridge.exportProjectScriptJson(
                                cur.title, cur.thumbnailText, cur.thumbnailConcept, cur.voiceId, cur.voiceSpeed, newScenes
                            )
                        )
                        val updatedList = projects.map { if (it.id == cur.id) updatedProj else it }
                        projects = updatedList
                        VellaStore.saveProjects(context, updatedList)
                    },
                    onGoToAudio = { tab = 2 }
                )
                2 -> CloudAudioTabScreen(
                    project = activeProject,
                    settings = settings,
                    onUpdateVoice = { v ->
                        val cur = activeProject ?: return@CloudAudioTabScreen
                        val updatedProj = cur.copy(
                            voiceId = v,
                            rawScriptJson = PromptBridge.exportProjectScriptJson(
                                cur.title, cur.thumbnailText, cur.thumbnailConcept, v, cur.voiceSpeed, cur.scenes
                            )
                        )
                        val updatedList = projects.map { if (it.id == cur.id) updatedProj else it }
                        projects = updatedList
                        VellaStore.saveProjects(context, updatedList)
                    },
                    onAudioFetched = { res ->
                        val cur = activeProject ?: return@CloudAudioTabScreen
                        val updatedProj = cur.copy(
                            audioTimeline = res.timings,
                            audioDownloadUrl = res.audioUrl,
                            audioEngineUsed = res.engineUsed
                        )
                        val updatedList = projects.map { if (it.id == cur.id) updatedProj else it }
                        projects = updatedList
                        VellaStore.saveProjects(context, updatedList)
                    }
                )
                3 -> SettingsTabScreen(
                    settings = settings,
                    projects = projects,
                    activeProjectId = activeProject?.id,
                    onSaveSettings = { s ->
                        settings = s
                        VellaStore.saveSettings(context, s)
                    },
                    onSelectProject = { p ->
                        activeProjectId = p.id
                        tab = 1
                    },
                    onDeleteProject = { id ->
                        val updated = projects.filterNot { it.id == id }
                        projects = updated
                        if (activeProjectId == id) activeProjectId = updated.firstOrNull()?.id
                        VellaStore.saveProjects(context, updated)
                    }
                )
            }
        }
    }
}
