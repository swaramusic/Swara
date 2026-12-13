package com.swara.desktop

import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.Base64
import java.util.concurrent.TimeUnit
import javax.crypto.Cipher
import javax.crypto.spec.SecretKeySpec

data class JioSaavnResolvedStream(
    val url: String,
    val bitrateKbps: Int,
    val codec: String,
    val sampleRateHz: Int = 44100,
)

/**
 * Zero-key 320 kbps AAC source (mirrors BitChord's JioSaavnSource + TrackMatcher)
 * with strict title & artist matching so covers/remixes never replace original tracks.
 */
object SwaraJioSaavnSource {
    private val http = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(7, TimeUnit.SECONDS)
        .build()

    private val desKey = SecretKeySpec("38346591".toByteArray(Charsets.UTF_8), "DES")

    private fun normalize(s: String): String = s.lowercase()
        .replace(Regex("\\(.*?\\)|\\[.*?]"), " ")
        .replace(Regex("[^a-z0-9\\s]"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()

    private fun decryptUrl(encrypted: String): String? = runCatching {
        val cipher = Cipher.getInstance("DES/ECB/PKCS5Padding")
        cipher.init(Cipher.DECRYPT_MODE, desKey)
        val raw = Base64.getDecoder().decode(encrypted.trim())
        String(cipher.doFinal(raw), Charsets.UTF_8)
    }.getOrNull()

    private fun selectBestStream(decryptedUrl: String, supports320: Boolean): JioSaavnResolvedStream? {
        if (decryptedUrl.isBlank()) return null
        val match = Regex("_(48|96|160|320)\\.(mp4|aac|mp3)(?=[?#]|$)", RegexOption.IGNORE_CASE)
            .find(decryptedUrl) ?: return null
        val offered = match.groupValues[1].toIntOrNull() ?: 96
        val ext = match.groupValues[2].lowercase()
        val finalKbps = if (supports320) 320 else offered
        if (finalKbps <= 96) return null
        val finalUrl = if (supports320) {
            decryptedUrl.replaceRange(match.range, "_320.$ext")
        } else {
            decryptedUrl
        }
        return JioSaavnResolvedStream(
            url = finalUrl.replace("^http://".toRegex(), "https://"),
            bitrateKbps = finalKbps,
            codec = if (ext == "mp3") "MP3" else "AAC",
            sampleRateHz = 44100,
        )
    }

    fun tryResolve(track: DesktopTrack): JioSaavnResolvedStream? {
        val targetTitle = normalize(track.title)
        val targetArtist = normalize(track.artist)
        if (targetTitle.isBlank()) return null

        val query = URLEncoder.encode("${track.title} ${track.artist}".trim(), "UTF-8")
        val url = "https://www.jiosaavn.com/api.php?__call=search.getResults&_format=json&_marker=0&api_version=4&ctx=web6dot0&q=$query"

        return runCatching {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
                .build()
            http.newCall(req).execute().use { res ->
                if (!res.isSuccessful) return@use null
                val body = res.body?.string().orEmpty()
                val results = JSONObject(body).optJSONArray("results") ?: return@use null

                val targetHasRemix = track.title.contains("remix", true) || track.title.contains("cover", true) || track.title.contains("techno", true)

                for (i in 0 until results.length()) {
                    val item = results.optJSONObject(i) ?: continue
                    val rawTitle = item.optString("title")
                    val candHasRemix = rawTitle.contains("remix", true) || rawTitle.contains("cover", true) || rawTitle.contains("techno", true)
                    if (!targetHasRemix && candHasRemix) continue

                    val candTitle = normalize(rawTitle)
                    if (candTitle != targetTitle && !candTitle.contains(targetTitle) && !targetTitle.contains(candTitle)) continue

                    val moreInfo = item.optJSONObject("more_info") ?: continue
                    val artistsArr = moreInfo.optJSONObject("artistMap")?.optJSONArray("primary_artists")
                    val candArtists = buildString {
                        if (artistsArr != null) {
                            for (a in 0 until artistsArr.length()) {
                                if (isNotEmpty()) append(' ')
                                append(artistsArr.optJSONObject(a)?.optString("name").orEmpty())
                            }
                        }
                    }
                    val normCandArtist = normalize(candArtists)
                    if (targetArtist.isNotBlank() && normCandArtist.isNotBlank()) {
                        val artistTokens = targetArtist.split(" ").filter { it.length >= 2 }
                        val matched = artistTokens.any { normCandArtist.contains(it) } || targetArtist.contains(normCandArtist)
                        if (!matched) continue
                    }

                    val enc = moreInfo.optString("encrypted_media_url")
                    if (enc.isBlank()) continue
                    val supports320 = moreInfo.optString("320kbps").equals("true", ignoreCase = true)
                    val decrypted = decryptUrl(enc) ?: continue
                    val stream = selectBestStream(decrypted, supports320) ?: continue
                    return@use stream
                }
                null
            }
        }.getOrNull()
    }
}
