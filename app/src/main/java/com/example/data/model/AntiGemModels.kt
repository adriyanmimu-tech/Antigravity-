package com.example.data.model

enum class IdeDestination {
    FILES,
    EDITOR,
    AGENT,
    RUN,
    HUB
}

enum class ProjectTemplate(
    val id: String,
    val title: String,
    val subtitle: String,
    val badge: String
) {
    WEB_STARTER("web_starter", "Web App (HTML/CSS/JS)", "Interactive modern starter app with live preview & console", "WEB"),
    DASHBOARD("dashboard", "Analytics Dashboard", "Responsive dark KPI dashboard with Canvas charts", "UI"),
    CANVAS_GAME("canvas_game", "HTML5 Arcade Game", "Playable touch-friendly 2D canvas game loop", "GAME"),
    PYTHON_SCRIPT("python_script", "Python Script Pack", "Structured Python CLI & data utility modules", "PY"),
    KOTLIN_SNIPPET("kotlin_snippet", "Kotlin Clean Module", "Kotlin coroutines & model starter", "KT"),
    BLANK("blank", "Blank Workspace", "Minimal empty workspace with README.md", "EMPTY")
}

data class WorkspaceProject(
    val id: String,
    val name: String,
    val description: String,
    val template: String,
    val createdAtMs: Long,
    val updatedAtMs: Long,
    val gitBranch: String = "main",
    val repoUrl: String = "",
    val fileCount: Int = 0
)

data class ProjectFileNode(
    val relativePath: String,
    val name: String,
    val parentPath: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val lastModifiedMs: Long,
    val depth: Int
)

data class OpenEditorTab(
    val relativePath: String,
    val name: String,
    val content: String,
    val savedContent: String,
    val undoStack: List<String> = emptyList(),
    val redoStack: List<String> = emptyList()
) {
    val isDirty: Boolean get() = content != savedContent
}

enum class AiProviderType(
    val label: String,
    val defaultBaseUrl: String,
    val defaultModel: String,
    val requiresKey: Boolean = true
) {
    GEMINI(
        label = "Google Gemini",
        defaultBaseUrl = "https://generativelanguage.googleapis.com/v1beta",
        defaultModel = "gemini-2.5-flash"
    ),
    OPENROUTER(
        label = "OpenRouter (Free & Paid)",
        defaultBaseUrl = "https://openrouter.ai/api/v1",
        defaultModel = "deepseek/deepseek-chat-v3-0324:free"
    ),
    DEEPSEEK(
        label = "DeepSeek",
        defaultBaseUrl = "https://api.deepseek.com/v1",
        defaultModel = "deepseek-chat"
    ),
    GROQ(
        label = "Groq Ultra-Fast",
        defaultBaseUrl = "https://api.groq.com/openai/v1",
        defaultModel = "llama-3.3-70b-versatile"
    ),
    OPENAI(
        label = "OpenAI",
        defaultBaseUrl = "https://api.openai.com/v1",
        defaultModel = "gpt-4o-mini"
    ),
    ANTHROPIC(
        label = "Anthropic Claude",
        defaultBaseUrl = "https://api.anthropic.com/v1",
        defaultModel = "claude-3-5-haiku-latest"
    ),
    LOCAL_9ROUTER(
        label = "Local 9Router / Ollama",
        defaultBaseUrl = "http://127.0.0.1:20128/v1",
        defaultModel = "auto",
        requiresKey = false
    )
}

data class AiProviderProfile(
    val id: String,
    val name: String,
    val type: AiProviderType,
    val baseUrl: String,
    val model: String,
    val apiKey: String,
    val priority: Int,
    val enabled: Boolean = true,
    val cooldownUntilMs: Long = 0L,
    val requestsUsed: Int = 0,
    val estimatedTokens: Long = 0L,
    val lastStatus: String = "Ready"
) {
    fun isInCooldown(nowMs: Long = System.currentTimeMillis()): Boolean = cooldownUntilMs > nowMs
    fun cooldownSecondsRemaining(nowMs: Long = System.currentTimeMillis()): Long =
        ((cooldownUntilMs - nowMs).coerceAtLeast(0L) + 999L) / 1000L
}

data class FilePatchProposal(
    val filePath: String,
    val language: String,
    val content: String,
    val applied: Boolean = false
)

enum class ChatRole {
    USER,
    ASSISTANT,
    SYSTEM
}

data class AgentChatMessage(
    val id: Long = 0L,
    val workspaceId: String,
    val role: ChatRole,
    val content: String,
    val providerLabel: String = "",
    val modelUsed: String = "",
    val failoverNote: String = "",
    val tokensEstimated: Int = 0,
    val timestampMs: Long = System.currentTimeMillis(),
    val patches: List<FilePatchProposal> = emptyList()
)

enum class TerminalLineKind {
    INPUT,
    OUTPUT,
    SUCCESS,
    ERROR,
    SYSTEM
}

data class TerminalLine(
    val id: Long,
    val text: String,
    val kind: TerminalLineKind = TerminalLineKind.OUTPUT
)

enum class ConsoleLevel {
    LOG,
    INFO,
    WARN,
    ERROR
}

data class PreviewConsoleEntry(
    val id: Long,
    val level: ConsoleLevel,
    val message: String,
    val source: String = "",
    val timestampMs: Long = System.currentTimeMillis()
)

enum class PreviewViewport(val label: String, val widthDp: Int?) {
    MOBILE("Phone", 390),
    TABLET("Tablet", 720),
    FULL("Full", null)
}

data class GitFileStatus(
    val relativePath: String,
    val status: String // "M" modified, "A" added, "D" deleted
)

data class GitDiffLine(
    val prefix: Char, // '+', '-', ' '
    val text: String
)

data class GitSnapshotSummary(
    val id: Long,
    val workspaceId: String,
    val hash: String,
    val message: String,
    val branch: String,
    val filesChanged: Int,
    val timestampMs: Long
)

data class MiniAppItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: String,
    val badge: String,
    val files: Map<String, String>
)

enum class EditorThemePreset(
    val id: String,
    val displayName: String,
    val bgHex: Long,
    val gutterBgHex: Long,
    val textHex: Long,
    val keywordHex: Long,
    val stringHex: Long,
    val commentHex: Long,
    val numberHex: Long,
    val tagHex: Long
) {
    OBSIDIAN(
        id = "obsidian",
        displayName = "Obsidian Pro",
        bgHex = 0xFF0A0D12,
        gutterBgHex = 0xFF0E131B,
        textHex = 0xFFE6EDF3,
        keywordHex = 0xFF34D399,
        stringHex = 0xFFFBBF24,
        commentHex = 0xFF64748B,
        numberHex = 0xFF38BDF8,
        tagHex = 0xFFA78BFA
    ),
    TOKYO_NIGHT(
        id = "tokyo_night",
        displayName = "Tokyo Night",
        bgHex = 0xFF11131F,
        gutterBgHex = 0xFF16192A,
        textHex = 0xFFC0CAF5,
        keywordHex = 0xFFBB9AF7,
        stringHex = 0xFF9ECE6A,
        commentHex = 0xFF565F89,
        numberHex = 0xFFFF9E64,
        tagHex = 0xFF7AA2F7
    ),
    DRACULA(
        id = "dracula",
        displayName = "Dracula",
        bgHex = 0xFF181A26,
        gutterBgHex = 0xFF1E202E,
        textHex = 0xFFF8F8F2,
        keywordHex = 0xFFFF79C6,
        stringHex = 0xFFF1FA8C,
        commentHex = 0xFF6272A4,
        numberHex = 0xFFBD93F9,
        tagHex = 0xFF8BE9FD
    ),
    AMOLED_EMERALD(
        id = "amoled",
        displayName = "AMOLED Pure",
        bgHex = 0xFF000000,
        gutterBgHex = 0xFF070A0D,
        textHex = 0xFFE2F5EC,
        keywordHex = 0xFF10B981,
        stringHex = 0xFF67E8F9,
        commentHex = 0xFF4B5563,
        numberHex = 0xFFF472B6,
        tagHex = 0xFF34D399
    )
}

data class IdeSettings(
    val fontSizeSp: Int = 13,
    val wordWrap: Boolean = false,
    val showLineNumbers: Boolean = true,
    val autoSave: Boolean = true,
    val tokenSaverEnabled: Boolean = true,
    val themePreset: EditorThemePreset = EditorThemePreset.OBSIDIAN,
    val banglaUi: Boolean = false,
    val activeWorkspaceId: String = ""
)
