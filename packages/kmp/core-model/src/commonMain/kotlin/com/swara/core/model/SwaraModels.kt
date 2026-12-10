package com.swara.core.model

data class SwaraTrack(
    val id: String,
    val title: String,
    val artist: String,
    val album: String = "",
    val artworkUrl: String = "",
    val durationSec: Long = 0L,
    val isExplicit: Boolean = false,
    val localPath: String? = null,
)

data class SwaraPlaylist(
    val id: String,
    val name: String,
    val tracks: List<SwaraTrack>,
    val isPinned: Boolean = false,
)

data class SwaraLyricLine(
    val timeMs: Long,
    val text: String,
    val words: List<SwaraLyricWord> = emptyList(),
    val romanized: String = "",
    val translated: String = "",
)

data class SwaraLyricWord(
    val timeMs: Long,
    val endMs: Long,
    val text: String,
)

data class SwaraEqualizerPreset(
    val name: String,
    val bands10: List<Float>, // 32, 64, 125, 250, 500, 1k, 2k, 4k, 8k, 16k Hz (-12f..12f dB)
)

val SWARA_EQ_PRESETS = listOf(
    SwaraEqualizerPreset("Flat", listOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f)),
    SwaraEqualizerPreset("Bass Boost", listOf(7f, 6f, 5f, 3f, 1f, 0f, 0f, 0f, 0f, 0f)),
    SwaraEqualizerPreset("Vocal", listOf(-2f, -1f, 0f, 2f, 4f, 5f, 4f, 2f, 0f, -1f)),
    SwaraEqualizerPreset("Rock", listOf(5f, 4f, 2f, 0f, -1f, 1f, 3f, 4f, 5f, 4f)),
    SwaraEqualizerPreset("Pop", listOf(-1f, 1f, 3f, 4f, 3f, 0f, -1f, 1f, 3f, 3f)),
    SwaraEqualizerPreset("Electronic", listOf(6f, 5f, 2f, 0f, -2f, 2f, 3f, 4f, 6f, 5f)),
    SwaraEqualizerPreset("Jazz", listOf(3f, 2f, 1f, 2f, -1f, -1f, 1f, 3f, 4f, 3f)),
)

enum class SwaraLayoutMode { FULL, MINI, IMMERSIVE }
