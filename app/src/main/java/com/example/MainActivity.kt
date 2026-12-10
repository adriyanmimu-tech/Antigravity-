package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.IdeDestination
import com.example.ui.components.AntiGemIcons
import com.example.ui.screens.AiAgentScreen
import com.example.ui.screens.CodeEditorScreen
import com.example.ui.screens.HubSettingsScreen
import com.example.ui.screens.TerminalPreviewScreen
import com.example.ui.screens.WorkspaceFilesScreen
import com.example.ui.theme.AntiGemTheme
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldDim
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextMuted
import com.example.ui.viewmodel.AntiGemViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.parseColor("#FF0A0D12")),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.parseColor("#FF11161F"))
        )
        setContent {
            AntiGemTheme {
                AntiGemApp()
            }
        }
    }
}

@Composable
fun AntiGemApp(vm: AntiGemViewModel = viewModel()) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.toastMessage) {
        val msg = state.toastMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            vm.clearToast()
        }
    }

    val bn = state.settings.banglaUi

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .statusBarsPadding(),
        containerColor = ObsidianBg,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            AntiGemBottomBar(
                current = state.currentTab,
                banglaUi = bn,
                onSelect = vm::setTab
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (state.currentTab) {
                IdeDestination.FILES -> WorkspaceFilesScreen(
                    state = state,
                    onSelectWorkspace = vm::selectWorkspace,
                    onCreateProject = vm::createProject,
                    onDeleteProject = vm::deleteProject,
                    onCloneGitHub = vm::cloneFromGitHub,
                    onOpenFile = { vm.openFile(it, switchToEditor = true) },
                    onCreateFile = { vm.createNewFile(it) },
                    onCreateFolder = vm::createNewFolder,
                    onRenamePath = vm::renameFileOrFolder,
                    onDeletePath = vm::deleteFileOrFolder,
                    onSearchChange = vm::updateSearchQuery,
                    onRunPreview = vm::launchPreviewFromEditor,
                    onExportZip = vm::shareActiveWorkspaceZip
                )

                IdeDestination.EDITOR -> CodeEditorScreen(
                    state = state,
                    onSelectTab = { vm.openFile(it, switchToEditor = true) },
                    onCloseTab = vm::closeTab,
                    onContentChange = vm::updateActiveFileContent,
                    onSave = vm::saveActiveFile,
                    onUndo = vm::undoActiveFile,
                    onRedo = vm::redoActiveFile,
                    onRunPreview = vm::launchPreviewFromEditor,
                    onOpenFilesTab = { vm.setTab(IdeDestination.FILES) }
                )

                IdeDestination.AGENT -> AiAgentScreen(
                    state = state,
                    onSendPrompt = vm::sendAgentPrompt,
                    onApplyPatch = vm::applyPatchToWorkspace,
                    onClearChat = vm::clearAgentChat,
                    onToggleTokenSaver = vm::setTokenSaver,
                    onOpenRouterHub = { vm.setTab(IdeDestination.HUB) }
                )

                IdeDestination.RUN -> TerminalPreviewScreen(
                    state = state,
                    onSetRunMode = vm::setRunMode,
                    onRefreshPreview = vm::refreshPreview,
                    onViewportChange = vm::setPreviewViewport,
                    onConsoleLog = vm::addConsoleLog,
                    onClearConsole = vm::clearConsoleLogs,
                    onRunCommand = vm::runTerminalCommand
                )

                IdeDestination.HUB -> HubSettingsScreen(
                    state = state,
                    onUpsertProvider = vm::upsertProvider,
                    onToggleProvider = vm::toggleProviderEnabled,
                    onTestProvider = vm::testProvider,
                    onResetCooldown = vm::resetProviderCooldown,
                    onDeleteProvider = vm::deleteProvider,
                    onCommitSnapshot = vm::commitSnapshot,
                    onInspectDiff = vm::inspectDiff,
                    onRestoreSnapshot = vm::restoreSnapshot,
                    onLaunchMiniApp = vm::launchMiniAppPreview,
                    onForkMiniApp = vm::forkMiniAppAsWorkspace,
                    onUpdateFontSize = vm::updateFontSize,
                    onSetWordWrap = vm::setWordWrap,
                    onSetLineNumbers = vm::setLineNumbers,
                    onSetAutoSave = vm::setAutoSave,
                    onSetTokenSaver = vm::setTokenSaver,
                    onSetTheme = vm::setThemePreset,
                    onSetBanglaUi = vm::setBanglaUi
                )
            }
        }
    }
}

private data class NavItem(
    val dest: IdeDestination,
    val enLabel: String,
    val bnLabel: String,
    val icon: ImageVector
)

@Composable
private fun AntiGemBottomBar(
    current: IdeDestination,
    banglaUi: Boolean,
    onSelect: (IdeDestination) -> Unit
) {
    val items = remember {
        listOf(
            NavItem(IdeDestination.FILES, "Files", "ফাইল", AntiGemIcons.Folder),
            NavItem(IdeDestination.EDITOR, "Editor", "এডিটর", AntiGemIcons.CodeBrackets),
            NavItem(IdeDestination.AGENT, "AI Agent", "AI এজেন্ট", AntiGemIcons.SparkleAgent),
            NavItem(IdeDestination.RUN, "Run", "রান", AntiGemIcons.Terminal),
            NavItem(IdeDestination.HUB, "Hub", "হাব", AntiGemIcons.HubLayers)
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(ObsidianSurface)
            .border(1.dp, ObsidianBorder)
            .navigationBarsPadding()
            .padding(horizontal = 8.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.SpaceAround,
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEach { item ->
            val selected = item.dest == current
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (selected) EmeraldDim.copy(alpha = 0.7f) else ObsidianSurface)
                    .clickable { onSelect(item.dest) }
                    .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = item.enLabel,
                    tint = if (selected) EmeraldBright else TextMuted,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = if (banglaUi) item.bnLabel else item.enLabel,
                    color = if (selected) EmeraldBright else TextMuted,
                    fontSize = 10.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1
                )
            }
        }
    }
}
