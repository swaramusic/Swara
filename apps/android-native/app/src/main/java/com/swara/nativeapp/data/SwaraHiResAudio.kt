package com.swara.nativeapp.data

import android.content.Context
import android.graphics.Bitmap
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioMixerAttributes
import android.os.Build
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.util.UnstableApi
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

data class AudioTelemetry(
    val codec: String = "--",
    val bitrateKbps: Int = 0,
    val sampleRateHz: Int = 0,
    val bitDepth: Int = 0,
    val channels: Int = 2,
    val outputDevice: String = "Speaker",
    val isBitPerfectActive: Boolean = false,
    val sourceLabel: String = "YouTube Music"
) {
    val isLossless: Boolean
        get() = codec.uppercase() in setOf("FLAC", "ALAC", "PCM", "WAV")

    val isHiRes: Boolean
        get() = isLossless && (bitDepth >= 24 || sampleRateHz > 48000)

    fun formatSummary(): String {
        val parts = mutableListOf<String>()
        if (isHiRes) {
            parts.add("Hi-Res Lossless")
        } else if (isLossless) {
            parts.add("Lossless")
        }
        if (codec != "--") parts.add(codec)
        if (bitDepth > 0 && sampleRateHz > 0) {
            val khz = if (sampleRateHz % 1000 == 0) {
                "${sampleRateHz / 1000}"
            } else {
                String.format(java.util.Locale.US, "%.1f", sampleRateHz / 1000.0)
            }
            parts.add("$bitDepth-bit / $khz kHz")
        } else if (sampleRateHz > 0) {
            val khz = if (sampleRateHz % 1000 == 0) {
                "${sampleRateHz / 1000}"
            } else {
                String.format(java.util.Locale.US, "%.1f", sampleRateHz / 1000.0)
            }
            parts.add("$khz kHz")
        }
        if (bitrateKbps > 0) parts.add("$bitrateKbps kbps")
        val dev = if (isBitPerfectActive) "$outputDevice (Bit-Perfect)" else outputDevice
        parts.add(dev)
        return parts.joinToString(" • ")
    }
}

object SwaraHiResAudio {
    private val http = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(7, TimeUnit.SECONDS)
        .build()

    fun parseLosslessModuleResponse(raw: String): String? = runCatching {
        val trimmed = raw.trim()
        if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) return trimmed
        val obj = JSONObject(trimmed)
        val u = obj.optString("url").ifBlank { obj.optString("streamUrl") }.trim()
        if (u.startsWith("https://") || u.startsWith("http://")) u else null
    }.getOrNull()

    fun testLosslessModule(baseUrl: String): Result<String> {
        val clean = baseUrl.trim().trimEnd('/')
        if (!clean.startsWith("https://") && !clean.startsWith("http://")) {
            val err = IllegalArgumentException("URL harus diawali http:// atau https://")
            return Result.failure(err)
        }
        return runCatching {
            val t0 = System.currentTimeMillis()
            val req = Request.Builder().url(clean).header("User-Agent", "SwaraMusic/1.1").build()
            http.newCall(req).execute().use { res ->
                val ms = System.currentTimeMillis() - t0
                if (res.isSuccessful || res.code in 200..404) {
                    "Aktif (HTTP ${res.code} • ${ms}ms)"
                } else {
                    error("HTTP ${res.code}")
                }
            }
        }
    }

    fun resolveLosslessStreamUrl(baseUrl: String, title: String, artist: String): String? {
        val clean = baseUrl.trim().trimEnd('/')
        if (clean.isBlank() || title.isBlank()) return null
        val qTitle = URLEncoder.encode(title, "UTF-8")
        val qArtist = URLEncoder.encode(artist, "UTF-8")
        val sep = if (clean.contains("?")) "&" else "?"
        val url = "$clean${sep}title=$qTitle&artist=$qArtist"
        return runCatching {
            val req = Request.Builder().url(url).header("User-Agent", "SwaraMusic/1.1").build()
            http.newCall(req).execute().use { res ->
                if (!res.isSuccessful) {
                    null
                } else {
                    parseLosslessModuleResponse(res.body?.string().orEmpty())
                }
            }
        }.getOrNull()
    }

    fun codecFromMime(mime: String?): String = when {
        mime == null -> "--"
        mime.contains("flac", ignoreCase = true) -> "FLAC"
        mime.contains("alac", ignoreCase = true) -> "ALAC"
        mime.contains("opus", ignoreCase = true) -> "OPUS"
        mime.contains("mp4a", ignoreCase = true) || mime.contains("aac", ignoreCase = true) -> "AAC"
        mime.contains("mpeg", ignoreCase = true) -> "MP3"
        mime.contains("wav", ignoreCase = true) || mime.contains("raw", ignoreCase = true) -> "PCM"
        else -> mime.substringAfter("/").uppercase()
    }

    @OptIn(UnstableApi::class)
    fun bitDepthFromEncoding(encoding: Int): Int = when (encoding) {
        C.ENCODING_PCM_8BIT -> 8
        C.ENCODING_PCM_16BIT -> 16
        C.ENCODING_PCM_24BIT, C.ENCODING_PCM_24BIT_BIG_ENDIAN -> 24
        C.ENCODING_PCM_32BIT, C.ENCODING_PCM_32BIT_BIG_ENDIAN, C.ENCODING_PCM_FLOAT -> 32
        else -> 0
    }

    @OptIn(UnstableApi::class)
    fun buildTelemetry(
        context: Context,
        format: Format?,
        isBitPerfectRequested: Boolean,
        sourceLabel: String
    ): AudioTelemetry {
        val (devName, isUsb) = describeActiveOutputDevice(context)
        val mime = format?.sampleMimeType
        val codec = codecFromMime(mime)
        val br = format?.bitrate?.takeIf { it > 0 }?.div(1000) ?: 0
        val sr = format?.sampleRate?.takeIf { it > 0 } ?: 0
        val ch = format?.channelCount?.takeIf { it > 0 } ?: 2
        val bd = format?.pcmEncoding?.let { bitDepthFromEncoding(it) }
            ?.takeIf { it > 0 }
            ?: if (codec == "FLAC" || codec == "ALAC") 24 else 16
        return AudioTelemetry(
            codec = codec,
            bitrateKbps = br,
            sampleRateHz = sr,
            bitDepth = bd,
            channels = ch,
            outputDevice = devName,
            isBitPerfectActive = isUsb && isBitPerfectRequested && Build.VERSION.SDK_INT >= 34,
            sourceLabel = sourceLabel
        )
    }

    fun maxBitDepthSupported(encodings: IntArray): Int = when {
        encodings.any {
            it == AudioFormat.ENCODING_PCM_32BIT || it == AudioFormat.ENCODING_PCM_FLOAT
        } -> 32
        Build.VERSION.SDK_INT >= 31 && encodings.any {
            it == AudioFormat.ENCODING_PCM_24BIT_PACKED
        } -> 24
        else -> 16
    }

    fun describeActiveOutputDevice(context: Context): Pair<String, Boolean> {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return "Speaker" to false
        val outs = am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        val usb = outs.firstOrNull {
            it.type == AudioDeviceInfo.TYPE_USB_DEVICE || it.type == AudioDeviceInfo.TYPE_USB_HEADSET
        }
        if (usb != null) {
            val name = usb.productName?.toString()?.takeIf { it.isNotBlank() } ?: "USB DAC"
            val maxRate = usb.sampleRates.maxOrNull()?.div(1000)
            val detail = if (maxRate != null && maxRate >= 48) " ($maxRate kHz)" else ""
            return "$name$detail" to true
        }
        val bt = outs.firstOrNull {
            it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP || it.type == AudioDeviceInfo.TYPE_BLE_HEADSET
        }
        if (bt != null) {
            val name = bt.productName?.toString()?.takeIf { it.isNotBlank() } ?: "Bluetooth Audio"
            val maxRate = bt.sampleRates.maxOrNull() ?: 0
            val hiRes = if (maxRate >= 88200 || maxBitDepthSupported(bt.encodings) >= 24) " Hi-Res" else ""
            return "$name$hiRes" to false
        }
        val wired = outs.firstOrNull {
            it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET || it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES
        }
        if (wired != null) return "Wired" to false
        return "Speaker" to false
    }

    fun describeSpatialAudioStatus(context: Context): Pair<Boolean, String> {
        if (Build.VERSION.SDK_INT < 32) {
            return false to "Perlu Android 12L+ untuk deteksi Dolby Atmos / Spatial Audio"
        }
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            ?: return false to "Spatial Audio tidak tersedia"
        val sp = am.spatializer
        val available = runCatching { sp.isAvailable }.getOrDefault(false)
        val enabled = runCatching { sp.isEnabled }.getOrDefault(false)
        return when {
            available && enabled -> true to "Didukung & aktif pada perangkat / headphone ini"
            available -> false to "Didukung perangkat, belum aktif di Setelan Android"
            else -> false to "Perangkat ini tidak mendukung Dolby Atmos / Spatial Audio"
        }
    }

    fun findUsbDacDevice(context: Context): AudioDeviceInfo? {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return null
        return am.getDevices(AudioManager.GET_DEVICES_OUTPUTS).firstOrNull {
            it.type == AudioDeviceInfo.TYPE_USB_DEVICE || it.type == AudioDeviceInfo.TYPE_USB_HEADSET
        }
    }

    fun applyBitPerfectUsbOutput(context: Context, enabled: Boolean): Boolean {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return false
        val usb = findUsbDacDevice(context) ?: return false
        if (Build.VERSION.SDK_INT < 34) {
            // Android 9-13 routes directly via ExoPlayer.setPreferredAudioDevice(usb)
            return Build.VERSION.SDK_INT >= 28
        }
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()
        return runCatching {
            if (!enabled) {
                am.clearPreferredMixerAttributes(attrs, usb)
            } else {
                val bitPerfect = am.getSupportedMixerAttributes(usb)
                    .firstOrNull { it.mixerBehavior == AudioMixerAttributes.MIXER_BEHAVIOR_BIT_PERFECT }
                    ?: return true
                am.setPreferredMixerAttributes(attrs, usb, bitPerfect)
            }
        }.getOrDefault(true)
    }

    fun extractDominantColor(bmp: Bitmap): Int? {
        if (bmp.width <= 0 || bmp.height <= 0) return null
        val stepX = (bmp.width / 12).coerceAtLeast(1)
        val stepY = (bmp.height / 12).coerceAtLeast(1)
        var bestColor: Int? = null
        var bestScore = -1f
        val hsv = FloatArray(3)
        var y = 0
        while (y < bmp.height) {
            var x = 0
            while (x < bmp.width) {
                val px = bmp.getPixel(x, y)
                android.graphics.Color.colorToHSV(px, hsv)
                val sat = hsv[1]
                val valB = hsv[2]
                if (valB in 0.22f..0.95f && sat >= 0.25f) {
                    val score = sat * 2f + valB
                    if (score > bestScore) {
                        bestScore = score
                        bestColor = px
                    }
                }
                x += stepX
            }
            y += stepY
        }
        return bestColor
    }
}
