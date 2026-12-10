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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.data.model.ProjectFileNode
import com.example.data.model.ProjectTemplate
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
import com.example.ui.theme.RoseError
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletAccent
import com.example.ui.viewmodel.AntiGemUiState

@Composable
fun WorkspaceFilesScreen(
    state: AntiGemUiState,
    onSelectWorkspace: (com.example.data.model.WorkspaceProject) -> Unit,
    onCreateProject: (String, ProjectTemplate) -> Unit,
    onDeleteProject: (String) -> Unit,
    onCloneGitHub: (String) -> Unit,
    onOpenFile: (String) -> Unit,
    onCreateFile: (String) -> Unit,
    onCreateFolder: (String) -> Unit,
    onRenamePath: (String, String) -> Unit,
    onDeletePath: (String) -> Unit,
    onSearchChange: (String) -> Unit,
    onRunPreview: () -> Unit,
    onExportZip: () -> Unit
) {
    val bn = state.settings.banglaUi
    var showNewProjectDialog by remember { mutableStateOf(false) }
    var showCloneDialog by remember { mutableStateOf(false) }
    var showNewFileDialog by remember { mutableStateOf(false) }
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<ProjectFileNode?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        // Top Brand & Workspace Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(ObsidianSurface)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(EmeraldDim)
                    .border(1.dp, EmeraldPrimary.copy(alpha = 0.5f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = AntiGemIcons.CodeBrackets,
                    contentDescription = "AntiGem",
                    tint = EmeraldBright,
                    modifier = Modifier.size(19.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = state.activeWorkspace?.name ?: "AntiGem",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (bn) "${state.files.count { !it.isDirectory }}টি ফাইল • শাখা: main"
                    else "${state.files.count { !it.isDirectory }} files • branch: ${state.activeWorkspace?.gitBranch ?: "main"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
            IconButton(onClick = onExportZip) {
                Icon(Icons.Default.Share, contentDescription = "Export ZIP", tint = TextSecondary, modifier = Modifier.size(20.dp))
            }
            Button(
                onClick = onRunPreview,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = ObsidianBg),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (bn) "রান" else "Run", fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }

        // Workspace Switcher Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            state.workspaces.forEach { ws ->
                val selected = ws.id == state.activeWorkspace?.id
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) EmeraldDim else ObsidianSurface)
                        .border(
                            1.dp,
                            if (selected) EmeraldPrimary else ObsidianBorder,
                            RoundedCornerShape(10.dp)
                        )
                        .clickable { onSelectWorkspace(ws) }
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = ws.name,
                        color = if (selected) EmeraldBright else TextSecondary,
                        fontSize = 12.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    )
                    if (selected && state.workspaces.size > 1) {
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Delete workspace",
                            tint = TextMuted,
                            modifier = Modifier
                                .size(14.dp)
                                .clickable { onDeleteProject(ws.id) }
                        )
                    }
                }
            }

            ActionChipButton(
                label = if (bn) "+ নতুন প্রজেক্ট" else "+ New Project",
                accent = CyanAccent,
                onClick = { showNewProjectDialog = true }
            )
            ActionChipButton(
                label = if (bn) "GitHub ক্লোন" else "Clone GitHub",
                accent = VioletAccent,
                onClick = { showCloneDialog = true }
            )
        }

        // Clone Progress Banner
        state.cloneProgress?.let { progress ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(ObsidianSurfaceHigh)
                    .border(1.dp, VioletAccent.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                    .padding(10.dp)
            ) {
                Text(progress, color = VioletAccent, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = VioletAccent,
                    trackColor = ObsidianBorder
                )
            }
        }

        // Search & File Action Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = onSearchChange,
                modifier = Modifier.weight(1f),
                singleLine = true,
                placeholder = {
                    Text(
                        if (bn) "ফাইল বা কোডে খুঁজুন..." else "Search files or code...",
                        color = TextMuted,
                        fontSize = 13.sp
                    )
                },
                leadingIcon = {
                    Icon(Icons.Default.Search, contentDescription = null, tint = TextMuted, modifier = Modifier.size(18.dp))
                },
                trailingIcon = {
                    if (state.searchQuery.isNotBlank()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear", tint = TextMuted, modifier = Modifier.size(16.dp))
                        }
                    }
                },
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = EmeraldPrimary,
                    unfocusedBorderColor = ObsidianBorder,
                    focusedContainerColor = ObsidianSurface,
                    unfocusedContainerColor = ObsidianSurface,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                )
            )
            IconButton(
                onClick = { showNewFileDialog = true },
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ObsidianSurface)
                    .border(1.dp, ObsidianBorder, RoundedCornerShape(12.dp))
            ) {
                Icon(Icons.Default.Add, contentDescription = "New File", tint = EmeraldBright)
            }
            IconButton(
                onClick = { showNewFolderDialog = true },
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ObsidianSurface)
                    .border(1.dp, ObsidianBorder, RoundedCornerShape(12.dp))
            ) {
                Icon(AntiGemIcons.Folder, contentDescription = "New Folder", tint = CyanAccent, modifier = Modifier.size(20.dp))
            }
        }

        // Content List: Search Matches OR File Explorer
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (state.searchQuery.isNotBlank()) {
                item {
                    Text(
                        text = if (bn) "কোড সার্চ ফলাফল (${state.searchResults.size})" else "Code Matches (${state.searchResults.size})",
                        style = MaterialTheme.typography.labelMedium,
                        color = CyanAccent,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }
                items(state.searchResults) { (path, snippet) ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(ObsidianSurface)
                            .border(1.dp, ObsidianBorder, RoundedCornerShape(10.dp))
                            .clickable { onOpenFile(path) }
                            .padding(10.dp)
                    ) {
                        Text(path, color = EmeraldBright, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(2.dp))
                        Text(snippet, color = TextSecondary, fontFamily = CodeFont, fontSize = 11.sp, maxLines = 2)
                    }
                }
            } else {
                items(state.files, key = { it.relativePath }) { node ->
                    FileTreeRow(
                        node = node,
                        isOpen = state.activeTabPath == node.relativePath,
                        onOpen = { if (!node.isDirectory) onOpenFile(node.relativePath) },
                        onRename = { renameTarget = node },
                        onDelete = { onDeletePath(node.relativePath) }
                    )
                }
            }
        }
    }

    if (showNewProjectDialog) {
        NewProjectDialog(
            banglaUi = bn,
            onDismiss = { showNewProjectDialog = false },
            onCreate = { name, template ->
                onCreateProject(name, template)
                showNewProjectDialog = false
            }
        )
    }

    if (showCloneDialog) {
        SimpleInputDialog(
            title = if (bn) "GitHub রিপো ক্লোন করুন" else "Clone Public GitHub Repo",
            hint = "owner/repo or https://github.com/owner/repo",
            initialValue = "santoshkurmi/antigem",
            confirmLabel = if (bn) "ক্লোন" else "Clone",
            onDismiss = { showCloneDialog = false },
            onConfirm = { repo ->
                onCloneGitHub(repo)
                showCloneDialog = false
            }
        )
    }

    if (showNewFileDialog) {
        SimpleInputDialog(
            title = if (bn) "নতুন ফাইল তৈরি করুন" else "Create New File",
            hint = "e.g. src/utils.js or notes.md",
            initialValue = "",
            confirmLabel = if (bn) "তৈরি" else "Create",
            onDismiss = { showNewFileDialog = false },
            onConfirm = { path ->
                onCreateFile(path)
                showNewFileDialog = false
            }
        )
    }

    if (showNewFolderDialog) {
        SimpleInputDialog(
            title = if (bn) "নতুন ফোল্ডার তৈরি করুন" else "Create New Folder",
            hint = "e.g. components or assets",
            initialValue = "",
            confirmLabel = if (bn) "তৈরি" else "Create",
            onDismiss = { showNewFolderDialog = false },
            onConfirm = { path ->
                onCreateFolder(path)
                showNewFolderDialog = false
            }
        )
    }

    renameTarget?.let { target ->
        SimpleInputDialog(
            title = if (bn) "নাম পরিবর্তন করুন" else "Rename Path",
            hint = "Relative path",
            initialValue = target.relativePath,
            confirmLabel = if (bn) "সেভ" else "Rename",
            onDismiss = { renameTarget = null },
            onConfirm = { newPath ->
                onRenamePath(target.relativePath, newPath)
                renameTarget = null
            }
        )
    }
}

@Composable
private fun FileTreeRow(
    node: ProjectFileNode,
    isOpen: Boolean,
    onOpen: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    val badgeColor = fileBadgeColor(node.name, node.isDirectory)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = (node.depth * 14).dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (isOpen) ObsidianSurfaceHigh else ObsidianSurface)
            .border(
                1.dp,
                if (isOpen) EmeraldPrimary.copy(alpha = 0.6f) else ObsidianBorder,
                RoundedCornerShape(10.dp)
            )
            .clickable { onOpen() }
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (node.isDirectory) AntiGemIcons.Folder else AntiGemIcons.CodeFile,
            contentDescription = null,
            tint = badgeColor,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = node.name,
                color = if (isOpen) EmeraldBright else TextPrimary,
                fontSize = 13.sp,
                fontWeight = if (isOpen || node.isDirectory) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!node.isDirectory) {
                Text(
                    text = "${node.sizeBytes} B",
                    color = TextMuted,
                    fontSize = 11.sp
                )
            }
        }
        IconButton(onClick = onRename, modifier = Modifier.size(30.dp)) {
            Icon(Icons.Default.Edit, contentDescription = "Rename", tint = TextMuted, modifier = Modifier.size(15.dp))
        }
        IconButton(onClick = onDelete, modifier = Modifier.size(30.dp)) {
            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = RoseError.copy(alpha = 0.8f), modifier = Modifier.size(15.dp))
        }
    }
}

@Composable
private fun ActionChipButton(label: String, accent: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(accent.copy(alpha = 0.14f))
            .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 7.dp)
    ) {
        Text(label, color = accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun NewProjectDialog(
    banglaUi: Boolean,
    onDismiss: () -> Unit,
    onCreate: (String, ProjectTemplate) -> Unit
) {
    var projectName by remember { mutableStateOf("My AntiGem App") }
    var selected by remember { mutableStateOf(ProjectTemplate.WEB_STARTER) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        title = {
            Text(if (banglaUi) "নতুন ওয়ার্কস্পেস তৈরি" else "New Workspace", color = TextPrimary)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = projectName,
                    onValueChange = { projectName = it },
                    label = { Text(if (banglaUi) "প্রজেক্টের নাম" else "Project Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(4.dp))
                ProjectTemplate.entries.forEach { tpl ->
                    val isSel = tpl == selected
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSel) EmeraldDim else ObsidianBg)
                            .border(1.dp, if (isSel) EmeraldPrimary else ObsidianBorder, RoundedCornerShape(10.dp))
                            .clickable { selected = tpl }
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tpl.title, color = if (isSel) EmeraldBright else TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Text(tpl.subtitle, color = TextMuted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Text(tpl.badge, color = CyanAccent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(projectName, selected) },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = ObsidianBg)
            ) {
                Text(if (banglaUi) "তৈরি করুন" else "Create", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (banglaUi) "বাতিল" else "Cancel", color = TextSecondary)
            }
        }
    )
}

@Composable
private fun SimpleInputDialog(
    title: String,
    hint: String,
    initialValue: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var value by remember { mutableStateOf(initialValue) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        title = { Text(title, color = TextPrimary) },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                placeholder = { Text(hint, color = TextMuted) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            OutlinedButton(
                onClick = { if (value.isNotBlank()) onConfirm(value.trim()) }
            ) {
                Text(confirmLabel, color = EmeraldBright, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}

private fun fileBadgeColor(name: String, isDir: Boolean): Color {
    if (isDir) return AmberWarn
    return when (name.substringAfterLast('.', "").lowercase()) {
        "html", "htm" -> Color(0xFFFB923C)
        "css", "scss" -> CyanAccent
        "js", "jsx", "ts", "tsx" -> AmberWarn
        "kt", "kts" -> VioletAccent
        "py" -> EmeraldBright
        "json" -> Color(0xFF4ADE80)
        "md" -> TextSecondary
        else -> TextMuted
    }
}
