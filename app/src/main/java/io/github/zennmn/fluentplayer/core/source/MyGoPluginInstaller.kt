package io.github.zennmn.fluentplayer.core.source

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

/**
 * Installs `egoist/mygo-music` compatible plugins directly from GitHub repositories
 * (`owner/repo`, `https://github.com/owner/repo`, or `mygo-music://install-plugin?repo=owner/repo`).
 */
object MyGoPluginInstaller {
    suspend fun installFromGitHubRepo(
        repoInput: String,
        mirrorPrefix: String = "",
    ): Result<ScriptSourceRecord> = withContext(Dispatchers.IO) {
        runCatching {
            val (owner, repo) = MyGoPluginParser.normalizeRepoInput(repoInput)
                ?: throw IllegalArgumentException("无法识别插件仓库地址，请输入 owner/repo 或 mygo-music:// 链接")
            val branches = listOf("main", "master")
            var manifestText: String? = null
            var activeBranch = "main"
            for (branch in branches) {
                val rawUrl = applyMirror("https://raw.githubusercontent.com/$owner/$repo/$branch/plugin.json", mirrorPrefix)
                val body = httpGetText(rawUrl)
                if (!body.isNullOrBlank()) {
                    manifestText = body
                    activeBranch = branch
                    break
                }
            }
            val validManifestText = manifestText
                ?: throw IllegalStateException("仓库 $owner/$repo 中未找到 plugin.json")
            val manifest = MyGoPluginParser.parseManifest(validManifestText).getOrThrow()
            val entryUrl = applyMirror("https://raw.githubusercontent.com/$owner/$repo/$activeBranch/${manifest.main}", mirrorPrefix)
            val rawJs = httpGetText(entryUrl)
                ?: throw IllegalStateException("无法下载插件入口文件 ${manifest.main}")
            val transformed = MyGoPluginParser.transformEsmToSandboxCjs(rawJs)
            val mergedDomains = (manifest.networkDomains + ScriptSourceSecurity.extractDeclaredDomains(rawJs))
                .distinct()
                .ifEmpty { listOf("*") }
            ScriptSourceRecord(
                id = "mygo_${manifest.id}",
                name = manifest.name,
                format = ScriptSourceFormat.MYGO_PLUGIN,
                code = transformed,
                sha256 = ScriptSourceSecurity.computeSha256(transformed),
                allowedDomains = mergedDomains,
                enabled = true,
                priority = 100,
                version = manifest.version,
                repoUrl = "https://github.com/$owner/$repo",
                requestHeaders = manifest.requestHeaders,
                settingsSchemaJson = manifest.settingsSchemaJson,
            )
        }
    }

    private fun applyMirror(rawUrl: String, mirrorPrefix: String): String {
        val clean = mirrorPrefix.trim().trimEnd('/')
        if (clean.isEmpty()) return rawUrl
        return "$clean/$rawUrl"
    }

    private fun httpGetText(urlStr: String): String? = runCatching {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 12_000
            instanceFollowRedirects = true
            setRequestProperty("Accept", "text/plain, application/json, */*")
            setRequestProperty("User-Agent", "FluentLyric-MyGoPluginLoader/2.0")
        }
        try {
            if (conn.responseCode !in 200..299) return null
            conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }.getOrNull()
}
