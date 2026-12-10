package com.example.ui.screens

import android.annotation.SuppressLint
import android.view.ViewGroup
import android.webkit.ConsoleMessage
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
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
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.model.ConsoleLevel
import com.example.data.model.PreviewViewport
import com.example.data.model.TerminalLineKind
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

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun TerminalPreviewScreen(
    state: AntiGemUiState,
    onSetRunMode: (Int) -> Unit,
    onRefreshPreview: () -> Unit,
    onViewportChange: (PreviewViewport) -> Unit,
    onConsoleLog: (ConsoleLevel, String, String) -> Unit,
    onClearConsole: () -> Unit,
    onRunCommand: (String) -> Unit
) {
    val bn = state.settings.banglaUi
    var showConsoleDrawer by remember { mutableStateOf(false) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var jsEvalInput by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        // Segmented Header: Live Preview | Terminal
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(ObsidianSurface)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SegmentTab(
                label = if (bn) "লাইভ প্রিভিউ" else "Live Preview",
                selected = state.runModeIndex == 0,
                modifier = Modifier.weight(1f),
                onClick = { onSetRunMode(0) }
            )
            SegmentTab(
                label = if (bn) "টার্মিনাল" else "Terminal",
                selected = state.runModeIndex == 1,
                modifier = Modifier.weight(1f),
                onClick = { onSetRunMode(1) }
            )
        }

        if (state.runModeIndex == 0) {
            // Preview Toolbar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ObsidianSurfaceHigh)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = state.activeMiniAppPreview?.title ?: (state.activeWorkspace?.name ?: "Preview"),
                    color = EmeraldBright,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                    maxLines = 1
                )

                PreviewViewport.entries.forEach { vp ->
                    val sel = vp == state.previewViewport
                    Box(
                        modifier = Modifier
                            .padding(end = 4.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (sel) EmeraldDim else ObsidianSurface)
                            .border(1.dp, if (sel) EmeraldPrimary else ObsidianBorder, RoundedCornerShape(6.dp))
                            .clickable { onViewportChange(vp) }
                            .padding(horizontal = 7.dp, vertical = 4.dp)
                    ) {
                        Text(vp.label, color = if (sel) EmeraldBright else TextMuted, fontSize = 10.sp)
                    }
                }

                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (showConsoleDrawer) CyanAccent.copy(alpha = 0.2f) else ObsidianSurface)
                        .border(1.dp, if (showConsoleDrawer) CyanAccent else ObsidianBorder, RoundedCornerShape(6.dp))
                        .clickable { showConsoleDrawer = !showConsoleDrawer }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        "Console (${state.consoleLogs.size})",
                        color = if (showConsoleDrawer) CyanAccent else TextSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                IconButton(onClick = onRefreshPreview, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Default.Refresh, contentDescription = "Reload Preview", tint = TextPrimary, modifier = Modifier.size(17.dp))
                }
            }

            // WebView Live Preview Container
            Box(
                modifier = Modifier
                    .weight(if (showConsoleDrawer) 0.62f else 1f)
                    .fillMaxWidth()
                    .background(Color(0xFF05070B)),
                contentAlignment = Alignment.TopCenter
            ) {
                val widthMod = state.previewViewport.widthDp?.let { Modifier.width(it.dp) } ?: Modifier.fillMaxWidth()
                AndroidView(
                    modifier = widthMod.fillMaxHeight(),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                            setBackgroundColor(android.graphics.Color.parseColor("#0A0D12"))
                            settings.apply {
                                javaScriptEnabled = true
                                domStorageEnabled = true
                                allowFileAccess = false
                                mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                            }
                            webViewClient = WebViewClient()
                            webChromeClient = object : WebChromeClient() {
                                override fun onConsoleMessage(cm: ConsoleMessage?): Boolean {
                                    if (cm != null) {
                                        val lvl = when (cm.messageLevel()) {
                                            ConsoleMessage.MessageLevel.ERROR -> ConsoleLevel.ERROR
                                            ConsoleMessage.MessageLevel.WARNING -> ConsoleLevel.WARN
                                            ConsoleMessage.MessageLevel.TIP,
                                            ConsoleMessage.MessageLevel.DEBUG -> ConsoleLevel.INFO
                                            else -> ConsoleLevel.LOG
                                        }
                                        onConsoleLog(lvl, cm.message().orEmpty(), "${cm.sourceId()}:${cm.lineNumber()}")
                                    }
                                    return true
                                }
                            }
                            tag = state.previewNonce
                            loadDataWithBaseURL("https://antigem.local/", state.previewHtml, "text/html", "utf-8", null)
                            webViewRef = this
                        }
                    },
                    update = { wv ->
                        webViewRef = wv
                        if (wv.tag != state.previewNonce) {
                            wv.tag = state.previewNonce
                            wv.loadDataWithBaseURL("https://antigem.local/", state.previewHtml, "text/html", "utf-8", null)
                        }
                    },
                    onRelease = { wv ->
                        webViewRef = null
                        wv.stopLoading()
                        wv.destroy()
                    }
                )
            }

            // Collapsible DevTools Console Drawer
            if (showConsoleDrawer) {
                Column(
                    modifier = Modifier
                        .weight(0.38f)
                        .fillMaxWidth()
                        .background(ObsidianSurface)
                        .border(1.dp, ObsidianBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(ObsidianSurfaceHigh)
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("DevTools Console", color = CyanAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        IconButton(onClick = onClearConsole, modifier = Modifier.size(26.dp)) {
                            Icon(Icons.Default.Delete, contentDescription = "Clear", tint = TextMuted, modifier = Modifier.size(14.dp))
                        }
                        IconButton(onClick = { showConsoleDrawer = false }, modifier = Modifier.size(26.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = TextMuted, modifier = Modifier.size(14.dp))
                        }
                    }
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(state.consoleLogs, key = { it.id }) { log ->
                            val color = when (log.level) {
                                ConsoleLevel.ERROR -> RoseError
                                ConsoleLevel.WARN -> AmberWarn
                                ConsoleLevel.INFO -> CyanAccent
                                ConsoleLevel.LOG -> TextPrimary
                            }
                            Text(
                                text = "[${log.level.name}] ${log.message}",
                                color = color,
                                fontFamily = CodeFont,
                                fontSize = 11.sp
                            )
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = jsEvalInput,
                            onValueChange = { jsEvalInput = it },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            placeholder = { Text("Eval JS (e.g. document.title)", fontSize = 11.sp, fontFamily = CodeFont) }
                        )
                        Spacer(Modifier.width(6.dp))
                        IconButton(
                            onClick = {
                                val expr = jsEvalInput.trim()
                                if (expr.isNotEmpty()) {
                                    jsEvalInput = ""
                                    onConsoleLog(ConsoleLevel.INFO, "> $expr", "eval")
                                    webViewRef?.evaluateJavascript(expr) { res ->
                                        onConsoleLog(ConsoleLevel.LOG, "← $res", "eval")
                                    }
                                }
                            }
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Eval", tint = EmeraldBright, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        } else {
            // Interactive Workspace Terminal
            TerminalView(
                state = state,
                banglaUi = bn,
                onRunCommand = onRunCommand
            )
        }
    }
}

@Composable
private fun TerminalView(
    state: AntiGemUiState,
    banglaUi: Boolean,
    onRunCommand: (String) -> Unit
) {
    var cmdInput by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val quickCmds = remember { listOf("help", "ls -la", "tree", "git status", "git diff", "sysinfo", "run", "clear") }

    LaunchedEffect(state.terminalLines.size) {
        if (state.terminalLines.isNotEmpty()) {
            listState.animateScrollToItem(state.terminalLines.size - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF06080C))
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            items(state.terminalLines, key = { it.id }) { line ->
                val color = when (line.kind) {
                    TerminalLineKind.INPUT -> EmeraldBright
                    TerminalLineKind.SUCCESS -> Color(0xFF4ADE80)
                    TerminalLineKind.ERROR -> RoseError
                    TerminalLineKind.SYSTEM -> VioletAccent
                    TerminalLineKind.OUTPUT -> TextPrimary
                }
                Text(
                    text = line.text,
                    color = color,
                    fontFamily = CodeFont,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
            }
        }

        // Quick Shell Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(ObsidianSurface)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            quickCmds.forEach { q ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .background(ObsidianSurfaceHigh)
                        .border(1.dp, ObsidianBorder, RoundedCornerShape(7.dp))
                        .clickable { onRunCommand(q) }
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(q, color = CyanAccent, fontFamily = CodeFont, fontSize = 11.sp)
                }
            }
        }

        // Command Input
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(ObsidianSurface)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("$", color = EmeraldBright, fontFamily = CodeFont, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Spacer(Modifier.width(8.dp))
            OutlinedTextField(
                value = cmdInput,
                onValueChange = { cmdInput = it },
                modifier = Modifier.weight(1f),
                singleLine = true,
                placeholder = {
                    Text(
                        if (banglaUi) "কমান্ড লিখুন (যেমন ls, git status, clone...)" else "Enter shell command (ls, git status, curl...)",
                        color = TextMuted,
                        fontFamily = CodeFont,
                        fontSize = 12.sp
                    )
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(
                    onSend = {
                        if (cmdInput.isNotBlank()) {
                            onRunCommand(cmdInput)
                            cmdInput = ""
                        }
                    }
                ),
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
                    if (cmdInput.isNotBlank()) {
                        onRunCommand(cmdInput)
                        cmdInput = ""
                    }
                },
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(EmeraldPrimary)
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Execute", tint = ObsidianBg, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun SegmentTab(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) EmeraldDim else ObsidianBg)
            .border(1.dp, if (selected) EmeraldPrimary else ObsidianBorder, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) EmeraldBright else TextSecondary,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp
        )
    }
}
