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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AgentChatMessage
import com.example.data.model.ChatRole
import com.example.data.model.FilePatchProposal
import com.example.ui.components.AntiGemIcons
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
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletAccent
import com.example.ui.viewmodel.AntiGemUiState

@Composable
fun AiAgentScreen(
    state: AntiGemUiState,
    onSendPrompt: (String) -> Unit,
    onApplyPatch: (FilePatchProposal) -> Unit,
    onClearChat: () -> Unit,
    onToggleTokenSaver: (Boolean) -> Unit,
    onOpenRouterHub: () -> Unit
) {
    val bn = state.settings.banglaUi
    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    val activeLiveProviders = remember(state.providers) {
        state.providers.filter { it.enabled && (!it.type.requiresKey || it.apiKey.isNotBlank()) }
    }
    val primaryProvider = activeLiveProviders.firstOrNull()

    LaunchedEffect(state.chatMessages.size) {
        if (state.chatMessages.isNotEmpty()) {
            listState.animateScrollToItem(state.chatMessages.size - 1)
        }
    }

    val quickPrompts = if (bn) {
        listOf(
            "এই ফাইলটা বুঝিয়ে দাও",
            "ডিজাইন আরও আধুনিক ও প্রিমিয়াম করো",
            "একটা সুন্দর ক্যালকুলেটর অ্যাপ বানাও",
            "কোডের বাগ খুঁজে ঠিক করো"
        )
    } else {
        listOf(
            "Explain active file",
            "Upgrade UI to sleek dark glass",
            "Build a dark calculator app",
            "Find & fix bugs in active file"
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        // Top AI Router Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(ObsidianSurface)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = AntiGemIcons.SparkleAgent,
                contentDescription = null,
                tint = EmeraldBright,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (bn) "AntiGem AI কোডিং এজেন্ট" else "AntiGem AI Coding Agent",
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
                Text(
                    text = if (primaryProvider != null) {
                        "${primaryProvider.name} (+${(activeLiveProviders.size - 1).coerceAtLeast(0)} fallback)"
                    } else {
                        if (bn) "অফলাইন হেল্পার • Hub-এ API Key যোগ করুন" else "Offline Helper • Tap Router to add AI keys"
                    },
                    color = if (primaryProvider != null) EmeraldBright else AmberWarn,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (state.settings.tokenSaverEnabled) EmeraldDim else ObsidianSurfaceHigh)
                    .border(
                        1.dp,
                        if (state.settings.tokenSaverEnabled) EmeraldPrimary else ObsidianBorder,
                        RoundedCornerShape(8.dp)
                    )
                    .clickable { onToggleTokenSaver(!state.settings.tokenSaverEnabled) }
                    .padding(horizontal = 8.dp, vertical = 5.dp)
            ) {
                Text(
                    text = if (state.settings.tokenSaverEnabled) "RTK ON" else "RTK OFF",
                    color = if (state.settings.tokenSaverEnabled) EmeraldBright else TextMuted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.width(6.dp))
            IconButton(onClick = onClearChat, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Default.Refresh, contentDescription = "New Chat", tint = CyanAccent, modifier = Modifier.size(18.dp))
            }
        }

        // Context + Router Quick Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(ObsidianSurfaceHigh)
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Context: ${state.activeTab?.relativePath ?: state.activeWorkspace?.name ?: "workspace"}",
                color = TextSecondary,
                fontFamily = CodeFont,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = if (bn) "রাউটার কনফিগ →" else "Router Config →",
                color = VioletAccent,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clickable(onClick = onOpenRouterHub)
                    .padding(start = 8.dp)
            )
        }

        // Messages Area
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (state.chatMessages.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(ObsidianSurface)
                            .border(1.dp, ObsidianBorder, RoundedCornerShape(14.dp))
                            .padding(16.dp)
                    ) {
                        Text(
                            text = if (bn) "AntiGem AI এজেন্ট প্রস্তুত" else "AntiGem Agent Ready",
                            color = EmeraldBright,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (bn) {
                                "যেকোনো কোড লিখতে, বাগ ঠিক করতে বা UI বানাতে বলুন। AI-এর দেওয়া কোড ১-ট্যাপেই সরাসরি আপনার প্রজেক্ট ফাইলে Apply করা যাবে। লিমিট শেষ হলে অটো-ফলব্যাক নিজেই ব্যাকআপ প্রোভাইডারে সুইচ করবে।"
                            } else {
                                "Ask to build features, fix bugs, or refactor files. Any code file returned by the AI gets a 1-tap Apply button directly into your workspace. Auto-Fallback switches providers automatically if one hits a 429 rate limit."
                            },
                            color = TextSecondary,
                            fontSize = 13.sp,
                            lineHeight = 19.sp
                        )
                    }
                }
            }

            items(state.chatMessages, key = { it.id }) { msg ->
                AgentMessageBubble(
                    message = msg,
                    banglaUi = bn,
                    onApplyPatch = onApplyPatch
                )
            }

            if (state.isAgentThinking) {
                item {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(ObsidianSurface)
                            .border(1.dp, EmeraldPrimary.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = EmeraldBright
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            if (bn) "AI কোড তৈরি করছে (অটো-ফলব্যাক সক্রিয়)..." else "Routing prompt with auto-fallback...",
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }

        // Quick Prompt Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            quickPrompts.forEach { chip ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(9.dp))
                        .background(ObsidianSurface)
                        .border(1.dp, ObsidianBorder, RoundedCornerShape(9.dp))
                        .clickable { onSendPrompt(chip) }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(chip, color = TextSecondary, fontSize = 11.sp)
                }
            }
        }

        // Composer Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(ObsidianSurface)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier.weight(1f),
                maxLines = 4,
                placeholder = {
                    Text(
                        if (bn) "AI-কে কোড লিখতে বা এডিট করতে বলুন..." else "Ask AntiGem to code, debug, or patch files...",
                        color = TextMuted,
                        fontSize = 13.sp
                    )
                },
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = EmeraldPrimary,
                    unfocusedBorderColor = ObsidianBorder,
                    focusedContainerColor = ObsidianBg,
                    unfocusedContainerColor = ObsidianBg,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                )
            )
            Spacer(Modifier.width(8.dp))
            IconButton(
                onClick = {
                    if (input.isNotBlank() && !state.isAgentThinking) {
                        val txt = input
                        input = ""
                        onSendPrompt(txt)
                    }
                },
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (input.isNotBlank() && !state.isAgentThinking) EmeraldPrimary else ObsidianSurfaceHigh)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Send",
                    tint = if (input.isNotBlank() && !state.isAgentThinking) ObsidianBg else TextMuted
                )
            }
        }
    }
}

@Composable
private fun AgentMessageBubble(
    message: AgentChatMessage,
    banglaUi: Boolean,
    onApplyPatch: (FilePatchProposal) -> Unit
) {
    val isUser = message.role == ChatRole.USER
    var appliedPaths by remember(message.id) { mutableStateOf(emptySet<String>()) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (isUser) EmeraldDim.copy(alpha = 0.45f) else ObsidianSurface)
            .border(
                1.dp,
                if (isUser) EmeraldPrimary.copy(alpha = 0.5f) else ObsidianBorder,
                RoundedCornerShape(14.dp)
            )
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isUser) (if (banglaUi) "আপনি" else "You") else message.providerLabel.ifBlank { "AntiGem" },
                color = if (isUser) EmeraldBright else CyanAccent,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
            if (!isUser && message.tokensEstimated > 0) {
                Text(
                    text = "${message.modelUsed} • ~${message.tokensEstimated} tok",
                    color = TextMuted,
                    fontSize = 10.sp
                )
            }
        }

        if (message.failoverNote.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = message.failoverNote,
                color = AmberWarn,
                fontSize = 11.sp
            )
        }

        Spacer(Modifier.height(6.dp))
        Text(
            text = message.content,
            color = TextPrimary,
            fontSize = 13.sp,
            lineHeight = 19.sp
        )

        if (message.patches.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            message.patches.forEach { patch ->
                val wasApplied = patch.filePath in appliedPaths
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(ObsidianBg)
                        .border(1.dp, EmeraldPrimary.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(patch.filePath, color = EmeraldBright, fontFamily = CodeFont, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text("${patch.content.lines().size} lines • ${patch.language}", color = TextMuted, fontSize = 10.sp)
                    }
                    Button(
                        onClick = {
                            onApplyPatch(patch)
                            appliedPaths = appliedPaths + patch.filePath
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (wasApplied) ObsidianSurfaceHigh else EmeraldPrimary,
                            contentColor = if (wasApplied) EmeraldBright else ObsidianBg
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(
                            imageVector = if (wasApplied) Icons.Default.Check else Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            if (wasApplied) (if (banglaUi) "অ্যাপ্লাইড" else "Applied")
                            else (if (banglaUi) "ফাইলে Apply" else "Apply File"),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
