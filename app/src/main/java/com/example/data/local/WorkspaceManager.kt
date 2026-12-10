package com.example.data.local

import android.content.Context
import com.example.data.model.GitDiffLine
import com.example.data.model.GitFileStatus
import com.example.data.model.ProjectFileNode
import com.example.data.model.ProjectTemplate
import com.example.data.model.WorkspaceProject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class WorkspaceManager(private val context: Context) {

    private val rootDir: File
        get() = File(context.filesDir, "antigem_workspaces").apply { if (!exists()) mkdirs() }

    private val metaFileName = ".antigem_project.json"

    suspend fun ensureDefaultWorkspace(): WorkspaceProject = withContext(Dispatchers.IO) {
        val existing = listWorkspaces()
        if (existing.isNotEmpty()) return@withContext existing.first()
        createWorkspace(
            name = "AntiGem Starter",
            template = ProjectTemplate.WEB_STARTER,
            description = "Interactive dark web app with live preview & AI patch support"
        )
    }

    suspend fun listWorkspaces(): List<WorkspaceProject> = withContext(Dispatchers.IO) {
        val dirs = rootDir.listFiles()?.filter { it.isDirectory } ?: return@withContext emptyList()
        dirs.mapNotNull { dir -> readWorkspaceMeta(dir) }
            .sortedByDescending { it.updatedAtMs }
    }

    suspend fun createWorkspace(
        name: String,
        template: ProjectTemplate,
        description: String = template.subtitle,
        repoUrl: String = "",
        customFiles: Map<String, String>? = null
    ): WorkspaceProject = withContext(Dispatchers.IO) {
        val safeName = name.trim().ifBlank { "Untitled Project" }
        val id = "ws_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
        val dir = File(rootDir, id).apply { mkdirs() }
        val now = System.currentTimeMillis()

        val filesToWrite = customFiles ?: templateFilesFor(template, safeName)
        filesToWrite.forEach { (relPath, content) ->
            val target = resolveSafeFile(dir, relPath) ?: return@forEach
            target.parentFile?.mkdirs()
            target.writeText(content)
        }

        val project = WorkspaceProject(
            id = id,
            name = safeName,
            description = description.ifBlank { template.subtitle },
            template = template.id,
            createdAtMs = now,
            updatedAtMs = now,
            gitBranch = "main",
            repoUrl = repoUrl,
            fileCount = countFiles(dir)
        )
        writeWorkspaceMeta(dir, project)
        project
    }

    suspend fun deleteWorkspace(workspaceId: String) = withContext(Dispatchers.IO) {
        val dir = File(rootDir, workspaceId)
        if (dir.exists() && dir.parentFile?.canonicalPath == rootDir.canonicalPath) {
            dir.deleteRecursively()
        }
    }

    fun getWorkspaceDir(workspaceId: String): File = File(rootDir, workspaceId)

    suspend fun listFiles(workspaceId: String): List<ProjectFileNode> = withContext(Dispatchers.IO) {
        val dir = getWorkspaceDir(workspaceId)
        if (!dir.exists()) return@withContext emptyList()
        val result = mutableListOf<ProjectFileNode>()
        fun walk(current: File, relPrefix: String, depth: Int) {
            val children = current.listFiles()
                ?.filter { it.name != metaFileName && !it.name.startsWith(".git") }
                ?.sortedWith(compareByDescending<File> { it.isDirectory }.thenBy { it.name.lowercase() })
                ?: return
            for (child in children) {
                val rel = if (relPrefix.isEmpty()) child.name else "$relPrefix/${child.name}"
                result.add(
                    ProjectFileNode(
                        relativePath = rel,
                        name = child.name,
                        parentPath = relPrefix,
                        isDirectory = child.isDirectory,
                        sizeBytes = if (child.isDirectory) 0L else child.length(),
                        lastModifiedMs = child.lastModified(),
                        depth = depth
                    )
                )
                if (child.isDirectory) {
                    walk(child, rel, depth + 1)
                }
            }
        }
        walk(dir, "", 0)
        result
    }

    suspend fun readFile(workspaceId: String, relativePath: String): String = withContext(Dispatchers.IO) {
        val dir = getWorkspaceDir(workspaceId)
        val file = resolveSafeFile(dir, relativePath) ?: return@withContext ""
        if (!file.exists() || file.isDirectory) return@withContext ""
        runCatching { file.readText() }.getOrDefault("")
    }

    suspend fun writeFile(workspaceId: String, relativePath: String, content: String): Boolean = withContext(Dispatchers.IO) {
        val dir = getWorkspaceDir(workspaceId)
        val file = resolveSafeFile(dir, relativePath) ?: return@withContext false
        runCatching {
            file.parentFile?.mkdirs()
            file.writeText(content)
            touchWorkspaceUpdated(dir)
            true
        }.getOrDefault(false)
    }

    suspend fun createFolder(workspaceId: String, relativePath: String): Boolean = withContext(Dispatchers.IO) {
        val dir = getWorkspaceDir(workspaceId)
        val folder = resolveSafeFile(dir, relativePath) ?: return@withContext false
        runCatching {
            folder.mkdirs()
            touchWorkspaceUpdated(dir)
            true
        }.getOrDefault(false)
    }

    suspend fun deletePath(workspaceId: String, relativePath: String): Boolean = withContext(Dispatchers.IO) {
        val dir = getWorkspaceDir(workspaceId)
        val target = resolveSafeFile(dir, relativePath) ?: return@withContext false
        if (target.canonicalPath == dir.canonicalPath) return@withContext false
        runCatching {
            val ok = target.deleteRecursively()
            touchWorkspaceUpdated(dir)
            ok
        }.getOrDefault(false)
    }

    suspend fun renamePath(workspaceId: String, oldRelPath: String, newRelPath: String): Boolean = withContext(Dispatchers.IO) {
        val dir = getWorkspaceDir(workspaceId)
        val oldFile = resolveSafeFile(dir, oldRelPath) ?: return@withContext false
        val newFile = resolveSafeFile(dir, newRelPath) ?: return@withContext false
        if (!oldFile.exists()) return@withContext false
        runCatching {
            newFile.parentFile?.mkdirs()
            val ok = oldFile.renameTo(newFile)
            touchWorkspaceUpdated(dir)
            ok
        }.getOrDefault(false)
    }

    suspend fun readAllTextFiles(workspaceId: String, maxFiles: Int = 80): Map<String, String> = withContext(Dispatchers.IO) {
        val nodes = listFiles(workspaceId).filter { !it.isDirectory }.take(maxFiles)
        val map = LinkedHashMap<String, String>()
        for (node in nodes) {
            if (node.sizeBytes <= 512_000L) {
                map[node.relativePath] = readFile(workspaceId, node.relativePath)
            }
        }
        map
    }

    suspend fun searchInWorkspace(workspaceId: String, query: String): List<Pair<String, String>> = withContext(Dispatchers.IO) {
        val q = query.trim()
        if (q.isBlank()) return@withContext emptyList()
        val matches = mutableListOf<Pair<String, String>>()
        val files = readAllTextFiles(workspaceId)
        for ((path, content) in files) {
            content.lineSequence().forEachIndexed { idx, line ->
                if (line.contains(q, ignoreCase = true) && matches.size < 80) {
                    matches.add(path to "L${idx + 1}: ${line.trim().take(120)}")
                }
            }
        }
        matches
    }

    suspend fun buildTreeAscii(workspaceId: String): String = withContext(Dispatchers.IO) {
        val nodes = listFiles(workspaceId)
        if (nodes.isEmpty()) return@withContext "(empty workspace)"
        buildString {
            appendLine(".")
            for (node in nodes) {
                val indent = "  ".repeat(node.depth)
                val suffix = if (node.isDirectory) "/" else ""
                appendLine("$indent├── ${node.name}$suffix")
            }
        }.trimEnd()
    }

    suspend fun buildBundleHtmlForPreview(workspaceId: String): String = withContext(Dispatchers.IO) {
        val files = readAllTextFiles(workspaceId)
        val entryKey = when {
            files.containsKey("index.html") -> "index.html"
            else -> files.keys.firstOrNull { it.endsWith(".html", ignoreCase = true) }
        }
        if (entryKey == null) {
            return@withContext """
                <!DOCTYPE html>
                <html><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
                <style>body{margin:0;padding:24px;background:#0a0d12;color:#cbd5e1;font-family:system-ui,sans-serif;}
                .card{background:#11161f;border:1px solid #1e293b;border-radius:14px;padding:18px;}
                h3{color:#34d399;margin:0 0 8px;}code{background:#1e293b;padding:2px 6px;border-radius:5px;color:#38bdf8;}</style>
                </head><body><div class="card"><h3>No HTML Entry File Found</h3>
                <p>Create an <code>index.html</code> file in this workspace or ask the AI Agent to generate one for instant live preview.</p></div></body></html>
            """.trimIndent()
        }

        var html = files[entryKey].orEmpty()

        // Inline local relative CSS stylesheets so multi-file projects render seamlessly in WebView
        val cssLinkRegex = Regex("""<link\s+[^>]*href=["']([^"']+\.css)["'][^>]*>""", RegexOption.IGNORE_CASE)
        html = cssLinkRegex.replace(html) { match ->
            val href = match.groupValues[1].removePrefix("./").removePrefix("/")
            val cssContent = files[href] ?: files.entries.firstOrNull { it.key.endsWith("/$href") }?.value
            if (cssContent != null) "<style>\n$cssContent\n</style>" else match.value
        }

        // Inline local relative JS scripts
        val jsTagRegex = Regex("""<script\s+[^>]*src=["']([^"']+\.js)["'][^>]*>\s*</script>""", RegexOption.IGNORE_CASE)
        html = jsTagRegex.replace(html) { match ->
            val src = match.groupValues[1].removePrefix("./").removePrefix("/")
            val jsContent = files[src] ?: files.entries.firstOrNull { it.key.endsWith("/$src") }?.value
            if (jsContent != null) "<script>\n$jsContent\n</script>" else match.value
        }

        html
    }

    suspend fun exportWorkspaceZip(workspaceId: String, projectName: String): File? = withContext(Dispatchers.IO) {
        val dir = getWorkspaceDir(workspaceId)
        if (!dir.exists()) return@withContext null
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val cleanName = projectName.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "antigem_project" }
        val zipFile = File(exportDir, "${cleanName}.zip")
        runCatching {
            ZipOutputStream(BufferedOutputStream(FileOutputStream(zipFile))).use { zos ->
                val nodes = listFiles(workspaceId).filter { !it.isDirectory }
                for (node in nodes) {
                    val file = resolveSafeFile(dir, node.relativePath) ?: continue
                    if (!file.exists()) continue
                    zos.putNextEntry(ZipEntry(node.relativePath))
                    file.inputStream().use { it.copyTo(zos) }
                    zos.closeEntry()
                }
            }
            zipFile
        }.getOrNull()
    }

    fun computeGitStatus(
        currentFiles: Map<String, String>,
        snapshotFiles: Map<String, String>
    ): List<GitFileStatus> {
        val allPaths = (currentFiles.keys + snapshotFiles.keys).sorted()
        val list = mutableListOf<GitFileStatus>()
        for (path in allPaths) {
            val cur = currentFiles[path]
            val prev = snapshotFiles[path]
            when {
                prev == null && cur != null -> list.add(GitFileStatus(path, "A"))
                prev != null && cur == null -> list.add(GitFileStatus(path, "D"))
                prev != null && cur != null && prev != cur -> list.add(GitFileStatus(path, "M"))
            }
        }
        return list
    }

    fun computeSimpleDiff(oldText: String, newText: String): List<GitDiffLine> {
        val oldLines = if (oldText.isEmpty()) emptyList() else oldText.lines()
        val newLines = if (newText.isEmpty()) emptyList() else newText.lines()
        val out = mutableListOf<GitDiffLine>()
        val maxLen = maxOf(oldLines.size, newLines.size)
        var i = 0
        var j = 0
        while (i < oldLines.size || j < newLines.size) {
            val o = oldLines.getOrNull(i)
            val n = newLines.getOrNull(j)
            when {
                o == n && o != null -> {
                    out.add(GitDiffLine(' ', o))
                    i++
                    j++
                }
                o != null && j + 1 < newLines.size && newLines[j + 1] == o -> {
                    out.add(GitDiffLine('+', n!!))
                    j++
                }
                n != null && i + 1 < oldLines.size && oldLines[i + 1] == n -> {
                    out.add(GitDiffLine('-', o!!))
                    i++
                }
                else -> {
                    if (o != null) {
                        out.add(GitDiffLine('-', o))
                        i++
                    }
                    if (n != null) {
                        out.add(GitDiffLine('+', n))
                        j++
                    }
                }
            }
            if (out.size > maxLen * 2 + 200) break
        }
        return out
    }

    fun shortHash(input: String): String {
        val digest = MessageDigest.getInstance("SHA-1").digest(input.toByteArray())
        return digest.take(4).joinToString("") { "%02x".format(it) }
    }

    private fun resolveSafeFile(baseDir: File, relativePath: String): File? {
        val cleaned = relativePath.trim().replace("\\", "/").trimStart('/')
        if (cleaned.isBlank() || cleaned.contains("..")) return null
        val target = File(baseDir, cleaned)
        val baseCanon = baseDir.canonicalPath
        val targetCanon = target.canonicalPath
        return if (targetCanon == baseCanon || targetCanon.startsWith("$baseCanon${File.separator}")) {
            target
        } else {
            null
        }
    }

    private fun countFiles(dir: File): Int {
        var count = 0
        dir.walkTopDown().forEach { f ->
            if (f.isFile && f.name != metaFileName) count++
        }
        return count
    }

    private fun readWorkspaceMeta(dir: File): WorkspaceProject? {
        val metaFile = File(dir, metaFileName)
        return runCatching {
            if (metaFile.exists()) {
                val obj = JSONObject(metaFile.readText())
                WorkspaceProject(
                    id = dir.name,
                    name = obj.optString("name", dir.name),
                    description = obj.optString("description", ""),
                    template = obj.optString("template", ProjectTemplate.WEB_STARTER.id),
                    createdAtMs = obj.optLong("createdAtMs", dir.lastModified()),
                    updatedAtMs = obj.optLong("updatedAtMs", dir.lastModified()),
                    gitBranch = obj.optString("gitBranch", "main"),
                    repoUrl = obj.optString("repoUrl", ""),
                    fileCount = countFiles(dir)
                )
            } else {
                WorkspaceProject(
                    id = dir.name,
                    name = dir.name,
                    description = "Local workspace",
                    template = ProjectTemplate.BLANK.id,
                    createdAtMs = dir.lastModified(),
                    updatedAtMs = dir.lastModified(),
                    fileCount = countFiles(dir)
                )
            }
        }.getOrNull()
    }

    private fun writeWorkspaceMeta(dir: File, project: WorkspaceProject) {
        val obj = JSONObject().apply {
            put("name", project.name)
            put("description", project.description)
            put("template", project.template)
            put("createdAtMs", project.createdAtMs)
            put("updatedAtMs", project.updatedAtMs)
            put("gitBranch", project.gitBranch)
            put("repoUrl", project.repoUrl)
        }
        File(dir, metaFileName).writeText(obj.toString(2))
    }

    private fun touchWorkspaceUpdated(dir: File) {
        val meta = readWorkspaceMeta(dir) ?: return
        writeWorkspaceMeta(dir, meta.copy(updatedAtMs = System.currentTimeMillis()))
    }

    private fun templateFilesFor(template: ProjectTemplate, projectName: String): Map<String, String> = when (template) {
        ProjectTemplate.WEB_STARTER -> mapOf(
            "index.html" to """
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>$projectName</title>
  <link rel="stylesheet" href="style.css" />
</head>
<body>
  <main class="shell">
    <header class="hero">
      <span class="tag">ANTIGEM WORKSPACE</span>
      <h1>$projectName</h1>
      <p>Edit HTML, CSS, or JS in the mobile code editor, run live previews, or ask the AI Agent to patch files in one tap.</p>
    </header>

    <section class="card">
      <div class="metric-row">
        <div>
          <span class="label">Interactive Counter</span>
          <strong id="counterValue">0</strong>
        </div>
        <div class="actions">
          <button id="decBtn" class="ghost">−</button>
          <button id="incBtn" class="primary">+1</button>
        </div>
      </div>
      <div class="task-form">
        <input id="taskInput" type="text" placeholder="Add a quick sprint task..." />
        <button id="addTaskBtn" class="cyan">Add</button>
      </div>
      <ul id="taskList" class="tasks"></ul>
    </section>
  </main>
  <script src="app.js"></script>
</body>
</html>
            """.trimIndent(),
            "style.css" to """
:root {
  --bg: #0a0d12;
  --panel: #11161f;
  --border: #1e293b;
  --text: #e6edf3;
  --muted: #94a3b8;
  --emerald: #10b981;
  --cyan: #38bdf8;
}

* { box-sizing: border-box; }

body {
  margin: 0;
  min-height: 100vh;
  background: radial-gradient(circle at top right, #0f241f 0%, var(--bg) 52%);
  color: var(--text);
  font-family: system-ui, -apple-system, sans-serif;
  padding: 20px 16px;
}

.shell { max-width: 520px; margin: 0 auto; }

.tag {
  display: inline-block;
  font-size: 11px;
  font-weight: 700;
  letter-spacing: 1.2px;
  color: var(--emerald);
  background: rgba(16, 185, 129, 0.14);
  border: 1px solid rgba(16, 185, 129, 0.35);
  padding: 4px 10px;
  border-radius: 999px;
}

.hero h1 { margin: 12px 0 8px; font-size: 28px; letter-spacing: -0.5px; }
.hero p { margin: 0 0 20px; color: var(--muted); line-height: 1.5; font-size: 14px; }

.card {
  background: var(--panel);
  border: 1px solid var(--border);
  border-radius: 16px;
  padding: 18px;
}

.metric-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding-bottom: 16px;
  border-bottom: 1px solid var(--border);
}

.label { display: block; font-size: 12px; color: var(--muted); }
#counterValue { font-size: 34px; color: var(--emerald); font-family: ui-monospace, monospace; }

.actions { display: flex; gap: 8px; }

button {
  border: none;
  border-radius: 10px;
  padding: 10px 16px;
  font-weight: 700;
  cursor: pointer;
  font-size: 14px;
}

.primary { background: var(--emerald); color: #05130d; }
.cyan { background: var(--cyan); color: #05131f; }
.ghost { background: #1e293b; color: var(--text); }

.task-form { display: flex; gap: 8px; margin-top: 16px; }
.task-form input {
  flex: 1;
  background: #0b0f16;
  color: var(--text);
  border: 1px solid var(--border);
  border-radius: 10px;
  padding: 10px 12px;
  font-size: 14px;
}

.tasks { list-style: none; padding: 0; margin: 14px 0 0; display: grid; gap: 8px; }
.tasks li {
  background: #0d131d;
  border: 1px solid #1e293b;
  border-radius: 10px;
  padding: 10px 12px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 14px;
}
            """.trimIndent(),
            "app.js" to """
let count = 0;
const tasks = ['Open AI Agent tab to ask for edits', 'Try Terminal & Git snapshots'];

const counterEl = document.getElementById('counterValue');
const taskListEl = document.getElementById('taskList');
const taskInputEl = document.getElementById('taskInput');

function render() {
  counterEl.textContent = String(count);
  taskListEl.innerHTML = tasks
    .map((t, idx) => '<li><span>' + t + '</span><button class="ghost" onclick="removeTask(' + idx + ')">×</button></li>')
    .join('');
}

window.removeTask = function(idx) {
  tasks.splice(idx, 1);
  console.log('Removed task at index', idx);
  render();
};

document.getElementById('incBtn').addEventListener('click', () => {
  count += 1;
  console.log('Counter incremented to', count);
  render();
});

document.getElementById('decBtn').addEventListener('click', () => {
  count -= 1;
  console.log('Counter decremented to', count);
  render();
});

document.getElementById('addTaskBtn').addEventListener('click', () => {
  const val = taskInputEl.value.trim();
  if (!val) return;
  tasks.unshift(val);
  taskInputEl.value = '';
  console.log('Added task:', val);
  render();
});

console.log('$projectName booted inside AntiGem Live Preview');
render();
            """.trimIndent(),
            "README.md" to """
# $projectName

Created with **AntiGem Mobile IDE**.

## Files
- `index.html` — App markup
- `style.css` — Dark obsidian styling
- `app.js` — Interactive state & console logging
            """.trimIndent()
        )
        ProjectTemplate.DASHBOARD -> mapOf(
            "index.html" to """
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>$projectName</title>
  <link rel="stylesheet" href="style.css" />
</head>
<body>
  <div class="wrap">
    <h2>$projectName</h2>
    <div class="grid">
      <div class="kpi"><span>Requests</span><strong>12.4K</strong><small>+18.2%</small></div>
      <div class="kpi"><span>Latency</span><strong>142ms</strong><small>-24ms</small></div>
      <div class="kpi"><span>Token Saved</span><strong>34%</strong><small>RTK Active</small></div>
      <div class="kpi"><span>Uptime</span><strong>99.98%</strong><small>Auto-Fallback</small></div>
    </div>
    <canvas id="chart" width="340" height="160"></canvas>
  </div>
  <script src="app.js"></script>
</body>
</html>
            """.trimIndent(),
            "style.css" to """
body { margin: 0; padding: 16px; background: #0a0d12; color: #e6edf3; font-family: system-ui, sans-serif; }
.wrap { max-width: 540px; margin: 0 auto; }
h2 { margin: 0 0 14px; color: #34d399; }
.grid { display: grid; grid-template-columns: 1fr 1fr; gap: 10px; margin-bottom: 16px; }
.kpi { background: #11161f; border: 1px solid #1e293b; border-radius: 12px; padding: 14px; }
.kpi span { display: block; font-size: 12px; color: #94a3b8; }
.kpi strong { display: block; font-size: 24px; margin: 4px 0; font-family: monospace; }
.kpi small { color: #34d399; font-size: 11px; }
canvas { width: 100%; background: #11161f; border: 1px solid #1e293b; border-radius: 12px; }
            """.trimIndent(),
            "app.js" to """
const ctx = document.getElementById('chart').getContext('2d');
const pts = [35, 58, 44, 72, 66, 95, 88, 120, 112, 138];
ctx.strokeStyle = '#38bdf8';
ctx.lineWidth = 3;
ctx.beginPath();
pts.forEach((v, i) => {
  const x = 18 + i * 34;
  const y = 148 - v;
  if (i === 0) ctx.moveTo(x, y); else ctx.lineTo(x, y);
});
ctx.stroke();
console.log('Dashboard chart rendered');
            """.trimIndent()
        )
        ProjectTemplate.CANVAS_GAME -> MiniAppsCatalog.items.last().files
        ProjectTemplate.PYTHON_SCRIPT -> mapOf(
            "main.py" to """
#!/usr/bin/env python3
\"\"\"$projectName — Modular Python Starter\"\"\"

from dataclasses import dataclass
from typing import List


@dataclass
class Task:
    title: str
    done: bool = False


def summarize(tasks: List[Task]) -> str:
    completed = sum(1 for t in tasks if t.done)
    return f"{completed}/{len(tasks)} tasks complete"


if __name__ == "__main__":
    backlog = [
        Task("Configure AI fallback providers", done=True),
        Task("Build mobile coding workflow", done=False),
    ]
    print("$projectName:", summarize(backlog))
            """.trimIndent(),
            "README.md" to "# $projectName\n\nPython script workspace inside AntiGem Mobile IDE."
        )
        ProjectTemplate.KOTLIN_SNIPPET -> mapOf(
            "Main.kt" to """
package com.antigem.sample

data class RouterNode(val name: String, val priority: Int, val healthy: Boolean)

fun pickBestNode(nodes: List<RouterNode>): RouterNode? =
    nodes.filter { it.healthy }.minByOrNull { it.priority }

fun main() {
    val pool = listOf(
        RouterNode("Gemini Flash", 1, true),
        RouterNode("OpenRouter Free", 2, true),
        RouterNode("Local 9Router", 3, true)
    )
    println("Selected: " + pickBestNode(pool)?.name)
}
            """.trimIndent(),
            "README.md" to "# $projectName\n\nKotlin starter workspace."
        )
        ProjectTemplate.BLANK -> mapOf(
            "README.md" to "# $projectName\n\nBlank AntiGem workspace. Tap + to create files or use the AI Agent."
        )
    }
}
