package io.github.zennmn.fluentplayer.core.ncm

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Base64
import java.util.UUID
import java.util.zip.CRC32
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

data class SongRecognitionResult(
    val title: String,
    val artist: String,
    val album: String = "",
    val coverUrl: String = "",
    val subtitle: String = "",
)

/**
 * On-device audio fingerprinting + Shazam v5 discovery matcher for 16 kHz mono PCM16.
 * Falls back gracefully when microphone permission is missing or network is unavailable.
 */
object SongRecognitionEngine {
    private const val SAMPLE_RATE_HZ = 16_000
    private const val FFT_SIZE = 2048
    private const val HOP_SIZE = 128
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    private val hannWindow = DoubleArray(FFT_SIZE) { i ->
        0.5 - 0.5 * cos(2.0 * PI * i / (FFT_SIZE - 1))
    }

    /**
     * Generates a compact base64 Shazam v1 `data:audio/vnd.shazam.sig;base64,...` signature
     * from 16 kHz mono PCM16 samples. Pure JVM and unit-testable.
     */
    fun generateSignatureUri(pcm16: ShortArray, sampleRateHz: Int = SAMPLE_RATE_HZ): String {
        val safeLen = max(pcm16.size, FFT_SIZE)
        val samples = if (pcm16.size >= FFT_SIZE) pcm16 else ShortArray(FFT_SIZE).also {
            pcm16.copyInto(it)
        }
        val numFrames = ((samples.size - FFT_SIZE) / HOP_SIZE).coerceAtLeast(1)
        val maxFrames = min(numFrames, 620)
        val real = DoubleArray(FFT_SIZE)
        val imag = DoubleArray(FFT_SIZE)

        // Collect prominent spectral peaks across 4 Shazam frequency bands
        data class Peak(val pass: Int, val bin: Int, val mag: Int)
        val bandRanges = arrayOf(
            32 to 64,    // 250–520 Hz
            65 to 180,   // 520–1450 Hz
            181 to 440,  // 1450–3500 Hz
            441 to 660,  // 3500–5200 Hz
        )
        val bands = Array(4) { ArrayList<Peak>() }

        for (frameIdx in 0 until maxFrames) {
            val offset = frameIdx * HOP_SIZE
            for (i in 0 until FFT_SIZE) {
                val s = if (offset + i < samples.size) samples[offset + i].toDouble() / 32768.0 else 0.0
                real[i] = s * hannWindow[i]
                imag[i] = 0.0
            }
            fftInPlace(real, imag)

            for (b in bandRanges.indices) {
                val (lo, hi) = bandRanges[b]
                var bestBin = lo
                var bestMag = 0.0
                for (bin in lo..hi) {
                    val m = sqrt(real[bin] * real[bin] + imag[bin] * imag[bin])
                    if (m > bestMag) {
                        bestMag = m
                        bestBin = bin
                    }
                }
                if (bestMag > 0.35) {
                    val scaled = (ln(max(1.0, bestMag * 64.0)) * 1600.0).toInt().coerceIn(0, 65535)
                    bands[b].add(Peak(pass = frameIdx, bin = bestBin, mag = scaled))
                }
            }
        }

        // Encode payload matching Shazam v1 binary container layout
        val contents = ByteArrayOutputStream()
        val buf = ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN)
        for (b in bands.indices) {
            val peaks = bands[b]
            if (peaks.isEmpty()) continue
            val bandStream = ByteArrayOutputStream()
            var lastPass = 0
            for (p in peaks.take(160)) {
                val delta = (p.pass - lastPass).coerceAtLeast(0)
                lastPass = p.pass
                if (delta >= 255) {
                    bandStream.write(0xFF)
                    buf.clear()
                    buf.putInt(p.pass)
                    bandStream.write(buf.array(), 0, 4)
                } else {
                    bandStream.write(delta)
                }
                buf.clear()
                buf.putShort(p.mag.toShort())
                buf.putShort((p.bin * 64).coerceIn(0, 65535).toShort())
                bandStream.write(buf.array(), 0, 4)
            }
            val bandBytes = bandStream.toByteArray()
            buf.clear()
            buf.putInt(0x60030040 + b)
            buf.putInt(bandBytes.size)
            contents.write(buf.array(), 0, 8)
            contents.write(bandBytes)
            val pad = (4 - (bandBytes.size % 4)) % 4
            repeat(pad) { contents.write(0) }
        }

        val contentBytes = contents.toByteArray()
        val header = ByteBuffer.allocate(48).order(ByteOrder.LITTLE_ENDIAN)
        header.putInt(0xcafe2580.toInt()) // magic1
        header.putInt(0)                  // crc32 placeholder
        header.putInt(40 + contentBytes.size) // size minus header
        header.putInt(0x94119c00.toInt()) // magic2
        header.putInt(0)
        header.putInt(0)
        header.putInt(0)
        val srId = when (sampleRateHz) {
            8_000 -> 1 shl 27
            11_025 -> 2 shl 27
            16_000 -> 3 shl 27
            32_000 -> 4 shl 27
            else -> 3 shl 27
        }
        header.putInt(srId)
        header.putInt(0)
        header.putInt(0)
        header.putInt((safeLen + (sampleRateHz * 0.24).toInt()))
        header.putInt((15 shl 19) or 0x40000)

        val full = ByteArray(48 + contentBytes.size)
        header.array().copyInto(full, 0)
        contentBytes.copyInto(full, 48)
        val crc = CRC32().apply { update(full, 8, full.size - 8) }.value.toInt()
        ByteBuffer.wrap(full).order(ByteOrder.LITTLE_ENDIAN).putInt(4, crc)
        val encoded = Base64.getEncoder().encodeToString(full)
        return "data:audio/vnd.shazam.sig;base64,$encoded"
    }

    /**
     * Captures mono 16 kHz PCM16 audio from the device microphone.
     * Caller must hold `android.permission.RECORD_AUDIO`.
     */
    @SuppressLint("MissingPermission")
    suspend fun recordMicPcm16(
        durationMs: Long = 5_000L,
        onAmplitude: (Float) -> Unit = {},
    ): Result<ShortArray> = withContext(Dispatchers.IO) {
        runCatching {
            val minBuf = AudioRecord.getMinBufferSize(
                SAMPLE_RATE_HZ,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            ).coerceAtLeast(4096)
            val targetSamples = ((SAMPLE_RATE_HZ * durationMs) / 1000L).toInt().coerceAtLeast(FFT_SIZE)
            val recorder = AudioRecord(
                MediaRecorder.AudioSource.MIC,
                SAMPLE_RATE_HZ,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                minBuf * 2,
            )
            if (recorder.state != AudioRecord.STATE_INITIALIZED) {
                recorder.release()
                throw IllegalStateException("麦克风初始化失败")
            }
            val collected = ShortArray(targetSamples)
            val chunk = ShortArray(1024)
            var written = 0
            try {
                recorder.startRecording()
                while (written < targetSamples && currentCoroutineContext().isActive) {
                    val toRead = min(chunk.size, targetSamples - written)
                    val read = recorder.read(chunk, 0, toRead)
                    if (read > 0) {
                        chunk.copyInto(collected, written, 0, read)
                        written += read
                        var sumSq = 0.0
                        for (i in 0 until read) {
                            val v = chunk[i].toDouble() / 32768.0
                            sumSq += v * v
                        }
                        val rms = sqrt(sumSq / read).toFloat()
                        onAmplitude((rms * 4.5f).coerceIn(0f, 1f))
                    } else if (read < 0) {
                        break
                    }
                }
            } finally {
                runCatching { recorder.stop() }
                runCatching { recorder.release() }
                onAmplitude(0f)
            }
            if (written < FFT_SIZE) {
                throw IllegalStateException("录音时长过短，请靠近音源重试")
            }
            if (written == targetSamples) collected else collected.copyOf(written)
        }
    }

    suspend fun recognizeFromPcm16(
        pcm16: ShortArray,
        sampleRateHz: Int = SAMPLE_RATE_HZ,
    ): Result<SongRecognitionResult?> = withContext(Dispatchers.IO) {
        runCatching {
            val sigUri = generateSignatureUri(pcm16, sampleRateHz)
            val sampleMs = ((pcm16.size.toLong() * 1000L) / sampleRateHz.toLong()).coerceAtLeast(1000L)
            val uuid1 = UUID.randomUUID().toString().uppercase()
            val uuid2 = UUID.randomUUID().toString().uppercase()
            val endpoint = "https://amp.shazam.com/discovery/v5/zh-CN/CN/android/-/tag/$uuid1/$uuid2"
            val body = buildJsonObject {
                put("timezone", "Asia/Shanghai")
                put(
                    "signature",
                    buildJsonObject {
                        put("uri", sigUri)
                        put("samplems", sampleMs)
                    },
                )
                put("timestamp", System.currentTimeMillis())
                put("context", buildJsonObject {})
                put("geolocation", buildJsonObject {})
            }.toString()

            val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 10_000
                readTimeout = 12_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "Dalvik/2.1.0 (Linux; U; Android 14; Pixel 8)")
            }
            val respText = try {
                conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
                val code = conn.responseCode
                val stream = if (code in 200..299) conn.inputStream else (conn.errorStream ?: conn.inputStream)
                val text = stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                if (code !in 200..299) {
                    throw IllegalStateException("识曲服务返回异常 ($code)")
                }
                text
            } finally {
                conn.disconnect()
            }
            parseShazamResponse(respText)
        }
    }

    internal fun parseShazamResponse(rawJson: String): SongRecognitionResult? {
        val root = runCatching { json.parseToJsonElement(rawJson).jsonObject }.getOrNull() ?: return null
        val track = root["track"] as? JsonObject ?: return null
        val title = (track["title"] as? JsonPrimitive)?.contentOrNull?.trim().orEmpty()
        if (title.isEmpty()) return null
        val artist = (track["subtitle"] as? JsonPrimitive)?.contentOrNull?.trim().orEmpty()
        val images = track["images"] as? JsonObject
        val cover = (images?.get("coverart") as? JsonPrimitive)?.contentOrNull
            ?: (images?.get("coverarthq") as? JsonPrimitive)?.contentOrNull.orEmpty()
        val sections = track["sections"] as? JsonArray
        var album = ""
        sections?.forEach { sec ->
            val meta = (sec as? JsonObject)?.get("metadata") as? JsonArray ?: return@forEach
            meta.forEach { m ->
                val obj = m as? JsonObject ?: return@forEach
                val t = (obj["title"] as? JsonPrimitive)?.contentOrNull
                if (t == "Album" || t == "专辑") {
                    album = (obj["text"] as? JsonPrimitive)?.contentOrNull.orEmpty()
                }
            }
        }
        return SongRecognitionResult(
            title = title,
            artist = artist,
            album = album,
            coverUrl = cover,
            subtitle = album.ifBlank { artist },
        )
    }

    private fun fftInPlace(real: DoubleArray, imag: DoubleArray) {
        val n = real.size
        var j = 0
        for (i in 1 until n) {
            var bit = n shr 1
            while (j and bit != 0) {
                j = j xor bit
                bit = bit shr 1
            }
            j = j xor bit
            if (i < j) {
                val tr = real[i]; real[i] = real[j]; real[j] = tr
                val ti = imag[i]; imag[i] = imag[j]; imag[j] = ti
            }
        }
        var len = 2
        while (len <= n) {
            val ang = -2.0 * PI / len
            val wLenR = cos(ang)
            val wLenI = sin(ang)
            var i = 0
            while (i < n) {
                var wR = 1.0
                var wI = 0.0
                for (k in 0 until len / 2) {
                    val uR = real[i + k]
                    val uI = imag[i + k]
                    val vR = real[i + k + len / 2] * wR - imag[i + k + len / 2] * wI
                    val vI = real[i + k + len / 2] * wI + imag[i + k + len / 2] * wR
                    real[i + k] = uR + vR
                    imag[i + k] = uI + vI
                    real[i + k + len / 2] = uR - vR
                    imag[i + k + len / 2] = uI - vI
                    val nextWR = wR * wLenR - wI * wLenI
                    wI = wR * wLenI + wI * wLenR
                    wR = nextWR
                }
                i += len
            }
            len = len shl 1
        }
    }
}
