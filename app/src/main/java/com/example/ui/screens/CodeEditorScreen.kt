package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.AntiGemIcons
import com.example.ui.components.CodeSyntaxVisualTransformation
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.CodeFont
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.AntiGemUiState

@Composable
fun CodeEditorScreen(
    state: AntiGemUiState,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onContentChange: (String) -> Unit,
    onSave: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onRunPreview: () -> Unit,
    onOpenFilesTab: () -> Unit
) {
    val activeTab = state.activeTab
    val theme = state.settings.themePreset
    val bn = state.settings.banglaUi
    var showFindBar by remember { mutableStateOf(false) }
    var findQuery by remember { mutableStateOf("") }

    var tfv by remember(activeTab?.relativePath) {
        mutableStateOf(TextFieldValue(activeTab?.content.orEmpty()))
    }

    LaunchedEffect(activeTab?.content) {
        val external = activeTab?.content.orEmpty()
        if (tfv.text != external) {
            val safeSel = tfv.selection.start.coerceIn(0, external.length)
            tfv = TextFieldValue(external, TextRange(safeSel))
        }
    }

    val quickSymbols = remember {
        listOf("  " to "TAB", "{" to "{", "}" to "}", "(" to "(", ")" to ")", "[" to "[", "]" to "]", "<" to "<", ">" to ">", ";" to ";", "=" to "=", "\"" to "\"", "/" to "/", "=>" to "=>")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(theme.bgHex))
    ) {
        // Open File Tabs Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(ObsidianSurface)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (state.openTabs.isEmpty()) {
                Text(
                    text = if (bn) "কোনো ফাইল খোলা নেই" else "No open files",
                    color = TextMuted,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                )
            } else {
                state.openTabs.forEach { tab ->
                    val selected = tab.relativePath == state.activeTabPath
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (selected) Color(theme.bgHex) else ObsidianSurfaceHigh)
                            .border(
                                1.dp,
                                if (selected) EmeraldPrimary.copy(alpha = 0.7f) else ObsidianBorder,
                                RoundedCornerShape(8.dp)
                            )
                            .clickable { onSelectTab(tab.relativePath) }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (tab.isDirty) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(AmberWarn)
                            )
                            Spacer(Modifier.width(5.dp))
                        }
                        Text(
                            text = tab.name,
                            color = if (selected) EmeraldBright else TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                        )
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close tab",
                            tint = TextMuted,
                            modifier = Modifier
                                .size(13.dp)
                                .clickable { onCloseTab(tab.relativePath) }
                        )
                    }
                }
            }
        }

        // Editor Action Toolbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(ObsidianSurfaceHigh)
                .padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = activeTab?.relativePath ?: (if (bn) "ফাইল বেছে নিন" else "Select a file"),
                color = TextSecondary,
                fontSize = 11.sp,
                fontFamily = CodeFont,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 6.dp),
                maxLines = 1
            )
            IconButton(onClick = onUndo, enabled = activeTab?.undoStack?.isNotEmpty() == true, modifier = Modifier.size(34.dp)) {
                Icon(AntiGemIcons.Undo, contentDescription = "Undo", tint = if (activeTab?.undoStack?.isNotEmpty() == true) TextPrimary else TextMuted, modifier = Modifier.size(17.dp))
            }
            IconButton(onClick = onRedo, enabled = activeTab?.redoStack?.isNotEmpty() == true, modifier = Modifier.size(34.dp)) {
                Icon(AntiGemIcons.Redo, contentDescription = "Redo", tint = if (activeTab?.redoStack?.isNotEmpty() == true) TextPrimary else TextMuted, modifier = Modifier.size(17.dp))
            }
            IconButton(onClick = { showFindBar = !showFindBar }, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Default.Search, contentDescription = "Find", tint = if (showFindBar) CyanAccent else TextSecondary, modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onSave, enabled = activeTab != null, modifier = Modifier.size(34.dp)) {
                Icon(AntiGemIcons.Save, contentDescription = "Save", tint = if (activeTab?.isDirty == true) AmberWarn else EmeraldBright, modifier = Modifier.size(17.dp))
            }
            IconButton(onClick = onRunPreview, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Default.PlayArrow, contentDescription = "Run", tint = EmeraldBright, modifier = Modifier.size(20.dp))
            }
        }

        if (showFindBar && activeTab != null) {
            val matchCount = remember(findQuery, tfv.text) {
                if (findQuery.isBlank()) 0
                else Regex.escape(findQuery).toRegex(RegexOption.IGNORE_CASE).findAll(tfv.text).count()
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ObsidianSurface)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = findQuery,
                    onValueChange = { findQuery = it },
                    placeholder = { Text(if (bn) "ফাইলে খুঁজুন..." else "Find in file...", fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Text("$matchCount", color = CyanAccent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                IconButton(onClick = { showFindBar = false; findQuery = "" }) {
                    Icon(Icons.Default.Close, contentDescription = "Close find", tint = TextMuted, modifier = Modifier.size(16.dp))
                }
            }
        }

        if (activeTab == null) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(AntiGemIcons.CodeBrackets, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(44.dp))
                    Spacer(Modifier.height(10.dp))
                    Text(
                        if (bn) "এডিট করতে ফাইল ট্যাব থেকে একটি ফাইল খুলুন" else "Open any file from the Files tab to start coding",
                        color = TextSecondary,
                        fontSize = 13.sp
                    )
                    Spacer(Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(EmeraldPrimary)
                            .clickable(onClick = onOpenFilesTab)
                            .padding(horizontal = 16.dp, vertical = 9.dp)
                    ) {
                        Text(if (bn) "ফাইল খুলুন" else "Browse Files", color = ObsidianBg, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        } else {
            val vScroll = rememberScrollState()
            val hScroll = rememberScrollState()
            val lineCount = remember(tfv.text) { tfv.text.count { it == '\n' } + 1 }
            val lineHeightSp = (state.settings.fontSizeSp + 7).sp
            val transformation = remember(activeTab.name, theme) {
                CodeSyntaxVisualTransformation(activeTab.name, theme)
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(vScroll)
            ) {
                if (state.settings.showLineNumbers) {
                    Column(
                        modifier = Modifier
                            .background(Color(theme.gutterBgHex))
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        val gutterText = remember(lineCount) {
                            (1..lineCount).joinToString("\n")
                        }
                        Text(
                            text = gutterText,
                            style = TextStyle(
                                fontFamily = CodeFont,
                                fontSize = state.settings.fontSizeSp.sp,
                                lineHeight = lineHeightSp,
                                color = TextMuted
                            )
                        )
                    }
                }

                val editorModifier = if (state.settings.wordWrap) {
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(10.dp)
                } else {
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .horizontalScroll(hScroll)
                        .padding(10.dp)
                }

                BasicTextField(
                    value = tfv,
                    onValueChange = { updated ->
                        tfv = updated
                        if (updated.text != activeTab.content) {
                            onContentChange(updated.text)
                        }
                    },
                    modifier = editorModifier,
                    textStyle = TextStyle(
                        fontFamily = CodeFont,
                        fontSize = state.settings.fontSizeSp.sp,
                        lineHeight = lineHeightSp,
                        color = Color(theme.textHex)
                    ),
                    cursorBrush = SolidColor(EmeraldBright),
                    visualTransformation = transformation
                )
            }

            // Quick Coding Symbol Accessory Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ObsidianSurface)
                    .border(1.dp, ObsidianBorder)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                quickSymbols.forEach { (insertText, label) ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(ObsidianSurfaceHigh)
                            .border(1.dp, ObsidianBorder, RoundedCornerShape(7.dp))
                            .clickable {
                                val start = tfv.selection.start.coerceIn(0, tfv.text.length)
                                val end = tfv.selection.end.coerceIn(0, tfv.text.length)
                                val next = tfv.text.replaceRange(minOf(start, end), maxOf(start, end), insertText)
                                val cursor = minOf(start, end) + insertText.length
                                tfv = TextFieldValue(next, TextRange(cursor))
                                onContentChange(next)
                            }
                            .padding(horizontal = 11.dp, vertical = 6.dp)
                    ) {
                        Text(label, color = TextPrimary, fontFamily = CodeFont, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}
