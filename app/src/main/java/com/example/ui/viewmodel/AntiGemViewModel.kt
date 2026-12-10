package com.example.ui.viewmodel

import android.app.Application
import android.content.Intent
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AgentMessageEntity
import com.example.data.local.AiProviderEntity
import com.example.data.local.AntiGemDatabase
import com.example.data.local.GitSnapshotEntity
import com.example.data.local.GitSnapshotFileEntity
import com.example.data.local.MiniAppsCatalog
import com.example.data.local.SettingsRepository
import com.example.data.local.TerminalEngine
import com.example.data.local.WorkspaceManager
import com.example.data.model.AgentChatMessage
import com.example.data.model.AiProviderProfile
import com.example.data.model.AiProviderType
import com.example.data.model.ChatRole
import com.example.data.model.ConsoleLevel
import com.example.data.model.EditorThemePreset
import com.example.data.model.FilePatchProposal
import com.example.data.model.GitDiffLine
import com.example.data.model.GitFileStatus
import com.example.data.model.GitSnapshotSummary
import com.example.data.model.IdeDestination
import com.example.data.model.IdeSettings
import com.example.data.model.MiniAppItem
import com.example.data.model.OpenEditorTab
import com.example.data.model.PreviewConsoleEntry
import com.example.data.model.PreviewViewport
import com.example.data.model.ProjectFileNode
import com.example.data.model.ProjectTemplate
import com.example.data.model.TerminalLine
import com.example.data.model.TerminalLineKind
import com.example.data.model.WorkspaceProject
import com.example.data.remote.AiRouterClient
import com.example.data.remote.GitHubCloneClient
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class AntiGemUiState(
    val currentTab: IdeDestination = IdeDestination.FILES,
    val workspaces: List<WorkspaceProject> = emptyList(),
    val activeWorkspace: WorkspaceProject? = null,
    val files: List<ProjectFileNode> = emptyList(),
    val searchQuery: String = "",
    val searchResults: List<Pair<String, String>> = emptyList(),
    val openTabs: List<OpenEditorTab> = emptyList(),
    val activeTabPath: String? = null,
    val providers: List<AiProviderProfile> = emptyList(),
    val chatMessages: List<AgentChatMessage> = emptyList(),
    val isAgentThinking: Boolean = false,
    val terminalLines: List<TerminalLine> = emptyList(),
    val terminalHistory: List<String> = emptyList(),
    val previewHtml: String = "",
    val previewNonce: Long = 0L,
    val previewViewport: PreviewViewport = PreviewViewport.FULL,
    val consoleLogs: List<PreviewConsoleEntry> = emptyList(),
    val runModeIndex: Int = 0, // 0 = Live Preview, 1 = Terminal
    val gitChanges: List<GitFileStatus> = emptyList(),
    val gitSnapshots: List<GitSnapshotSummary> = emptyList(),
    val selectedDiffPath: String? = null,
    val selectedDiffLines: List<GitDiffLine> = emptyList(),
    val miniApps: List<MiniAppItem> = MiniAppsCatalog.items,
    val settings: IdeSettings = IdeSettings(),
    val cloneProgress: String? = null,
    val toastMessage: String? = null,
    val providerTestStatus: Map<String, String> = emptyMap(),
    val activeMiniAppPreview: MiniAppItem? = null
) {
    val activeTab: OpenEditorTab?
        get() = openTabs.firstOrNull { it.relativePath == activeTabPath }
}

class AntiGemViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AntiGemDatabase.getInstance(application)
    private val dao = db.dao()
    private val workspaceManager = WorkspaceManager(application)
    private val settingsRepo = SettingsRepository(application)
    private val terminalEngine = TerminalEngine(workspaceManager, dao)
    private val aiRouterClient = AiRouterClient()
    private val githubClient = GitHubCloneClient()

    private val _uiState = MutableStateFlow(AntiGemUiState())
    val uiState: StateFlow<AntiGemUiState> = _uiState.asStateFlow()

    private var lineIdCounter = 1L
    private var consoleIdCounter = 1L
    private var workspaceObserversJob: Job? = null

    init {
        bootstrap()
    }

    private fun bootstrap() {
        viewModelScope.launch {
            seedDefaultProvidersIfEmpty()
            val savedSettings = settingsRepo.settingsFlow.first()
            _uiState.update { it.copy(settings = savedSettings) }

            val defaultWs = workspaceManager.ensureDefaultWorkspace()
            val allWorkspaces = workspaceManager.listWorkspaces()
            val chosen = allWorkspaces.firstOrNull { it.id == savedSettings.activeWorkspaceId } ?: defaultWs

            _uiState.update {
                it.copy(
                    workspaces = allWorkspaces,
                    terminalLines = listOf(
                        nextLine("AntiGem Mobile IDE v1.0 — Workspace Shell Ready", TerminalLineKind.SYSTEM),
                        nextLine("Type 'help' for built-in file, git, curl & preview commands.", TerminalLineKind.OUTPUT)
                    )
                )
            }
            selectWorkspace(chosen)

            launch {
                settingsRepo.settingsFlow.collectLatest { s ->
                    _uiState.update { it.copy(settings = s) }
                }
            }
            launch {
                dao.observeProviders().collectLatest { entities ->
                    _uiState.update { state ->
                        state.copy(providers = entities.map { it.toModel() })
                    }
                }
            }
        }
    }

    private suspend fun seedDefaultProvidersIfEmpty() {
        if (dao.getProvidersOnce().isNotEmpty()) return
        val defaults = listOf(
            AiProviderEntity(
                id = "prov_gemini",
                name = "Gemini 2.5 Flash",
                typeName = AiProviderType.GEMINI.name,
                baseUrl = AiProviderType.GEMINI.defaultBaseUrl,
                model = AiProviderType.GEMINI.defaultModel,
                apiKey = "",
                priority = 1,
                enabled = true,
                cooldownUntilMs = 0L,
                requestsUsed = 0,
                estimatedTokens = 0L,
                lastStatus = "Add API key"
            ),
            AiProviderEntity(
                id = "prov_openrouter",
                name = "OpenRouter Free Fallback",
                typeName = AiProviderType.OPENROUTER.name,
                baseUrl = AiProviderType.OPENROUTER.defaultBaseUrl,
                model = AiProviderType.OPENROUTER.defaultModel,
                apiKey = "",
                priority = 2,
                enabled = true,
                cooldownUntilMs = 0L,
                requestsUsed = 0,
                estimatedTokens = 0L,
                lastStatus = "Add API key"
            ),
            AiProviderEntity(
                id = "prov_9router",
                name = "Local 9Router (Termux)",
                typeName = AiProviderType.LOCAL_9ROUTER.name,
                baseUrl = AiProviderType.LOCAL_9ROUTER.defaultBaseUrl,
                model = "auto",
                apiKey = "",
                priority = 3,
                enabled = false,
                cooldownUntilMs = 0L,
                requestsUsed = 0,
                estimatedTokens = 0L,
                lastStatus = "Enable if 9Router runs on localhost:20128"
            )
        )
        defaults.forEach { dao.upsertProvider(it) }
    }

    fun setTab(tab: IdeDestination) {
        _uiState.update { it.copy(currentTab = tab) }
        if (tab == IdeDestination.RUN) {
            refreshPreview()
        } else if (tab == IdeDestination.HUB) {
            refreshGitStatus()
        }
    }

    fun setRunMode(index: Int) {
        _uiState.update { it.copy(runModeIndex = index, activeMiniAppPreview = null) }
        if (index == 0) refreshPreview()
    }

    fun clearToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    private fun showToast(msg: String) {
        _uiState.update { it.copy(toastMessage = msg) }
    }

    fun selectWorkspace(project: WorkspaceProject) {
        viewModelScope.launch {
            settingsRepo.setActiveWorkspace(project.id)
            val files = workspaceManager.listFiles(project.id)
            val firstOpenFile = files.firstOrNull { !it.isDirectory && it.name.equals("index.html", true) }
                ?: files.firstOrNull { !it.isDirectory }

            val initialTabs = if (firstOpenFile != null) {
                val content = workspaceManager.readFile(project.id, firstOpenFile.relativePath)
                listOf(OpenEditorTab(firstOpenFile.relativePath, firstOpenFile.name, content, content))
            } else emptyList()

            val html = workspaceManager.buildBundleHtmlForPreview(project.id)

            _uiState.update {
                it.copy(
                    activeWorkspace = project,
                    files = files,
                    openTabs = initialTabs,
                    activeTabPath = initialTabs.firstOrNull()?.relativePath,
                    previewHtml = html,
                    previewNonce = System.currentTimeMillis(),
                    searchQuery = "",
                    searchResults = emptyList(),
                    selectedDiffPath = null,
                    selectedDiffLines = emptyList(),
                    activeMiniAppPreview = null
                )
            }

            // Ensure initial git snapshot exists so diff works right away
            if (dao.getLatestSnapshot(project.id) == null) {
                commitSnapshotInternal(project.id, "Initial workspace snapshot", silent = true)
            }

            observeWorkspaceStreams(project.id)
            refreshGitStatus()
        }
    }

    private fun observeWorkspaceStreams(workspaceId: String) {
        workspaceObserversJob?.cancel()
        workspaceObserversJob = viewModelScope.launch {
            launch {
                dao.observeMessages(workspaceId).collectLatest { entities ->
                    _uiState.update { state ->
                        state.copy(
                            chatMessages = entities.map { e ->
                                val role = runCatching { ChatRole.valueOf(e.roleName) }.getOrDefault(ChatRole.ASSISTANT)
                                val patches = if (role == ChatRole.ASSISTANT) {
                                    AiRouterClient.extractFilePatches(e.content)
                                } else emptyList()
                                AgentChatMessage(
                                    id = e.id,
                                    workspaceId = e.workspaceId,
                                    role = role,
                                    content = e.content,
                                    providerLabel = e.providerLabel,
                                    modelUsed = e.modelUsed,
                                    failoverNote = e.failoverNote,
                                    tokensEstimated = e.tokensEstimated,
                                    timestampMs = e.timestampMs,
                                    patches = patches
                                )
                            }
                        )
                    }
                }
            }
            launch {
                dao.observeSnapshots(workspaceId).collectLatest { snaps ->
                    _uiState.update { state ->
                        state.copy(
                            gitSnapshots = snaps.map {
                                GitSnapshotSummary(
                                    id = it.id,
                                    workspaceId = it.workspaceId,
                                    hash = it.hash,
                                    message = it.message,
                                    branch = it.branch,
                                    filesChanged = it.filesChanged,
                                    timestampMs = it.timestampMs
                                )
                            }
                        )
                    }
                }
            }
        }
    }

    fun createProject(name: String, template: ProjectTemplate) {
        viewModelScope.launch {
            val ws = workspaceManager.createWorkspace(name, template)
            val all = workspaceManager.listWorkspaces()
            _uiState.update { it.copy(workspaces = all) }
            selectWorkspace(ws)
            showToast("Created workspace '${ws.name}'")
        }
    }

    fun deleteProject(workspaceId: String) {
        viewModelScope.launch {
            if (_uiState.value.workspaces.size <= 1) {
                showToast("Keep at least one workspace")
                return@launch
            }
            workspaceManager.deleteWorkspace(workspaceId)
            dao.clearWorkspaceMessages(workspaceId)
            dao.deleteWorkspaceSnapshots(workspaceId)
            val all = workspaceManager.listWorkspaces()
            _uiState.update { it.copy(workspaces = all) }
            if (_uiState.value.activeWorkspace?.id == workspaceId && all.isNotEmpty()) {
                selectWorkspace(all.first())
            }
            showToast("Workspace deleted")
        }
    }

    fun cloneFromGitHub(repoInput: String) {
        if (repoInput.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(cloneProgress = "Connecting to GitHub...") }
            val result = githubClient.clonePublicRepository(repoInput) { status ->
                _uiState.update { it.copy(cloneProgress = status) }
            }
            result.onSuccess { cloned ->
                val ws = workspaceManager.createWorkspace(
                    name = cloned.repoName,
                    template = ProjectTemplate.BLANK,
                    description = cloned.description,
                    repoUrl = cloned.repoUrl,
                    customFiles = cloned.files
                )
                val all = workspaceManager.listWorkspaces()
                _uiState.update { it.copy(workspaces = all, cloneProgress = null) }
                selectWorkspace(ws)
                appendTerminalLine("Cloned ${cloned.repoName} (${cloned.files.size} files)", TerminalLineKind.SUCCESS)
                showToast("Cloned ${cloned.repoName} (${cloned.files.size} files)")
            }.onFailure { err ->
                _uiState.update { it.copy(cloneProgress = null) }
                appendTerminalLine("Clone failed: ${err.message}", TerminalLineKind.ERROR)
                showToast(err.message ?: "GitHub clone failed")
            }
        }
    }

    fun openFile(relativePath: String, switchToEditor: Boolean = true) {
        val wsId = _uiState.value.activeWorkspace?.id ?: return
        viewModelScope.launch {
            val existing = _uiState.value.openTabs.firstOrNull { it.relativePath == relativePath }
            if (existing != null) {
                _uiState.update {
                    it.copy(
                        activeTabPath = relativePath,
                        currentTab = if (switchToEditor) IdeDestination.EDITOR else it.currentTab
                    )
                }
                return@launch
            }
            val content = workspaceManager.readFile(wsId, relativePath)
            val fileName = relativePath.substringAfterLast('/')
            val tab = OpenEditorTab(relativePath, fileName, content, content)
            _uiState.update {
                it.copy(
                    openTabs = (it.openTabs + tab).takeLast(10),
                    activeTabPath = relativePath,
                    currentTab = if (switchToEditor) IdeDestination.EDITOR else it.currentTab
                )
            }
        }
    }

    fun closeTab(relativePath: String) {
        _uiState.update { state ->
            val remaining = state.openTabs.filterNot { it.relativePath == relativePath }
            val nextActive = if (state.activeTabPath == relativePath) remaining.lastOrNull()?.relativePath else state.activeTabPath
            state.copy(openTabs = remaining, activeTabPath = nextActive)
        }
    }

    fun updateActiveFileContent(newContent: String) {
        val activePath = _uiState.value.activeTabPath ?: return
        val wsId = _uiState.value.activeWorkspace?.id ?: return
        val autoSave = _uiState.value.settings.autoSave

        _uiState.update { state ->
            val updatedTabs = state.openTabs.map { tab ->
                if (tab.relativePath == activePath && tab.content != newContent) {
                    val nextUndo = (tab.undoStack + tab.content).takeLast(40)
                    tab.copy(
                        content = newContent,
                        undoStack = nextUndo,
                        redoStack = emptyList()
                    )
                } else tab
            }
            state.copy(openTabs = updatedTabs)
        }

        if (autoSave) {
            viewModelScope.launch {
                workspaceManager.writeFile(wsId, activePath, newContent)
                _uiState.update { state ->
                    state.copy(
                        openTabs = state.openTabs.map { tab ->
                            if (tab.relativePath == activePath) tab.copy(savedContent = newContent) else tab
                        }
                    )
                }
            }
        }
    }

    fun saveActiveFile() {
        val wsId = _uiState.value.activeWorkspace?.id ?: return
        val tab = _uiState.value.activeTab ?: return
        viewModelScope.launch {
            if (workspaceManager.writeFile(wsId, tab.relativePath, tab.content)) {
                _uiState.update { state ->
                    state.copy(
                        openTabs = state.openTabs.map {
                            if (it.relativePath == tab.relativePath) it.copy(savedContent = it.content) else it
                        }
                    )
                }
                refreshFiles()
                refreshGitStatus()
                showToast("Saved ${tab.name}")
            }
        }
    }

    fun undoActiveFile() {
        val activePath = _uiState.value.activeTabPath ?: return
        _uiState.update { state ->
            state.copy(
                openTabs = state.openTabs.map { tab ->
                    if (tab.relativePath == activePath && tab.undoStack.isNotEmpty()) {
                        val prev = tab.undoStack.last()
                        tab.copy(
                            content = prev,
                            undoStack = tab.undoStack.dropLast(1),
                            redoStack = (tab.redoStack + tab.content).takeLast(40)
                        )
                    } else tab
                }
            )
        }
    }

    fun redoActiveFile() {
        val activePath = _uiState.value.activeTabPath ?: return
        _uiState.update { state ->
            state.copy(
                openTabs = state.openTabs.map { tab ->
                    if (tab.relativePath == activePath && tab.redoStack.isNotEmpty()) {
                        val next = tab.redoStack.last()
                        tab.copy(
                            content = next,
                            undoStack = (tab.undoStack + tab.content).takeLast(40),
                            redoStack = tab.redoStack.dropLast(1)
                        )
                    } else tab
                }
            )
        }
    }

    fun createNewFile(relativePath: String, initialContent: String = "") {
        val wsId = _uiState.value.activeWorkspace?.id ?: return
        val cleaned = relativePath.trim().trimStart('/')
        if (cleaned.isBlank()) return
        viewModelScope.launch {
            if (workspaceManager.writeFile(wsId, cleaned, initialContent)) {
                refreshFiles()
                openFile(cleaned, switchToEditor = true)
                refreshGitStatus()
                showToast("Created $cleaned")
            } else {
                showToast("Invalid file path")
            }
        }
    }

    fun createNewFolder(relativePath: String) {
        val wsId = _uiState.value.activeWorkspace?.id ?: return
        val cleaned = relativePath.trim().trimStart('/')
        if (cleaned.isBlank()) return
        viewModelScope.launch {
            if (workspaceManager.createFolder(wsId, cleaned)) {
                refreshFiles()
                showToast("Created folder $cleaned/")
            }
        }
    }

    fun deleteFileOrFolder(relativePath: String) {
        val wsId = _uiState.value.activeWorkspace?.id ?: return
        viewModelScope.launch {
            if (workspaceManager.deletePath(wsId, relativePath)) {
                closeTab(relativePath)
                refreshFiles()
                refreshGitStatus()
                showToast("Deleted $relativePath")
            }
        }
    }

    fun renameFileOrFolder(oldPath: String, newPath: String) {
        val wsId = _uiState.value.activeWorkspace?.id ?: return
        viewModelScope.launch {
            if (workspaceManager.renamePath(wsId, oldPath, newPath)) {
                _uiState.update { state ->
                    state.copy(
                        openTabs = state.openTabs.map { tab ->
                            if (tab.relativePath == oldPath) tab.copy(relativePath = newPath, name = newPath.substringAfterLast('/'))
                            else tab
                        },
                        activeTabPath = if (state.activeTabPath == oldPath) newPath else state.activeTabPath
                    )
                }
                refreshFiles()
                refreshGitStatus()
                showToast("Renamed to $newPath")
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        val wsId = _uiState.value.activeWorkspace?.id ?: return
        viewModelScope.launch {
            val hits = if (query.isBlank()) emptyList() else workspaceManager.searchInWorkspace(wsId, query)
            _uiState.update { it.copy(searchResults = hits) }
        }
    }

    fun refreshFiles() {
        val wsId = _uiState.value.activeWorkspace?.id ?: return
        viewModelScope.launch {
            val files = workspaceManager.listFiles(wsId)
            val allWs = workspaceManager.listWorkspaces()
            val updatedActive = allWs.firstOrNull { it.id == wsId } ?: _uiState.value.activeWorkspace
            _uiState.update { it.copy(files = files, workspaces = allWs, activeWorkspace = updatedActive) }
        }
    }

    fun shareActiveWorkspaceZip() {
        val ws = _uiState.value.activeWorkspace ?: return
        viewModelScope.launch {
            val zip = workspaceManager.exportWorkspaceZip(ws.id, ws.name)
            if (zip == null) {
                showToast("Failed to package workspace ZIP")
                return@launch
            }
            runCatching {
                val ctx = getApplication<Application>()
                val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", zip)
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/zip"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_SUBJECT, "${ws.name} — AntiGem Workspace")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                ctx.startActivity(Intent.createChooser(shareIntent, "Export Workspace ZIP").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }.onFailure {
                showToast("Exported ZIP to cache: ${zip.name}")
            }
        }
    }

    // --- Live Preview & Console ---

    fun refreshPreview() {
        val wsId = _uiState.value.activeWorkspace?.id ?: return
        viewModelScope.launch {
            val html = workspaceManager.buildBundleHtmlForPreview(wsId)
            _uiState.update {
                it.copy(
                    previewHtml = html,
                    previewNonce = System.currentTimeMillis(),
                    activeMiniAppPreview = null
                )
            }
        }
    }

    fun launchPreviewFromEditor() {
        saveActiveFile()
        _uiState.update { it.copy(currentTab = IdeDestination.RUN, runModeIndex = 0, activeMiniAppPreview = null) }
        refreshPreview()
    }

    fun setPreviewViewport(viewport: PreviewViewport) {
        _uiState.update { it.copy(previewViewport = viewport) }
    }

    fun addConsoleLog(level: ConsoleLevel, message: String, source: String = "") {
        val entry = PreviewConsoleEntry(
            id = consoleIdCounter++,
            level = level,
            message = message,
            source = source
        )
        _uiState.update { it.copy(consoleLogs = (it.consoleLogs + entry).takeLast(120)) }
    }

    fun clearConsoleLogs() {
        _uiState.update { it.copy(consoleLogs = emptyList()) }
    }

    // --- Terminal ---

    fun runTerminalCommand(rawCommand: String) {
        val ws = _uiState.value.activeWorkspace ?: return
        val trimmed = rawCommand.trim()
        if (trimmed.isEmpty()) return

        _uiState.update { state ->
            state.copy(
                terminalLines = (state.terminalLines + nextLine("$ $trimmed", TerminalLineKind.INPUT)).takeLast(300),
                terminalHistory = (state.terminalHistory.filterNot { it == trimmed } + trimmed).takeLast(30)
            )
        }

        viewModelScope.launch {
            val result = terminalEngine.execute(trimmed, ws.id, ws.name)
            if (result.clearScreen) {
                _uiState.update { it.copy(terminalLines = emptyList()) }
                return@launch
            }
            if (result.lines.isNotEmpty()) {
                _uiState.update { state ->
                    val appended = result.lines.map { (txt, kind) -> nextLine(txt, kind) }
                    state.copy(terminalLines = (state.terminalLines + appended).takeLast(300))
                }
            }
            if (result.filesChanged) {
                refreshFiles()
                refreshGitStatus()
            }
            if (result.requestPreview) {
                _uiState.update { it.copy(runModeIndex = 0) }
                refreshPreview()
            }
            if (!result.cloneTarget.isNullOrBlank()) {
                cloneFromGitHub(result.cloneTarget)
            }
            if (!result.gitCommitMessage.isNullOrBlank()) {
                commitSnapshotInternal(ws.id, result.gitCommitMessage, silent = false)
            }
        }
    }

    private fun appendTerminalLine(text: String, kind: TerminalLineKind) {
        _uiState.update { state ->
            state.copy(terminalLines = (state.terminalLines + nextLine(text, kind)).takeLast(300))
        }
    }

    private fun nextLine(text: String, kind: TerminalLineKind): TerminalLine =
        TerminalLine(id = lineIdCounter++, text = text, kind = kind)

    // --- AI Coding Agent & Auto-Fallback Router ---

    fun sendAgentPrompt(prompt: String) {
        val ws = _uiState.value.activeWorkspace ?: return
        val cleaned = prompt.trim()
        if (cleaned.isEmpty() || _uiState.value.isAgentThinking) return

        viewModelScope.launch {
            _uiState.update { it.copy(isAgentThinking = true) }
            val userMsg = AgentMessageEntity(
                workspaceId = ws.id,
                roleName = ChatRole.USER.name,
                content = cleaned,
                providerLabel = "",
                modelUsed = "",
                failoverNote = "",
                tokensEstimated = AiRouterClient.estimateTokens(cleaned),
                timestampMs = System.currentTimeMillis()
            )
            dao.insertMessage(userMsg)

            val historyBefore = _uiState.value.chatMessages
            val providers = _uiState.value.providers
            val tree = workspaceManager.buildTreeAscii(ws.id)
            val activeTab = _uiState.value.activeTab

            val outcome = aiRouterClient.sendAgentPrompt(
                userPrompt = cleaned,
                history = historyBefore,
                providers = providers,
                workspaceName = ws.name,
                projectTree = tree,
                activeFilePath = activeTab?.relativePath,
                activeFileContent = activeTab?.content,
                tokenSaverEnabled = _uiState.value.settings.tokenSaverEnabled
            )

            // Mark any rate-limited providers into 90s auto-cooldown
            val now = System.currentTimeMillis()
            outcome.rateLimitedProviderIds.forEach { (provId, err) ->
                val existing = dao.getProvidersOnce().firstOrNull { it.id == provId }
                if (existing != null) {
                    dao.upsertProvider(
                        existing.copy(
                            cooldownUntilMs = now + 90_000L,
                            lastStatus = "Rate limited (90s cooldown): ${err.take(48)}"
                        )
                    )
                }
            }

            // Record usage for provider that succeeded
            outcome.providerUsed?.let { used ->
                val existing = dao.getProvidersOnce().firstOrNull { it.id == used.id }
                if (existing != null) {
                    dao.upsertProvider(
                        existing.copy(
                            requestsUsed = existing.requestsUsed + 1,
                            estimatedTokens = existing.estimatedTokens + outcome.estimatedTokens,
                            cooldownUntilMs = 0L,
                            lastStatus = "OK • ${outcome.estimatedTokens} tok"
                        )
                    )
                }
            }

            dao.insertMessage(
                AgentMessageEntity(
                    workspaceId = ws.id,
                    roleName = ChatRole.ASSISTANT.name,
                    content = outcome.content,
                    providerLabel = outcome.providerLabel,
                    modelUsed = outcome.modelUsed,
                    failoverNote = outcome.failoverNote,
                    tokensEstimated = outcome.estimatedTokens,
                    timestampMs = System.currentTimeMillis()
                )
            )
            _uiState.update { it.copy(isAgentThinking = false) }
        }
    }

    fun applyPatchToWorkspace(patch: FilePatchProposal) {
        val wsId = _uiState.value.activeWorkspace?.id ?: return
        viewModelScope.launch {
            val ok = workspaceManager.writeFile(wsId, patch.filePath, patch.content)
            if (ok) {
                // Update open tab if open, otherwise open it
                val exists = _uiState.value.openTabs.any { it.relativePath == patch.filePath }
                if (exists) {
                    _uiState.update { state ->
                        state.copy(
                            openTabs = state.openTabs.map { tab ->
                                if (tab.relativePath == patch.filePath) {
                                    tab.copy(
                                        content = patch.content,
                                        savedContent = patch.content,
                                        undoStack = (tab.undoStack + tab.content).takeLast(40)
                                    )
                                } else tab
                            },
                            activeTabPath = patch.filePath
                        )
                    }
                } else {
                    openFile(patch.filePath, switchToEditor = false)
                }
                refreshFiles()
                refreshGitStatus()
                refreshPreview()
                showToast("Applied patch to ${patch.filePath}")
            } else {
                showToast("Failed to write ${patch.filePath}")
            }
        }
    }

    fun clearAgentChat() {
        val wsId = _uiState.value.activeWorkspace?.id ?: return
        viewModelScope.launch {
            dao.clearWorkspaceMessages(wsId)
            showToast("Started fresh AI chat (context reset)")
        }
    }

    // --- Provider Router CRUD ---

    fun upsertProvider(
        id: String?,
        name: String,
        type: AiProviderType,
        baseUrl: String,
        model: String,
        apiKey: String,
        priority: Int,
        enabled: Boolean
    ) {
        viewModelScope.launch {
            val existing = id?.let { pid -> dao.getProvidersOnce().firstOrNull { it.id == pid } }
            val entity = AiProviderEntity(
                id = id ?: "prov_${UUID.randomUUID().toString().take(8)}",
                name = name.trim().ifBlank { type.label },
                typeName = type.name,
                baseUrl = baseUrl.trim().ifBlank { type.defaultBaseUrl },
                model = model.trim().ifBlank { type.defaultModel },
                apiKey = apiKey.trim(),
                priority = priority.coerceIn(1, 99),
                enabled = enabled,
                cooldownUntilMs = 0L,
                requestsUsed = existing?.requestsUsed ?: 0,
                estimatedTokens = existing?.estimatedTokens ?: 0L,
                lastStatus = if (!type.requiresKey || apiKey.isNotBlank()) "Ready" else "Add API key"
            )
            dao.upsertProvider(entity)
            showToast("Saved provider '${entity.name}'")
        }
    }

    fun toggleProviderEnabled(profile: AiProviderProfile, enabled: Boolean) {
        viewModelScope.launch {
            dao.upsertProvider(profile.copy(enabled = enabled, cooldownUntilMs = 0L).toEntity())
        }
    }

    fun resetProviderCooldown(profile: AiProviderProfile) {
        viewModelScope.launch {
            dao.upsertProvider(profile.copy(cooldownUntilMs = 0L, lastStatus = "Cooldown cleared").toEntity())
            showToast("Cleared cooldown for ${profile.name}")
        }
    }

    fun deleteProvider(id: String) {
        viewModelScope.launch {
            dao.deleteProvider(id)
            showToast("Removed provider")
        }
    }

    fun testProvider(profile: AiProviderProfile) {
        viewModelScope.launch {
            _uiState.update { it.copy(providerTestStatus = it.providerTestStatus + (profile.id to "Testing...")) }
            val res = aiRouterClient.testProviderConnection(profile)
            val msg = res.fold(onSuccess = { it }, onFailure = { "Error: ${it.message?.take(64)}" })
            _uiState.update { it.copy(providerTestStatus = it.providerTestStatus + (profile.id to msg)) }
            dao.upsertProvider(profile.copy(lastStatus = msg, cooldownUntilMs = 0L).toEntity())
        }
    }

    // --- Git Snapshots & Diff ---

    fun refreshGitStatus() {
        val wsId = _uiState.value.activeWorkspace?.id ?: return
        viewModelScope.launch {
            val current = workspaceManager.readAllTextFiles(wsId)
            val latest = dao.getLatestSnapshot(wsId)
            val snapMap = if (latest != null) {
                dao.getSnapshotFiles(latest.id).associate { it.relativePath to it.content }
            } else emptyMap()
            val changes = workspaceManager.computeGitStatus(current, snapMap)
            _uiState.update { it.copy(gitChanges = changes) }
        }
    }

    fun inspectDiff(relativePath: String) {
        val wsId = _uiState.value.activeWorkspace?.id ?: return
        viewModelScope.launch {
            val current = workspaceManager.readFile(wsId, relativePath)
            val latest = dao.getLatestSnapshot(wsId)
            val prev = if (latest != null) {
                dao.getSnapshotFiles(latest.id).firstOrNull { it.relativePath == relativePath }?.content.orEmpty()
            } else ""
            val diffLines = workspaceManager.computeSimpleDiff(prev, current)
            _uiState.update { it.copy(selectedDiffPath = relativePath, selectedDiffLines = diffLines) }
        }
    }

    fun commitSnapshot(message: String) {
        val wsId = _uiState.value.activeWorkspace?.id ?: return
        viewModelScope.launch {
            commitSnapshotInternal(wsId, message.trim().ifBlank { "Workspace checkpoint" }, silent = false)
        }
    }

    private suspend fun commitSnapshotInternal(workspaceId: String, message: String, silent: Boolean) {
        val current = workspaceManager.readAllTextFiles(workspaceId)
        val latest = dao.getLatestSnapshot(workspaceId)
        val prevMap = if (latest != null) {
            dao.getSnapshotFiles(latest.id).associate { it.relativePath to it.content }
        } else emptyMap()
        val changesCount = workspaceManager.computeGitStatus(current, prevMap).size.coerceAtLeast(if (latest == null) current.size else 0)
        val now = System.currentTimeMillis()
        val hash = workspaceManager.shortHash("$workspaceId-$now-$message-${current.size}")

        val snapId = dao.insertSnapshot(
            GitSnapshotEntity(
                workspaceId = workspaceId,
                hash = hash,
                message = message,
                branch = "main",
                filesChanged = changesCount,
                timestampMs = now
            )
        )
        dao.insertSnapshotFiles(
            current.map { (path, content) ->
                GitSnapshotFileEntity(snapshotId = snapId, relativePath = path, content = content)
            }
        )
        refreshGitStatus()
        if (!silent) {
            appendTerminalLine("Committed [$hash] $message ($changesCount files)", TerminalLineKind.SUCCESS)
            showToast("Committed snapshot [$hash]")
        }
    }

    fun restoreSnapshot(snapshot: GitSnapshotSummary) {
        val wsId = _uiState.value.activeWorkspace?.id ?: return
        viewModelScope.launch {
            val snapFiles = dao.getSnapshotFiles(snapshot.id)
            snapFiles.forEach { sf ->
                workspaceManager.writeFile(wsId, sf.relativePath, sf.content)
            }
            refreshFiles()
            // Reload open tabs from disk
            val reloadedTabs = _uiState.value.openTabs.map { tab ->
                val fresh = workspaceManager.readFile(wsId, tab.relativePath)
                tab.copy(content = fresh, savedContent = fresh)
            }
            _uiState.update { it.copy(openTabs = reloadedTabs, selectedDiffPath = null, selectedDiffLines = emptyList()) }
            refreshGitStatus()
            refreshPreview()
            showToast("Restored snapshot [${snapshot.hash}]")
        }
    }

    // --- Mini-Apps ---

    fun launchMiniAppPreview(item: MiniAppItem) {
        val html = item.files["index.html"].orEmpty()
        _uiState.update {
            it.copy(
                activeMiniAppPreview = item,
                previewHtml = html,
                previewNonce = System.currentTimeMillis(),
                runModeIndex = 0,
                currentTab = IdeDestination.RUN
            )
        }
    }

    fun forkMiniAppAsWorkspace(item: MiniAppItem) {
        viewModelScope.launch {
            val ws = workspaceManager.createWorkspace(
                name = item.title,
                template = ProjectTemplate.WEB_STARTER,
                description = item.subtitle,
                customFiles = item.files
            )
            val all = workspaceManager.listWorkspaces()
            _uiState.update { it.copy(workspaces = all) }
            selectWorkspace(ws)
            _uiState.update { it.copy(currentTab = IdeDestination.EDITOR) }
            showToast("Forked '${item.title}' into workspace")
        }
    }

    // --- Settings ---

    fun updateFontSize(sizeSp: Int) { viewModelScope.launch { settingsRepo.updateFontSize(sizeSp) } }
    fun setWordWrap(enabled: Boolean) { viewModelScope.launch { settingsRepo.setWordWrap(enabled) } }
    fun setLineNumbers(enabled: Boolean) { viewModelScope.launch { settingsRepo.setLineNumbers(enabled) } }
    fun setAutoSave(enabled: Boolean) { viewModelScope.launch { settingsRepo.setAutoSave(enabled) } }
    fun setTokenSaver(enabled: Boolean) { viewModelScope.launch { settingsRepo.setTokenSaver(enabled) } }
    fun setThemePreset(preset: EditorThemePreset) { viewModelScope.launch { settingsRepo.setTheme(preset) } }
    fun setBanglaUi(enabled: Boolean) { viewModelScope.launch { settingsRepo.setBanglaUi(enabled) } }

    private fun AiProviderEntity.toModel(): AiProviderProfile = AiProviderProfile(
        id = id,
        name = name,
        type = runCatching { AiProviderType.valueOf(typeName) }.getOrDefault(AiProviderType.OPENROUTER),
        baseUrl = baseUrl,
        model = model,
        apiKey = apiKey,
        priority = priority,
        enabled = enabled,
        cooldownUntilMs = cooldownUntilMs,
        requestsUsed = requestsUsed,
        estimatedTokens = estimatedTokens,
        lastStatus = lastStatus
    )

    private fun AiProviderProfile.toEntity(): AiProviderEntity = AiProviderEntity(
        id = id,
        name = name,
        typeName = type.name,
        baseUrl = baseUrl,
        model = model,
        apiKey = apiKey,
        priority = priority,
        enabled = enabled,
        cooldownUntilMs = cooldownUntilMs,
        requestsUsed = requestsUsed,
        estimatedTokens = estimatedTokens,
        lastStatus = lastStatus
    )
}
