package com.example.data.remote

import com.example.data.model.AgentChatMessage
import com.example.data.model.AiProviderProfile
import com.example.data.model.AiProviderType
import com.example.data.model.ChatRole
import com.example.data.model.FilePatchProposal
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class AiRouteOutcome(
    val content: String,
    val providerUsed: AiProviderProfile?,
    val providerLabel: String,
    val modelUsed: String,
    val failoverNote: String,
    val estimatedTokens: Int,
    val patches: List<FilePatchProposal>,
    val rateLimitedProviderIds: Map<String, String> = emptyMap()
)

class AiRouterClient {

    private val http = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(65, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .build()

    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    suspend fun sendAgentPrompt(
        userPrompt: String,
        history: List<AgentChatMessage>,
        providers: List<AiProviderProfile>,
        workspaceName: String,
        projectTree: String,
        activeFilePath: String?,
        activeFileContent: String?,
        tokenSaverEnabled: Boolean
    ): AiRouteOutcome = withContext(Dispatchers.IO) {
        val systemPrompt = buildSystemPrompt(
            workspaceName = workspaceName,
            projectTree = projectTree,
            activeFilePath = activeFilePath,
            activeFileContent = activeFileContent,
            tokenSaverEnabled = tokenSaverEnabled
        )

        val trimmedHistory = trimHistory(history, tokenSaverEnabled)
        val estimatedInputTokens = estimateTokens(
            systemPrompt + "\n" + trimmedHistory.joinToString("\n") { it.content } + "\n" + userPrompt
        )

        val now = System.currentTimeMillis()
        val eligible = providers
            .filter { it.enabled && (!it.type.requiresKey || it.apiKey.isNotBlank()) }
            .sortedWith(
                compareBy<AiProviderProfile> { it.isInCooldown(now) }
                    .thenBy { it.priority }
            )

        if (eligible.isEmpty()) {
            val offlineReply = buildOfflineSmartReply(userPrompt, activeFilePath, activeFileContent)
            return@withContext AiRouteOutcome(
                content = offlineReply,
                providerUsed = null,
                providerLabel = "Local Offline Helper",
                modelUsed = "built-in",
                failoverNote = "No live AI provider key configured yet — add Gemini, OpenRouter, DeepSeek, Groq, or Local 9Router in Hub.",
                estimatedTokens = 0,
                patches = extractFilePatches(offlineReply)
            )
        }

        val failedNotes = mutableListOf<String>()
        val rateLimitedMap = linkedMapOf<String, String>()

        for (profile in eligible) {
            val attempt = runCatching {
                when (profile.type) {
                    AiProviderType.GEMINI -> callGemini(profile, systemPrompt, trimmedHistory, userPrompt)
                    AiProviderType.ANTHROPIC -> callAnthropic(profile, systemPrompt, trimmedHistory, userPrompt)
                    AiProviderType.OPENROUTER,
                    AiProviderType.DEEPSEEK,
                    AiProviderType.GROQ,
                    AiProviderType.OPENAI,
                    AiProviderType.LOCAL_9ROUTER -> callOpenAiCompatible(profile, systemPrompt, trimmedHistory, userPrompt)
                }
            }

            if (attempt.isSuccess) {
                val replyText = attempt.getOrThrow().trim()
                val outTokens = estimatedInputTokens + estimateTokens(replyText)
                val failoverSummary = if (failedNotes.isNotEmpty()) {
                    "Auto-Fallback switched to ${profile.name} after: ${failedNotes.joinToString(" -> ")}"
                } else ""
                return@withContext AiRouteOutcome(
                    content = replyText,
                    providerUsed = profile,
                    providerLabel = profile.name,
                    modelUsed = profile.model,
                    failoverNote = failoverSummary,
                    estimatedTokens = outTokens,
                    patches = extractFilePatches(replyText),
                    rateLimitedProviderIds = rateLimitedMap
                )
            } else {
                val errMsg = attempt.exceptionOrNull()?.message.orEmpty().take(120)
                failedNotes.add("${profile.name} ($errMsg)")
                if (errMsg.contains("429") || errMsg.contains("quota", true) || errMsg.contains("limit", true) || errMsg.contains("402")) {
                    rateLimitedMap[profile.id] = errMsg
                }
            }
        }

        val fallbackText = buildString {
            appendLine("All configured AI providers hit limits or failed:")
            failedNotes.forEach { appendLine("• $it") }
            appendLine()
            appendLine("Tip: Add a backup free provider (e.g., OpenRouter free tier, Groq, or Local 9Router) in the Hub tab for instant auto-fallback.")
        }
        AiRouteOutcome(
            content = fallbackText,
            providerUsed = null,
            providerLabel = "Auto-Fallback Exhausted",
            modelUsed = "none",
            failoverNote = failedNotes.joinToString(" | "),
            estimatedTokens = estimatedInputTokens,
            patches = emptyList(),
            rateLimitedProviderIds = rateLimitedMap
        )
    }

    suspend fun testProviderConnection(profile: AiProviderProfile): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val t0 = System.currentTimeMillis()
            val reply = when (profile.type) {
                AiProviderType.GEMINI -> callGemini(profile, "Reply briefly.", emptyList(), "Reply with only: OK")
                AiProviderType.ANTHROPIC -> callAnthropic(profile, "Reply briefly.", emptyList(), "Reply with only: OK")
                else -> callOpenAiCompatible(profile, "Reply briefly.", emptyList(), "Reply with only: OK")
            }
            val ms = System.currentTimeMillis() - t0
            "Connected (${ms}ms): ${reply.trim().take(48)}"
        }
    }

    private fun callGemini(
        profile: AiProviderProfile,
        systemPrompt: String,
        history: List<AgentChatMessage>,
        userPrompt: String
    ): String {
        val base = profile.baseUrl.trimEnd('/')
        val url = "$base/models/${profile.model}:generateContent?key=${profile.apiKey.trim()}"

        val contents = JSONArray()
        for (msg in history) {
            if (msg.role == ChatRole.SYSTEM) continue
            val role = if (msg.role == ChatRole.USER) "user" else "model"
            contents.put(
                JSONObject().apply {
                    put("role", role)
                    put("parts", JSONArray().put(JSONObject().put("text", msg.content)))
                }
            )
        }
        contents.put(
            JSONObject().apply {
                put("role", "user")
                put("parts", JSONArray().put(JSONObject().put("text", userPrompt)))
            }
        )

        val payload = JSONObject().apply {
            put(
                "systemInstruction",
                JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemPrompt)))
            )
            put("contents", contents)
            put(
                "generationConfig",
                JSONObject().apply {
                    put("temperature", 0.35)
                    put("maxOutputTokens", 2048)
                }
            )
        }

        val req = Request.Builder()
            .url(url)
            .post(payload.toString().toRequestBody(jsonMedia))
            .build()

        http.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                val detail = parseErrorMessage(body)
                error("HTTP ${resp.code}${if (detail.isNotBlank()) ": $detail" else ""}")
            }
            val root = JSONObject(body)
            val candidates = root.optJSONArray("candidates") ?: error("Empty Gemini response")
            val parts = candidates.optJSONObject(0)?.optJSONObject("content")?.optJSONArray("parts")
            val sb = StringBuilder()
            if (parts != null) {
                for (i in 0 until parts.length()) {
                    sb.append(parts.optJSONObject(i)?.optString("text").orEmpty())
                }
            }
            return sb.toString().ifBlank { error("No text returned by Gemini") }
        }
    }

    private fun callOpenAiCompatible(
        profile: AiProviderProfile,
        systemPrompt: String,
        history: List<AgentChatMessage>,
        userPrompt: String
    ): String {
        val base = profile.baseUrl.trimEnd('/')
        val url = if (base.endsWith("/chat/completions")) base else "$base/chat/completions"

        val messages = JSONArray().apply {
            put(JSONObject().put("role", "system").put("content", systemPrompt))
            for (msg in history) {
                if (msg.role == ChatRole.SYSTEM) continue
                put(
                    JSONObject()
                        .put("role", if (msg.role == ChatRole.USER) "user" else "assistant")
                        .put("content", msg.content)
                )
            }
            put(JSONObject().put("role", "user").put("content", userPrompt))
        }

        val payload = JSONObject().apply {
            put("model", profile.model.ifBlank { "auto" })
            put("messages", messages)
            put("temperature", 0.35)
            put("max_tokens", 2048)
        }

        val reqBuilder = Request.Builder()
            .url(url)
            .header("Content-Type", "application/json")
            .post(payload.toString().toRequestBody(jsonMedia))

        if (profile.apiKey.isNotBlank()) {
            reqBuilder.header("Authorization", "Bearer ${profile.apiKey.trim()}")
        }
        if (profile.type == AiProviderType.OPENROUTER) {
            reqBuilder.header("HTTP-Referer", "https://antigem.local")
            reqBuilder.header("X-Title", "AntiGem Mobile IDE")
        }

        http.newCall(reqBuilder.build()).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                val detail = parseErrorMessage(body)
                error("HTTP ${resp.code}${if (detail.isNotBlank()) ": $detail" else ""}")
            }
            val root = JSONObject(body)
            val choices = root.optJSONArray("choices") ?: error("Empty choices array")
            val content = choices.optJSONObject(0)?.optJSONObject("message")?.optString("content").orEmpty()
            return content.ifBlank { error("Empty completion text") }
        }
    }

    private fun callAnthropic(
        profile: AiProviderProfile,
        systemPrompt: String,
        history: List<AgentChatMessage>,
        userPrompt: String
    ): String {
        val base = profile.baseUrl.trimEnd('/')
        val url = if (base.endsWith("/messages")) base else "$base/messages"

        val messages = JSONArray()
        for (msg in history) {
            if (msg.role == ChatRole.SYSTEM) continue
            messages.put(
                JSONObject()
                    .put("role", if (msg.role == ChatRole.USER) "user" else "assistant")
                    .put("content", msg.content)
            )
        }
        messages.put(JSONObject().put("role", "user").put("content", userPrompt))

        val payload = JSONObject().apply {
            put("model", profile.model)
            put("max_tokens", 2048)
            put("system", systemPrompt)
            put("messages", messages)
        }

        val req = Request.Builder()
            .url(url)
            .header("x-api-key", profile.apiKey.trim())
            .header("anthropic-version", "2023-06-01")
            .header("Content-Type", "application/json")
            .post(payload.toString().toRequestBody(jsonMedia))
            .build()

        http.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                val detail = parseErrorMessage(body)
                error("HTTP ${resp.code}${if (detail.isNotBlank()) ": $detail" else ""}")
            }
            val root = JSONObject(body)
            val contentArr = root.optJSONArray("content") ?: error("Empty Anthropic content")
            val sb = StringBuilder()
            for (i in 0 until contentArr.length()) {
                val part = contentArr.optJSONObject(i)
                if (part?.optString("type") == "text") {
                    sb.append(part.optString("text"))
                }
            }
            return sb.toString().ifBlank { error("Empty Anthropic text") }
        }
    }

    private fun buildSystemPrompt(
        workspaceName: String,
        projectTree: String,
        activeFilePath: String?,
        activeFileContent: String?,
        tokenSaverEnabled: Boolean
    ): String {
        val maxFileChars = if (tokenSaverEnabled) 3200 else 9000
        val compactTree = if (tokenSaverEnabled) projectTree.lines().take(25).joinToString("\n") else projectTree
        return buildString {
            appendLine("You are AntiGem, an expert mobile coding agent embedded in an Android IDE.")
            appendLine("Keep explanations concise and practical. Reply in the user's language (English or Bengali).")
            appendLine("Whenever you create or modify a workspace file, format the complete file inside a fenced block with the file path right after a colon, like:")
            appendLine("```html:index.html")
            appendLine("<!-- full updated file content -->")
            appendLine("```")
            appendLine("Workspace: $workspaceName")
            appendLine("Project tree:")
            appendLine(compactTree)
            if (!activeFilePath.isNullOrBlank()) {
                val snippet = activeFileContent.orEmpty().take(maxFileChars)
                appendLine("\nCurrently open file: $activeFilePath")
                appendLine("```")
                appendLine(snippet)
                appendLine("```")
            }
        }
    }

    private fun trimHistory(history: List<AgentChatMessage>, tokenSaverEnabled: Boolean): List<AgentChatMessage> {
        val maxMsgs = if (tokenSaverEnabled) 4 else 12
        val maxChars = if (tokenSaverEnabled) 700 else 2500
        return history
            .filter { it.role != ChatRole.SYSTEM }
            .takeLast(maxMsgs)
            .map { msg ->
                if (msg.content.length > maxChars) {
                    msg.copy(content = msg.content.take(maxChars) + "\n...[trimmed by Token Saver]")
                } else msg
            }
    }

    private fun parseErrorMessage(body: String): String {
        return runCatching {
            val obj = JSONObject(body)
            val errObj = obj.optJSONObject("error")
            errObj?.optString("message")?.takeIf { it.isNotBlank() }
                ?: obj.optString("message").takeIf { it.isNotBlank() }
                ?: body.take(100)
        }.getOrDefault(body.take(100))
    }

    private fun buildOfflineSmartReply(
        prompt: String,
        activeFilePath: String?,
        activeFileContent: String?
    ): String {
        val lower = prompt.lowercase()
        return when {
            lower.contains("calculator") || lower.contains("ক্যালকুলেটর") -> """
                Here is a ready-to-run dark Calculator app you can apply in 1 tap:

                ```html:index.html
                <!DOCTYPE html>
                <html lang="en">
                <head>
                  <meta charset="UTF-8" />
                  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
                  <title>AntiGem Calculator</title>
                  <style>
                    body { margin:0; min-height:100vh; display:flex; align-items:center; justify-content:center; background:#0a0d12; font-family:monospace; }
                    .calc { width:310px; background:#11161f; border:1px solid #1e293b; border-radius:18px; padding:16px; }
                    #disp { width:100%; background:#070a0f; color:#34d399; border:1px solid #1e293b; border-radius:12px; padding:16px; font-size:28px; text-align:right; box-sizing:border-box; margin-bottom:12px; }
                    .grid { display:grid; grid-template-columns:repeat(4,1fr); gap:8px; }
                    button { height:56px; border:none; border-radius:12px; font-size:18px; font-weight:700; background:#1a2232; color:#e6edf3; cursor:pointer; }
                    .op { background:#1e293b; color:#38bdf8; }
                    .eq { background:#10b981; color:#05130d; grid-column:span 2; }
                  </style>
                </head>
                <body>
                  <div class="calc">
                    <input id="disp" value="0" readonly />
                    <div class="grid">
                      <button class="op" onclick="clr()">C</button><button class="op" onclick="del()">⌫</button><button class="op" onclick="put('/')">÷</button><button class="op" onclick="put('*')">×</button>
                      <button onclick="put('7')">7</button><button onclick="put('8')">8</button><button onclick="put('9')">9</button><button class="op" onclick="put('-')">−</button>
                      <button onclick="put('4')">4</button><button onclick="put('5')">5</button><button onclick="put('6')">6</button><button class="op" onclick="put('+')">+</button>
                      <button onclick="put('1')">1</button><button onclick="put('2')">2</button><button onclick="put('3')">3</button><button onclick="put('.')">.</button>
                      <button onclick="put('0')">0</button><button class="eq" onclick="evalExpr()">=</button>
                    </div>
                  </div>
                  <script>
                    const d = document.getElementById('disp');
                    function put(v){ d.value = (d.value === '0' && v !== '.') ? v : d.value + v; }
                    function clr(){ d.value = '0'; }
                    function del(){ d.value = d.value.length > 1 ? d.value.slice(0,-1) : '0'; }
                    function evalExpr(){ try { d.value = String(Function('"use strict";return (' + d.value + ')')()); } catch { d.value = 'Error'; } }
                  </script>
                </body>
                </html>
                ```
            """.trimIndent()

            lower.contains("explain") || lower.contains("বুঝিয়ে") -> {
                val lines = activeFileContent.orEmpty().lines().size
                val chars = activeFileContent.orEmpty().length
                """
                **Local Analysis of `${activeFilePath ?: "workspace"}`**
                • Size: $lines lines ($chars characters)
                • Connect a live AI model in **Hub → AI Router** (Gemini, OpenRouter Free, DeepSeek, Groq, or Local 9Router) for full deep code reasoning & multi-file refactoring with automatic rate-limit failover!
                """.trimIndent()
            }

            else -> """
                **Offline Helper Active** — Connect 1 or more AI providers in **Hub → AI Router** (Gemini, OpenRouter, DeepSeek, Groq, OpenAI, Claude, or Local 9Router `http://127.0.0.1:20128/v1`).

                Why add 2+ providers?
                • When Provider #1 hits a 429 rate limit, AntiGem automatically switches to Provider #2 with zero interruption.
                • **RTK Token Saver** compresses chat history & file context so free quotas last 2–3× longer.

                Tip: Ask me *"build a calculator"* right now to test 1-tap offline code patch application!
            """.trimIndent()
        }
    }

    companion object {
        fun estimateTokens(text: String): Int = (text.length / 4).coerceAtLeast(1)

        /**
         * Extracts fenced code blocks tagged with a file path such as:
         * ```html:index.html
         * or first-line comment `// FILE: app.js` / `<!-- FILE: index.html -->`
         */
        fun extractFilePatches(markdown: String): List<FilePatchProposal> {
            val regex = Regex("```([a-zA-Z0-9_+#.-]*)(?::([^\\n`]+))?\\s*\\n([\\s\\S]*?)```")
            val result = mutableListOf<FilePatchProposal>()
            for (match in regex.findAll(markdown)) {
                val lang = match.groupValues[1].trim().ifBlank { "txt" }
                var path = match.groupValues[2].trim()
                var body = match.groupValues[3].trimEnd()

                if (path.isBlank()) {
                    val firstLine = body.lineSequence().firstOrNull().orEmpty().trim()
                    val commentPath = Regex("""^(?://|#|<!--)\s*FILE:\s*([^\s>]+)""").find(firstLine)?.groupValues?.getOrNull(1)
                    if (!commentPath.isNullOrBlank()) {
                        path = commentPath.trim()
                        body = body.lines().drop(1).joinToString("\n").trimStart('\n')
                    }
                }
                if (path.isNotBlank() && body.isNotBlank()) {
                    result.add(
                        FilePatchProposal(
                            filePath = path.removePrefix("./").removePrefix("/"),
                            language = lang,
                            content = body
                        )
                    )
                }
            }
            return result
        }
    }
}
