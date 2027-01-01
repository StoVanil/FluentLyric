package io.github.zennmn.fluentplayer.core.source

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.Message
import android.os.Messenger
import com.dokar.quickjs.QuickJs
import com.dokar.quickjs.binding.asyncFunction
import com.dokar.quickjs.binding.function
import io.github.zennmn.fluentplayer.core.ncm.isPrivateOrLocalHost
import io.github.zennmn.fluentplayer.service.ScriptSourceSandboxService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import java.io.File
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.security.MessageDigest
import java.util.Base64
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

enum class ScriptSourceFormat(val id: String, val label: String) {
    LX_CUSTOM("lx_custom", "LX 自定义音源"),
    MUSICFREE_CJS("musicfree_cjs", "MusicFree CommonJS"),
    MYGO_PLUGIN("mygo_plugin", "MyGo Music 插件");

    companion object {
        fun fromId(id: String?): ScriptSourceFormat =
            entries.firstOrNull { it.id == id } ?: LX_CUSTOM
    }
}

data class ScriptSourceRecord(
    val id: String,
    val name: String,
    val format: ScriptSourceFormat,
    val code: String,
    val sha256: String,
    val allowedDomains: List<String>,
    val enabled: Boolean = true,
    val priority: Int = 100,
    val version: String = "1.0.0",
    val repoUrl: String = "",
    val requestHeaders: Map<String, String> = emptyMap(),
    val settingsSchemaJson: String = "",
    val settingsValues: Map<String, String> = emptyMap(),
)

data class MyGoPluginManifest(
    val id: String,
    val name: String,
    val version: String,
    val main: String,
    val playback: String,
    val networkDomains: List<String>,
    val requestHeaders: Map<String, String>,
    val settingsSchemaJson: String,
)

/**
 * Pure JVM parser & normalizer for `egoist/mygo-music` plugin packages (`plugin.json` + JS/ESM entry).
 */
object MyGoPluginParser {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    fun parseManifest(pluginJson: String): Result<MyGoPluginManifest> = runCatching {
        val obj = json.parseToJsonElement(pluginJson).jsonObject
        val id = (obj["id"] as? JsonPrimitive)?.contentOrNull?.trim().orEmpty()
        require(id.isNotEmpty()) { "plugin.json 缺少必填字段 id" }
        val name = (obj["name"] as? JsonPrimitive)?.contentOrNull?.trim().takeIf { !it.isNullOrEmpty() } ?: id
        val version = (obj["version"] as? JsonPrimitive)?.contentOrNull?.trim().takeIf { !it.isNullOrEmpty() } ?: "1.0.0"
        val main = (obj["main"] as? JsonPrimitive)?.contentOrNull?.trim().takeIf { !it.isNullOrEmpty() } ?: "index.js"
        val playback = (obj["playback"] as? JsonPrimitive)?.contentOrNull?.trim().takeIf { !it.isNullOrEmpty() } ?: "stream"
        val permsObj = obj["permissions"] as? JsonObject
        val domains = (permsObj?.get("network") as? JsonArray)
            ?.mapNotNull { el ->
                val raw = (el as? JsonPrimitive)?.contentOrNull?.trim()?.lowercase().orEmpty()
                if (raw.isEmpty()) return@mapNotNull null
                if (raw == "*" || raw == "https://*" || raw == "http://*") return@mapNotNull "*"
                val cleaned = raw
                    .removePrefix("https://")
                    .removePrefix("http://")
                    .substringBefore("/")
                    .substringBefore(":")
                    .removePrefix("*.")
                    .trim()
                cleaned.takeIf { it.isNotEmpty() && !isPrivateOrLocalHost(it) }
            }
            ?.distinct()
            .orEmpty()
        val headersObj = obj["requestHeaders"] as? JsonObject
        val headers = headersObj?.entries?.mapNotNull { (k, v) ->
            val str = (v as? JsonPrimitive)?.contentOrNull ?: return@mapNotNull null
            k.trim() to str
        }?.toMap().orEmpty()
        val settingsRaw = obj["settings"]?.toString().orEmpty()
        MyGoPluginManifest(
            id = id,
            name = name,
            version = version,
            main = main.removePrefix("./"),
            playback = playback,
            networkDomains = domains,
            requestHeaders = headers,
            settingsSchemaJson = settingsRaw,
        )
    }

    /**
     * Supports:
     * - `owner/repo`
     * - `https://github.com/owner/repo`
     * - `mygo-music://install-plugin?repo=owner/repo`
     */
    fun normalizeRepoInput(input: String): Pair<String, String>? {
        val raw = input.trim()
        if (raw.isEmpty()) return null
        val slug = when {
            raw.startsWith("mygo-music://", ignoreCase = true) -> {
                val uri = runCatching { URI(raw) }.getOrNull() ?: return null
                uri.query.orEmpty().split("&")
                    .firstOrNull { it.startsWith("repo=") }
                    ?.substringAfter("repo=")
                    ?.let { java.net.URLDecoder.decode(it, "UTF-8") }
                    .orEmpty()
            }
            raw.contains("github.com/", ignoreCase = true) -> {
                raw.substringAfter("github.com/", "").substringBefore("?").substringBefore("#")
                    .removeSuffix(".git").trim('/')
            }
            else -> raw.trim('/')
        }
        val parts = slug.split("/").filter { it.isNotBlank() }
        if (parts.size < 2) return null
        return parts[0] to parts[1]
    }

    /**
     * Converts common ES module exports (`export async function ...`, `export default ...`)
     * into QuickJS-friendly CommonJS assignments without needing an external bundler.
     */
    fun transformEsmToSandboxCjs(code: String): String {
        var out = code
        // Static imports -> CommonJS require shims so QuickJS never fails with SyntaxError
        out = Regex("""(?m)^\s*import\s+([A-Za-z_$][A-Za-z0-9_$]*)\s+from\s+['"]([^'"]+)['"]\s*;?""")
            .replace(out) { m -> "var ${m.groupValues[1]} = require('${m.groupValues[2]}');" }
        out = Regex("""(?m)^\s*import\s*\*\s*as\s+([A-Za-z_$][A-Za-z0-9_$]*)\s+from\s+['"]([^'"]+)['"]\s*;?""")
            .replace(out) { m -> "var ${m.groupValues[1]} = require('${m.groupValues[2]}');" }
        out = Regex("""(?m)^\s*import\s*\{([^}]+)\}\s*from\s+['"]([^'"]+)['"]\s*;?""")
            .replace(out) { m -> "var {${m.groupValues[1]}} = require('${m.groupValues[2]}');" }
        out = Regex("""(?m)^\s*import\s+['"]([^'"]+)['"]\s*;?""").replace(out, "")
        // Named async/sync function exports -> exports.name = ...
        out = Regex("""(?m)^\s*export\s+async\s+function\s+([A-Za-z_$][A-Za-z0-9_$]*)\s*\(""")
            .replace(out) { m -> "exports.${m.groupValues[1]} = async function ${m.groupValues[1]}(" }
        out = Regex("""(?m)^\s*export\s+function\s+([A-Za-z_$][A-Za-z0-9_$]*)\s*\(""")
            .replace(out) { m -> "exports.${m.groupValues[1]} = function ${m.groupValues[1]}(" }
        // Exported const/let/var declarations -> exports.name = ...
        out = Regex("""(?m)^\s*export\s+(?:const|let|var)\s+([A-Za-z_$][A-Za-z0-9_$]*)\s*=""")
            .replace(out) { m -> "var ${m.groupValues[1]} = exports.${m.groupValues[1]} =" }
        // Default export -> module.exports = ...
        out = Regex("""(?m)^\s*export\s+default\s+""")
            .replace(out, "module.exports = ")
        // Strip unsupported bare `export { a, b }` statements into property assignments
        out = Regex("""(?m)^\s*export\s*\{([^}]+)\}\s*;?""").replace(out) { m ->
            m.groupValues[1].split(",").mapNotNull { entry ->
                val clean = entry.trim()
                if (clean.isEmpty()) return@mapNotNull null
                val parts = clean.split(Regex("""\s+as\s+"""))
                val local = parts[0].trim()
                val exported = parts.getOrNull(1)?.trim() ?: local
                "exports.$exported = $local;"
            }.joinToString(" ")
        }
        return out
    }

    fun parseZipPackage(zipBytes: ByteArray): Result<ScriptSourceRecord> = runCatching {
        val files = LinkedHashMap<String, String>()
        java.util.zip.ZipInputStream(zipBytes.inputStream()).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    val norm = entry.name.replace('\\', '/').trimStart('/')
                    if (norm.endsWith(".json", ignoreCase = true) || norm.endsWith(".js", ignoreCase = true) || norm.endsWith(".mjs", ignoreCase = true)) {
                        files[norm] = zis.bufferedReader(Charsets.UTF_8).readText()
                    }
                }
                entry = zis.nextEntry
            }
        }
        val manifestEntry = files.entries.firstOrNull {
            it.key.equals("plugin.json", ignoreCase = true) || it.key.endsWith("/plugin.json", ignoreCase = true)
        } ?: throw IllegalArgumentException("压缩包内未找到 plugin.json")
        val prefix = manifestEntry.key.substringBeforeLast('/', "")
        val manifest = parseManifest(manifestEntry.value).getOrThrow()
        val mainKey = if (prefix.isEmpty()) manifest.main else "$prefix/${manifest.main}"
        val rawCode = files[mainKey]
            ?: files.entries.firstOrNull { it.key.endsWith("/${manifest.main}") || it.key == manifest.main }?.value
            ?: throw IllegalArgumentException("压缩包内未找到入口脚本 ${manifest.main}")
        val transformed = transformEsmToSandboxCjs(rawCode)
        val mergedDomains = (manifest.networkDomains + ScriptSourceSecurity.extractDeclaredDomains(rawCode))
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
            requestHeaders = manifest.requestHeaders,
            settingsSchemaJson = manifest.settingsSchemaJson,
        )
    }
}

/**
 * Pure JVM security, integrity, and format-detection helpers for plugin scripts.
 */
object ScriptSourceSecurity {
    fun computeSha256(code: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(code.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun verifyScriptIntegrity(record: ScriptSourceRecord): Boolean {
        if (record.sha256.length != 64 || record.code.isBlank()) return false
        return computeSha256(record.code).equals(record.sha256, ignoreCase = true)
    }

    fun detectFormat(code: String): ScriptSourceFormat {
        val lower = code.lowercase()
        return when {
            lower.contains("defineplugin") || lower.contains("getstreamurl") || lower.contains("export async function search") ->
                ScriptSourceFormat.MYGO_PLUGIN
            lower.contains("module.exports") || lower.contains("getmediasource") ->
                ScriptSourceFormat.MUSICFREE_CJS
            else -> ScriptSourceFormat.LX_CUSTOM
        }
    }

    fun extractDeclaredDomains(code: String): List<String> {
        val regex = Regex("""https://([A-Za-z0-9.-]+\.[A-Za-z]{2,})""")
        return regex.findAll(code)
            .map { it.groupValues[1].lowercase() }
            .filterNot { isPrivateOrLocalHost(it) }
            .distinct()
            .take(12)
            .toList()
    }

    /**
     * Strictly enforces HTTPS, blocks loopback/private/LAN hosts, and requires
     * the target domain to match the script's declared & approved [allowedDomains].
     */
    fun validateScriptRequestUrl(
        urlStr: String,
        allowedDomains: Collection<String>,
    ): Result<URL> = runCatching {
        val uri = URI(urlStr.trim())
        val scheme = uri.scheme?.lowercase().orEmpty()
        require(scheme == "https") { "脚本仅允许访问 https:// 接口" }
        val host = uri.host?.lowercase().orEmpty()
        require(host.isNotEmpty()) { "脚本请求缺少域名" }
        require(!isPrivateOrLocalHost(host)) { "已拦截脚本访问内网/本机地址：$host" }
        val normalizedAllow = allowedDomains.map { it.trim().lowercase().removePrefix("*.") }.filter { it.isNotEmpty() }
        if ("*" in normalizedAllow) {
            return@runCatching URL(urlStr.trim())
        }
        require(normalizedAllow.isNotEmpty()) { "该脚本未声明允许访问的域名" }
        val permitted = normalizedAllow.any { allow -> host == allow || host.endsWith(".$allow") }
        require(permitted) { "已拦截未授权脚本域名：$host" }
        URL(urlStr.trim())
    }
}

/**
 * Abstraction for executing script actions so unit tests and the isolated
 * `:script_sandbox` process share one identical contract.
 */
interface ScriptRuntimeRunner {
    suspend fun resolveMusicUrl(
        record: ScriptSourceRecord,
        track: SourceTrack,
        qualityLevel: String,
    ): Result<ResolvedAudioStream>

    suspend fun searchTracks(
        record: ScriptSourceRecord,
        query: String,
        limit: Int,
    ): Result<List<SourceTrack>>

    suspend fun fetchLyrics(
        record: ScriptSourceRecord,
        track: SourceTrack,
    ): Result<SourceLyricsResult?>
}

/**
 * In-engine QuickJS executor supporting both LX Custom Source (`globalThis.lx`)
 * and MusicFree CommonJS (`module.exports`) formats with memory cap, timeout,
 * SHA-256 verification, and whitelisted HTTPS bridge via `HttpURLConnection`.
 */
object QuickJsScriptExecutor : ScriptRuntimeRunner {
    private const val MEMORY_LIMIT_BYTES = 16L * 1024L * 1024L
    private const val EXEC_TIMEOUT_MS = 12_000L
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    override suspend fun resolveMusicUrl(
        record: ScriptSourceRecord,
        track: SourceTrack,
        qualityLevel: String,
    ): Result<ResolvedAudioStream> = runInQuickJs(
        record = record,
        action = "resolveMusicUrl",
        payloadJson = buildJsonObject {
            put("title", track.title)
            put("artist", track.artist)
            put("album", track.album)
            put("id", track.remoteId)
            put("durationMs", track.durationMs)
            put("quality", mapQualityToLxType(qualityLevel))
        }.toString(),
    ).mapCatching { raw ->
        val obj = json.parseToJsonElement(raw).jsonObject
        val url = (obj["url"] as? JsonPrimitive)?.contentOrNull.orEmpty()
        require(url.startsWith("https://", ignoreCase = true)) { "脚本未返回有效的 HTTPS 音频地址" }
        ResolvedAudioStream(
            url = url,
            sourceId = record.id,
            qualityLabel = (obj["quality"] as? JsonPrimitive)?.contentOrNull ?: qualityLevel,
            durationMs = (obj["durationMs"] as? JsonPrimitive)?.longOrNull ?: 0L,
        )
    }

    override suspend fun searchTracks(
        record: ScriptSourceRecord,
        query: String,
        limit: Int,
    ): Result<List<SourceTrack>> = runInQuickJs(
        record = record,
        action = "searchTracks",
        payloadJson = buildJsonObject {
            put("query", query)
            put("limit", limit)
        }.toString(),
    ).mapCatching { raw ->
        val arr = json.parseToJsonElement(raw).jsonArray
        arr.mapNotNull { el ->
            val o = el as? JsonObject ?: return@mapNotNull null
            val id = (o["id"] as? JsonPrimitive)?.contentOrNull.orEmpty()
            val title = (o["title"] as? JsonPrimitive)?.contentOrNull.orEmpty()
            if (title.isBlank()) return@mapNotNull null
            SourceTrack(
                sourceId = record.id,
                remoteId = id.ifBlank { UUID.randomUUID().toString() },
                title = title,
                artist = (o["artist"] as? JsonPrimitive)?.contentOrNull.orEmpty(),
                album = (o["album"] as? JsonPrimitive)?.contentOrNull.orEmpty(),
                artworkUrl = (o["artwork"] as? JsonPrimitive)?.contentOrNull.orEmpty(),
                durationMs = (o["durationMs"] as? JsonPrimitive)?.longOrNull ?: 0L,
            )
        }
    }

    override suspend fun fetchLyrics(
        record: ScriptSourceRecord,
        track: SourceTrack,
    ): Result<SourceLyricsResult?> = runInQuickJs(
        record = record,
        action = "fetchLyrics",
        payloadJson = buildJsonObject {
            put("title", track.title)
            put("artist", track.artist)
            put("id", track.remoteId)
        }.toString(),
    ).mapCatching { raw ->
        if (raw.isBlank() || raw == "null") return@mapCatching null
        val o = json.parseToJsonElement(raw).jsonObject
        val lrc = (o["rawLrc"] as? JsonPrimitive)?.contentOrNull.orEmpty()
        if (lrc.isBlank()) null
        else SourceLyricsResult(
            primaryLrc = lrc,
            translationLrc = (o["translation"] as? JsonPrimitive)?.contentOrNull.orEmpty(),
            sourceLabel = record.name,
        )
    }

    private suspend fun runInQuickJs(
        record: ScriptSourceRecord,
        action: String,
        payloadJson: String,
    ): Result<String> = withContext(Dispatchers.Default) {
        runCatching {
            require(ScriptSourceSecurity.verifyScriptIntegrity(record)) {
                "脚本完整性校验失败（SHA-256 不匹配），已拒绝执行"
            }
            withTimeout(EXEC_TIMEOUT_MS) {
                val quickJs = QuickJs.create(Dispatchers.Default)
                try {
                    quickJs.memoryLimit = MEMORY_LIMIT_BYTES
                    quickJs.asyncFunction("fluentHttpRequest") { args ->
                        val urlStr = args.getOrNull(0)?.toString().orEmpty()
                        val method = args.getOrNull(1)?.toString()?.uppercase()?.ifBlank { "GET" } ?: "GET"
                        val body = args.getOrNull(2)?.toString()
                        val headersJson = args.getOrNull(3)?.toString().orEmpty()
                        val extraHeaders = LinkedHashMap<String, String>(record.requestHeaders)
                        if (headersJson.isNotBlank() && headersJson != "{}") {
                            runCatching {
                                json.parseToJsonElement(headersJson).jsonObject.forEach { (k, v) ->
                                    val s = (v as? JsonPrimitive)?.contentOrNull
                                    if (k.isNotBlank() && !s.isNullOrBlank()) extraHeaders[k] = s
                                }
                            }
                        }
                        val validated = ScriptSourceSecurity.validateScriptRequestUrl(urlStr, record.allowedDomains)
                            .getOrThrow()
                        executeWhitelistedHttp(validated, method, body, extraHeaders)
                    }
                    quickJs.function("fluentBase64Encode") { args ->
                        val text = args.getOrNull(0)?.toString().orEmpty()
                        Base64.getEncoder().encodeToString(text.toByteArray(Charsets.UTF_8))
                    }
                    quickJs.function("fluentMd5Hex") { args ->
                        val text = args.getOrNull(0)?.toString().orEmpty()
                        MessageDigest.getInstance("MD5")
                            .digest(text.toByteArray(Charsets.UTF_8))
                            .joinToString("") { "%02x".format(it) }
                    }

                    val bootstrap = buildBootstrapScript(record, action, payloadJson)
                    val out = quickJs.evaluate<String>(bootstrap)
                    out
                } finally {
                    quickJs.close()
                }
            }
        }
    }

    private suspend fun executeWhitelistedHttp(
        url: URL,
        method: String,
        body: String?,
        extraHeaders: Map<String, String> = emptyMap(),
    ): String = withContext(Dispatchers.IO) {
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = if (method == "POST") "POST" else "GET"
            connectTimeout = 8_000
            readTimeout = 8_000
            instanceFollowRedirects = false
            setRequestProperty("Accept", "application/json, text/plain, */*")
            extraHeaders.forEach { (k, v) ->
                if (k.isNotBlank() && v.isNotBlank()) setRequestProperty(k, v)
            }
            if (requestMethod == "POST" && !body.isNullOrEmpty()) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            }
        }
        try {
            val status = conn.responseCode
            val stream = if (status in 200..399) conn.inputStream else (conn.errorStream ?: conn.inputStream)
            val text = stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            buildJsonObject {
                put("statusCode", status)
                put("body", text)
            }.toString()
        } finally {
            conn.disconnect()
        }
    }

    private fun mapQualityToLxType(qualityLevel: String): String = when (qualityLevel.lowercase()) {
        "lossless", "hires", "jymaster", "jyeffect", "sky" -> "flac"
        "exhigh" -> "320k"
        else -> "128k"
    }

    private fun buildBootstrapScript(
        record: ScriptSourceRecord,
        action: String,
        payloadJson: String,
    ): String {
        val safePayload = payloadJson.replace("\\", "\\\\").replace("'", "\\'")
        val settingsObjJson = buildJsonObject {
            record.settingsValues.forEach { (k, v) -> put(k, v) }
        }.toString().replace("\\", "\\\\").replace("'", "\\'")
        val prelude = """
            var __fluentListeners = {};
            var __fluentInitSources = {};
            var __fluentStorage = {};
            var __fluentSettings = JSON.parse('$settingsObjJson');
            var module = { exports: {} };
            var exports = module.exports;
            if (typeof globalThis.console === 'undefined') {
                globalThis.console = { log: function(){}, warn: function(){}, error: function(){}, info: function(){}, debug: function(){} };
            }
            if (typeof globalThis.btoa !== 'function') {
                globalThis.btoa = function(str) { return fluentBase64Encode(String(str)); };
            }
            if (typeof globalThis.URLSearchParams !== 'function') {
                globalThis.URLSearchParams = function(init) {
                    this._pairs = [];
                    if (init && typeof init === 'object') {
                        Object.keys(init).forEach(function(k) { this._pairs.push([k, String(init[k])]); }, this);
                    } else if (typeof init === 'string') {
                        init.replace(/^\?/, '').split('&').forEach(function(part) {
                            if (!part) return;
                            var idx = part.indexOf('=');
                            if (idx >= 0) this._pairs.push([decodeURIComponent(part.slice(0, idx)), decodeURIComponent(part.slice(idx + 1))]);
                            else this._pairs.push([decodeURIComponent(part), '']);
                        }, this);
                    }
                    this.append = function(k, v) { this._pairs.push([String(k), String(v)]); };
                    this.set = function(k, v) { this._pairs = this._pairs.filter(function(p) { return p[0] !== String(k); }); this._pairs.push([String(k), String(v)]); };
                    this.get = function(k) { var f = this._pairs.find(function(p) { return p[0] === String(k); }); return f ? f[1] : null; };
                    this.toString = function() { return this._pairs.map(function(p) { return encodeURIComponent(p[0]) + '=' + encodeURIComponent(p[1]); }).join('&'); };
                };
            }
            globalThis.definePlugin = function(pluginDef) {
                if (pluginDef && typeof pluginDef === 'object') {
                    module.exports = pluginDef;
                }
                return pluginDef;
            };
            globalThis.host = {
                settings: __fluentSettings,
                setting: function(key, fallback) {
                    if (Object.prototype.hasOwnProperty.call(__fluentSettings, key) && __fluentSettings[key] !== '') {
                        return __fluentSettings[key];
                    }
                    return fallback;
                },
                t: function(key, fallback) { return fallback || key; },
                storage: {
                    get: function(key, fallback) { return Object.prototype.hasOwnProperty.call(__fluentStorage, key) ? __fluentStorage[key] : fallback; },
                    set: function(key, val) { __fluentStorage[key] = val; },
                    delete: function(key) { delete __fluentStorage[key]; }
                },
                http: {
                    request: async function(url, options) {
                        const method = (options && options.method) ? options.method : 'GET';
                        const body = (options && options.body) ? (typeof options.body === 'string' ? options.body : JSON.stringify(options.body)) : '';
                        const hdrs = (options && options.headers) ? JSON.stringify(options.headers) : '{}';
                        return JSON.parse(await fluentHttpRequest(String(url), method, body, hdrs));
                    }
                }
            };
            globalThis.fetch = async function(url, options) {
                const method = (options && options.method) ? options.method : 'GET';
                const body = (options && options.body) ? (typeof options.body === 'string' ? options.body : JSON.stringify(options.body)) : '';
                const hdrs = (options && options.headers) ? JSON.stringify(options.headers) : '{}';
                const res = JSON.parse(await fluentHttpRequest(String(url), method, body, hdrs));
                return {
                    ok: res.statusCode >= 200 && res.statusCode < 300,
                    status: res.statusCode,
                    headers: { get: function() { return ''; } },
                    text: async function() { return String(res.body || ''); },
                    json: async function() { return JSON.parse(res.body || '{}'); }
                };
            };
            function require(name) {
                if (name === 'axios') {
                    return {
                        get: async function(url, cfg) {
                            const hdrs = (cfg && cfg.headers) ? JSON.stringify(cfg.headers) : '{}';
                            const res = JSON.parse(await fluentHttpRequest(url, 'GET', '', hdrs));
                            let data = res.body;
                            try { data = JSON.parse(res.body); } catch (_) {}
                            return { status: res.statusCode, data: data };
                        },
                        post: async function(url, body, cfg) {
                            const hdrs = (cfg && cfg.headers) ? JSON.stringify(cfg.headers) : '{}';
                            const res = JSON.parse(await fluentHttpRequest(url, 'POST', JSON.stringify(body || {}), hdrs));
                            let data = res.body;
                            try { data = JSON.parse(res.body); } catch (_) {}
                            return { status: res.statusCode, data: data };
                        }
                    };
                }
                if (name === 'crypto-js') {
                    return {
                        MD5: function(s) { return { toString: function() { return fluentMd5Hex(String(s)); } }; }
                    };
                }
                return {};
            }
            globalThis.lx = {
                version: '2.0.0',
                env: 'mobile',
                EVENT_NAMES: { request: 'request', inited: 'inited', updateAlert: 'updateAlert' },
                currentScriptInfo: { name: '${record.name.replace("'", "\\'")}', description: 'FluentLyric Sandbox' },
                on: function(eventName, handler) { __fluentListeners[eventName] = handler; },
                send: function(eventName, data) {
                    if (eventName === 'inited' && data && data.sources) {
                        __fluentInitSources = data.sources;
                    }
                    return Promise.resolve();
                },
                request: function(url, options, callback) {
                    const method = (options && options.method) ? options.method : 'GET';
                    const body = (options && options.body) ? (typeof options.body === 'string' ? options.body : JSON.stringify(options.body)) : '';
                    const hdrs = (options && options.headers) ? JSON.stringify(options.headers) : '{}';
                    fluentHttpRequest(url, method, body, hdrs).then(function(raw) {
                        const parsed = JSON.parse(raw);
                        let respBody = parsed.body;
                        try { respBody = JSON.parse(parsed.body); } catch (_) {}
                        if (callback) callback(null, { statusCode: parsed.statusCode, body: respBody }, respBody);
                    }).catch(function(err) {
                        if (callback) callback(err, null, null);
                    });
                    return function() {};
                },
                utils: {
                    buffer: {
                        from: function(str) { return { toString: function(enc) { return enc === 'base64' ? fluentBase64Encode(String(str)) : String(str); } }; }
                    }
                }
            };
        """.trimIndent()

        val isMyGo = record.format == ScriptSourceFormat.MYGO_PLUGIN
        val driver = """
            (async function() {
                const payload = JSON.parse('$safePayload');
                if ('$action' === 'resolveMusicUrl') {
                    const mygoStreamFn = module.exports.stream || module.exports.getStream || module.exports.getStreamUrl || module.exports.resolveStream;
                    if (typeof mygoStreamFn === 'function') {
                        const trackObj = {
                            id: payload.id,
                            title: payload.title,
                            artist: payload.artist,
                            album: payload.album,
                            quality: payload.quality
                        };
                        let res;
                        try {
                            res = ${if (isMyGo) "await mygoStreamFn(trackObj)" else "await mygoStreamFn(payload.id, trackObj)"};
                        } catch (_) {
                            res = await mygoStreamFn(payload.id, trackObj);
                        }
                        if (!res) {
                            res = await mygoStreamFn(payload.id, trackObj);
                        }
                        const resolvedUrl = typeof res === 'string' ? res : ((res && (res.url || res.streamUrl || res.src)) || '');
                        return JSON.stringify({ url: String(resolvedUrl || ''), quality: payload.quality, durationMs: Number((res && res.durationMs) || 0) });
                    }
                    if (typeof module.exports.getMediaSource === 'function') {
                        const res = await module.exports.getMediaSource({
                            id: payload.id,
                            title: payload.title,
                            artist: payload.artist,
                            album: payload.album,
                            duration: Math.round((payload.durationMs || 0) / 1000)
                        }, payload.quality);
                        return JSON.stringify({ url: (res && res.url) || '', quality: payload.quality, durationMs: 0 });
                    }
                    if (typeof __fluentListeners['request'] === 'function') {
                        const url = await __fluentListeners['request']({
                            source: 'wy',
                            action: 'musicUrl',
                            info: {
                                type: payload.quality,
                                musicInfo: {
                                    songmid: payload.id,
                                    name: payload.title,
                                    singer: payload.artist,
                                    albumName: payload.album,
                                    interval: Math.round((payload.durationMs || 0) / 1000)
                                }
                            }
                        });
                        return JSON.stringify({ url: String(url || ''), quality: payload.quality, durationMs: 0 });
                    }
                    throw new Error('脚本未实现 stream / getStreamUrl / getMediaSource 或 lx.on(request)');
                }
                if ('$action' === 'searchTracks') {
                    if (typeof module.exports.search === 'function') {
                        let res = null;
                        if (${if (isMyGo) "true" else "false"}) {
                            try {
                                res = await module.exports.search({ query: payload.query, kind: 'tracks', offset: 0, limit: payload.limit || 20 });
                            } catch (_) {}
                            if (!res || (Array.isArray(res) && res.length === 0) || (typeof res === 'object' && !Array.isArray(res) && !(res.tracks && res.tracks.length) && !(res.items && res.items.length) && !(res.data && res.data.length))) {
                                try {
                                    res = await module.exports.search(payload.query, 1, 'music');
                                } catch (_) {}
                            }
                        } else {
                            res = await module.exports.search(payload.query, 1, 'music');
                        }
                        const list = Array.isArray(res) ? res : ((res && (res.tracks || res.items || res.data || res.songs)) || []);
                        const normalized = list.slice(0, payload.limit || 20).map(function(item) {
                            const rawDur = Number((item && (item.durationMs || item.duration || item.interval || 0)) || 0);
                            const durMs = rawDur > 0 && rawDur < 10000 ? rawDur * 1000 : rawDur;
                            return {
                                id: String((item && (item.id || item.songmid)) || ''),
                                title: String((item && (item.title || item.name)) || ''),
                                artist: String((item && (item.artist || (Array.isArray(item.artists) ? item.artists.map(function(a) { return typeof a === 'string' ? a : (a && a.name) || ''; }).filter(Boolean).join(' / ') : (typeof item.artists === 'object' && item.artists ? item.artists.name : item.artists)))) || ''),
                                album: String((item && (item.album && typeof item.album === 'object' ? (item.album.name || item.album.title || '') : (item.album || item.albumName))) || ''),
                                artworkUrl: String((item && (item.imageUrl || item.artworkUrl || item.cover || item.coverUrl || item.artwork || item.pic)) || ''),
                                durationMs: durMs
                            };
                        });
                        return JSON.stringify(normalized);
                    }
                    return '[]';
                }
                if ('$action' === 'fetchLyrics') {
                    const lyricFn = module.exports.getLyrics || module.exports.lyrics || module.exports.getLyric;
                    if (typeof lyricFn === 'function') {
                        const trackObj = { id: payload.id, title: payload.title, artist: payload.artist };
                        let res = null;
                        try {
                            res = ${if (isMyGo) "await lyricFn(trackObj)" else "await lyricFn(payload.id, trackObj)"};
                        } catch (_) {
                            res = await lyricFn(payload.id, trackObj);
                        }
                        if (typeof res === 'string') return JSON.stringify({ rawLrc: res, translation: '' });
                        if (res && typeof res === 'object') {
                            return JSON.stringify({
                                rawLrc: res.rawLrc || res.lyrics || res.lrc || '',
                                translation: res.translation || res.tlyric || ''
                            });
                        }
                        return 'null';
                    }
                    return 'null';
                }
                return 'null';
            })()
        """.trimIndent()

        return "$prelude\n;\n${record.code}\n;\n$driver"
    }
}

/**
 * IPC client executing plugin scripts inside the isolated `:script_sandbox` process
 * so crashes or memory spikes inside third-party scripts never bring down the player.
 */
class SandboxedScriptRunner(
    private val context: Context,
) : ScriptRuntimeRunner {

    private suspend fun callSandbox(
        record: ScriptSourceRecord,
        action: String,
        track: SourceTrack? = null,
        qualityLevel: String = "exhigh",
        query: String = "",
        limit: Int = 20,
    ): Result<String> = withContext(Dispatchers.Main) {
        runCatching {
            withTimeout(15_000L) {
                suspendCancellableCoroutine<String> { cont ->
                    var unbound = false
                    var serviceConnection: ServiceConnection? = null
                    fun safeUnbind() {
                        if (!unbound) {
                            unbound = true
                            serviceConnection?.let { runCatching { context.unbindService(it) } }
                        }
                    }

                    val replyMessenger = Messenger(
                        object : Handler(Looper.getMainLooper()) {
                            override fun handleMessage(msg: Message) {
                                val ok = msg.data?.getBoolean(ScriptSourceSandboxService.KEY_OK, false) == true
                                val payload = msg.data?.getString(ScriptSourceSandboxService.KEY_RESULT).orEmpty()
                                val err = msg.data?.getString(ScriptSourceSandboxService.KEY_ERROR).orEmpty()
                                safeUnbind()
                                if (cont.isActive) {
                                    if (ok) cont.resume(payload)
                                    else cont.resumeWithException(IllegalStateException(err.ifBlank { "脚本沙箱执行失败" }))
                                }
                            }
                        },
                    )

                    val conn = object : ServiceConnection {
                        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
                            val remote = Messenger(service)
                            val request = Message.obtain(null, ScriptSourceSandboxService.MSG_EXECUTE).apply {
                                replyTo = replyMessenger
                                data = Bundle().apply {
                                    putString(ScriptSourceSandboxService.KEY_ACTION, action)
                                    putString(ScriptSourceSandboxService.KEY_ID, record.id)
                                    putString(ScriptSourceSandboxService.KEY_NAME, record.name)
                                    putString(ScriptSourceSandboxService.KEY_FORMAT, record.format.id)
                                    putString(ScriptSourceSandboxService.KEY_CODE, record.code)
                                    putString(ScriptSourceSandboxService.KEY_SHA256, record.sha256)
                                    putStringArrayList(ScriptSourceSandboxService.KEY_DOMAINS, ArrayList(record.allowedDomains))
                                    putStringArrayList(ScriptSourceSandboxService.KEY_HEADER_KEYS, ArrayList(record.requestHeaders.keys))
                                    putStringArrayList(ScriptSourceSandboxService.KEY_HEADER_VALS, ArrayList(record.requestHeaders.values))
                                    putStringArrayList(ScriptSourceSandboxService.KEY_SETTING_KEYS, ArrayList(record.settingsValues.keys))
                                    putStringArrayList(ScriptSourceSandboxService.KEY_SETTING_VALS, ArrayList(record.settingsValues.values))
                                    putString(ScriptSourceSandboxService.KEY_QUALITY, qualityLevel)
                                    putString(ScriptSourceSandboxService.KEY_QUERY, query)
                                    putInt(ScriptSourceSandboxService.KEY_LIMIT, limit)
                                    if (track != null) {
                                        putString(ScriptSourceSandboxService.KEY_TRACK_ID, track.remoteId)
                                        putString(ScriptSourceSandboxService.KEY_TRACK_TITLE, track.title)
                                        putString(ScriptSourceSandboxService.KEY_TRACK_ARTIST, track.artist)
                                        putString(ScriptSourceSandboxService.KEY_TRACK_ALBUM, track.album)
                                        putLong(ScriptSourceSandboxService.KEY_TRACK_DURATION_MS, track.durationMs)
                                    }
                                }
                            }
                            runCatching { remote.send(request) }
                                .onFailure { err ->
                                    safeUnbind()
                                    if (cont.isActive) cont.resumeWithException(err)
                                }
                        }

                        override fun onServiceDisconnected(name: ComponentName?) {
                            safeUnbind()
                            if (cont.isActive) {
                                cont.resumeWithException(IllegalStateException("脚本沙箱进程已意外退出"))
                            }
                        }
                    }
                    serviceConnection = conn
                    cont.invokeOnCancellation { safeUnbind() }
                    val bound = context.bindService(
                        Intent(context, ScriptSourceSandboxService::class.java),
                        conn,
                        Context.BIND_AUTO_CREATE,
                    )
                    if (!bound && cont.isActive) {
                        safeUnbind()
                        cont.resumeWithException(IllegalStateException("无法启动脚本沙箱隔离进程"))
                    }
                }
            }
        }
    }

    override suspend fun resolveMusicUrl(
        record: ScriptSourceRecord,
        track: SourceTrack,
        qualityLevel: String,
    ): Result<ResolvedAudioStream> = callSandbox(
        record = record,
        action = "resolveMusicUrl",
        track = track,
        qualityLevel = qualityLevel,
    ).mapCatching { raw ->
        val obj = Json.parseToJsonElement(raw).jsonObject
        ResolvedAudioStream(
            url = (obj["url"] as? JsonPrimitive)?.contentOrNull.orEmpty(),
            sourceId = record.id,
            qualityLabel = (obj["quality"] as? JsonPrimitive)?.contentOrNull ?: qualityLevel,
            durationMs = (obj["durationMs"] as? JsonPrimitive)?.longOrNull ?: 0L,
        )
    }

    override suspend fun searchTracks(
        record: ScriptSourceRecord,
        query: String,
        limit: Int,
    ): Result<List<SourceTrack>> = callSandbox(
        record = record,
        action = "searchTracks",
        query = query,
        limit = limit,
    ).mapCatching { raw ->
        Json.parseToJsonElement(raw).jsonArray.mapNotNull { el ->
            val o = el as? JsonObject ?: return@mapNotNull null
            val title = (o["title"] as? JsonPrimitive)?.contentOrNull.orEmpty()
            if (title.isBlank()) return@mapNotNull null
            SourceTrack(
                sourceId = record.id,
                remoteId = (o["id"] as? JsonPrimitive)?.contentOrNull.orEmpty(),
                title = title,
                artist = (o["artist"] as? JsonPrimitive)?.contentOrNull.orEmpty(),
                album = (o["album"] as? JsonPrimitive)?.contentOrNull.orEmpty(),
                artworkUrl = (o["artworkUrl"] as? JsonPrimitive)?.contentOrNull.orEmpty(),
                durationMs = (o["durationMs"] as? JsonPrimitive)?.longOrNull ?: 0L,
            )
        }
    }

    override suspend fun fetchLyrics(
        record: ScriptSourceRecord,
        track: SourceTrack,
    ): Result<SourceLyricsResult?> = callSandbox(
        record = record,
        action = "fetchLyrics",
        track = track,
    ).mapCatching { raw ->
        if (raw.isBlank() || raw == "null") return@mapCatching null
        val o = Json.parseToJsonElement(raw).jsonObject
        val lrc = (o["primaryLrc"] as? JsonPrimitive)?.contentOrNull.orEmpty()
        if (lrc.isBlank()) null
        else SourceLyricsResult(
            primaryLrc = lrc,
            translationLrc = (o["translationLrc"] as? JsonPrimitive)?.contentOrNull.orEmpty(),
            sourceLabel = record.name,
        )
    }
}

class ScriptMusicSource(
    val record: ScriptSourceRecord,
    private val runner: ScriptRuntimeRunner,
) : MusicSource {
    override val id: String = record.id
    override val displayName: String = record.name
    override val capabilities: Set<SourceCapability> = when (record.format) {
        ScriptSourceFormat.LX_CUSTOM -> setOf(SourceCapability.PLAYBACK_RESOLVE)
        ScriptSourceFormat.MUSICFREE_CJS,
        ScriptSourceFormat.MYGO_PLUGIN -> setOf(
            SourceCapability.SEARCH,
            SourceCapability.PLAYBACK_RESOLVE,
            SourceCapability.LYRICS,
        )
    }

    override suspend fun searchTracks(query: String, limit: Int): Result<List<SourceTrack>> =
        runner.searchTracks(record, query, limit)

    override suspend fun resolvePlaybackUrl(
        track: SourceTrack,
        qualityLevel: String,
    ): Result<ResolvedAudioStream> = runner.resolveMusicUrl(record, track, qualityLevel)

    override suspend fun fetchLyrics(track: SourceTrack): Result<SourceLyricsResult?> =
        runner.fetchLyrics(record, track)
}

class ScriptSourceStore(context: Context) {
    private val file = File(context.filesDir, "script_sources.json")
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val lock = Any()

    fun loadAll(): List<ScriptSourceRecord> = synchronized(lock) {
        if (!file.exists()) return emptyList()
        runCatching {
            val arr = json.parseToJsonElement(file.readText(Charsets.UTF_8)).jsonArray
            arr.mapNotNull { el ->
                val o = el as? JsonObject ?: return@mapNotNull null
                val id = o.str("id")
                val code = o.str("code")
                if (id.isBlank() || code.isBlank()) return@mapNotNull null
                val domains = (o["allowedDomains"] as? JsonArray)
                    ?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }
                    .orEmpty()
                val headersObj = o["requestHeaders"] as? JsonObject
                val headers = headersObj?.entries?.mapNotNull { (k, v) ->
                    val s = (v as? JsonPrimitive)?.contentOrNull ?: return@mapNotNull null
                    k to s
                }?.toMap().orEmpty()
                val settingsObj = o["settingsValues"] as? JsonObject
                val settingsValues = settingsObj?.entries?.mapNotNull { (k, v) ->
                    val s = (v as? JsonPrimitive)?.contentOrNull ?: return@mapNotNull null
                    k to s
                }?.toMap().orEmpty()
                ScriptSourceRecord(
                    id = id,
                    name = o.str("name").ifBlank { "脚本音源" },
                    format = ScriptSourceFormat.fromId(o.str("format")),
                    code = code,
                    sha256 = o.str("sha256").ifBlank { ScriptSourceSecurity.computeSha256(code) },
                    allowedDomains = domains,
                    enabled = (o["enabled"] as? JsonPrimitive)?.booleanOrNull ?: true,
                    priority = (o["priority"] as? JsonPrimitive)?.intOrNull ?: 100,
                    version = o.str("version").ifBlank { "1.0.0" },
                    repoUrl = o.str("repoUrl"),
                    requestHeaders = headers,
                    settingsSchemaJson = o.str("settingsSchemaJson"),
                    settingsValues = settingsValues,
                )
            }.sortedBy { it.priority }
        }.getOrDefault(emptyList())
    }

    fun saveAll(records: List<ScriptSourceRecord>) = synchronized(lock) {
        runCatching {
            val arr = buildJsonArray {
                records.forEachIndexed { idx, r ->
                    add(
                        buildJsonObject {
                            put("id", r.id)
                            put("name", r.name)
                            put("format", r.format.id)
                            put("code", r.code)
                            put("sha256", r.sha256)
                            put("enabled", r.enabled)
                            put("priority", idx)
                            put("version", r.version)
                            put("repoUrl", r.repoUrl)
                            put("settingsSchemaJson", r.settingsSchemaJson)
                            put(
                                "requestHeaders",
                                buildJsonObject {
                                    r.requestHeaders.forEach { (k, v) -> put(k, v) }
                                },
                            )
                            put(
                                "settingsValues",
                                buildJsonObject {
                                    r.settingsValues.forEach { (k, v) -> put(k, v) }
                                },
                            )
                            put(
                                "allowedDomains",
                                buildJsonArray {
                                    r.allowedDomains.forEach { d -> add(JsonPrimitive(d)) }
                                },
                            )
                        },
                    )
                }
            }
            file.writeText(arr.toString(), Charsets.UTF_8)
        }
    }

    private fun JsonObject.str(key: String): String =
        (this[key] as? JsonPrimitive)?.contentOrNull.orEmpty()
}
