package com.vella.studio.ui

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vella.studio.data.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ScoutTabScreen(
    outliers: List<OutlierTopic>,
    trends: List<TrendSignal>,
    selectedNiche: String,
    strictNewSmallOnly: Boolean,
    isScanning: Boolean,
    statusNote: String,
    onSelectNiche: (String) -> Unit,
    onToggleStrictNewSmall: (Boolean) -> Unit,
    onScanLive: () -> Unit,
    onScanTrends: () -> Unit,
    onSyncCloud: () -> Unit,
    onUseTopic: (OutlierTopic) -> Unit,
    onUseTrend: (TrendSignal) -> Unit,
    onUseBlueprint: (ViralBlueprint) -> Unit
) {
    var scoutMode by remember { mutableIntStateOf(0) }
    val niches = remember { YouTubeOutlierScout.nicheQueries.keys.toList() }

    LaunchedEffect(scoutMode) {
        if (scoutMode == 1 && trends.isEmpty() && !isScanning) onScanTrends()
    }

    val filtered = remember(outliers, selectedNiche, strictNewSmallOnly) {
        val capSubs = if (strictNewSmallOnly) 60_000L else 120_000L
        outliers
            .filter { it.niche == selectedNiche && YouTubeOutlierScout.isVerifiedBreakout(it, capSubs) }
            .sortedByDescending { YouTubeOutlierScout.compositeBreakoutRank(it) }
    }
    val winner = filtered.firstOrNull()

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Text("Viral Radar & Breakout Scout", color = VellaColors.TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
            Text(
                "Hunts newly opened small breakout channels, predicts upcoming 30-day trends, and serves All-IQ blueprints.",
                color = VellaColors.TextMuted,
                fontSize = 13.sp
            )
            Spacer(Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                listOf(
                    Triple(0, "Breakouts", Icons.Rounded.LocalFireDepartment),
                    Triple(1, "Trends", Icons.Rounded.AutoGraph),
                    Triple(2, "All-IQ 10", Icons.Rounded.Bolt)
                ).forEach { (idx, label, icon) ->
                    val sel = scoutMode == idx
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (sel) VellaColors.Emerald else VellaColors.Surface,
                        border = BorderStroke(1.dp, if (sel) VellaColors.Emerald else VellaColors.Border),
                        modifier = Modifier.weight(1f).clickable { scoutMode = idx }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp)
                        ) {
                            Icon(icon, null, tint = if (sel) Color.Black else VellaColors.Emerald, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(label, color = if (sel) Color.Black else Color.White, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        when (scoutMode) {
            1 -> {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = onScanTrends,
                            enabled = !isScanning,
                            colors = ButtonDefaults.buttonColors(containerColor = VellaColors.Emerald, contentColor = Color.Black),
                            modifier = Modifier.weight(1f)
                        ) {
                            if (isScanning) CircularProgressIndicator(strokeWidth = 2.dp, color = Color.Black, modifier = Modifier.size(16.dp))
                            else Icon(Icons.Rounded.AutoGraph, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isScanning) "Scanning..." else "Predict Trends Now", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = onSyncCloud,
                            enabled = !isScanning,
                            border = BorderStroke(1.dp, VellaColors.Border),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Refresh, null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Sync Cloud", color = Color.White)
                        }
                    }
                    if (statusNote.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(statusNote, color = VellaColors.Emerald, fontSize = 12.sp)
                    }
                }
                items(trends, key = { it.id }) { tr ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = VellaColors.Surface,
                        border = BorderStroke(1.dp, VellaColors.Border),
                        modifier = Modifier.fillMaxWidth().clickable { onUseTrend(tr) }
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                Surface(shape = CircleShape, color = VellaColors.EmeraldSoft) {
                                    Text("${tr.source} • ${tr.trafficLabel}", color = VellaColors.Emerald, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp))
                                }
                                Surface(shape = RoundedCornerShape(6.dp), color = Color.Black) {
                                    Text(tr.suggestedThumbText.ifBlank { "${tr.suggestedMinutes}M" }, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Black, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                                }
                            }
                            Text(tr.suggestedTitle, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            if (tr.keyword.isNotBlank()) Text(tr.keyword, color = VellaColors.Gold, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            Text("Auto-Length: ${tr.suggestedMinutes} min  •  ${tr.formatLabel}  •  ${tr.peakWindow}", color = VellaColors.TextMuted, fontSize = 11.5.sp)
                        }
                    }
                }
            }
            2 -> {
                item {
                    Text(
                        "Engineered for Hybrid Mode 2+1 (Cinema-3D atmosphere + Mode-1 comic clarity). Zero jargon, dual-brain hooks, auto-decided length.",
                        color = VellaColors.TextMuted,
                        fontSize = 12.5.sp
                    )
                }
                itemsIndexed(PromptBridge.allIqBlueprints, key = { _, bp -> bp.id }) { idx, bp ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = VellaColors.Surface,
                        border = BorderStroke(1.dp, if (idx == 0) VellaColors.Emerald.copy(alpha = 0.6f) else VellaColors.Border),
                        modifier = Modifier.fillMaxWidth().clickable { onUseBlueprint(bp) }
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                Surface(shape = CircleShape, color = VellaColors.EmeraldSoft) {
                                    Text("#${idx + 1} • ${bp.recommendedMinutes}m • ${bp.archetype.uppercase(Locale.US)}", color = VellaColors.Emerald, fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                                }
                                Surface(shape = RoundedCornerShape(6.dp), color = Color.Black) {
                                    Text(bp.thumbnailText, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Black, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                                }
                            }
                            Text(bp.title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Text("\"${bp.openingHook}\"", color = VellaColors.TextMuted, fontSize = 12.sp)
                            Text("3D Thumbnail: ${bp.thumbnailFrame}", color = VellaColors.Gold, fontSize = 11.5.sp)
                        }
                    }
                }
            }
            else -> {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        niches.forEach { n ->
                            val sel = n == selectedNiche
                            Surface(
                                shape = CircleShape,
                                color = if (sel) VellaColors.Emerald else VellaColors.Surface,
                                border = BorderStroke(1.dp, if (sel) VellaColors.Emerald else VellaColors.Border),
                                modifier = Modifier.clickable { onSelectNiche(n) }
                            ) {
                                Text(n, color = if (sel) Color.Black else VellaColors.TextPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp))
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Tune, null, tint = VellaColors.TextMuted, modifier = Modifier.size(16.dp))
                        listOf(true to "New & Tiny (<60K subs)", false to "All Small (<120K subs)").forEach { (strict, lbl) ->
                            val sel = strictNewSmallOnly == strict
                            Surface(
                                shape = CircleShape,
                                color = if (sel) VellaColors.EmeraldSoft else VellaColors.Surface,
                                border = BorderStroke(1.dp, if (sel) VellaColors.Emerald else VellaColors.Border),
                                modifier = Modifier.clickable { onToggleStrictNewSmall(strict) }
                            ) {
                                Text(lbl, color = if (sel) VellaColors.Emerald else VellaColors.TextMuted, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp))
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = onScanLive,
                            enabled = !isScanning,
                            colors = ButtonDefaults.buttonColors(containerColor = VellaColors.Emerald, contentColor = Color.Black),
                            modifier = Modifier.weight(1f)
                        ) {
                            if (isScanning) CircularProgressIndicator(strokeWidth = 2.dp, color = Color.Black, modifier = Modifier.size(16.dp))
                            else Icon(Icons.Rounded.Explore, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isScanning) "Scanning..." else "Live Breakout Scan", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = onSyncCloud,
                            enabled = !isScanning,
                            border = BorderStroke(1.dp, VellaColors.Border),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Refresh, null, tint = VellaColors.TextPrimary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Sync Daily Cloud", color = VellaColors.TextPrimary)
                        }
                    }
                    if (statusNote.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(statusNote, color = VellaColors.Emerald, fontSize = 12.sp)
                    }
                }

                if (winner != null) {
                    item {
                        val ageTxt = PromptBridge.formatAgeLabel(winner.channelAgeDays)
                        val vidTxt = if (winner.videoCount > 0) "${winner.videoCount} vids" else ""
                        val badgeParts = buildList {
                            if (winner.isNewChannel) add("NEW CHANNEL")
                            add("${winner.outlierScore}x BREAKOUT")
                            if (winner.allIqScore > 0) add("ALL-IQ ${winner.allIqScore}")
                        }.joinToString(" • ")

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = VellaColors.SurfaceAlt,
                            border = BorderStroke(1.2.dp, VellaColors.Emerald.copy(alpha = 0.65f))
                        ) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Surface(shape = CircleShape, color = VellaColors.EmeraldSoft) {
                                    Text(badgeParts, color = VellaColors.Emerald, fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                                }
                                Text(winner.title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                val metaLine = buildList {
                                    add(winner.channelName)
                                    add("${PromptBridge.formatCompact(winner.subscribers)} subs")
                                    if (ageTxt.isNotBlank()) add(ageTxt)
                                    if (vidTxt.isNotBlank()) add(vidTxt)
                                    add("${PromptBridge.formatCompact(winner.views)} views")
                                    add("${winner.durationSec / 60}m ${winner.durationSec % 60}s")
                                }.joinToString("  •  ")
                                Text(metaLine, color = VellaColors.TextMuted, fontSize = 12.sp)
                                Button(
                                    onClick = { onUseTopic(winner) },
                                    colors = ButtonDefaults.buttonColors(containerColor = VellaColors.Emerald, contentColor = Color.Black),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Alter & Auto-Write Script", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                items(filtered.drop(1), key = { it.videoId.ifBlank { it.title } }) { topic ->
                    val ageTxt = PromptBridge.formatAgeLabel(topic.channelAgeDays)
                    val vidTxt = if (topic.videoCount > 0) "${topic.videoCount} vids" else ""
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = VellaColors.Surface,
                        border = BorderStroke(1.dp, VellaColors.Border),
                        modifier = Modifier.fillMaxWidth().clickable { onUseTopic(topic) }
                    ) {
                        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Surface(shape = RoundedCornerShape(10.dp), color = VellaColors.EmeraldSoft) {
                                    Text("${topic.outlierScore}x", color = VellaColors.Emerald, fontSize = 13.sp, fontWeight = FontWeight.Black, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                                }
                                if (topic.isNewChannel) {
                                    Spacer(Modifier.height(4.dp))
                                    Text("NEW", color = VellaColors.Gold, fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(topic.title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                val info = buildList {
                                    add(topic.channelName)
                                    add("${PromptBridge.formatCompact(topic.subscribers)} subs")
                                    if (ageTxt.isNotBlank()) add(ageTxt)
                                    if (vidTxt.isNotBlank()) add(vidTxt)
                                    add("${PromptBridge.formatCompact(topic.views)} views")
                                }.joinToString(" • ")
                                Text(info, color = VellaColors.TextMuted, fontSize = 11.5.sp)
                            }
                        }
                    }
                }

                if (filtered.isEmpty() && !isScanning) {
                    item {
                        Text(
                            "No verified small-channel breakouts cached in $selectedNiche yet. Tap 'Live Breakout Scan', 'Trends', or 'All-IQ 10'.",
                            color = VellaColors.TextMuted,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(vertical = 18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ChannelTabScreen(
    settings: StudioSettings,
    snapshot: ChannelSnapshot?,
    trends: List<TrendSignal>,
    outliers: List<OutlierTopic>,
    onUpdateChannelBrand: (String, String) -> Unit,
    onSnapshotFetched: (ChannelSnapshot) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current

    var brandName by remember(settings.channelBrandName) { mutableStateOf(settings.channelBrandName) }
    var handleInput by remember(settings.channelHandleOrUrl) { mutableStateOf(settings.channelHandleOrUrl) }
    var manualCtr by remember { mutableStateOf("") }
    var manualAvd by remember { mutableStateOf("") }
    var manualNotes by remember { mutableStateOf("") }
    var isRefreshing by remember { mutableStateOf(false) }
    var statusMsg by remember { mutableStateOf("") }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Text("My Channel Command Center", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
            Text(
                "Lock in your unique brand name now, then paste your YouTube @handle once created for live upload tracking & AI strategy.",
                color = VellaColors.TextMuted,
                fontSize = 13.sp
            )
        }

        item {
            Surface(shape = RoundedCornerShape(14.dp), color = VellaColors.Surface, border = BorderStroke(1.dp, VellaColors.Border)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Unique Channel Name (0 YouTube Matches):", color = VellaColors.Emerald, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        PromptBridge.suggestedBrandNames.forEach { (name, _) ->
                            val sel = brandName.equals(name, true)
                            Surface(
                                shape = CircleShape,
                                color = if (sel) VellaColors.Emerald else VellaColors.SurfaceAlt,
                                modifier = Modifier.clickable { brandName = name; onUpdateChannelBrand(name, handleInput.trim()) }
                            ) {
                                Text(name, color = if (sel) Color.Black else Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.dp))
                            }
                        }
                    }

                    OutlinedTextField(
                        value = brandName,
                        onValueChange = { brandName = it },
                        label = { Text("Active Brand Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = handleInput,
                        onValueChange = { handleInput = it },
                        label = { Text("Your YouTube @handle or URL (optional until created)") },
                        placeholder = { Text("@Rulorium or https://youtube.com/@Rulorium", fontSize = 12.5.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                onUpdateChannelBrand(brandName.trim().ifBlank { "Rulorium" }, handleInput.trim())
                                Toast.makeText(context, "Channel brand & handle saved!", Toast.LENGTH_SHORT).show()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = VellaColors.Emerald, contentColor = Color.Black),
                            modifier = Modifier.weight(1f)
                        ) { Text("Save Channel", fontWeight = FontWeight.Bold) }
                        OutlinedButton(
                            onClick = {
                                onUpdateChannelBrand(brandName.trim().ifBlank { "Rulorium" }, handleInput.trim())
                                scope.launch {
                                    isRefreshing = true
                                    statusMsg = "Fetching public YouTube channel metrics..."
                                    val res = TrendAndChannelEngine.fetchChannelSnapshot(handleInput)
                                    res.onSuccess { snap ->
                                        onSnapshotFetched(snap)
                                        statusMsg = "Tracked ${snap.channelName}: ${PromptBridge.formatCompact(snap.subscribers)} subs • ${snap.recentVideos.size} recent videos."
                                    }.onFailure { err ->
                                        statusMsg = "Error: ${err.message}"
                                    }
                                    isRefreshing = false
                                }
                            },
                            enabled = !isRefreshing && handleInput.isNotBlank(),
                            border = BorderStroke(1.dp, VellaColors.Border),
                            modifier = Modifier.weight(1f)
                        ) {
                            if (isRefreshing) CircularProgressIndicator(strokeWidth = 2.dp, color = VellaColors.Emerald, modifier = Modifier.size(16.dp))
                            else Icon(Icons.Rounded.Refresh, null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Track Live Stats", color = Color.White, fontSize = 12.5.sp)
                        }
                    }
                    if (statusMsg.isNotBlank()) {
                        Text(statusMsg, color = if (statusMsg.startsWith("Error")) VellaColors.Danger else VellaColors.Emerald, fontSize = 12.sp)
                    }
                }
            }
        }

        if (snapshot != null && snapshot.handleOrUrl.isNotBlank()) {
            item {
                val syncedAt = if (snapshot.lastCheckedMs > 0L) SimpleDateFormat("MMM d, HH:mm", Locale.US).format(Date(snapshot.lastCheckedMs)) else ""
                Surface(shape = RoundedCornerShape(14.dp), color = VellaColors.SurfaceAlt, border = BorderStroke(1.dp, VellaColors.Emerald.copy(alpha = 0.55f))) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                            Text(snapshot.channelName, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                            if (syncedAt.isNotBlank()) Text("Synced $syncedAt", color = VellaColors.TextMuted, fontSize = 11.sp)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            StatPill("SUBS", PromptBridge.formatCompact(snapshot.subscribers))
                            StatPill("VIDEOS", snapshot.videoCount.toString())
                            if (snapshot.joinedDate.isNotBlank()) StatPill("JOINED", snapshot.joinedDate)
                        }
                    }
                }
            }
            if (snapshot.recentVideos.isNotEmpty()) {
                item { Text("Tracked Uploads (${snapshot.recentVideos.size})", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold) }
                items(snapshot.recentVideos, key = { it.videoId }) { v ->
                    Surface(shape = RoundedCornerShape(12.dp), color = VellaColors.Surface, border = BorderStroke(1.dp, VellaColors.Border)) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(v.title, color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text("${PromptBridge.formatCompact(v.views)} views  •  ${v.durationSec / 60}m ${v.durationSec % 60}s  •  ${v.publishedLabel}", color = VellaColors.TextMuted, fontSize = 11.5.sp)
                        }
                    }
                }
            }
        } else {
            item {
                Surface(shape = RoundedCornerShape(14.dp), color = VellaColors.SurfaceAlt, border = BorderStroke(1.dp, VellaColors.Border)) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Pre-Launch Mode • Ready When You Open $brandName", color = VellaColors.Gold, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "• Visual Lock: Hybrid Mode 2+1 (Cinema 2.5D + Mode-1 visual clarity)\n" +
                                "• Launch Strategy: Upload 3 binge-linked videos in your first 10 days (10m Two-Worlds Swap + 14m Physics Epic + 13m Scale Shock)\n" +
                                "• Once live, paste your @$brandName handle above to track views & auto-link previous uploads in every description.",
                            color = VellaColors.TextMuted,
                            fontSize = 12.5.sp
                        )
                    }
                }
            }
        }

        item {
            Surface(shape = RoundedCornerShape(14.dp), color = VellaColors.Surface, border = BorderStroke(1.dp, VellaColors.Border)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Channel Analyst & Next-Video Strategist", color = Color.White, fontSize = 15.5.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "Enter private YouTube Studio CTR % and average view duration whenever a video stalls so Gemini Pro diagnoses and fixes it.",
                        color = VellaColors.TextMuted,
                        fontSize = 12.sp
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(value = manualCtr, onValueChange = { manualCtr = it }, label = { Text("CTR % (opt)") }, placeholder = { Text("e.g. 5.4%") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = manualAvd, onValueChange = { manualAvd = it }, label = { Text("Avg View (opt)") }, placeholder = { Text("e.g. 6:10") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = manualNotes, onValueChange = { manualNotes = it }, label = { Text("Retention drop-off or notes (opt)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            val prompt = PromptBridge.buildChannelAnalystPrompt(
                                brandName = brandName.trim().ifBlank { "Rulorium" },
                                snapshot = snapshot,
                                manualCtr = manualCtr.trim(),
                                manualAvd = manualAvd.trim(),
                                manualDropoff = manualNotes.trim(),
                                topTrends = trends,
                                topBreakouts = outliers
                            )
                            clipboard.setText(AnnotatedString(prompt))
                            Toast.makeText(context, "Channel Strategy Prompt copied! Paste into Gemini Pro.", Toast.LENGTH_SHORT).show()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = VellaColors.Emerald, contentColor = Color.Black),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Insights, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Copy Channel Strategy Prompt for Gemini Pro", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatPill(label: String, value: String) {
    Surface(shape = RoundedCornerShape(10.dp), color = VellaColors.Surface) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
            Text(label, color = VellaColors.TextMuted, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
            Text(value, color = VellaColors.Emerald, fontSize = 14.sp, fontWeight = FontWeight.Black)
        }
    }
}
