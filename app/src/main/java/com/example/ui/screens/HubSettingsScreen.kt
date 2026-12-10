package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AiProviderProfile
import com.example.data.model.AiProviderType
import com.example.data.model.EditorThemePreset
import com.example.data.model.GitSnapshotSummary
import com.example.data.model.MiniAppItem
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.CodeFont
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldDim
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.RoseError
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletAccent
import com.example.ui.viewmodel.AntiGemUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HubSettingsScreen(
    state: AntiGemUiState,
    onUpsertProvider: (String?, String, AiProviderType, String, String, String, Int, Boolean) -> Unit,
    onToggleProvider: (AiProviderProfile, Boolean) -> Unit,
    onTestProvider: (AiProviderProfile) -> Unit,
    onResetCooldown: (AiProviderProfile) -> Unit,
    onDeleteProvider: (String) -> Unit,
    onCommitSnapshot: (String) -> Unit,
    onInspectDiff: (String) -> Unit,
    onRestoreSnapshot: (GitSnapshotSummary) -> Unit,
    onLaunchMiniApp: (MiniAppItem) -> Unit,
    onForkMiniApp: (MiniAppItem) -> Unit,
    onUpdateFontSize: (Int) -> Unit,
    onSetWordWrap: (Boolean) -> Unit,
    onSetLineNumbers: (Boolean) -> Unit,
    onSetAutoSave: (Boolean) -> Unit,
    onSetTokenSaver: (Boolean) -> Unit,
    onSetTheme: (EditorThemePreset) -> Unit,
    onSetBanglaUi: (Boolean) -> Unit
) {
    val bn = state.settings.banglaUi
    var sectionIndex by remember { mutableIntStateOf(0) } // 0=Router, 1=Git, 2=MiniApps, 3=Settings
    var editingProvider by remember { mutableStateOf<AiProviderProfile?>(null) }
    var showAddProvider by remember { mutableStateOf(false) }

    val tabs = if (bn) listOf("AI রাউটার", "Git", "মিনি-অ্যাপ", "সেটিংস")
    else listOf("AI Router", "Git", "Mini-Apps", "Settings")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        // Section Selector Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(ObsidianSurface)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            tabs.forEachIndexed { idx, label ->
                val sel = idx == sectionIndex
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (sel) EmeraldDim else ObsidianBg)
                        .border(1.dp, if (sel) EmeraldPrimary else ObsidianBorder, RoundedCornerShape(9.dp))
                        .clickable { sectionIndex = idx }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        color = if (sel) EmeraldBright else TextSecondary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        maxLines = 1
                    )
                }
            }
        }

        when (sectionIndex) {
            0 -> RouterSection(
                state = state,
                banglaUi = bn,
                onAddClick = { showAddProvider = true },
                onEditClick = { editingProvider = it },
                onToggleProvider = onToggleProvider,
                onTestProvider = onTestProvider,
                onResetCooldown = onResetCooldown,
                onDeleteProvider = onDeleteProvider,
                onSetTokenSaver = onSetTokenSaver
            )
            1 -> GitSection(
                state = state,
                banglaUi = bn,
                onCommitSnapshot = onCommitSnapshot,
                onInspectDiff = onInspectDiff,
                onRestoreSnapshot = onRestoreSnapshot
            )
            2 -> MiniAppsSection(
                miniApps = state.miniApps,
                banglaUi = bn,
                onLaunch = onLaunchMiniApp,
                onFork = onForkMiniApp
            )
            3 -> SettingsSection(
                state = state,
                banglaUi = bn,
                onUpdateFontSize = onUpdateFontSize,
                onSetWordWrap = onSetWordWrap,
                onSetLineNumbers = onSetLineNumbers,
                onSetAutoSave = onSetAutoSave,
                onSetTokenSaver = onSetTokenSaver,
                onSetTheme = onSetTheme,
                onSetBanglaUi = onSetBanglaUi
            )
        }
    }

    if (showAddProvider || editingProvider != null) {
        ProviderEditorDialog(
            initial = editingProvider,
            banglaUi = bn,
            onDismiss = {
                showAddProvider = false
                editingProvider = null
            },
            onSave = { name, type, baseUrl, model, key, priority, enabled ->
                onUpsertProvider(editingProvider?.id, name, type, baseUrl, model, key, priority, enabled)
                showAddProvider = false
                editingProvider = null
            }
        )
    }
}

@Composable
private fun RouterSection(
    state: AntiGemUiState,
    banglaUi: Boolean,
    onAddClick: () -> Unit,
    onEditClick: (AiProviderProfile) -> Unit,
    onToggleProvider: (AiProviderProfile, Boolean) -> Unit,
    onTestProvider: (AiProviderProfile) -> Unit,
    onResetCooldown: (AiProviderProfile) -> Unit,
    onDeleteProvider: (String) -> Unit,
    onSetTokenSaver: (Boolean) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(ObsidianSurface)
                    .border(1.dp, EmeraldPrimary.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                    .padding(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            if (banglaUi) "9Router অটো-ফলব্যাক ইঞ্জিন" else "Auto-Fallback AI Router",
                            color = EmeraldBright,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            if (banglaUi) "একটি প্রোভাইডারের লিমিট (429) শেষ হলে ৯০ সেকেন্ডের কুলডাউনে রেখে পরের প্রোভাইডারে অটো সুইচ করবে।"
                            else "When a provider hits HTTP 429 / quota limit, AntiGem automatically switches to the next priority provider.",
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                    Button(
                        onClick = onAddClick,
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = ObsidianBg),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (banglaUi) "যোগ" else "Add", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(ObsidianBg)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            if (banglaUi) "RTK টোকেন সেভার (কনটেক্সট কমপ্রেস)" else "RTK Token Saver Mode",
                            color = TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            if (banglaUi) "চ্যাট হিস্ট্রি ও ফাইল ছোট করে পাঠায়, ফ্রি লিমিট ২-৩ গুণ বেশি টেকে"
                            else "Compresses chat history & active context to save 30-50% tokens",
                            color = TextMuted,
                            fontSize = 11.sp
                        )
                    }
                    Switch(
                        checked = state.settings.tokenSaverEnabled,
                        onCheckedChange = onSetTokenSaver,
                        colors = SwitchDefaults.colors(checkedTrackColor = EmeraldPrimary)
                    )
                }
            }
        }

        items(state.providers, key = { it.id }) { profile ->
            val cooldownSec = profile.cooldownSecondsRemaining()
            val testMsg = state.providerTestStatus[profile.id]
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(13.dp))
                    .background(ObsidianSurface)
                    .border(
                        1.dp,
                        when {
                            cooldownSec > 0 -> AmberWarn.copy(alpha = 0.6f)
                            profile.enabled && (!profile.type.requiresKey || profile.apiKey.isNotBlank()) -> EmeraldPrimary.copy(alpha = 0.5f)
                            else -> ObsidianBorder
                        },
                        RoundedCornerShape(13.dp)
                    )
                    .padding(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(ObsidianSurfaceHigh)
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    ) {
                        Text("#${profile.priority}", color = CyanAccent, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(profile.name, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("${profile.type.label} • ${profile.model}", color = TextSecondary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Switch(
                        checked = profile.enabled,
                        onCheckedChange = { onToggleProvider(profile, it) },
                        colors = SwitchDefaults.colors(checkedTrackColor = EmeraldPrimary)
                    )
                }

                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (cooldownSec > 0) "Cooldown: ${cooldownSec}s remaining • ${profile.lastStatus}"
                    else "${testMsg ?: profile.lastStatus} • ${profile.requestsUsed} reqs • ~${profile.estimatedTokens} tok",
                    color = if (cooldownSec > 0) AmberWarn else TextMuted,
                    fontSize = 11.sp
                )

                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { onTestProvider(profile) },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(if (banglaUi) "টেস্ট" else "Test", fontSize = 11.sp, color = CyanAccent)
                    }
                    if (cooldownSec > 0) {
                        OutlinedButton(
                            onClick = { onResetCooldown(profile) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, tint = AmberWarn, modifier = Modifier.size(13.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Reset", fontSize = 11.sp, color = AmberWarn)
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = { onEditClick(profile) }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit", tint = TextSecondary, modifier = Modifier.size(16.dp))
                    }
                    IconButton(onClick = { onDeleteProvider(profile.id) }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = RoseError, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun GitSection(
    state: AntiGemUiState,
    banglaUi: Boolean,
    onCommitSnapshot: (String) -> Unit,
    onInspectDiff: (String) -> Unit,
    onRestoreSnapshot: (GitSnapshotSummary) -> Unit
) {
    var commitMsg by remember { mutableStateOf("") }
    val fmt = remember { SimpleDateFormat("MMM dd, HH:mm", Locale.US) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(ObsidianSurface)
                    .border(1.dp, ObsidianBorder, RoundedCornerShape(14.dp))
                    .padding(12.dp)
            ) {
                Text(
                    if (banglaUi) "লোকাল Git স্ন্যাপশট ও ডিফ" else "Local Git Snapshots & Diff",
                    color = EmeraldBright,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = commitMsg,
                    onValueChange = { commitMsg = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { Text(if (banglaUi) "কমিট মেসেজ লিখুন..." else "Commit message (e.g. Add hero section)...") }
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        onCommitSnapshot(commitMsg)
                        commitMsg = ""
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = ObsidianBg),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        if (banglaUi) "কমিট স্ন্যাপশট (${state.gitChanges.size} পরিবর্তন)" else "Commit Snapshot (${state.gitChanges.size} changes)",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        if (state.gitChanges.isNotEmpty()) {
            item {
                Text(
                    if (banglaUi) "পরিবর্তিত ফাইল (Diff দেখতে ট্যাপ করুন)" else "Modified Files (Tap to view Diff)",
                    color = CyanAccent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            items(state.gitChanges) { ch ->
                val color = when (ch.status) {
                    "A" -> EmeraldBright
                    "D" -> RoseError
                    else -> AmberWarn
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(ObsidianSurface)
                        .border(1.dp, ObsidianBorder, RoundedCornerShape(10.dp))
                        .clickable { onInspectDiff(ch.relativePath) }
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("[${ch.status}]", color = color, fontFamily = CodeFont, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Spacer(Modifier.width(8.dp))
                    Text(ch.relativePath, color = TextPrimary, fontFamily = CodeFont, fontSize = 12.sp, modifier = Modifier.weight(1f))
                    Text("Diff", color = CyanAccent, fontSize = 11.sp)
                }
            }
        }

        if (state.selectedDiffPath != null && state.selectedDiffLines.isNotEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF070A0F))
                        .border(1.dp, CyanAccent.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                        .padding(10.dp)
                ) {
                    Text("Diff: ${state.selectedDiffPath}", color = CyanAccent, fontFamily = CodeFont, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    state.selectedDiffLines.take(60).forEach { line ->
                        val bg = when (line.prefix) {
                            '+' -> Color(0x2810B981)
                            '-' -> Color(0x28F87171)
                            else -> Color.Transparent
                        }
                        val fg = when (line.prefix) {
                            '+' -> EmeraldBright
                            '-' -> RoseError
                            else -> TextMuted
                        }
                        Text(
                            text = "${line.prefix} ${line.text}",
                            color = fg,
                            fontFamily = CodeFont,
                            fontSize = 11.sp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(bg)
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                }
            }
        }

        item {
            Text(
                if (banglaUi) "স্ন্যাপশট হিস্ট্রি (${state.gitSnapshots.size})" else "Commit History (${state.gitSnapshots.size})",
                color = TextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        items(state.gitSnapshots, key = { it.id }) { snap ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(11.dp))
                    .background(ObsidianSurface)
                    .border(1.dp, ObsidianBorder, RoundedCornerShape(11.dp))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(snap.message, color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    Text(
                        "${snap.hash} • ${snap.filesChanged} files • ${fmt.format(Date(snap.timestampMs))}",
                        color = TextMuted,
                        fontFamily = CodeFont,
                        fontSize = 11.sp
                    )
                }
                OutlinedButton(
                    onClick = { onRestoreSnapshot(snap) },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(if (banglaUi) "রিস্টোর" else "Restore", fontSize = 11.sp, color = VioletAccent)
                }
            }
        }
    }
}

@Composable
private fun MiniAppsSection(
    miniApps: List<MiniAppItem>,
    banglaUi: Boolean,
    onLaunch: (MiniAppItem) -> Unit,
    onFork: (MiniAppItem) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                if (banglaUi) "বিল্ট-ইন AntiGem মিনি-অ্যাপস (ইনস্ট্যান্ট রান বা ফর্ক করুন)"
                else "Built-in AntiGem Mini-Apps (Instant Launch or Fork to Workspace)",
                color = CyanAccent,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
        items(miniApps, key = { it.id }) { app ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(ObsidianSurface)
                    .border(1.dp, ObsidianBorder, RoundedCornerShape(14.dp))
                    .padding(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(EmeraldDim)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(app.badge, color = EmeraldBright, fontFamily = CodeFont, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(app.title, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text(app.subtitle, color = TextSecondary, fontSize = 12.sp)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onLaunch(app) },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = ObsidianBg),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(9.dp)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (banglaUi) "রান করুন" else "Launch", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = { onFork(app) },
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(9.dp)
                    ) {
                        Text(if (banglaUi) "কোড এডিট (Fork)" else "Fork & Edit", color = CyanAccent, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSection(
    state: AntiGemUiState,
    banglaUi: Boolean,
    onUpdateFontSize: (Int) -> Unit,
    onSetWordWrap: (Boolean) -> Unit,
    onSetLineNumbers: (Boolean) -> Unit,
    onSetAutoSave: (Boolean) -> Unit,
    onSetTokenSaver: (Boolean) -> Unit,
    onSetTheme: (EditorThemePreset) -> Unit,
    onSetBanglaUi: (Boolean) -> Unit
) {
    val s = state.settings
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(ObsidianSurface)
                    .border(1.dp, ObsidianBorder, RoundedCornerShape(14.dp))
                    .padding(14.dp)
            ) {
                Text(if (banglaUi) "কোড এডিটর থিম" else "Code Editor Theme", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    EditorThemePreset.entries.forEach { preset ->
                        val sel = preset == s.themePreset
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(preset.bgHex))
                                .border(2.dp, if (sel) EmeraldBright else ObsidianBorder, RoundedCornerShape(10.dp))
                                .clickable { onSetTheme(preset) }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Text(preset.displayName, color = Color(preset.keywordHex), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = if (banglaUi) "ফন্ট সাইজ: ${s.fontSizeSp} sp" else "Editor Font Size: ${s.fontSizeSp} sp",
                    color = TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
                Slider(
                    value = s.fontSizeSp.toFloat(),
                    onValueChange = { onUpdateFontSize(it.toInt()) },
                    valueRange = 10f..20f,
                    colors = SliderDefaults.colors(thumbColor = EmeraldBright, activeTrackColor = EmeraldPrimary)
                )
            }
        }

        item {
            SettingsToggleCard(
                title = if (banglaUi) "বাংলা ইন্টারফেস (Bangla UI)" else "Bangla Interface (বাংলা UI)",
                subtitle = if (banglaUi) "অ্যাপের মেনু ও বাটন বাংলায় দেখান" else "Switch IDE navigation & labels to Bengali",
                checked = s.banglaUi,
                onCheckedChange = onSetBanglaUi
            )
        }
        item {
            SettingsToggleCard(
                title = if (banglaUi) "লাইন নাম্বার দেখান" else "Show Line Numbers",
                subtitle = "Display line gutter beside source code",
                checked = s.showLineNumbers,
                onCheckedChange = onSetLineNumbers
            )
        }
        item {
            SettingsToggleCard(
                title = if (banglaUi) "ওয়ার্ড র‍্যাপ (Word Wrap)" else "Word Wrap",
                subtitle = "Wrap long lines inside mobile viewport",
                checked = s.wordWrap,
                onCheckedChange = onSetWordWrap
            )
        }
        item {
            SettingsToggleCard(
                title = if (banglaUi) "অটো-সেভ (Auto Save)" else "Auto-Save Files",
                subtitle = "Persist edits to disk automatically as you type",
                checked = s.autoSave,
                onCheckedChange = onSetAutoSave
            )
        }
        item {
            SettingsToggleCard(
                title = if (banglaUi) "RTK টোকেন সেভার" else "RTK Context Token Saver",
                subtitle = "Trim long history & file snippets to stretch free AI quotas",
                checked = s.tokenSaverEnabled,
                onCheckedChange = onSetTokenSaver
            )
        }
    }
}

@Composable
private fun SettingsToggleCard(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(ObsidianSurface)
            .border(1.dp, ObsidianBorder, RoundedCornerShape(12.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = TextMuted, fontSize = 11.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedTrackColor = EmeraldPrimary)
        )
    }
}

@Composable
private fun ProviderEditorDialog(
    initial: AiProviderProfile?,
    banglaUi: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, AiProviderType, String, String, String, Int, Boolean) -> Unit
) {
    var selectedType by remember { mutableStateOf(initial?.type ?: AiProviderType.GEMINI) }
    var name by remember { mutableStateOf(initial?.name ?: selectedType.label) }
    var baseUrl by remember { mutableStateOf(initial?.baseUrl ?: selectedType.defaultBaseUrl) }
    var model by remember { mutableStateOf(initial?.model ?: selectedType.defaultModel) }
    var apiKey by remember { mutableStateOf(initial?.apiKey ?: "") }
    var priorityText by remember { mutableStateOf((initial?.priority ?: 1).toString()) }
    var enabled by remember { mutableStateOf(initial?.enabled ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        title = {
            Text(
                if (initial == null) (if (banglaUi) "নতুন AI প্রোভাইডার যোগ করুন" else "Add AI Provider")
                else (if (banglaUi) "প্রোভাইডার এডিট করুন" else "Edit AI Provider"),
                color = TextPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AiProviderType.entries.forEach { t ->
                        val sel = t == selectedType
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (sel) EmeraldDim else ObsidianBg)
                                .border(1.dp, if (sel) EmeraldPrimary else ObsidianBorder, RoundedCornerShape(8.dp))
                                .clickable {
                                    selectedType = t
                                    if (initial == null) {
                                        name = t.label
                                        baseUrl = t.defaultBaseUrl
                                        model = t.defaultModel
                                    }
                                }
                                .padding(horizontal = 9.dp, vertical = 6.dp)
                        ) {
                            Text(t.name, color = if (sel) EmeraldBright else TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Display Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = model, onValueChange = { model = it }, label = { Text("Model ID") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = baseUrl, onValueChange = { baseUrl = it }, label = { Text("Base URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    label = { Text(if (selectedType.requiresKey) "API Key" else "API Key (Optional for Local 9Router)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = priorityText,
                    onValueChange = { priorityText = it.filter { c -> c.isDigit() } },
                    label = { Text("Fallback Priority (1 = Primary)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        name,
                        selectedType,
                        baseUrl,
                        model,
                        apiKey,
                        priorityText.toIntOrNull() ?: 1,
                        enabled
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = ObsidianBg)
            ) {
                Text(if (banglaUi) "সেভ" else "Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (banglaUi) "বাতিল" else "Cancel", color = TextSecondary)
            }
        }
    )
}
