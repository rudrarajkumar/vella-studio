package com.vella.studio.ui

import android.media.AudioAttributes
import android.media.MediaPlayer
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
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
                            Text(
                                label,
                                color = if (sel) Color.Black else Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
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
                            if (isScanning) {
                                CircularProgressIndicator(strokeWidth = 2.dp, color = Color.Black, modifier = Modifier.size(16.dp))
                            } else {
                                Icon(Icons.Rounded.AutoGraph, null, modifier = Modifier.size(18.dp))
                            }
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
                                    Text(
                                        "${tr.source} • ${tr.trafficLabel}",
                                        color = VellaColors.Emerald,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                    )
                                }
                                Surface(shape = RoundedCornerShape(6.dp), color = Color.Black) {
                                    Text(
                                        tr.suggestedThumbText.ifBlank { "${tr.suggestedMinutes}M" },
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Black,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Text(tr.suggestedTitle, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            if (tr.keyword.isNotBlank()) {
                                Text(tr.keyword, color = VellaColors.Gold, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                            Text(
                                "Auto-Length: ${tr.suggestedMinutes} min  •  ${tr.formatLabel}  •  ${tr.peakWindow}",
                                color = VellaColors.TextMuted,
                                fontSize = 11.5.sp
                            )
                        }
                    }
                }
                if (trends.isEmpty() && !isScanning) {
                    item {
                        Text(
                            "Tap 'Predict Trends Now' to scan Google Trends (US + India) & the 30-day forward calendar.",
                            color = VellaColors.TextMuted,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(vertical = 18.dp)
                        )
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
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(shape = CircleShape, color = VellaColors.EmeraldSoft) {
                                    Text(
                                        "#${idx + 1} • ${bp.recommendedMinutes}m • ${bp.archetype.uppercase(Locale.US)}",
                                        color = VellaColors.Emerald,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                Surface(shape = RoundedCornerShape(6.dp), color = Color.Black) {
                                    Text(
                                        bp.thumbnailText,
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Black,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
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
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        niches.forEach { n ->
                            val sel = n == selectedNiche
                            Surface(
                                shape = CircleShape,
                                color = if (sel) VellaColors.Emerald else VellaColors.Surface,
                                border = BorderStroke(1.dp, if (sel) VellaColors.Emerald else VellaColors.Border),
                                modifier = Modifier.clickable { onSelectNiche(n) }
                            ) {
                                Text(
                                    n,
                                    color = if (sel) Color.Black else VellaColors.TextPrimary,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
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
                                Text(
                                    lbl,
                                    color = if (sel) VellaColors.Emerald else VellaColors.TextMuted,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                                )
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
                            if (isScanning) {
                                CircularProgressIndicator(strokeWidth = 2.dp, color = Color.Black, modifier = Modifier.size(16.dp))
                            } else {
                                Icon(Icons.Rounded.Explore, null, modifier = Modifier.size(18.dp))
                            }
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
                                    Text(
                                        badgeParts,
                                        color = VellaColors.Emerald,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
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
                                    Text("Alter & Upgrade in Stage 1 Bridge", fontWeight = FontWeight.Bold)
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
                        Row(
                            Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Surface(shape = RoundedCornerShape(10.dp), color = VellaColors.EmeraldSoft) {
                                    Text(
                                        "${topic.outlierScore}x",
                                        color = VellaColors.Emerald,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Black,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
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
                            "No small newly opened breakout channels cached in this niche yet. Tap 'Live Breakout Scan', 'Trends', or 'All-IQ 10' above.",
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
fun ScriptBridgeTabScreen(
    selectedOutlier: OutlierTopic?,
    selectedBlueprint: ViralBlueprint?,
    selectedTrend: TrendSignal?,
    activeProject: VellaProject?,
    channelSnapshot: ChannelSnapshot?,
    settings: StudioSettings,
    onClearSelection: () -> Unit,
    onProjectImported: (VellaProject) -> Unit,
    onSelectHook: (Int) -> Unit,
    onGoToAudio: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var customIdea by remember { mutableStateOf("") }
    var pastedJson by remember { mutableStateOf("") }
    var parseError by remember { mutableStateOf("") }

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
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Text("Stage 1 • Hybrid Cinema-Diorama Bridge", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold)
            Text(
                "Generates dual-voice scripts (Narrator + Character), Mode 2 HUD counters, Mode 1 thought-bubbles/pop-captions, dated Sources & full YouTube description.",
                color = VellaColors.TextMuted,
                fontSize = 12.5.sp
            )
        }

        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = VellaColors.Surface,
                border = BorderStroke(1.dp, VellaColors.Border)
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    when {
                        selectedTrend != null -> {
                            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                Text("Rising Trend (${selectedTrend.source}):", color = VellaColors.Emerald, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                TextButton(onClick = onClearSelection, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)) {
                                    Icon(Icons.Rounded.Close, null, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Custom Idea", fontSize = 12.sp)
                                }
                            }
                            Text(selectedTrend.suggestedTitle, color = Color.White, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                        selectedBlueprint != null -> {
                            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                Text("All-IQ Blueprint (${selectedBlueprint.archetype}):", color = VellaColors.Emerald, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                TextButton(onClick = onClearSelection, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)) {
                                    Icon(Icons.Rounded.Close, null, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Custom Idea", fontSize = 12.sp)
                                }
                            }
                            Text(selectedBlueprint.title, color = Color.White, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
                            Text("Thumbnail: ${selectedBlueprint.thumbnailText}", color = VellaColors.Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        selectedOutlier != null -> {
                            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                Text(
                                    "Small-Channel Breakout (${selectedOutlier.outlierScore}x • ${PromptBridge.formatCompact(selectedOutlier.subscribers)} subs):",
                                    color = VellaColors.Emerald,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                TextButton(onClick = onClearSelection, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)) {
                                    Icon(Icons.Rounded.Close, null, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Custom Idea", fontSize = 12.sp)
                                }
                            }
                            Text(selectedOutlier.title, color = Color.White, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
                            Text("Gemini Pro will ALTER this into a sharper original angle (never copied).", color = VellaColors.TextMuted, fontSize = 11.5.sp)
                        }
                        else -> {
                            OutlinedTextField(
                                value = customIdea,
                                onValueChange = { customIdea = it },
                                label = { Text("Type your own 'What If' or 'Swap' idea") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Recommended: $autoFormatNote",
                            color = VellaColors.Gold,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        if (targetMinutes != autoMins) {
                            TextButton(
                                onClick = { targetMinutes = autoMins },
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                            ) {
                                Text("Use ${autoMins}m", color = VellaColors.Emerald, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Length:", color = VellaColors.TextMuted, fontSize = 12.5.sp)
                        listOf(9, 10, 12, 14, 16).forEach { mins ->
                            val sel = mins == targetMinutes
                            Surface(
                                shape = CircleShape,
                                color = if (sel) VellaColors.Emerald else VellaColors.SurfaceAlt,
                                modifier = Modifier.clickable { targetMinutes = mins }
                            ) {
                                Text(
                                    "${mins}m",
                                    color = if (sel) Color.Black else Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }

                    Button(
                        onClick = {
                            clipboard.setText(AnnotatedString(stage1Prompt))
                            Toast.makeText(context, "Stage 1 Hybrid Prompt copied! Paste into Gemini Pro.", Toast.LENGTH_SHORT).show()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = VellaColors.Emerald, contentColor = Color.Black),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Copy Stage 1 Prompt for Gemini Pro", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = VellaColors.Surface,
                border = BorderStroke(1.dp, VellaColors.Border)
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        Text("Import Gemini Pro Script JSON", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        TextButton(onClick = {
                            val clip = clipboard.getText()?.text.orEmpty()
                            if (clip.isNotBlank()) pastedJson = clip
                        }) {
                            Icon(Icons.Rounded.ContentPaste, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Paste Clipboard")
                        }
                    }
                    OutlinedTextField(
                        value = pastedJson,
                        onValueChange = { pastedJson = it; parseError = "" },
                        placeholder = { Text("Paste Gemini Pro's JSON response here...", fontSize = 12.5.sp) },
                        minLines = 4,
                        maxLines = 8,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (parseError.isNotBlank()) {
                        Text(parseError, color = VellaColors.Danger, fontSize = 12.sp)
                    }
                    Button(
                        onClick = {
                            val res = PromptBridge.parseStage1Response(
                                rawText = pastedJson,
                                niche = seedNiche,
                                sourceOutlierTitle = seedTitle,
                                voiceId = settings.defaultVoice,
                                visualMode = settings.visualMode,
                                targetMinutes = targetMinutes
                            )
                            res.onSuccess { proj ->
                                parseError = ""
                                pastedJson = ""
                                onProjectImported(proj)
                                Toast.makeText(context, "Imported ${proj.scenes.size} scenes + upload kit!", Toast.LENGTH_SHORT).show()
                            }.onFailure { err ->
                                parseError = err.message ?: "Invalid JSON format"
                            }
                        },
                        enabled = pastedJson.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = VellaColors.Emerald, contentColor = Color.Black),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.CheckCircle, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Validate & Load Project", fontWeight = FontWeight.Bold)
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
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = VellaColors.SurfaceAlt,
                    border = BorderStroke(1.dp, VellaColors.Emerald.copy(alpha = 0.5f))
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(activeProject.title, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Surface(shape = RoundedCornerShape(6.dp), color = Color.Black) {
                                Text(
                                    activeProject.thumbnailText.uppercase(Locale.US),
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Black,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Text(
                                "${activeProject.scenes.size} scenes • $totalWords words (~${String.format(Locale.US, "%.1f", estMin)}m)",
                                color = VellaColors.TextMuted,
                                fontSize = 12.sp
                            )
                        }
                        if (activeProject.mascotAnchor.isNotBlank()) {
                            Text("Emotional Mascot: ${activeProject.mascotAnchor}", color = VellaColors.Emerald, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                        if (activeProject.thumbnailConcept.isNotBlank()) {
                            Text("Thumbnail Frame: ${activeProject.thumbnailConcept}", color = VellaColors.TextMuted, fontSize = 12.sp)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = onGoToAudio,
                                colors = ButtonDefaults.buttonColors(containerColor = VellaColors.Emerald, contentColor = Color.Black),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.GraphicEq, null, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Dual-Voice Audio", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                            }
                            OutlinedButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(ytDescription))
                                    Toast.makeText(context, "Full YouTube description (chapters + sources) copied!", Toast.LENGTH_SHORT).show()
                                },
                                border = BorderStroke(1.dp, VellaColors.Border),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Description, null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Copy YT Desc", color = Color.White, fontSize = 12.5.sp)
                            }
                        }
                    }
                }
            }

            if (activeProject.hooks.isNotEmpty()) {
                item {
                    Text("5 Cold-Open Hook Drafts (Tap to activate)", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
                itemsIndexed(activeProject.hooks) { idx, hook ->
                    val sel = idx == activeProject.selectedHookIndex
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (sel) VellaColors.EmeraldSoft else VellaColors.Surface,
                        border = BorderStroke(1.dp, if (sel) VellaColors.Emerald else VellaColors.Border),
                        modifier = Modifier.fillMaxWidth().clickable { onSelectHook(idx) }
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Text("Hook #${idx + 1}" + if (sel) " (ACTIVE)" else "", color = if (sel) VellaColors.Emerald else VellaColors.TextMuted, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(4.dp))
                            Text(hook, color = Color.White, fontSize = 13.sp)
                        }
                    }
                }
            }

            item {
                Text("Hybrid Scene Storyboard (${activeProject.scenes.size} scenes)", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
            items(activeProject.scenes, key = { it.sceneNumber }) { sc ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = VellaColors.Surface,
                    border = BorderStroke(1.dp, VellaColors.Border)
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        val spkBadge = if (sc.speaker == "character") "CHARACTER REACTION" else "NARRATOR"
                        Text(
                            "#${sc.sceneNumber}  •  $spkBadge  •  ${sc.chapter}",
                            color = if (sc.speaker == "character") VellaColors.Gold else VellaColors.Emerald,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(sc.narration, color = Color.White, fontSize = 13.sp)
                        Text("3D Shot: ${sc.visualSummary}", color = VellaColors.TextMuted, fontSize = 11.5.sp)
                        val overlays = buildList {
                            if (sc.hudCounter.isNotBlank()) add("HUD: ${sc.hudCounter}")
                            if (sc.popCaption.isNotBlank()) add("POP: ${sc.popCaption}")
                            if (sc.thoughtBubble.isNotBlank()) add("BUBBLE: ${sc.thoughtBubble}")
                        }.joinToString("  •  ")
                        if (overlays.isNotBlank()) {
                            Text(overlays, color = VellaColors.Emerald, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Text("Camera: ${sc.cameraMove}  •  SFX: ${sc.sfxCue}", color = VellaColors.Gold, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun CloudAudioTabScreen(
    project: VellaProject?,
    settings: StudioSettings,
    onUpdateVoice: (String) -> Unit,
    onAudioFetched: (AudioSyncResult) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    var busy by remember { mutableStateOf(false) }
    var statusMsg by remember { mutableStateOf("") }
    var lastRun by remember { mutableStateOf<CloudRunInfo?>(null) }
    var isPlayingPreview by remember { mutableStateOf(false) }
    var isPreparingPreview by remember { mutableStateOf(false) }
    var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }

    fun releasePlayer() {
        runCatching { mediaPlayer?.stop() }
        runCatching { mediaPlayer?.release() }
        mediaPlayer = null
        isPlayingPreview = false
        isPreparingPreview = false
    }

    DisposableEffect(project?.id) {
        onDispose { releasePlayer() }
    }

    val voices = remember {
        listOf(
            "bm_george" to "George (Warm UK Documentary • Slot Style)",
            "am_michael" to "Michael (Deep US Cinema Narrator)",
            "am_adam" to "Adam (Crisp Fast-Paced Storyteller)",
            "af_heart" to "Heart (Warm Expressive Narrator)"
        )
    }

    if (project == null) {
        Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Text("Import a Stage 1 script in the Script tab first.", color = VellaColors.TextMuted, fontSize = 14.sp)
        }
        return
    }

    val charLines = remember(project.scenes) { project.scenes.count { it.speaker == "character" } }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Text("Dual-Voice Cloud Studio Audio", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
            Text(
                "Automatically switches voices between Narrator and Character Reactions ($charLines reaction beats detected), normalizes to -16 LUFS, and locks exact chapter & Blender 3D timestamps.",
                color = VellaColors.TextMuted,
                fontSize = 13.sp
            )
        }

        item {
            Surface(shape = RoundedCornerShape(14.dp), color = VellaColors.Surface, border = BorderStroke(1.dp, VellaColors.Border)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Project: ${project.title} (${project.id})", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text("Primary Narrator Voice (Character lines auto-paired):", color = VellaColors.TextMuted, fontSize = 12.sp)
                    voices.forEach { (id, label) ->
                        val sel = project.voiceId == id
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (sel) VellaColors.EmeraldSoft else Color.Transparent)
                                .clickable { onUpdateVoice(id) }
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                if (sel) Icons.Rounded.CheckCircle else Icons.Rounded.GraphicEq,
                                null,
                                tint = if (sel) VellaColors.Emerald else VellaColors.TextMuted,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(label, color = Color.White, fontSize = 13.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal)
                        }
                    }

                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = {
                            scope.launch {
                                busy = true
                                statusMsg = "Uploading script.json & dispatching Dual-Voice Cloud worker..."
                                val res = GitHubCloudClient.uploadScriptAndTriggerAudio(settings.githubRepo, settings.githubToken, project)
                                statusMsg = res.fold(
                                    onSuccess = { it },
                                    onFailure = { "Error: ${it.message}" }
                                )
                                busy = false
                            }
                        },
                        enabled = !busy,
                        colors = ButtonDefaults.buttonColors(containerColor = VellaColors.Emerald, contentColor = Color.Black),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.CloudUpload, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Generate Dual-Voice Narration & Timestamps", fontWeight = FontWeight.Bold)
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    busy = true
                                    lastRun = GitHubCloudClient.fetchLatestAudioRun(settings.githubRepo, settings.githubToken)
                                    val fetched = GitHubCloudClient.fetchProjectAudioResult(settings.githubRepo, project.id)
                                    if (fetched != null) {
                                        onAudioFetched(fetched)
                                        statusMsg = "Synced ${fetched.timings.size} exact scene timings (${fetched.engineUsed})! Description chapters auto-updated."
                                    } else {
                                        statusMsg = lastRun?.let { "Cloud Run #${it.runId}: ${it.status} ${it.conclusion}" }
                                            ?: "Waiting for audio release (audio-${project.id})..."
                                    }
                                    busy = false
                                }
                            },
                            enabled = !busy,
                            border = BorderStroke(1.dp, VellaColors.Border),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Refresh, null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Check & Sync Audio", color = Color.White, fontSize = 12.5.sp)
                        }
                        OutlinedButton(
                            onClick = {
                                val exported = PromptBridge.exportProjectScriptJson(
                                    project.title, project.thumbnailText, project.thumbnailConcept,
                                    project.voiceId, project.voiceSpeed, project.visualMode, project.scenes
                                )
                                clipboard.setText(AnnotatedString(exported))
                                Toast.makeText(context, "Copied script.json to clipboard", Toast.LENGTH_SHORT).show()
                            },
                            border = BorderStroke(1.dp, VellaColors.Border),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.ContentCopy, null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Copy script.json", color = Color.White, fontSize = 12.5.sp)
                        }
                    }

                    if (statusMsg.isNotBlank()) {
                        Text(statusMsg, color = if (statusMsg.startsWith("Error")) VellaColors.Danger else VellaColors.Emerald, fontSize = 12.sp)
                    }
                }
            }
        }

        if (project.audioDownloadUrl.isNotBlank()) {
            item {
                Surface(shape = RoundedCornerShape(14.dp), color = VellaColors.SurfaceAlt, border = BorderStroke(1.dp, VellaColors.Emerald.copy(alpha = 0.5f))) {
                    Row(
                        Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Studio Narration Ready", color = Color.White, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                            val engLabel = project.audioEngineUsed.ifBlank { "Cloud TTS" }
                            Text("${project.audioTimeline.size} timed scenes • $engLabel", color = VellaColors.Emerald, fontSize = 12.sp)
                        }
                        Button(
                            onClick = {
                                if (isPlayingPreview || isPreparingPreview) {
                                    releasePlayer()
                                } else {
                                    releasePlayer()
                                    isPreparingPreview = true
                                    runCatching {
                                        val mp = MediaPlayer().apply {
                                            setAudioAttributes(
                                                AudioAttributes.Builder()
                                                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                                                    .setUsage(AudioAttributes.USAGE_MEDIA)
                                                    .build()
                                            )
                                            setDataSource(project.audioDownloadUrl)
                                            setOnPreparedListener {
                                                isPreparingPreview = false
                                                it.start()
                                                isPlayingPreview = true
                                            }
                                            setOnCompletionListener { releasePlayer() }
                                            setOnErrorListener { _, _, _ ->
                                                releasePlayer()
                                                Toast.makeText(context, "Audio playback error — retry in a moment.", Toast.LENGTH_SHORT).show()
                                                true
                                            }
                                            prepareAsync()
                                        }
                                        mediaPlayer = mp
                                    }.onFailure { releasePlayer() }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = VellaColors.Emerald, contentColor = Color.Black)
                        ) {
                            Icon(if (isPlayingPreview || isPreparingPreview) Icons.Rounded.Stop else Icons.Rounded.PlayArrow, null)
                            Spacer(Modifier.width(4.dp))
                            Text(
                                when {
                                    isPreparingPreview -> "Loading..."
                                    isPlayingPreview -> "Stop"
                                    else -> "Play"
                                },
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        if (project.audioTimeline.isNotEmpty()) {
            item {
                Text("Exact Scene Timestamps (Locked for Phase 2B Blender 3D)", color = Color.White, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
            }
            items(project.audioTimeline, key = { it.sceneNumber }) { t ->
                Text(
                    "Scene #${t.sceneNumber}:  ${formatMs(t.startMs)} → ${formatMs(t.endMs)}  (${String.format(Locale.US, "%.2f", t.durationMs / 1000.0)}s)",
                    color = VellaColors.TextMuted,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp
                )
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
                "Lock in your unique brand name now, then paste your YouTube @handle once you create the channel for live upload tracking & AI strategy.",
                color = VellaColors.TextMuted,
                fontSize = 13.sp
            )
        }

        item {
            Surface(shape = RoundedCornerShape(14.dp), color = VellaColors.Surface, border = BorderStroke(1.dp, VellaColors.Border)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Unique Channel Name (0 YouTube Matches):", color = VellaColors.Emerald, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        PromptBridge.suggestedBrandNames.forEach { (name, _) ->
                            val sel = brandName.equals(name, true)
                            Surface(
                                shape = CircleShape,
                                color = if (sel) VellaColors.Emerald else VellaColors.SurfaceAlt,
                                modifier = Modifier.clickable { brandName = name; onUpdateChannelBrand(name, handleInput.trim()) }
                            ) {
                                Text(
                                    name,
                                    color = if (sel) Color.Black else Color.White,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = brandName,
                        onValueChange = { brandName = it },
                        label = { Text("Active Brand Name (used in scripts & descriptions)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = handleInput,
                        onValueChange = { handleInput = it },
                        label = { Text("Your YouTube @handle or URL (leave blank until created)") },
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
                        ) {
                            Text("Save Channel", fontWeight = FontWeight.Bold)
                        }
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
                            if (isRefreshing) {
                                CircularProgressIndicator(strokeWidth = 2.dp, color = VellaColors.Emerald, modifier = Modifier.size(16.dp))
                            } else {
                                Icon(Icons.Rounded.Refresh, null, tint = Color.White, modifier = Modifier.size(16.dp))
                            }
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
                val syncedAt = if (snapshot.lastCheckedMs > 0L) {
                    SimpleDateFormat("MMM d, HH:mm", Locale.US).format(Date(snapshot.lastCheckedMs))
                } else ""
                Surface(shape = RoundedCornerShape(14.dp), color = VellaColors.SurfaceAlt, border = BorderStroke(1.dp, VellaColors.Emerald.copy(alpha = 0.55f))) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                            Text(snapshot.channelName, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                            if (syncedAt.isNotBlank()) {
                                Text("Synced $syncedAt", color = VellaColors.TextMuted, fontSize = 11.sp)
                            }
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
                item {
                    Text("Tracked Uploads (${snapshot.recentVideos.size})", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
                items(snapshot.recentVideos, key = { it.videoId }) { v ->
                    Surface(shape = RoundedCornerShape(12.dp), color = VellaColors.Surface, border = BorderStroke(1.dp, VellaColors.Border)) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(v.title, color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${PromptBridge.formatCompact(v.views)} views  •  ${v.durationSec / 60}m ${v.durationSec % 60}s  •  ${v.publishedLabel}",
                                color = VellaColors.TextMuted,
                                fontSize = 11.5.sp
                            )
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
                            "• Visual Lock: Hybrid Mode 2+1 (Cinema-3D atmosphere + Mode-1 visual clarity)\n" +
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
                        "Private YouTube Studio metrics (CTR %, exact retention drop-off) can't be scraped without OAuth—enter them below whenever a video stalls so Gemini Pro diagnoses and fixes it.",
                        color = VellaColors.TextMuted,
                        fontSize = 12.sp
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = manualCtr,
                            onValueChange = { manualCtr = it },
                            label = { Text("CTR % (opt)") },
                            placeholder = { Text("e.g. 5.4%") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = manualAvd,
                            onValueChange = { manualAvd = it },
                            label = { Text("Avg View (opt)") },
                            placeholder = { Text("e.g. 6:10") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = manualNotes,
                        onValueChange = { manualNotes = it },
                        label = { Text("Retention drop-off or audience notes (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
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
                            Toast.makeText(context, "Channel Analyst Prompt copied! Paste into Gemini Pro.", Toast.LENGTH_SHORT).show()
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

@Composable
fun SettingsTabScreen(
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
    var showToken by remember { mutableStateOf(false) }
    var backend by remember(settings.renderBackend) { mutableStateOf(settings.renderBackend) }
    var visualMode by remember(settings.visualMode) { mutableStateOf(settings.visualMode) }
    var note by remember { mutableStateOf("") }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Text("Vella Studio Cloud Settings", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
            Text(
                "Zero paid APIs. Tokens stay strictly on your tablet (never embedded in the public GitHub repo so GitHub never revokes them).",
                color = VellaColors.TextMuted,
                fontSize = 13.sp
            )
        }

        item {
            Surface(shape = RoundedCornerShape(14.dp), color = VellaColors.Surface, border = BorderStroke(1.dp, VellaColors.Border)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = repo,
                        onValueChange = { repo = it },
                        label = { Text("GitHub Repo (owner/vella-studio)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = token,
                        onValueChange = { token = it },
                        label = { Text("GitHub Token (stored locally on tablet)") },
                        singleLine = true,
                        visualTransformation = if (showToken) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = {
                                    val clip = clipboard.getText()?.text?.trim().orEmpty()
                                    if (clip.isNotBlank()) {
                                        token = clip
                                        Toast.makeText(context, "Token pasted! Tap Save Settings.", Toast.LENGTH_SHORT).show()
                                    }
                                }) {
                                    Icon(Icons.Rounded.ContentPaste, "Paste token", tint = VellaColors.Emerald)
                                }
                                IconButton(onClick = { showToken = !showToken }) {
                                    Icon(
                                        if (showToken) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        "Toggle token visibility",
                                        tint = VellaColors.TextMuted
                                    )
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("3D Visual Mode:", color = VellaColors.TextMuted, fontSize = 12.sp)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        listOf(
                            "hybrid_m2_m1" to "Hybrid Mode 2+1",
                            "mode2_cinema" to "Mode 2 Cinema",
                            "mode1_toon" to "Mode 1 Toon"
                        ).forEach { (id, lbl) ->
                            val sel = visualMode == id
                            Surface(
                                shape = CircleShape,
                                color = if (sel) VellaColors.Emerald else VellaColors.SurfaceAlt,
                                modifier = Modifier.clickable { visualMode = id }
                            ) {
                                Text(lbl, color = if (sel) Color.Black else Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
                            }
                        }
                    }

                    Text("Phase 2B 3D Render Engine ($0):", color = VellaColors.TextMuted, fontSize = 12.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("kaggle_dual_t4" to "Kaggle Dual-T4 GPU", "github_parallel" to "GitHub Parallel Farm").forEach { (id, lbl) ->
                            val sel = backend == id
                            Surface(
                                shape = CircleShape,
                                color = if (sel) VellaColors.Emerald else VellaColors.SurfaceAlt,
                                modifier = Modifier.clickable { backend = id }
                            ) {
                                Text(lbl, color = if (sel) Color.Black else Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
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
                                        renderBackend = backend,
                                        visualMode = visualMode
                                    )
                                )
                                Toast.makeText(context, "Settings saved!", Toast.LENGTH_SHORT).show()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = VellaColors.Emerald, contentColor = Color.Black),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Save Settings", fontWeight = FontWeight.Bold)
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
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Run Cloud Radar", color = Color.White)
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = onExportConfig,
                            border = BorderStroke(1.dp, VellaColors.Border),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.FileDownload, null, tint = VellaColors.Emerald, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Backup Config", color = Color.White, fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = onImportConfig,
                            border = BorderStroke(1.dp, VellaColors.Border),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.FileUpload, null, tint = VellaColors.Emerald, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Restore Config", color = Color.White, fontSize = 12.sp)
                        }
                    }

                    if (note.isNotBlank()) Text(note, color = if (note.startsWith("Error")) VellaColors.Danger else VellaColors.Emerald, fontSize = 12.sp)
                }
            }
        }

        item {
            Text("Saved Projects (${projects.size})", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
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

private fun formatMs(ms: Long): String {
    val totalSec = ms / 1000L
    val m = totalSec / 60L
    val s = totalSec % 60L
    val rem = (ms % 1000L) / 100L
    return String.format(Locale.US, "%02d:%02d.%d", m, s, rem)
}
