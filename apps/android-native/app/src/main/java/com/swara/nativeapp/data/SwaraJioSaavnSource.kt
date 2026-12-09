package com.swara.nativeapp.data

import java.net.URLEncoder
import java.util.Base64
import java.util.concurrent.TimeUnit
import javax.crypto.Cipher
import javax.crypto.spec.SecretKeySpec
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

data class JioSaavnMatch(
    val title: String,
    val artists: String,
    val streamUrl: String,
    val bitrateKbps: Int
)

object SwaraJioSaavnSource {
    private val http = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()

    internal fun decryptMediaUrl(encryptedBase64: String, targetBitrate: Int = 320): String? =
        runCatching {
            val clean = encryptedBase64.trim()
            if (clean.isBlank()) return@runCatching null
            val bytes = Base64.getDecoder().decode(clean)
            val keySpec = SecretKeySpec("38346591".toByteArray(Charsets.UTF_8), "DES")
            val cipher = Cipher.getInstance("DES/ECB/PKCS5Padding")
            cipher.init(Cipher.DECRYPT_MODE, keySpec)
            val rawUrl = String(cipher.doFinal(bytes), Charsets.UTF_8).trim()
            if (!rawUrl.startsWith("http")) return@runCatching null
            val httpsUrl = rawUrl.replaceFirst("http://", "https://")
            when {
                targetBitrate >= 320 -> httpsUrl.replace(
                    "_96.mp4",
                    "_320.mp4"
                ).replace("_160.mp4", "_320.mp4")
                targetBitrate >= 160 -> httpsUrl.replace(
                    "_96.mp4",
                    "_160.mp4"
                ).replace("_320.mp4", "_160.mp4")
                else -> httpsUrl
            }
        }.getOrNull()

    private fun norm(s: String): String = s.lowercase()
        .replace(Regex("\\(.*?\\)|\\[.*?]"), " ")
        .replace(Regex("[^a-z0-9 ]"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()

    internal fun parseBestMatch(
        rawJson: String,
        targetTitle: String,
        targetArtist: String,
        targetBitrate: Int
    ): JioSaavnMatch? = runCatching {
        val obj = JSONObject(rawJson)
        val arr = obj.optJSONArray("results") ?: return@runCatching null
        val wantTitle = norm(targetTitle)
        val wantArtist = norm(targetArtist).split(" ").firstOrNull().orEmpty()
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            val itemTitle = item.optString("title").ifBlank { item.optString("song") }
            val more = item.optJSONObject("more_info")
            val itemArtist = more?.optJSONObject("artistMap")
                ?.optJSONArray("primary_artists")
                ?.let { pa ->
                    (0 until pa.length()).joinToString(", ") {
                        pa.optJSONObject(it)?.optString("name").orEmpty()
                    }
                }
                ?.ifBlank { item.optString("subtitle") }
                ?: item.optString("subtitle")
            val normItemTitle = norm(itemTitle)
            val titleMatches = normItemTitle == wantTitle ||
                (wantTitle.length >= 4 && normItemTitle.contains(wantTitle)) ||
                (normItemTitle.length >= 4 && wantTitle.contains(normItemTitle))
            val artistMatches = wantArtist.isBlank() || norm(itemArtist).contains(wantArtist)
            if (titleMatches && artistMatches) {
                val enc = more?.optString("encrypted_media_url")
                    ?.ifBlank { item.optString("encrypted_media_url") }
                    .orEmpty()
                val url = decryptMediaUrl(enc, targetBitrate)
                if (!url.isNullOrBlank()) {
                    val br = if (url.contains(
                            "_320."
                        )
                    ) {
                        320
                    } else if (url.contains("_160.")) 160 else 96
                    return@runCatching JioSaavnMatch(itemTitle, itemArtist, url, br)
                }
            }
        }
        null
    }.getOrNull()

    fun resolveStreamUrl(title: String, artist: String, quality: String): JioSaavnMatch? {
        if (title.isBlank()) return null
        val bitrate = when (quality.lowercase()) {
            "lossless", "high" -> 320
            "medium" -> 160
            else -> 96
        }
        val query = URLEncoder.encode("$title $artist".trim(), "UTF-8")
        val apiUrl =
            "https://www.jiosaavn.com/api.php?__call=search.getResults&_format=json&_marker=0&api_version=4&ctx=web6dot0&n=6&p=1&q=$query"
        return runCatching {
            val req = Request.Builder()
                .url(apiUrl)
                .header("User-Agent", "Mozilla/5.0")
                .build()
            http.newCall(req).execute().use { res ->
                if (!res.isSuccessful) return@use null
                parseBestMatch(res.body?.string().orEmpty(), title, artist, bitrate)
            }
        }.getOrNull()
    }
}
