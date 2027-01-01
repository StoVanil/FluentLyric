package io.github.zennmn.fluentplayer

import io.github.zennmn.fluentplayer.core.ncm.SongRecognitionEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin

class SongRecognitionEngineTest {

    @Test
    fun generateSignatureUriProducesValidShazamPayload() {
        val sr = 16_000
        val pcm = ShortArray(sr * 2) { i ->
            val t = i.toDouble() / sr
            val s = 0.45 * sin(2.0 * PI * 440.0 * t) + 0.35 * sin(2.0 * PI * 1000.0 * t)
            (s * 32767.0).toInt().coerceIn(-32768, 32767).toShort()
        }
        val uri = SongRecognitionEngine.generateSignatureUri(pcm, sr)
        assertTrue(uri.startsWith("data:audio/vnd.shazam.sig;base64,"))
        assertTrue(uri.length > 100)
    }

    @Test
    fun parseShazamResponseExtractsTrackMetadata() {
        val sample = """
            {
              "track": {
                "title": "晴天",
                "subtitle": "周杰伦",
                "images": { "coverart": "https://example.com/cover.jpg" },
                "sections": [
                  { "metadata": [ { "title": "Album", "text": "叶惠美" } ] }
                ]
              }
            }
        """.trimIndent()
        val parsed = SongRecognitionEngine.parseShazamResponse(sample)
        assertNotNull(parsed)
        assertEquals("晴天", parsed?.title)
        assertEquals("周杰伦", parsed?.artist)
        assertEquals("叶惠美", parsed?.album)
        assertEquals("https://example.com/cover.jpg", parsed?.coverUrl)

        assertNull(SongRecognitionEngine.parseShazamResponse("{}"))
    }
}
