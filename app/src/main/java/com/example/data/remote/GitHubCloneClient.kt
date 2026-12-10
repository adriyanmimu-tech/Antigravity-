package com.example.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class GitHubCloneResult(
    val repoName: String,
    val description: String,
    val defaultBranch: String,
    val repoUrl: String,
    val files: Map<String, String>
)

class GitHubCloneClient {
    private val http = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    private val allowedExtensions = setOf(
        "html", "htm", "css", "scss", "js", "jsx", "ts", "tsx", "json", "md", "txt",
        "kt", "kts", "java", "py", "xml", "yaml", "yml", "toml", "sh", "gradle",
        "c", "cpp", "h", "go", "rs", "php", "rb", "sql", "env", "gitignore", "svg"
    )

    suspend fun clonePublicRepository(
        rawRepoInput: String,
        maxFiles: Int = 35,
        onProgress: (String) -> Unit = {}
    ): Result<GitHubCloneResult> = withContext(Dispatchers.IO) {
        runCatching {
            val (owner, repo) = parseOwnerRepo(rawRepoInput)
                ?: error("Enter a valid GitHub repo like owner/repo or https://github.com/owner/repo")

            onProgress("Fetching metadata for $owner/$repo...")
            val metaJson = fetchJson("https://api.github.com/repos/$owner/$repo")
            val repoName = metaJson.optString("name", repo)
            val description = metaJson.optString("description", "").takeIf { it != "null" }.orEmpty()
            val defaultBranch = metaJson.optString("default_branch", "main").ifBlank { "main" }
            val htmlUrl = metaJson.optString("html_url", "https://github.com/$owner/$repo")

            onProgress("Reading file tree ($defaultBranch)...")
            val treeJson = fetchJson("https://api.github.com/repos/$owner/$repo/git/trees/$defaultBranch?recursive=1")
            val treeArr = treeJson.optJSONArray("tree") ?: error("Repository tree is empty")

            val candidates = mutableListOf<Pair<String, Long>>()
            for (i in 0 until treeArr.length()) {
                val item = treeArr.optJSONObject(i) ?: continue
                if (item.optString("type") != "blob") continue
                val path = item.optString("path")
                val size = item.optLong("size", 0L)
                if (path.isBlank() || size > 180_000L) continue
                val ext = path.substringAfterLast('.', "").lowercase()
                val fileName = path.substringAfterLast('/')
                if (ext in allowedExtensions || fileName.equals("README", true) || fileName.equals("Dockerfile", true) || fileName.equals("Makefile", true)) {
                    candidates.add(path to size)
                }
            }

            // Prioritize root & lightweight source files first
            val selected = candidates
                .sortedWith(compareBy<Pair<String, Long>> { it.first.count { c -> c == '/' } }.thenBy { it.second })
                .take(maxFiles)

            val downloaded = LinkedHashMap<String, String>()
            selected.forEachIndexed { index, (path, _) ->
                onProgress("Downloading (${index + 1}/${selected.size}): $path")
                val rawUrl = "https://raw.githubusercontent.com/$owner/$repo/$defaultBranch/$path"
                val text = fetchTextOrNull(rawUrl)
                if (text != null) {
                    downloaded[path] = text
                }
            }

            if (downloaded.isEmpty()) {
                downloaded["README.md"] = "# $repoName\n\nCloned from $htmlUrl"
            }

            GitHubCloneResult(
                repoName = repoName,
                description = description.ifBlank { "Cloned from GitHub ($owner/$repo)" },
                defaultBranch = defaultBranch,
                repoUrl = htmlUrl,
                files = downloaded
            )
        }
    }

    private fun parseOwnerRepo(input: String): Pair<String, String>? {
        val cleaned = input.trim()
            .removePrefix("https://github.com/")
            .removePrefix("http://github.com/")
            .removePrefix("github.com/")
            .removeSuffix(".git")
            .trim('/')
        val parts = cleaned.split("/").filter { it.isNotBlank() }
        return if (parts.size >= 2) parts[0] to parts[1] else null
    }

    private fun fetchJson(url: String): JSONObject {
        val req = Request.Builder()
            .url(url)
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "AntiGem-Mobile-IDE/1.0")
            .build()
        http.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                val msg = runCatching { JSONObject(body).optString("message") }.getOrDefault("")
                error("GitHub API HTTP ${resp.code}${if (msg.isNotBlank()) ": $msg" else ""}")
            }
            return JSONObject(body)
        }
    }

    private fun fetchTextOrNull(url: String): String? {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "AntiGem-Mobile-IDE/1.0")
            .build()
        return runCatching {
            http.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) resp.body?.string() else null
            }
        }.getOrNull()
    }
}
