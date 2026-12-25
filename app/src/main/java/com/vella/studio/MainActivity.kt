package com.vella.studio

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
    var trends by remember { mutableStateOf(VellaStore.loadTrends(context)) }
    var channelSnapshot by remember { mutableStateOf(VellaStore.loadChannelSnapshot(context)) }
    var projects by remember { mutableStateOf(VellaStore.loadProjects(context)) }
    var selectedNiche by remember { mutableStateOf("Physics Escalation") }
    var strictNewSmallOnly by remember { mutableStateOf(true) }
    var selectedOutlier by remember { mutableStateOf<OutlierTopic?>(outliers.firstOrNull()) }
    var selectedBlueprint by remember { mutableStateOf<ViralBlueprint?>(null) }
    var selectedTrend by remember { mutableStateOf<TrendSignal?>(null) }
    var activeProjectId by remember { mutableStateOf(projects.firstOrNull()?.id) }
    var isScanning by remember { mutableStateOf(false) }
    var scoutNote by remember { mutableStateOf("") }

    val activeProject = remember(projects, activeProjectId) {
        projects.firstOrNull { it.id == activeProjectId } ?: projects.firstOrNull()
    }

    val exportConfigLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(VellaStore.exportSettingsJson(settings).toByteArray(Charsets.UTF_8))
                }
            }.onSuccess {
                Toast.makeText(context, "Saved vella_config.json locally!", Toast.LENGTH_SHORT).show()
            }.onFailure {
                Toast.makeText(context, "Export failed: ${it.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val importConfigLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                val loaded = VellaStore.parseSettingsJson(raw, DEFAULT_GITHUB_REPO)
                settings = loaded
                VellaStore.saveSettings(context, loaded)
            }.onSuccess {
                Toast.makeText(context, "Config restored from local file!", Toast.LENGTH_SHORT).show()
            }.onFailure {
                Toast.makeText(context, "Restore failed: ${it.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    LaunchedEffect(settings.githubRepo) {
        val cloudOut = YouTubeOutlierScout.fetchCloudDailyOutliers(settings.githubRepo)
        if (cloudOut.isNotEmpty()) {
            outliers = cloudOut
            VellaStore.saveOutliers(context, cloudOut)
            if (selectedOutlier == null && selectedBlueprint == null && selectedTrend == null) {
                selectedOutlier = cloudOut.firstOrNull()
            }
        }
        val cloudTrends = TrendAndChannelEngine.fetchCloudTrends(settings.githubRepo)
        if (cloudTrends.isNotEmpty()) {
            trends = cloudTrends
            VellaStore.saveTrends(context, cloudTrends)
        } else if (trends.isEmpty()) {
            val live = TrendAndChannelEngine.scanUpcomingTrendsLive()
            if (live.isNotEmpty()) {
                trends = live
                VellaStore.saveTrends(context, live)
            }
        }
    }

    val tabs = remember {
        listOf(
            "Scout" to Icons.Rounded.Explore,
            "Script" to Icons.Rounded.EditNote,
            "Produce" to Icons.Rounded.GraphicEq,
            "Channel" to Icons.Rounded.BarChart,
            "Studio" to Icons.Rounded.Settings
        )
    }

    Scaffold(
        containerColor = VellaColors.Bg,
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("VELLA", color = VellaColors.Emerald, fontWeight = FontWeight.Black, fontSize = 18.sp, letterSpacing = 1.2.sp)
                        Spacer(Modifier.width(6.dp))
                        Text("STUDIO", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp, letterSpacing = 1.2.sp)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            settings.channelBrandName,
                            color = VellaColors.TextMuted,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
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
                        label = { Text(label, fontSize = 10.5.sp, maxLines = 1, softWrap = false) },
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
                    trends = trends,
                    selectedNiche = selectedNiche,
                    strictNewSmallOnly = strictNewSmallOnly,
                    isScanning = isScanning,
                    statusNote = scoutNote,
                    onSelectNiche = { selectedNiche = it; scoutNote = "" },
                    onToggleStrictNewSmall = { strictNewSmallOnly = it },
                    onScanLive = {
                        scope.launch {
                            isScanning = true
                            val capLbl = if (strictNewSmallOnly) "<60K subs & new" else "<120K subs"
                            scoutNote = "Scanning small breakout channels ($capLbl) in $selectedNiche..."
                            val found = YouTubeOutlierScout.scanLiveOutliers(selectedNiche, strictNewSmallOnly)
                            if (found.isNotEmpty()) {
                                val merged = (found + outliers.filter { it.niche != selectedNiche }).distinctBy { it.videoId }
                                outliers = merged
                                VellaStore.saveOutliers(context, merged)
                                scoutNote = "Found ${found.size} verified small-channel breakouts! Top: ${found.first().outlierScore}x (${PromptBridge.formatCompact(found.first().subscribers)} subs)."
                            } else {
                                scoutNote = "0 strict small breakouts in this query — try 'All Small (<120K)', 'Trends', or 'All-IQ 10'."
                            }
                            isScanning = false
                        }
                    },
                    onScanTrends = {
                        scope.launch {
                            isScanning = true
                            scoutNote = "Scanning Google Trends (US + IN) & 30-day lookahead radar..."
                            val live = TrendAndChannelEngine.scanUpcomingTrendsLive()
                            if (live.isNotEmpty()) {
                                trends = live
                                VellaStore.saveTrends(context, live)
                                scoutNote = "Predicted ${live.size} upcoming viral angles!"
                            } else {
                                scoutNote = "Could not fetch live RSS right now — check connection."
                            }
                            isScanning = false
                        }
                    },
                    onSyncCloud = {
                        scope.launch {
                            isScanning = true
                            val cloudOut = YouTubeOutlierScout.fetchCloudDailyOutliers(settings.githubRepo)
                            val cloudTr = TrendAndChannelEngine.fetchCloudTrends(settings.githubRepo)
                            if (cloudOut.isNotEmpty()) {
                                outliers = cloudOut
                                VellaStore.saveOutliers(context, cloudOut)
                            }
                            if (cloudTr.isNotEmpty()) {
                                trends = cloudTr
                                VellaStore.saveTrends(context, cloudTr)
                            }
                            scoutNote = "Synced ${cloudOut.size} breakouts & ${cloudTr.size} cloud trends."
                            isScanning = false
                        }
                    },
                    onUseTopic = { topic ->
                        selectedBlueprint = null
                        selectedTrend = null
                        selectedOutlier = topic
                        tab = 1
                    },
                    onUseTrend = { tr ->
                        selectedBlueprint = null
                        selectedOutlier = null
                        selectedTrend = tr
                        tab = 1
                    },
                    onUseBlueprint = { bp ->
                        selectedOutlier = null
                        selectedTrend = null
                        selectedBlueprint = bp
                        tab = 1
                    }
                )
                1 -> ScriptBridgeTabScreen(
                    selectedOutlier = selectedOutlier,
                    selectedBlueprint = selectedBlueprint,
                    selectedTrend = selectedTrend,
                    activeProject = activeProject,
                    channelSnapshot = channelSnapshot,
                    settings = settings,
                    onClearSelection = {
                        selectedOutlier = null
                        selectedBlueprint = null
                        selectedTrend = null
                    },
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
                                cur.title, cur.thumbnailText, cur.thumbnailConcept, cur.voiceId, cur.voiceSpeed, cur.visualMode, newScenes
                            )
                        )
                        val updatedList = projects.map { if (it.id == cur.id) updatedProj else it }
                        projects = updatedList
                        VellaStore.saveProjects(context, updatedList)
                    },
                    onGoToAudio = { tab = 2 }
                )
                2 -> ProduceHubScreen(
                    project = activeProject,
                    settings = settings,
                    onUpdateVoice = { v ->
                        val cur = activeProject ?: return@ProduceHubScreen
                        val updatedProj = cur.copy(
                            voiceId = v,
                            rawScriptJson = PromptBridge.exportProjectScriptJson(
                                cur.title, cur.thumbnailText, cur.thumbnailConcept, v, cur.voiceSpeed, cur.visualMode, cur.scenes
                            )
                        )
                        val updatedList = projects.map { if (it.id == cur.id) updatedProj else it }
                        projects = updatedList
                        VellaStore.saveProjects(context, updatedList)
                    },
                    onAudioFetched = { res ->
                        val cur = activeProject ?: return@ProduceHubScreen
                        val updatedProj = cur.copy(
                            audioTimeline = res.timings,
                            audioDownloadUrl = res.audioUrl,
                            audioEngineUsed = res.engineUsed
                        )
                        val updatedList = projects.map { if (it.id == cur.id) updatedProj else it }
                        projects = updatedList
                        VellaStore.saveProjects(context, updatedList)
                    },
                    onBlueprintSaved = { bp ->
                        val cur = activeProject ?: return@ProduceHubScreen
                        val updatedProj = cur.copy(sceneBlueprintJson = bp)
                        val updatedList = projects.map { if (it.id == cur.id) updatedProj else it }
                        projects = updatedList
                        VellaStore.saveProjects(context, updatedList)
                    },
                    onRenderSynced = { res ->
                        val cur = activeProject ?: return@ProduceHubScreen
                        val updatedProj = cur.copy(
                            qaSheetUrl = res.qaSheetUrl.ifBlank { cur.qaSheetUrl },
                            videoDownloadUrl = res.videoDownloadUrl.ifBlank { cur.videoDownloadUrl },
                            thumbnailPreviewUrl = res.thumbnailPreviewUrl.ifBlank { cur.thumbnailPreviewUrl },
                            renderSummary = res.summary,
                            renderSyncedAtMs = res.syncedAtMs
                        )
                        val updatedList = projects.map { if (it.id == cur.id) updatedProj else it }
                        projects = updatedList
                        VellaStore.saveProjects(context, updatedList)
                    }
                )
                3 -> ChannelTabScreen(
                    settings = settings,
                    snapshot = channelSnapshot,
                    trends = trends,
                    outliers = outliers,
                    onUpdateChannelBrand = { name, handle ->
                        val updated = settings.copy(channelBrandName = name, channelHandleOrUrl = handle)
                        settings = updated
                        VellaStore.saveSettings(context, updated)
                    },
                    onSnapshotFetched = { snap ->
                        channelSnapshot = snap
                        VellaStore.saveChannelSnapshot(context, snap)
                    }
                )
                4 -> SettingsTabScreen(
                    settings = settings,
                    projects = projects,
                    activeProjectId = activeProject?.id,
                    onSaveSettings = { s ->
                        settings = s
                        VellaStore.saveSettings(context, s)
                    },
                    onExportConfig = { exportConfigLauncher.launch("vella_config.json") },
                    onImportConfig = { importConfigLauncher.launch(arrayOf("application/json", "*/*")) },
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
