package com.vella.studio.ui

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.os.Environment
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vella.studio.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

@Composable
fun AutoScriptTabScreen(
    selectedOutlier: OutlierTopic?,
    selectedBlueprint: ViralBlueprint?,
    selectedTrend: TrendSignal?,
    activeProject: VellaProject?,
    channelSnapshot: ChannelSnapshot?,
    settings: StudioSettings,
    onClearSelection: () -> Unit,
    onProjectImported: (VellaProject) -> Unit,
    onSelectHook: (Int) -> Unit,
    onGoToProduce: () -> Unit,
    onGoToStudio: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current

    var customIdea by remember { mutableStateOf("") }
    var isGenerating by remember { mutableStateOf(false) }
    var genStatus by remember { mutableStateOf("") }
    var genError by remember { mutableStateOf("") }
    var showProBridge by remember { mutableStateOf(false) }
    var pastedJson by remember { mutableStateOf("") }

    val seedTitle = selectedTrend?.suggestedTitle ?: selectedBlueprint?.title ?: selectedOutlier?.title ?: customIdea
    val seedNiche = selectedBlueprint?.niche ?: selectedOutlier?.niche ?: "Hybrid"
    val (autoMins, autoFormatNote) = remember(seedTitle, seedNiche, selectedTrend, selectedBlueprint) {
        when {
            selectedTrend != null -> selectedTrend.suggestedMinutes to "${selectedTrend.suggestedMinutes}m • ${selectedTrend.formatLabel}"
            selectedBlueprint != null -> selectedBlueprint.recommendedMinutes to "${selectedBlueprint.recommendedMinutes}m • ${selectedBlueprint.archetype}"
            else -> PromptBridge.autoDecideLengthAndFormat(seedTitle, seedNiche)
        }
    }
    var targetMinutes by remember(selectedOutlier?.videoId, selectedBlueprint?.id, selectedTrend?.id) {
        mutableIntStateOf(autoMins)
    }

    val stage1Prompt = remember(selectedOutlier, selectedBlueprint, selectedTrend, customIdea, targetMinutes, settings.channelBrandName, settings.visualMode) {
        PromptBridge.buildStage1ScriptPrompt(
            outlier = selectedOutlier,
            blueprint = selectedBlueprint,
            trend = selectedTrend,
            customIdea = customIdea,
            targetMinutes = targetMinutes,
            channelBrandName = settings.channelBrandName,
            visualMode = settings.visualMode
        )
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Text("1-Tap AI Scriptwriter", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
            Text(
                "Uses verified active Free-Tier Gemini API for instant scripts, plus Gemini Pro App Mode for flagship scripts.",
                color = VellaColors.TextMuted,
                fontSize = 12.5.sp
            )
        }

        if (settings.geminiApiKey.isBlank()) {
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = VellaColors.SurfaceAlt,
                    border = BorderStroke(1.dp, VellaColors.Gold.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth().clickable { onGoToStudio() }
                ) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.Key, null, tint = VellaColors.Gold)
                        Text(
                            "Tap here -> Studio -> Restore Config (vella_config.json) to load your Gemini key & GitHub token in 1 tap.",
                            color = Color.White,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }

        item {
            Surface(shape = RoundedCornerShape(14.dp), color = VellaColors.Surface, border = BorderStroke(1.dp, VellaColors.Border)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    when {
                        selectedTrend != null -> {
                            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                Text("Rising Trend:", color = VellaColors.Emerald, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                TextButton(onClick = onClearSelection, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)) { Text("Type Own Idea", fontSize = 12.sp) }
                            }
                            Text(selectedTrend.suggestedTitle, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        }
                        selectedBlueprint != null -> {
                            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                Text("All-IQ Blueprint:", color = VellaColors.Emerald, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                TextButton(onClick = onClearSelection, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)) { Text("Type Own Idea", fontSize = 12.sp) }
                            }
                            Text(selectedBlueprint.title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        }
                        selectedOutlier != null -> {
                            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                Text("Breakout Seed (${selectedOutlier.outlierScore}x):", color = VellaColors.Emerald, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                TextButton(onClick = onClearSelection, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)) { Text("Type Own Idea", fontSize = 12.sp) }
                            }
                            Text(selectedOutlier.title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        }
                        else -> {
                            OutlinedTextField(
                                value = customIdea,
                                onValueChange = { customIdea = it },
                                label = { Text("Enter 1-line story idea (e.g. What If Rain Weighed 2 Tons?)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    Text("Auto-Length: $autoFormatNote", color = VellaColors.Gold, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(9, 10, 12, 14, 16).forEach { mins ->
                            val sel = mins == targetMinutes
                            Surface(
                                shape = CircleShape,
                                color = if (sel) VellaColors.Emerald else VellaColors.SurfaceAlt,
                                modifier = Modifier.clickable { targetMinutes = mins }
                            ) {
                                Text("${mins}m", color = if (sel) Color.Black else Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp))
                            }
                        }
                    }

                    Button(
                        onClick = {
                            scope.launch {
                                isGenerating = true
                                genError = ""
                                genStatus = "Writing full $targetMinutes-min script via Free Gemini API (~30s)..."
                                val apiRes = GeminiApiClient.generateScriptJson(settings.geminiApiKey, stage1Prompt)
                                apiRes.onSuccess { (rawJson, modelMeta) ->
                                    val parsed = PromptBridge.parseStage1Response(
                                        rawText = rawJson,
                                        niche = seedNiche,
                                        sourceOutlierTitle = seedTitle,
                                        voiceId = settings.defaultVoice,
                                        visualMode = settings.visualMode,
                                        targetMinutes = targetMinutes
                                    )
                                    parsed.onSuccess { proj ->
                                        onProjectImported(proj)
                                        genStatus = "Generated ${proj.scenes.size} scenes via $modelMeta! Ready for Real 3D."
                                    }.onFailure { err ->
                                        genError = "Script parse error: ${err.message}"
                                        genStatus = ""
                                    }
                                }.onFailure { err ->
                                    genError = err.message ?: "Gemini API call failed"
                                    genStatus = ""
                                }
                                isGenerating = false
                            }
                        },
                        enabled = !isGenerating,
                        colors = ButtonDefaults.buttonColors(containerColor = VellaColors.Emerald, contentColor = Color.Black),
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        if (isGenerating) {
                            CircularProgressIndicator(strokeWidth = 2.dp, color = Color.Black, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Writing Script...", fontWeight = FontWeight.ExtraBold)
                        } else {
                            Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(19.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Auto-Generate Full Script (1 Tap)", fontWeight = FontWeight.ExtraBold)
                        }
                    }

                    if (genStatus.isNotBlank()) Text(genStatus, color = VellaColors.Emerald, fontSize = 12.sp)
                    if (genError.isNotBlank()) Text(genError, color = VellaColors.Danger, fontSize = 12.sp)

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().clickable { showProBridge = !showProBridge }.padding(top = 4.dp)
                    ) {
                        Text("Use Google Gemini Pro App (Flagship Quality)", color = VellaColors.TextMuted, fontSize = 12.sp, modifier = Modifier.weight(1f))
                        Icon(if (showProBridge) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null, tint = VellaColors.TextMuted)
                    }
                    if (showProBridge) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(stage1Prompt))
                                    Toast.makeText(context, "Prompt copied! Paste into Gemini Pro app.", Toast.LENGTH_SHORT).show()
                                },
                                border = BorderStroke(1.dp, VellaColors.Border),
                                modifier = Modifier.weight(1f)
                            ) { Text("1. Copy Prompt", color = Color.White, fontSize = 12.sp) }
                            OutlinedButton(
                                onClick = {
                                    val clip = clipboard.getText()?.text.orEmpty()
                                    if (clip.isNotBlank()) pastedJson = clip
                                },
                                border = BorderStroke(1.dp, VellaColors.Border),
                                modifier = Modifier.weight(1f)
                            ) { Text("2. Paste Result", color = VellaColors.Emerald, fontSize = 12.sp) }
                        }
                        if (pastedJson.isNotBlank()) {
                            Button(
                                onClick = {
                                    PromptBridge.parseStage1Response(
                                        rawText = pastedJson,
                                        niche = seedNiche,
                                        sourceOutlierTitle = seedTitle,
                                        voiceId = settings.defaultVoice,
                                        visualMode = settings.visualMode,
                                        targetMinutes = targetMinutes
                                    ).onSuccess { proj ->
                                        pastedJson = ""
                                        genError = ""
                                        onProjectImported(proj)
                                        Toast.makeText(context, "Imported ${proj.scenes.size} scenes from Gemini Pro!", Toast.LENGTH_SHORT).show()
                                    }.onFailure { genError = it.message ?: "Invalid JSON" }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = VellaColors.Emerald, contentColor = Color.Black),
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Load Gemini Pro Script (${pastedJson.length} chars)", fontWeight = FontWeight.Bold) }
                        }
                    }
                }
            }
        }

        if (activeProject != null) {
            val totalWords = activeProject.scenes.sumOf { it.narration.split(Regex("\\s+")).count { w -> w.isNotBlank() } }
            val estMin = totalWords / 155.0
            item {
                val ytDescription = remember(activeProject, channelSnapshot, settings.channelBrandName) {
                    PromptBridge.buildYouTubeDescription(activeProject, channelSnapshot, settings.channelBrandName)
                }
                Surface(shape = RoundedCornerShape(14.dp), color = VellaColors.SurfaceAlt, border = BorderStroke(1.2.dp, VellaColors.Emerald.copy(alpha = 0.6f))) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(activeProject.title, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Surface(shape = RoundedCornerShape(6.dp), color = Color.Black) {
                                Text(activeProject.thumbnailText.uppercase(Locale.US), color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Black, modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp))
                            }
                            Text("${activeProject.scenes.size} scenes • ~${String.format(Locale.US, "%.1f", estMin)}m", color = VellaColors.TextMuted, fontSize = 12.sp)
                        }
                        if (activeProject.mascotAnchor.isNotBlank()) {
                            Text("Mascot: ${activeProject.mascotAnchor}", color = VellaColors.Emerald, fontSize = 12.sp)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = onGoToProduce,
                                colors = ButtonDefaults.buttonColors(containerColor = VellaColors.Emerald, contentColor = Color.Black),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Movie, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Open Real 3D Studio ->", fontWeight = FontWeight.ExtraBold)
                            }
                            OutlinedButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(ytDescription))
                                    Toast.makeText(context, "Full YouTube Description copied!", Toast.LENGTH_SHORT).show()
                                },
                                border = BorderStroke(1.dp, VellaColors.Border)
                            ) {
                                Icon(Icons.Rounded.Description, null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Desc", color = Color.White, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }

            if (activeProject.hooks.isNotEmpty()) {
                item { Text("5 Cold-Open Hooks (Tap to pick)", color = Color.White, fontSize = 14.5.sp, fontWeight = FontWeight.Bold) }
                itemsIndexed(activeProject.hooks) { idx, hook ->
                    val sel = idx == activeProject.selectedHookIndex
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (sel) VellaColors.EmeraldSoft else VellaColors.Surface,
                        border = BorderStroke(1.dp, if (sel) VellaColors.Emerald else VellaColors.Border),
                        modifier = Modifier.fillMaxWidth().clickable { onSelectHook(idx) }
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Text("Hook #${idx + 1}" + if (sel) " (ACTIVE)" else "", color = if (sel) VellaColors.Emerald else VellaColors.TextMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(3.dp))
                            Text(hook, color = Color.White, fontSize = 13.sp)
                        }
                    }
                }
            }

            item { Text("Storyboard (${activeProject.scenes.size} scenes)", color = Color.White, fontSize = 14.5.sp, fontWeight = FontWeight.Bold) }
            items(activeProject.scenes, key = { it.sceneNumber }) { sc ->
                Surface(shape = RoundedCornerShape(12.dp), color = VellaColors.Surface, border = BorderStroke(1.dp, VellaColors.Border)) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            "#${sc.sceneNumber} • ${if (sc.speaker == "character") "CHARACTER" else "NARRATOR"} • ${sc.chapter}",
                            color = if (sc.speaker == "character") VellaColors.Gold else VellaColors.Emerald,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(sc.narration, color = Color.White, fontSize = 13.sp)
                        Text(sc.visualSummary, color = VellaColors.TextMuted, fontSize = 11.5.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun Real3DProduceScreen(
    project: VellaProject?,
    channelSnapshot: ChannelSnapshot?,
    settings: StudioSettings,
    onUpdateVoice: (String) -> Unit,
    onSaveDirectScript: (String) -> Unit,
    onRenderSynced: (RenderSyncResult) -> Unit,
    onGoToStudio: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current

    if (project == null) {
        Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Text("Generate or import a script in the Script tab first.", color = VellaColors.TextMuted, fontSize = 14.sp)
        }
        return
    }

    var quality by remember { mutableStateOf("720p") }
    var motionFps by remember { mutableStateOf("4") }
    var maxScenes by remember { mutableIntStateOf(5) }
    var isDispatching by remember { mutableStateOf(false) }
    var isPolling by remember { mutableStateOf(false) }
    var prevRunId by remember { mutableLongStateOf(0L) }
    var pollStartedMs by remember { mutableLongStateOf(0L) }
    var statusMsg by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf("") }
    var qaBitmap by remember(project.id) { mutableStateOf<ImageBitmap?>(null) }
    var thumbBitmap by remember(project.id) { mutableStateOf<ImageBitmap?>(null) }
    var isPlayingAudio by remember { mutableStateOf(false) }
    var isPreparingAudio by remember { mutableStateOf(false) }
    var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }

    val scoutedAssets = remember(project.assetsManifestJson) {
        PromptBridge.parseScoutedAssetKeys(project.assetsManifestJson)
    }

    fun releasePlayer() {
        runCatching { mediaPlayer?.stop() }
        runCatching { mediaPlayer?.release() }
        mediaPlayer = null
        isPlayingAudio = false
        isPreparingAudio = false
    }

    DisposableEffect(project.id) { onDispose { releasePlayer() } }

    LaunchedEffect(project.qaSheetUrl, project.renderSyncedAtMs) {
        if (project.qaSheetUrl.isNotBlank()) {
            val bytes = GitHubCloudClient.downloadBytes(project.qaSheetUrl)
            if (bytes != null) {
                val bmp = withContext(Dispatchers.Default) {
                    runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap() }.getOrNull()
                }
                if (bmp != null) qaBitmap = bmp
            }
        }
    }

    LaunchedEffect(project.thumbnailPreviewUrl, project.renderSyncedAtMs) {
        if (project.thumbnailPreviewUrl.isNotBlank()) {
            val bytes = GitHubCloudClient.downloadBytes(project.thumbnailPreviewUrl)
            if (bytes != null) {
                val bmp = withContext(Dispatchers.Default) {
                    runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap() }.getOrNull()
                }
                if (bmp != null) thumbBitmap = bmp
            }
        }
    }

    LaunchedEffect(isPolling, project.id, prevRunId) {
        if (!isPolling) return@LaunchedEffect
        delay(7_000)
        var finished = false
        for (tick in 1..240) {
            val minsElapsed = ((System.currentTimeMillis() - pollStartedMs) / 60_000L).coerceAtLeast(0L)
            val run = GitHubCloudClient.fetchLatestReal3DRun(settings.githubRepo, settings.githubToken)
            if (run == null || run.runId <= prevRunId) {
                statusMsg = "Queued on GitHub Actions... (${minsElapsed}m elapsed)"
            } else {
                val stepTxt = run.activeStep.ifBlank { run.status }
                statusMsg = "Run #${run.runId} • $stepTxt (${minsElapsed}m elapsed)"
                if (run.status == "completed") {
                    finished = true
                    delay(3_000)
                    val res = GitHubCloudClient.fetchReal3DResult(settings.githubRepo, project.id)
                    if (res != null) {
                        onRenderSynced(res)
                        statusMsg = if (run.conclusion == "success") "DONE! ${res.summary}" else "Run ended (${run.conclusion}) — partial output synced."
                    }
                    if (run.conclusion != "success") {
                        errorMsg = "Cloud job ended with: ${run.conclusion}. Open GitHub Actions Run #${run.runId} to inspect logs."
                    }
                    break
                }
            }
            delay(15_000)
        }
        if (!finished) {
            statusMsg = "Still running on Kaggle Cloud GPU — you can close the app and tap Sync later."
        }
        isPolling = false
    }

    fun dispatchStage(stage: String, customPy: String = project.directScriptPy, sceneCap: Int = maxScenes) {
        scope.launch {
            isDispatching = true
            errorMsg = ""
            statusMsg = "Uploading to cloud & dispatching $stage..."
            prevRunId = GitHubCloudClient.fetchLatestReal3DRun(settings.githubRepo, settings.githubToken)?.runId ?: 0L
            pollStartedMs = System.currentTimeMillis()
            val res = GitHubCloudClient.triggerReal3DStage(
                repo = settings.githubRepo,
                token = settings.githubToken,
                project = project,
                stage = stage,
                quality = quality,
                motionFps = motionFps,
                maxScenes = sceneCap,
                directScriptPy = customPy
            )
            res.onSuccess {
                statusMsg = it
                isPolling = true
            }.onFailure {
                errorMsg = it.message ?: "Dispatch failed"
                statusMsg = ""
            }
            isDispatching = false
        }
    }

    val voices = remember {
        listOf(
            "bm_george" to "George (UK Documentary • Slot Style)",
            "am_michael" to "Michael (Deep US Cinema)",
            "am_adam" to "Adam (Crisp Fast Pacing)",
            "af_heart" to "Heart (Warm Expressive)"
        )
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Text("Real 3D Cloud Studio", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
            Text(
                "Sketchfab CC BY 3D Models + Gemini Neon Choreography + Kaggle Cloud GPU (Cycles CUDA) Visual QA -> Final MP4.",
                color = VellaColors.TextMuted,
                fontSize = 12.5.sp
            )
        }

        if (settings.githubToken.isBlank()) {
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = VellaColors.SurfaceAlt,
                    border = BorderStroke(1.dp, VellaColors.Gold.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth().clickable { onGoToStudio() }
                ) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.Key, null, tint = VellaColors.Gold)
                        Text("Tap here -> Studio -> Restore Config (vella_config.json) to load your GitHub Token.", color = Color.White, fontSize = 12.sp)
                    }
                }
            }
        }

        item {
            Surface(shape = RoundedCornerShape(14.dp), color = VellaColors.SurfaceAlt, border = BorderStroke(1.dp, VellaColors.Border)) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        Text(project.title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        TextButton(
                            onClick = {
                                scope.launch {
                                    errorMsg = ""
                                    val run = GitHubCloudClient.fetchLatestReal3DRun(settings.githubRepo, settings.githubToken)
                                    val res = GitHubCloudClient.fetchReal3DResult(settings.githubRepo, project.id)
                                    if (res != null) {
                                        onRenderSynced(res)
                                        statusMsg = "Synced! ${res.summary}"
                                    } else if (run != null) {
                                        statusMsg = "Run #${run.runId}: ${run.activeStep.ifBlank { run.status }} ${run.conclusion}".trim()
                                    } else {
                                        statusMsg = "Ready — start with Step 1 below."
                                    }
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                        ) {
                            Icon(Icons.Rounded.Refresh, null, tint = VellaColors.Emerald, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Sync", color = VellaColors.Emerald, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Text(
                        "${project.scenes.size} scenes • ${scoutedAssets.size} Sketchfab 3D models • ${project.audioTimeline.size} timed voice beats",
                        color = VellaColors.TextMuted,
                        fontSize = 11.5.sp
                    )
                    if (statusMsg.isNotBlank()) Text(statusMsg, color = VellaColors.Emerald, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    if (errorMsg.isNotBlank()) Text(errorMsg, color = VellaColors.Danger, fontSize = 12.sp)
                }
            }
        }

        item {
            Surface(shape = RoundedCornerShape(14.dp), color = VellaColors.Surface, border = BorderStroke(1.dp, if (scoutedAssets.isEmpty()) VellaColors.Emerald.copy(alpha = 0.7f) else VellaColors.Border)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        Text("Step 1 • Scout Sketchfab 3D + Voice", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Surface(shape = CircleShape, color = if (scoutedAssets.isNotEmpty()) VellaColors.EmeraldSoft else VellaColors.SurfaceAlt) {
                            Text(if (scoutedAssets.isNotEmpty()) "${scoutedAssets.size} MODELS" else "NEXT", color = if (scoutedAssets.isNotEmpty()) VellaColors.Emerald else VellaColors.Gold, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp))
                        }
                    }
                    voices.forEach { (id, label) ->
                        val sel = project.voiceId == id
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp))
                                .background(if (sel) VellaColors.EmeraldSoft else Color.Transparent)
                                .clickable { onUpdateVoice(id) }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Icon(if (sel) Icons.Rounded.CheckCircle else Icons.Rounded.GraphicEq, null, tint = if (sel) VellaColors.Emerald else VellaColors.TextMuted, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(label, color = Color.White, fontSize = 12.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal)
                        }
                    }
                    Button(
                        onClick = { dispatchStage("scout_assets", sceneCap = 60) },
                        enabled = !isDispatching && !isPolling,
                        colors = ButtonDefaults.buttonColors(containerColor = VellaColors.Emerald, contentColor = Color.Black),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Search, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Run Step 1: Scout Real 3D Models + Voice", fontWeight = FontWeight.ExtraBold)
                    }
                    if (scoutedAssets.isNotEmpty()) {
                        Text("Matched: " + scoutedAssets.take(6).joinToString(" • ") { it.second }, color = VellaColors.Gold, fontSize = 11.sp)
                    }
                }
            }
        }

        item {
            Surface(shape = RoundedCornerShape(14.dp), color = VellaColors.Surface, border = BorderStroke(1.dp, VellaColors.Border)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        Text("Step 2 • Gemini Neon 3D Scene Code", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Surface(shape = CircleShape, color = if (project.directScriptPy.isNotBlank()) VellaColors.EmeraldSoft else VellaColors.SurfaceAlt) {
                            Text(if (project.directScriptPy.isNotBlank()) "READY" else "NEEDED", color = if (project.directScriptPy.isNotBlank()) VellaColors.Emerald else VellaColors.Gold, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp))
                        }
                    }
                    Text(
                        "Copy the prompt into Gemini Neon so it directs every camera move & Sketchfab 3D model, then paste the Python code back—or tap Auto-Starter.",
                        color = VellaColors.TextMuted,
                        fontSize = 12.sp
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                val prompt = PromptBridge.buildNeon3DDirectorPrompt(project)
                                clipboard.setText(AnnotatedString(prompt))
                                Toast.makeText(context, "Copied! Paste into Gemini Neon to write direct_scenes.py.", Toast.LENGTH_LONG).show()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = VellaColors.Emerald, contentColor = Color.Black),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Copy Neon Prompt", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = {
                                val starter = PromptBridge.buildStarterDirectScriptPy(project)
                                onSaveDirectScript(starter)
                                Toast.makeText(context, "Starter real-3D script built using your Sketchfab models!", Toast.LENGTH_SHORT).show()
                            },
                            border = BorderStroke(1.dp, VellaColors.Border),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, null, tint = VellaColors.Gold, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Auto-Starter", color = Color.White, fontSize = 12.sp)
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            val clip = clipboard.getText()?.text.orEmpty()
                            if (clip.isNotBlank()) {
                                val clean = PromptBridge.cleanPythonFromLlm(clip)
                                if ("def build_scene" in clean) {
                                    onSaveDirectScript(clean)
                                    errorMsg = ""
                                    Toast.makeText(context, "Loaded Gemini Neon direct_scenes.py (${clean.length} chars)!", Toast.LENGTH_SHORT).show()
                                } else {
                                    errorMsg = "Clipboard didn't contain 'def build_scene(...)'. Make sure you copied Gemini Neon's Python code."
                                }
                            } else {
                                errorMsg = "Clipboard is empty — copy Gemini Neon's Python response first."
                            }
                        },
                        border = BorderStroke(1.dp, VellaColors.Emerald.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.ContentPaste, null, tint = VellaColors.Emerald, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Paste Gemini Neon direct_scenes.py", color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        item {
            Surface(shape = RoundedCornerShape(14.dp), color = VellaColors.Surface, border = BorderStroke(1.dp, VellaColors.Border)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Text("Step 3 • Kaggle Cloud GPU Visual QA Gate", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "Renders 1 real CUDA GPU preview frame per scene (~4-7 min) so Gemini Neon can inspect and fix any bad shots before final render.",
                        color = VellaColors.TextMuted,
                        fontSize = 12.sp
                    )
                    Button(
                        onClick = {
                            val py = project.directScriptPy.ifBlank {
                                PromptBridge.buildStarterDirectScriptPy(project).also(onSaveDirectScript)
                            }
                            dispatchStage("qa_sheet", py, sceneCap = 60)
                        },
                        enabled = !isDispatching && !isPolling,
                        colors = ButtonDefaults.buttonColors(containerColor = VellaColors.Emerald, contentColor = Color.Black),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.GridView, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Render GPU Visual QA Sheet (All Scenes)", fontWeight = FontWeight.ExtraBold)
                    }
                    if (qaBitmap != null) {
                        Image(
                            bitmap = qaBitmap!!,
                            contentDescription = "GPU Visual QA Sheet",
                            contentScale = ContentScale.FillWidth,
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { enqueueDownloadFile(context, project.qaSheetUrl, "VellaQA_${project.id}.png", "image/png") },
                                border = BorderStroke(1.dp, VellaColors.Border),
                                modifier = Modifier.weight(1f)
                            ) { Text("1. Save QA PNG", color = VellaColors.Emerald, fontSize = 12.sp) }
                            OutlinedButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(PromptBridge.buildNeonVisionQaPrompt(project)))
                                    Toast.makeText(context, "Copied! Attach QA PNG + prompt in Gemini Neon.", Toast.LENGTH_LONG).show()
                                },
                                border = BorderStroke(1.dp, VellaColors.Border),
                                modifier = Modifier.weight(1f)
                            ) { Text("2. Copy QA Fix Prompt", color = Color.White, fontSize = 12.sp) }
                        }
                    }
                }
            }
        }

        item {
            Surface(shape = RoundedCornerShape(14.dp), color = VellaColors.Surface, border = BorderStroke(1.dp, VellaColors.Border)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Text("Step 4 • Render Final GPU 3D MP4", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Batch:", color = VellaColors.TextMuted, fontSize = 12.sp)
                        listOf(5 to "First 5 (Fast Test)", 60 to "All Scenes").forEach { (cnt, lbl) ->
                            val sel = maxScenes == cnt
                            Surface(shape = CircleShape, color = if (sel) VellaColors.Emerald else VellaColors.SurfaceAlt, modifier = Modifier.clickable { maxScenes = cnt }) {
                                Text(lbl, color = if (sel) Color.Black else Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp))
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Res:", color = VellaColors.TextMuted, fontSize = 12.sp)
                        listOf("720p", "1080p").forEach { q ->
                            val sel = quality == q
                            Surface(shape = CircleShape, color = if (sel) VellaColors.Emerald else VellaColors.SurfaceAlt, modifier = Modifier.clickable { quality = q }) {
                                Text(q, color = if (sel) Color.Black else Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                            }
                        }
                        Spacer(Modifier.width(4.dp))
                        Text("FPS:", color = VellaColors.TextMuted, fontSize = 12.sp)
                        listOf("4" to "4 (Fast)", "8" to "8", "12" to "12").forEach { (fps, lbl) ->
                            val sel = motionFps == fps
                            Surface(shape = CircleShape, color = if (sel) VellaColors.Emerald else VellaColors.SurfaceAlt, modifier = Modifier.clickable { motionFps = fps }) {
                                Text(lbl, color = if (sel) Color.Black else Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp))
                            }
                        }
                    }
                    Button(
                        onClick = {
                            val py = project.directScriptPy.ifBlank {
                                PromptBridge.buildStarterDirectScriptPy(project).also(onSaveDirectScript)
                            }
                            dispatchStage("render_mp4", py, sceneCap = maxScenes)
                        },
                        enabled = !isDispatching && !isPolling,
                        colors = ButtonDefaults.buttonColors(containerColor = VellaColors.Emerald, contentColor = Color.Black),
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        if (isDispatching || isPolling) {
                            CircularProgressIndicator(strokeWidth = 2.dp, color = Color.Black, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Rendering on Kaggle Cloud GPU...", fontWeight = FontWeight.ExtraBold)
                        } else {
                            Icon(Icons.Rounded.Movie, null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(if (maxScenes == 5) "Render 5-Scene Test 3D MP4" else "Render Full 3D MP4 (Kaggle GPU)", fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }

        if (project.videoDownloadUrl.isNotBlank() || thumbBitmap != null || project.audioDownloadUrl.isNotBlank()) {
            item {
                val ytDesc = remember(project, channelSnapshot, settings.channelBrandName) {
                    PromptBridge.buildYouTubeDescription(project, channelSnapshot, settings.channelBrandName)
                }
                Surface(shape = RoundedCornerShape(14.dp), color = VellaColors.SurfaceAlt, border = BorderStroke(1.2.dp, VellaColors.Emerald)) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Finished Real-3D Outputs", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                        if (project.renderSummary.isNotBlank()) Text(project.renderSummary, color = VellaColors.Emerald, fontSize = 12.sp)
                        if (thumbBitmap != null) {
                            Image(
                                bitmap = thumbBitmap!!,
                                contentDescription = "3D Thumbnail",
                                contentScale = ContentScale.FillWidth,
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                            )
                        }
                        if (project.videoDownloadUrl.isNotBlank()) {
                            Button(
                                onClick = { enqueueDownloadFile(context, project.videoDownloadUrl, "Vella3D_${project.id}.mp4", "video/mp4") },
                                colors = ButtonDefaults.buttonColors(containerColor = VellaColors.Emerald, contentColor = Color.Black),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.FileDownload, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Download Finished 3D MP4", fontWeight = FontWeight.ExtraBold)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            if (project.thumbnailPreviewUrl.isNotBlank()) {
                                OutlinedButton(
                                    onClick = { enqueueDownloadFile(context, project.thumbnailPreviewUrl, "VellaThumb_${project.id}.png", "image/png") },
                                    border = BorderStroke(1.dp, VellaColors.Border),
                                    modifier = Modifier.weight(1f)
                                ) { Text("Save Thumb", color = Color.White, fontSize = 12.sp) }
                            }
                            OutlinedButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(ytDesc))
                                    Toast.makeText(context, "YouTube Desc (with Sketchfab CC BY credits) copied!", Toast.LENGTH_SHORT).show()
                                },
                                border = BorderStroke(1.dp, VellaColors.Border),
                                modifier = Modifier.weight(1f)
                            ) { Text("Copy YT Desc", color = VellaColors.Emerald, fontSize = 12.sp) }
                        }
                        if (project.audioDownloadUrl.isNotBlank()) {
                            OutlinedButton(
                                onClick = {
                                    if (isPlayingAudio || isPreparingAudio) {
                                        releasePlayer()
                                    } else {
                                        releasePlayer()
                                        isPreparingAudio = true
                                        runCatching {
                                            mediaPlayer = MediaPlayer().apply {
                                                setAudioAttributes(
                                                    AudioAttributes.Builder()
                                                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                                                        .setUsage(AudioAttributes.USAGE_MEDIA)
                                                        .build()
                                                )
                                                setDataSource(project.audioDownloadUrl)
                                                setOnPreparedListener { isPreparingAudio = false; it.start(); isPlayingAudio = true }
                                                setOnCompletionListener { releasePlayer() }
                                                setOnErrorListener { _, _, _ -> releasePlayer(); true }
                                                prepareAsync()
                                            }
                                        }.onFailure { releasePlayer() }
                                    }
                                },
                                border = BorderStroke(1.dp, VellaColors.Border),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(if (isPlayingAudio || isPreparingAudio) Icons.Rounded.Stop else Icons.Rounded.PlayArrow, null, tint = Color.White)
                                Spacer(Modifier.width(6.dp))
                                Text(if (isPreparingAudio) "Loading Voice..." else if (isPlayingAudio) "Stop Voice Preview" else "Preview Dual-Voice Narration", color = Color.White)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CleanSettingsTabScreen(
    settings: StudioSettings,
    projects: List<VellaProject>,
    activeProjectId: String?,
    onSaveSettings: (StudioSettings) -> Unit,
    onExportConfig: () -> Unit,
    onImportConfig: () -> Unit,
    onSelectProject: (VellaProject) -> Unit,
    onDeleteProject: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current

    var repo by remember(settings.githubRepo) { mutableStateOf(settings.githubRepo) }
    var token by remember(settings.githubToken) { mutableStateOf(settings.githubToken) }
    var geminiKey by remember(settings.geminiApiKey) { mutableStateOf(settings.geminiApiKey) }
    var showToken by remember { mutableStateOf(false) }
    var showGemini by remember { mutableStateOf(false) }
    var visualMode by remember(settings.visualMode) { mutableStateOf(settings.visualMode) }
    var note by remember { mutableStateOf("") }
    var isTestingKey by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Text("Vella Studio Setup & Keys", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
            Text(
                "GitHub/Gemini keys stay strictly on your tablet; Kaggle & Sketchfab tokens live safely inside GitHub Encrypted Secrets.",
                color = VellaColors.TextMuted,
                fontSize = 12.5.sp
            )
        }

        item {
            Surface(shape = RoundedCornerShape(14.dp), color = VellaColors.Surface, border = BorderStroke(1.dp, VellaColors.Border)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = onImportConfig,
                            colors = ButtonDefaults.buttonColors(containerColor = VellaColors.Emerald, contentColor = Color.Black),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.FileUpload, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Restore Config", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                        }
                        OutlinedButton(
                            onClick = onExportConfig,
                            border = BorderStroke(1.dp, VellaColors.Border),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.FileDownload, null, tint = VellaColors.Emerald, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Backup Config", color = Color.White, fontSize = 12.5.sp)
                        }
                    }

                    OutlinedTextField(
                        value = geminiKey,
                        onValueChange = { geminiKey = it },
                        label = { Text("Free Gemini API Key (AQ. or AIza...)") },
                        singleLine = true,
                        visualTransformation = if (showGemini) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            Row {
                                IconButton(onClick = {
                                    val c = clipboard.getText()?.text?.trim().orEmpty()
                                    if (c.isNotBlank()) geminiKey = c
                                }) { Icon(Icons.Rounded.ContentPaste, "Paste", tint = VellaColors.Emerald) }
                                IconButton(onClick = { showGemini = !showGemini }) {
                                    Icon(if (showGemini) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, "Show", tint = VellaColors.TextMuted)
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = token,
                        onValueChange = { token = it },
                        label = { Text("GitHub Token (stored locally)") },
                        singleLine = true,
                        visualTransformation = if (showToken) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            Row {
                                IconButton(onClick = {
                                    val c = clipboard.getText()?.text?.trim().orEmpty()
                                    if (c.isNotBlank()) token = c
                                }) { Icon(Icons.Rounded.ContentPaste, "Paste", tint = VellaColors.Emerald) }
                                IconButton(onClick = { showToken = !showToken }) {
                                    Icon(if (showToken) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, "Show", tint = VellaColors.TextMuted)
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = repo,
                        onValueChange = { repo = it },
                        label = { Text("GitHub Repo (owner/vella-studio)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("Visual Look:", color = VellaColors.TextMuted, fontSize = 12.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        listOf("hybrid_m2_m1" to "Hybrid Mode 2+1", "mode2_cinema" to "Mode 2 Cinema", "mode1_toon" to "Mode 1 Toon").forEach { (id, lbl) ->
                            val sel = visualMode == id
                            Surface(shape = CircleShape, color = if (sel) VellaColors.Emerald else VellaColors.SurfaceAlt, modifier = Modifier.clickable { visualMode = id }) {
                                Text(lbl, color = if (sel) Color.Black else Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                onSaveSettings(
                                    settings.copy(
                                        githubRepo = repo.trim(),
                                        githubToken = token.trim(),
                                        geminiApiKey = geminiKey.trim(),
                                        visualMode = visualMode
                                    )
                                )
                                Toast.makeText(context, "Settings saved!", Toast.LENGTH_SHORT).show()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = VellaColors.Emerald, contentColor = Color.Black),
                            modifier = Modifier.weight(1f)
                        ) { Text("Save Settings", fontWeight = FontWeight.Bold) }

                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    isTestingKey = true
                                    note = "Testing Gemini API key..."
                                    val res = GeminiApiClient.testApiKey(geminiKey)
                                    note = res.fold(
                                        onSuccess = {
                                            onSaveSettings(
                                                settings.copy(
                                                    githubRepo = repo.trim(),
                                                    githubToken = token.trim(),
                                                    geminiApiKey = geminiKey.trim(),
                                                    visualMode = visualMode
                                                )
                                            )
                                            it
                                        },
                                        onFailure = { "Error: ${it.message}" }
                                    )
                                    isTestingKey = false
                                }
                            },
                            enabled = !isTestingKey,
                            border = BorderStroke(1.dp, VellaColors.Border),
                            modifier = Modifier.weight(1f)
                        ) { Text(if (isTestingKey) "Testing..." else "Test Gemini Key", color = Color.White, fontSize = 12.sp) }
                    }

                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                note = GitHubCloudClient.triggerDailyScout(repo.trim(), token.trim()).fold(
                                    onSuccess = { it },
                                    onFailure = { "Error: ${it.message}" }
                                )
                            }
                        },
                        border = BorderStroke(1.dp, VellaColors.Border),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Run Cloud Breakout & Trend Radar", color = Color.White) }

                    if (note.isNotBlank()) {
                        Text(note, color = if (note.startsWith("Error")) VellaColors.Danger else VellaColors.Emerald, fontSize = 12.sp)
                    }
                }
            }
        }

        item { Text("Saved Projects (${projects.size})", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold) }
        items(projects, key = { it.id }) { p ->
            val active = p.id == activeProjectId
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (active) VellaColors.EmeraldSoft else VellaColors.Surface,
                border = BorderStroke(1.dp, if (active) VellaColors.Emerald else VellaColors.Border),
                modifier = Modifier.fillMaxWidth().clickable { onSelectProject(p) }
            ) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(p.title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${p.id} • ${p.scenes.size} scenes • ${p.thumbnailText}", color = VellaColors.TextMuted, fontSize = 11.5.sp)
                    }
                    IconButton(onClick = { onDeleteProject(p.id) }) {
                        Icon(Icons.Rounded.DeleteOutline, "Delete", tint = VellaColors.Danger)
                    }
                }
            }
        }
    }
}

private fun enqueueDownloadFile(context: Context, url: String, fileName: String, mimeType: String) {
    if (url.isBlank()) return
    runCatching {
        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val req = DownloadManager.Request(Uri.parse(url))
            .setTitle(fileName)
            .setDescription("Downloading from Vella Studio")
            .setMimeType(mimeType)
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
        dm.enqueue(req)
        Toast.makeText(context, "Downloading $fileName to Downloads...", Toast.LENGTH_LONG).show()
    }.onFailure {
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
    }
}
