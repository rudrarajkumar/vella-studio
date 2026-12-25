package com.vella.studio.ui

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Environment
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vella.studio.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ProduceHubScreen(
    project: VellaProject?,
    settings: StudioSettings,
    onUpdateVoice: (String) -> Unit,
    onAudioFetched: (AudioSyncResult) -> Unit,
    onBlueprintSaved: (String) -> Unit,
    onRenderSynced: (RenderSyncResult) -> Unit
) {
    var mode by remember { mutableIntStateOf(0) }

    Column(Modifier.fillMaxSize()) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            listOf(
                Triple(0, "Dual-Voice Audio", Icons.Rounded.GraphicEq),
                Triple(1, "3D Blender Render", Icons.Rounded.Movie)
            ).forEach { (idx, label, icon) ->
                val sel = mode == idx
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (sel) VellaColors.Emerald else VellaColors.Surface,
                    border = BorderStroke(1.dp, if (sel) VellaColors.Emerald else VellaColors.Border),
                    modifier = Modifier.weight(1f).clickable { mode = idx }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp)
                    ) {
                        Icon(icon, null, tint = if (sel) Color.Black else VellaColors.Emerald, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(label, color = if (sel) Color.Black else Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }

        if (mode == 0) {
            CloudAudioTabScreen(
                project = project,
                settings = settings,
                onUpdateVoice = onUpdateVoice,
                onAudioFetched = onAudioFetched
            )
        } else {
            CloudRender3DTabScreen(
                project = project,
                settings = settings,
                onBlueprintSaved = onBlueprintSaved,
                onRenderSynced = onRenderSynced
            )
        }
    }
}

@Composable
private fun CloudRender3DTabScreen(
    project: VellaProject?,
    settings: StudioSettings,
    onBlueprintSaved: (String) -> Unit,
    onRenderSynced: (RenderSyncResult) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current

    if (project == null) {
        Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Text("Import a Stage 1 script in the Script tab first.", color = VellaColors.TextMuted, fontSize = 14.sp)
        }
        return
    }

    var pastedBlueprint by remember { mutableStateOf("") }
    var blueprintError by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var statusMsg by remember { mutableStateOf("") }
    var maxScenes by remember { mutableIntStateOf(6) }
    var qaBitmap by remember(project.id) { mutableStateOf<ImageBitmap?>(null) }
    var thumbBitmap by remember(project.id) { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(project.qaSheetUrl, project.renderSyncedAtMs) {
        if (project.qaSheetUrl.isNotBlank()) {
            val bytes = GitHubCloudClient.downloadBytes(project.qaSheetUrl)
            if (bytes != null) {
                val decoded = withContext(Dispatchers.Default) {
                    runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap() }.getOrNull()
                }
                if (decoded != null) qaBitmap = decoded
            }
        }
    }

    LaunchedEffect(project.thumbnailPreviewUrl, project.renderSyncedAtMs) {
        if (project.thumbnailPreviewUrl.isNotBlank()) {
            val bytes = GitHubCloudClient.downloadBytes(project.thumbnailPreviewUrl)
            if (bytes != null) {
                val decoded = withContext(Dispatchers.Default) {
                    runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap() }.getOrNull()
                }
                if (decoded != null) thumbBitmap = decoded
            }
        }
    }

    val stage2Prompt = remember(project.id, project.scenes, project.audioTimeline, project.visualMode) {
        PromptBridge.buildStage2BlueprintPrompt(project)
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Text("Stage 2 • Blender 4.2 LTS 3D Engine", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold)
            Text(
                "Zero bpy hallucinations: declarative blueprint -> Poly Haven CC0 HDRIs/props + Cycles Hybrid Mode 2+1 renderer -> 4x4 QA Sheet -> synced MP4.",
                color = VellaColors.TextMuted,
                fontSize = 12.5.sp
            )
        }

        item {
            Surface(shape = RoundedCornerShape(14.dp), color = VellaColors.Surface, border = BorderStroke(1.dp, VellaColors.Border)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        Text("1. Stage 2 3D Director Blueprint", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Surface(
                            shape = CircleShape,
                            color = if (project.sceneBlueprintJson.isNotBlank()) VellaColors.EmeraldSoft else VellaColors.SurfaceAlt
                        ) {
                            Text(
                                if (project.sceneBlueprintJson.isNotBlank()) "LOADED" else "NEEDED",
                                color = if (project.sceneBlueprintJson.isNotBlank()) VellaColors.Emerald else VellaColors.Gold,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                clipboard.setText(AnnotatedString(stage2Prompt))
                                Toast.makeText(context, "Stage 2 3D Prompt copied! Paste into Gemini Pro.", Toast.LENGTH_SHORT).show()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = VellaColors.Emerald, contentColor = Color.Black),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Copy 3D Prompt", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = {
                                val autoBp = PromptBridge.buildAutoStarterBlueprint(project)
                                onBlueprintSaved(autoBp)
                                Toast.makeText(context, "Auto-built starter 3D blueprint for ${project.scenes.size} scenes!", Toast.LENGTH_SHORT).show()
                            },
                            border = BorderStroke(1.dp, VellaColors.Border),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, null, tint = VellaColors.Gold, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Auto-Build Now", color = Color.White, fontSize = 12.sp)
                        }
                    }

                    OutlinedTextField(
                        value = pastedBlueprint,
                        onValueChange = { pastedBlueprint = it; blueprintError = "" },
                        placeholder = { Text("Optional: paste Gemini Pro's Stage 2 scene_blueprint.json here...", fontSize = 12.sp) },
                        minLines = 3,
                        maxLines = 6,
                        trailingIcon = {
                            IconButton(onClick = {
                                val clip = clipboard.getText()?.text.orEmpty()
                                if (clip.isNotBlank()) pastedBlueprint = clip
                            }) {
                                Icon(Icons.Rounded.ContentPaste, "Paste", tint = VellaColors.Emerald)
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (blueprintError.isNotBlank()) {
                        Text(blueprintError, color = VellaColors.Danger, fontSize = 12.sp)
                    }
                    if (pastedBlueprint.isNotBlank()) {
                        Button(
                            onClick = {
                                PromptBridge.validateStage2Blueprint(pastedBlueprint, project.id)
                                    .onSuccess { clean ->
                                        onBlueprintSaved(clean)
                                        pastedBlueprint = ""
                                        blueprintError = ""
                                        Toast.makeText(context, "Stage 2 3D Blueprint validated & saved!", Toast.LENGTH_SHORT).show()
                                    }
                                    .onFailure { blueprintError = it.message ?: "Invalid blueprint JSON" }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = VellaColors.Emerald, contentColor = Color.Black),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Validate & Save 3D Blueprint", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        item {
            Surface(shape = RoundedCornerShape(14.dp), color = VellaColors.Surface, border = BorderStroke(1.dp, VellaColors.Border)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val backendLabel = if (settings.renderBackend == "kaggle_dual_t4") "Kaggle GPU (auto-fallback to GitHub CPU)" else "GitHub Actions CPU"
                    Text("2. Cloud Blender 4.2 LTS Render", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "Engine: $backendLabel. Start with a fast 4x4 Visual QA Sheet (~2 min) to inspect lighting & framing, then render Preview 720p or Cinema 1080p MP4.",
                        color = VellaColors.TextMuted,
                        fontSize = 12.sp
                    )

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Scene Batch:", color = VellaColors.TextMuted, fontSize = 12.sp)
                        listOf(4 to "4 (Fast)", 8 to "8", 16 to "16", 60 to "All").forEach { (cnt, lbl) ->
                            val sel = maxScenes == cnt
                            Surface(
                                shape = CircleShape,
                                color = if (sel) VellaColors.Emerald else VellaColors.SurfaceAlt,
                                modifier = Modifier.clickable { maxScenes = cnt }
                            ) {
                                Text(lbl, color = if (sel) Color.Black else Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                            }
                        }
                    }

                    Button(
                        onClick = {
                            scope.launch {
                                busy = true
                                val bp = project.sceneBlueprintJson.ifBlank {
                                    PromptBridge.buildAutoStarterBlueprint(project).also(onBlueprintSaved)
                                }
                                statusMsg = "Uploading blueprint & starting 4x4 QA Contact Sheet..."
                                statusMsg = GitHubCloudClient.uploadBlueprintAndTriggerRender(
                                    settings.githubRepo, settings.githubToken, project, bp, "qa_sheet", settings.renderBackend, maxScenes
                                ).fold(onSuccess = { it }, onFailure = { "Error: ${it.message}" })
                                busy = false
                            }
                        },
                        enabled = !busy,
                        colors = ButtonDefaults.buttonColors(containerColor = VellaColors.Emerald, contentColor = Color.Black),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.GridView, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Render 4x4 Visual QA Sheet (Fast Check)", fontWeight = FontWeight.Bold)
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    busy = true
                                    val bp = project.sceneBlueprintJson.ifBlank {
                                        PromptBridge.buildAutoStarterBlueprint(project).also(onBlueprintSaved)
                                    }
                                    statusMsg = "Dispatching 720p Preview MP4 render..."
                                    statusMsg = GitHubCloudClient.uploadBlueprintAndTriggerRender(
                                        settings.githubRepo, settings.githubToken, project, bp, "preview_720p", settings.renderBackend, maxScenes
                                    ).fold(onSuccess = { it }, onFailure = { "Error: ${it.message}" })
                                    busy = false
                                }
                            },
                            enabled = !busy,
                            border = BorderStroke(1.dp, VellaColors.Emerald.copy(alpha = 0.6f)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Movie, null, tint = VellaColors.Emerald, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Render 720p MP4", color = Color.White, fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    busy = true
                                    val bp = project.sceneBlueprintJson.ifBlank {
                                        PromptBridge.buildAutoStarterBlueprint(project).also(onBlueprintSaved)
                                    }
                                    statusMsg = "Dispatching Cinema 1080p MP4 render..."
                                    statusMsg = GitHubCloudClient.uploadBlueprintAndTriggerRender(
                                        settings.githubRepo, settings.githubToken, project, bp, "cinema_1080p", settings.renderBackend, maxScenes
                                    ).fold(onSuccess = { it }, onFailure = { "Error: ${it.message}" })
                                    busy = false
                                }
                            },
                            enabled = !busy,
                            border = BorderStroke(1.dp, VellaColors.Gold.copy(alpha = 0.7f)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.HighQuality, null, tint = VellaColors.Gold, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Cinema 1080p", color = Color.White, fontSize = 12.sp)
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                busy = true
                                val run = GitHubCloudClient.fetchLatestRenderRun(settings.githubRepo, settings.githubToken)
                                val res = GitHubCloudClient.fetchProjectRenderResult(settings.githubRepo, project.id)
                                if (res != null) {
                                    onRenderSynced(res)
                                    statusMsg = "Synced render! ${res.summary}"
                                } else {
                                    statusMsg = run?.let { "Cloud Render Run #${it.runId}: ${it.status} ${it.conclusion}" }
                                        ?: "Waiting for render release (render-${project.id})..."
                                }
                                busy = false
                            }
                        },
                        enabled = !busy,
                        border = BorderStroke(1.dp, VellaColors.Border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Refresh, null, tint = Color.White, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Check Status & Sync QA / MP4 Output", color = Color.White, fontWeight = FontWeight.SemiBold)
                    }

                    if (statusMsg.isNotBlank()) {
                        Text(
                            statusMsg,
                            color = if (statusMsg.startsWith("Error")) VellaColors.Danger else VellaColors.Emerald,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }

        if (qaBitmap != null || project.qaSheetUrl.isNotBlank()) {
            item {
                Surface(shape = RoundedCornerShape(14.dp), color = VellaColors.SurfaceAlt, border = BorderStroke(1.dp, VellaColors.Emerald.copy(alpha = 0.55f))) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("4x4 Visual QA Contact Sheet", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        if (qaBitmap != null) {
                            Image(
                                bitmap = qaBitmap!!,
                                contentDescription = "4x4 Visual QA Sheet",
                                contentScale = ContentScale.FillWidth,
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                            )
                        } else {
                            Text("Loading QA sheet preview...", color = VellaColors.TextMuted, fontSize = 12.sp)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(PromptBridge.buildQaReviewPrompt(project)))
                                    Toast.makeText(context, "Vision QA Fix Prompt copied! Attach QA sheet in Gemini Pro.", Toast.LENGTH_SHORT).show()
                                },
                                border = BorderStroke(1.dp, VellaColors.Border),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Copy QA Fix Prompt", color = Color.White, fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = { enqueueDownload(context, project.qaSheetUrl, "VellaQA_${project.id}.png", "image/png") },
                                border = BorderStroke(1.dp, VellaColors.Border),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Save QA PNG", color = VellaColors.Emerald, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }

        if (project.videoDownloadUrl.isNotBlank() || thumbBitmap != null) {
            item {
                Surface(shape = RoundedCornerShape(14.dp), color = VellaColors.SurfaceAlt, border = BorderStroke(1.2.dp, VellaColors.Emerald)) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Finished Cloud Video & 3D Thumbnail", color = Color.White, fontSize = 15.5.sp, fontWeight = FontWeight.ExtraBold)
                        if (project.renderSummary.isNotBlank()) {
                            Text(project.renderSummary, color = VellaColors.Emerald, fontSize = 12.sp)
                        }
                        if (thumbBitmap != null) {
                            Image(
                                bitmap = thumbBitmap!!,
                                contentDescription = "3D Thumbnail Preview",
                                contentScale = ContentScale.FillWidth,
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                            )
                        }
                        if (project.videoDownloadUrl.isNotBlank()) {
                            Button(
                                onClick = { enqueueDownload(context, project.videoDownloadUrl, "VellaStudio_${project.id}.mp4", "video/mp4") },
                                colors = ButtonDefaults.buttonColors(containerColor = VellaColors.Emerald, contentColor = Color.Black),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.FileDownload, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Download Finished MP4 to Tablet", fontWeight = FontWeight.Bold)
                            }
                        }
                        if (project.thumbnailPreviewUrl.isNotBlank()) {
                            OutlinedButton(
                                onClick = { enqueueDownload(context, project.thumbnailPreviewUrl, "VellaThumb_${project.id}.png", "image/png") },
                                border = BorderStroke(1.dp, VellaColors.Border),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Download 3D Thumbnail PNG", color = Color.White)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun enqueueDownload(context: Context, url: String, fileName: String, mimeType: String) {
    if (url.isBlank()) return
    runCatching {
        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val req = DownloadManager.Request(Uri.parse(url))
            .setTitle(fileName)
            .setDescription("Downloading from Vella Studio Cloud")
            .setMimeType(mimeType)
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
        dm.enqueue(req)
        Toast.makeText(context, "Downloading $fileName to Downloads...", Toast.LENGTH_LONG).show()
    }.onFailure {
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
    }
}
