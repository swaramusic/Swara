package com.swara.core.domain

import com.swara.core.model.SwaraTrack

data class ContentFilterConfig(
    val hideExplicit: Boolean = false,
    val hideAiTracks: Boolean = false,
)

object SwaraContentFilter {
    private val aiKeywords = listOf("ai cover", "ai generated", "suno ai", "udio", "ai voice", "(ai)")

    fun allow(track: SwaraTrack, config: ContentFilterConfig): Boolean {
        if (config.hideExplicit && (track.isExplicit || track.title.contains("[E]", ignoreCase = true) || track.title.contains("(Explicit)", ignoreCase = true))) {
            return false
        }
        if (config.hideAiTracks) {
            val haystack = "${track.title} ${track.artist}".lowercase()
            if (aiKeywords.any { haystack.contains(it) }) return false
        }
        return true
    }
}

object PlaylistFormatParser {
    fun parseM3u(content: String): List<Pair<String, String>> {
        val entries = mutableListOf<Pair<String, String>>()
        var pendingTitle = ""
        for (raw in content.lines()) {
            val line = raw.trim()
            if (line.isEmpty()) continue
            if (line.startsWith("#EXTINF:", ignoreCase = true)) {
                pendingTitle = line.substringAfter(",", "").trim()
            } else if (!line.startsWith("#")) {
                val title = pendingTitle.ifBlank { line.substringAfterLast("/").substringAfterLast("\\").substringBeforeLast(".") }
                entries += title to line
                pendingTitle = ""
            }
        }
        return entries
    }

    fun parseCsv(content: String): List<Pair<String, String>> {
        val out = mutableListOf<Pair<String, String>>()
        val lines = content.lines().filter { it.isNotBlank() }
        if (lines.size <= 1) return out
        for (line in lines.drop(1)) {
            val cols = line.split(",").map { it.trim().trim('"') }
            if (cols.size >= 2) {
                out += cols[0] to cols[1]
            } else if (cols.size == 1 && cols[0].isNotBlank()) {
                out += cols[0] to ""
            }
        }
        return out
    }

    fun toM3u(name: String, tracks: List<SwaraTrack>): String {
        val sb = StringBuilder("#EXTM3U\n#PLAYLIST:$name\n")
        for (t in tracks) {
            sb.append("#EXTINF:${t.durationSec},${t.artist} - ${t.title}\n")
            sb.append(t.localPath ?: "https://music.youtube.com/watch?v=${t.id}\n")
        }
        return sb.toString()
    }
}

data class ScrobbleEntry(
    val title: String,
    val artist: String,
    val album: String,
    val timestampSec: Long,
)
