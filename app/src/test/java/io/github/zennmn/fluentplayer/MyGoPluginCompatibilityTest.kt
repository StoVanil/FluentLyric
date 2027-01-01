package io.github.zennmn.fluentplayer

import io.github.zennmn.fluentplayer.core.source.MyGoPluginParser
import io.github.zennmn.fluentplayer.core.source.ScriptSourceSecurity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MyGoPluginCompatibilityTest {

    @Test
    fun parseManifestNormalizesHttpsAndWildcardDomains() {
        val manifestJson = """
            {
              "id": "demo-source",
              "name": "Demo Plugin",
              "version": "1.2.3",
              "main": "./index.js",
              "permissions": {
                "network": ["https://api.example.com/v1", "*.music.test", "*"]
              },
              "settings": [
                { "key": "apiKey", "label": "API Key", "type": "text" }
              ]
            }
        """.trimIndent()

        val manifest = MyGoPluginParser.parseManifest(manifestJson).getOrThrow()
        assertEquals("demo-source", manifest.id)
        assertEquals("index.js", manifest.main)
        assertTrue("api.example.com" in manifest.networkDomains)
        assertTrue("music.test" in manifest.networkDomains)
        assertTrue("*" in manifest.networkDomains)
        assertTrue(manifest.settingsSchemaJson.contains("apiKey"))
    }

    @Test
    fun transformEsmHandlesImportsAndExportsForQuickJs() {
        val esm = """
            import axios from 'axios';
            import { MD5 } from 'crypto-js';
            export async function search({ query, kind }) {
                return { tracks: [{ id: '1', title: query, duration: 210 }] };
            }
            export default { search };
        """.trimIndent()

        val cjs = MyGoPluginParser.transformEsmToSandboxCjs(esm)
        assertFalse("Should not contain raw import", cjs.contains("import axios"))
        assertFalse("Should not contain raw export async", cjs.contains("export async function"))
        assertTrue(cjs.contains("var axios = require('axios');"))
        assertTrue(cjs.contains("exports.search = async function search("))
        assertTrue(cjs.contains("module.exports = { search };"))
    }

    @Test
    fun validateScriptRequestUrlAllowsWildcardPublicHttpsButBlocksPrivateAndHttp() {
        val ok = ScriptSourceSecurity.validateScriptRequestUrl("https://api.public-music.org/search", listOf("*"))
        assertTrue(ok.isSuccess)

        val blockedHttp = ScriptSourceSecurity.validateScriptRequestUrl("http://api.public-music.org/search", listOf("*"))
        assertTrue(blockedHttp.isFailure)

        val blockedLoopback = ScriptSourceSecurity.validateScriptRequestUrl("https://127.0.0.1/secret", listOf("*"))
        assertTrue(blockedLoopback.isFailure)

        val blockedLan = ScriptSourceSecurity.validateScriptRequestUrl("https://192.168.1.1/admin", listOf("*"))
        assertTrue(blockedLan.isFailure)
    }
}
