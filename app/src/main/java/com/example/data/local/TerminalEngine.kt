package com.example.data.local

import android.os.Build
import com.example.data.model.TerminalLineKind
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

data class TerminalExecResult(
    val lines: List<Pair<String, TerminalLineKind>>,
    val clearScreen: Boolean = false,
    val requestPreview: Boolean = false,
    val filesChanged: Boolean = false,
    val cloneTarget: String? = null,
    val gitCommitMessage: String? = null
)

class TerminalEngine(
    private val workspaceManager: WorkspaceManager,
    private val dao: AntiGemDao
) {
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    suspend fun execute(
        rawCommand: String,
        workspaceId: String,
        workspaceName: String
    ): TerminalExecResult = withContext(Dispatchers.IO) {
        val cmdLine = rawCommand.trim()
        if (cmdLine.isEmpty()) return@withContext TerminalExecResult(emptyList())

        val tokens = tokenize(cmdLine)
        val cmd = tokens.firstOrNull()?.lowercase().orEmpty()
        val args = tokens.drop(1)

        when (cmd) {
            "help", "?" -> TerminalExecResult(
                listOf(
                    "AntiGem Workspace Shell Commands:" to TerminalLineKind.SYSTEM,
                    "  ls [-la]               List project files" to TerminalLineKind.OUTPUT,
                    "  tree                   Show directory tree" to TerminalLineKind.OUTPUT,
                    "  pwd                    Print workspace path" to TerminalLineKind.OUTPUT,
                    "  cat <file>             Print file contents" to TerminalLineKind.OUTPUT,
                    "  touch <file>           Create empty file" to TerminalLineKind.OUTPUT,
                    "  mkdir <dir>            Create directory" to TerminalLineKind.OUTPUT,
                    "  rm <path>              Delete file or folder" to TerminalLineKind.OUTPUT,
                    "  mv <old> <new>         Rename/move file" to TerminalLineKind.OUTPUT,
                    "  echo <text> > <file>   Write text to file" to TerminalLineKind.OUTPUT,
                    "  grep <query>           Search text across project" to TerminalLineKind.OUTPUT,
                    "  find <name>            Find files by name" to TerminalLineKind.OUTPUT,
                    "  git status|log|diff    Local snapshot version control" to TerminalLineKind.OUTPUT,
                    "  git commit -m \"msg\"    Save a new project snapshot" to TerminalLineKind.OUTPUT,
                    "  clone <owner/repo>     Clone public GitHub repo" to TerminalLineKind.OUTPUT,
                    "  curl <url>             Fetch HTTP GET response" to TerminalLineKind.OUTPUT,
                    "  run                    Launch HTML live preview" to TerminalLineKind.OUTPUT,
                    "  sysinfo | uname | date Device & environment info" to TerminalLineKind.OUTPUT,
                    "  clear                  Clear terminal buffer" to TerminalLineKind.OUTPUT
                )
            )
            "clear", "cls" -> TerminalExecResult(emptyList(), clearScreen = true)
            "pwd" -> TerminalExecResult(
                listOf("/workspaces/$workspaceName ($workspaceId)" to TerminalLineKind.OUTPUT)
            )
            "ls", "dir" -> {
                val detailed = args.any { it.contains("l") }
                val nodes = workspaceManager.listFiles(workspaceId)
                if (nodes.isEmpty()) {
                    TerminalExecResult(listOf("(empty directory)" to TerminalLineKind.SYSTEM))
                } else {
                    val out = nodes.map { node ->
                        val suffix = if (node.isDirectory) "/" else ""
                        val text = if (detailed) {
                            val kind = if (node.isDirectory) "drwxr-xr-x" else "-rw-r--r--"
                            val size = if (node.isDirectory) "DIR".padStart(7) else "${node.sizeBytes}B".padStart(7)
                            "$kind  $size  ${node.relativePath}$suffix"
                        } else {
                            "${node.relativePath}$suffix"
                        }
                        text to TerminalLineKind.OUTPUT
                    }
                    TerminalExecResult(out)
                }
            }
            "tree" -> {
                val ascii = workspaceManager.buildTreeAscii(workspaceId)
                TerminalExecResult(ascii.lines().map { it to TerminalLineKind.OUTPUT })
            }
            "cat" -> {
                val target = args.firstOrNull()
                    ?: return@withContext TerminalExecResult(listOf("usage: cat <relative-path>" to TerminalLineKind.ERROR))
                val content = workspaceManager.readFile(workspaceId, target)
                if (content.isEmpty() && workspaceManager.listFiles(workspaceId).none { it.relativePath == target }) {
                    TerminalExecResult(listOf("cat: $target: No such file" to TerminalLineKind.ERROR))
                } else {
                    val lines = content.lines().take(200).mapIndexed { i, line ->
                        "${(i + 1).toString().padStart(3)} | $line" to TerminalLineKind.OUTPUT
                    }
                    TerminalExecResult(lines)
                }
            }
            "touch" -> {
                val target = args.firstOrNull()
                    ?: return@withContext TerminalExecResult(listOf("usage: touch <path>" to TerminalLineKind.ERROR))
                val existing = workspaceManager.readFile(workspaceId, target)
                val ok = workspaceManager.writeFile(workspaceId, target, existing)
                if (ok) TerminalExecResult(listOf("created/updated $target" to TerminalLineKind.SUCCESS), filesChanged = true)
                else TerminalExecResult(listOf("touch: invalid path '$target'" to TerminalLineKind.ERROR))
            }
            "mkdir" -> {
                val target = args.firstOrNull()
                    ?: return@withContext TerminalExecResult(listOf("usage: mkdir <dir>" to TerminalLineKind.ERROR))
                val ok = workspaceManager.createFolder(workspaceId, target)
                if (ok) TerminalExecResult(listOf("created directory $target/" to TerminalLineKind.SUCCESS), filesChanged = true)
                else TerminalExecResult(listOf("mkdir: failed for '$target'" to TerminalLineKind.ERROR))
            }
            "rm" -> {
                val target = args.lastOrNull { !it.startsWith("-") }
                    ?: return@withContext TerminalExecResult(listOf("usage: rm <path>" to TerminalLineKind.ERROR))
                val ok = workspaceManager.deletePath(workspaceId, target)
                if (ok) TerminalExecResult(listOf("removed $target" to TerminalLineKind.SUCCESS), filesChanged = true)
                else TerminalExecResult(listOf("rm: cannot remove '$target'" to TerminalLineKind.ERROR))
            }
            "mv" -> {
                if (args.size < 2) return@withContext TerminalExecResult(listOf("usage: mv <old> <new>" to TerminalLineKind.ERROR))
                val ok = workspaceManager.renamePath(workspaceId, args[0], args[1])
                if (ok) TerminalExecResult(listOf("renamed ${args[0]} -> ${args[1]}" to TerminalLineKind.SUCCESS), filesChanged = true)
                else TerminalExecResult(listOf("mv: failed to rename ${args[0]}" to TerminalLineKind.ERROR))
            }
            "echo" -> {
                val redirIdx = cmdLine.indexOf(">")
                if (redirIdx > 0) {
                    val textPart = cmdLine.substring(4, redirIdx).trim().trim('"', '\'')
                    val target = cmdLine.substring(redirIdx + 1).trim().trimStart('>').trim()
                    if (target.isBlank()) {
                        TerminalExecResult(listOf("echo: missing target file" to TerminalLineKind.ERROR))
                    } else {
                        val append = cmdLine.contains(">>")
                        val finalText = if (append) {
                            val prev = workspaceManager.readFile(workspaceId, target)
                            if (prev.isEmpty()) textPart else "$prev\n$textPart"
                        } else textPart
                        val ok = workspaceManager.writeFile(workspaceId, target, finalText)
                        if (ok) TerminalExecResult(listOf("wrote ${finalText.length} chars to $target" to TerminalLineKind.SUCCESS), filesChanged = true)
                        else TerminalExecResult(listOf("echo: cannot write to '$target'" to TerminalLineKind.ERROR))
                    }
                } else {
                    TerminalExecResult(listOf(args.joinToString(" ") to TerminalLineKind.OUTPUT))
                }
            }
            "grep" -> {
                val query = args.joinToString(" ")
                if (query.isBlank()) return@withContext TerminalExecResult(listOf("usage: grep <pattern>" to TerminalLineKind.ERROR))
                val hits = workspaceManager.searchInWorkspace(workspaceId, query)
                if (hits.isEmpty()) {
                    TerminalExecResult(listOf("No matches for '$query'" to TerminalLineKind.SYSTEM))
                } else {
                    TerminalExecResult(hits.map { (p, snippet) -> "$p  $snippet" to TerminalLineKind.OUTPUT })
                }
            }
            "find" -> {
                val pattern = args.firstOrNull().orEmpty()
                val hits = workspaceManager.listFiles(workspaceId)
                    .filter { pattern.isBlank() || it.relativePath.contains(pattern, ignoreCase = true) }
                if (hits.isEmpty()) TerminalExecResult(listOf("No matching paths" to TerminalLineKind.SYSTEM))
                else TerminalExecResult(hits.map { it.relativePath to TerminalLineKind.OUTPUT })
            }
            "git" -> handleGitCommand(args, workspaceId)
            "clone" -> {
                val repo = args.firstOrNull()
                    ?: return@withContext TerminalExecResult(listOf("usage: clone <owner/repo or github-url>" to TerminalLineKind.ERROR))
                TerminalExecResult(
                    lines = listOf("Cloning GitHub repository '$repo'..." to TerminalLineKind.SYSTEM),
                    cloneTarget = repo
                )
            }
            "run", "preview", "serve" -> TerminalExecResult(
                lines = listOf("Bundling workspace & launching Live Preview..." to TerminalLineKind.SUCCESS),
                requestPreview = true
            )
            "curl", "fetch" -> {
                val url = args.firstOrNull()
                    ?: return@withContext TerminalExecResult(listOf("usage: curl https://..." to TerminalLineKind.ERROR))
                if (!url.startsWith("http://") && !url.startsWith("https://")) {
                    return@withContext TerminalExecResult(listOf("curl: URL must start with http:// or https://" to TerminalLineKind.ERROR))
                }
                runCatching {
                    val req = Request.Builder().url(url).header("User-Agent", "AntiGem-Mobile-IDE/1.0").build()
                    httpClient.newCall(req).execute().use { resp ->
                        val body = resp.body?.string().orEmpty().take(1500)
                        val lines = mutableListOf<Pair<String, TerminalLineKind>>()
                        lines.add("HTTP ${resp.code} ${resp.message}" to if (resp.isSuccessful) TerminalLineKind.SUCCESS else TerminalLineKind.ERROR)
                        body.lines().take(40).forEach { lines.add(it to TerminalLineKind.OUTPUT) }
                        TerminalExecResult(lines)
                    }
                }.getOrElse { err ->
                    TerminalExecResult(listOf("curl error: ${err.message}" to TerminalLineKind.ERROR))
                }
            }
            "sysinfo", "uname" -> {
                val rt = Runtime.getRuntime()
                val usedMb = (rt.totalMemory() - rt.freeMemory()) / (1024 * 1024)
                val maxMb = rt.maxMemory() / (1024 * 1024)
                TerminalExecResult(
                    listOf(
                        "AntiGem Mobile IDE Shell (Android ${Build.VERSION.RELEASE} / API ${Build.VERSION.SDK_INT})" to TerminalLineKind.SYSTEM,
                        "Device: ${Build.MANUFACTURER} ${Build.MODEL} (${Build.SUPPORTED_ABIS.firstOrNull() ?: "arm64"})" to TerminalLineKind.OUTPUT,
                        "JVM Heap: ${usedMb}MB / ${maxMb}MB" to TerminalLineKind.OUTPUT,
                        "Workspace: $workspaceName" to TerminalLineKind.OUTPUT
                    )
                )
            }
            "date" -> {
                val now = SimpleDateFormat("yyyy-MM-dd HH:mm:ss z", Locale.US).format(Date())
                TerminalExecResult(listOf(now to TerminalLineKind.OUTPUT))
            }
            "whoami" -> TerminalExecResult(listOf("antigem-dev" to TerminalLineKind.OUTPUT))
            else -> TerminalExecResult(
                listOf("sh: $cmd: command not found (type 'help' for built-in commands)" to TerminalLineKind.ERROR)
            )
        }
    }

    private suspend fun handleGitCommand(args: List<String>, workspaceId: String): TerminalExecResult {
        val sub = args.firstOrNull()?.lowercase().orEmpty()
        return when (sub) {
            "status" -> {
                val current = workspaceManager.readAllTextFiles(workspaceId)
                val latest = dao.getLatestSnapshot(workspaceId)
                val snapMap = if (latest != null) {
                    dao.getSnapshotFiles(latest.id).associate { it.relativePath to it.content }
                } else emptyMap()
                val changes = workspaceManager.computeGitStatus(current, snapMap)
                if (changes.isEmpty()) {
                    TerminalExecResult(listOf("On branch main — working tree clean" to TerminalLineKind.SUCCESS))
                } else {
                    val lines = mutableListOf("On branch main (${changes.size} changes):" to TerminalLineKind.SYSTEM)
                    changes.forEach { ch ->
                        val kind = when (ch.status) {
                            "A" -> TerminalLineKind.SUCCESS
                            "D" -> TerminalLineKind.ERROR
                            else -> TerminalLineKind.OUTPUT
                        }
                        lines.add("  [${ch.status}] ${ch.relativePath}" to kind)
                    }
                    TerminalExecResult(lines)
                }
            }
            "log" -> {
                val latest = dao.getLatestSnapshot(workspaceId)
                if (latest == null) {
                    TerminalExecResult(listOf("No commits yet. Run: git commit -m \"Initial commit\"" to TerminalLineKind.SYSTEM))
                } else {
                    val fmt = SimpleDateFormat("MMM dd HH:mm", Locale.US)
                    TerminalExecResult(
                        listOf(
                            "HEAD -> ${latest.branch} (${latest.hash}) ${fmt.format(Date(latest.timestampMs))}" to TerminalLineKind.SUCCESS,
                            "    ${latest.message} (${latest.filesChanged} files)" to TerminalLineKind.OUTPUT
                        )
                    )
                }
            }
            "diff" -> {
                val current = workspaceManager.readAllTextFiles(workspaceId)
                val latest = dao.getLatestSnapshot(workspaceId)
                val snapMap = if (latest != null) {
                    dao.getSnapshotFiles(latest.id).associate { it.relativePath to it.content }
                } else emptyMap()
                val changes = workspaceManager.computeGitStatus(current, snapMap)
                if (changes.isEmpty()) {
                    return TerminalExecResult(listOf("No diff — working tree matches latest snapshot" to TerminalLineKind.SYSTEM))
                }
                val out = mutableListOf<Pair<String, TerminalLineKind>>()
                changes.take(4).forEach { ch ->
                    out.add("--- a/${ch.relativePath}" to TerminalLineKind.SYSTEM)
                    out.add("+++ b/${ch.relativePath}" to TerminalLineKind.SYSTEM)
                    val diffLines = workspaceManager.computeSimpleDiff(
                        snapMap[ch.relativePath].orEmpty(),
                        current[ch.relativePath].orEmpty()
                    ).filter { it.prefix != ' ' }.take(25)
                    diffLines.forEach { d ->
                        val kind = if (d.prefix == '+') TerminalLineKind.SUCCESS else TerminalLineKind.ERROR
                        out.add("${d.prefix} ${d.text}" to kind)
                    }
                }
                TerminalExecResult(out)
            }
            "commit" -> {
                val mIdx = args.indexOf("-m")
                val msg = if (mIdx >= 0 && mIdx + 1 < args.size) {
                    args.drop(mIdx + 1).joinToString(" ").trim('"', '\'')
                } else {
                    "Workspace snapshot"
                }
                TerminalExecResult(
                    lines = listOf("Committing snapshot: \"$msg\"..." to TerminalLineKind.SYSTEM),
                    gitCommitMessage = msg
                )
            }
            else -> TerminalExecResult(
                listOf("usage: git <status | log | diff | commit -m \"message\">" to TerminalLineKind.ERROR)
            )
        }
    }

    private fun tokenize(input: String): List<String> {
        val result = mutableListOf<String>()
        val sb = StringBuilder()
        var quote: Char? = null
        for (ch in input) {
            when {
                quote != null -> {
                    if (ch == quote) quote = null else sb.append(ch)
                }
                ch == '"' || ch == '\'' -> quote = ch
                ch.isWhitespace() -> {
                    if (sb.isNotEmpty()) {
                        result.add(sb.toString())
                        sb.clear()
                    }
                }
                else -> sb.append(ch)
            }
        }
        if (sb.isNotEmpty()) result.add(sb.toString())
        return result
    }
}
