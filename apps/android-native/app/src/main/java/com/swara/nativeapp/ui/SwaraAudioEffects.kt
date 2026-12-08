package com.swara.nativeapp.ui

import androidx.media3.common.PlaybackParameters
import com.swara.nativeapp.model.BUILTIN_EQ_PRESETS
import com.swara.nativeapp.playback.SwaraPlaybackService
import kotlinx.coroutines.flow.update

fun SwaraViewModel.setSoundStyle(style: String) {
    val (rate, rev) =
        when (style) {
            "Sped up" -> 1.25f to 0
            "Slowed + reverb" -> 0.85f to 58
            "Nightcore" -> 1.35f to 15
            "Lo-fi" -> 0.94f to 38
            "8D" -> 1.00f to 65
            "Konser" -> 1.00f to 92
            "Bass Heavy" -> 1.00f to 10
            "Vaporwave" -> 0.78f to 75
            "Vokal / Podcast" -> 1.00f to 0
            else -> 1.00f to 0
        }
    controller?.setPlaybackParameters(PlaybackParameters(rate, rate))
    SwaraPlaybackService.applyRoomReverb(rev)
    SwaraPlaybackService.setSpatial8D(style == "8D")
    prefs.edit()
        .putString("sound_style", style)
        .putFloat("playback_speed", rate)
        .putFloat("playback_pitch", rate)
        .apply()
    val styleEq =
        when (style) {
            "Lo-fi" -> listOf(4f, 3f, 0f, -2f, -4f)
            "Nightcore" -> listOf(2f, 1f, 0f, 3f, 5f)
            "8D" -> listOf(3f, 1f, -1f, 2f, 4f)
            "Konser" -> listOf(4f, 2f, 1f, 3f, 4f)
            "Bass Heavy" -> listOf(7f, 5f, 0f, 1f, 2f)
            "Vaporwave" -> listOf(4f, 3f, 0f, -2f, -3f)
            "Vokal / Podcast" -> listOf(-2f, 0f, 5f, 4f, 2f)
            else -> _ui.value.eqBands
        }
    SwaraPlaybackService.applyEqualizerBands(styleEq)
    _ui.update { it.copy(soundStyle = style, speed = rate, pitch = rate, reverbPct = rev) }
}

fun SwaraViewModel.setVinylRate(rate: Float) {
    val r = rate.coerceIn(0.6f, 1.6f)
    controller?.setPlaybackParameters(PlaybackParameters(r, r))
    prefs.edit().putString(
        "sound_style",
        "Custom"
    ).putFloat("playback_speed", r).putFloat("playback_pitch", r).apply()
    _ui.update { it.copy(soundStyle = "Custom", speed = r, pitch = r) }
}

fun SwaraViewModel.setRoomReverb(percent: Int) {
    val p = percent.coerceIn(0, 100)
    SwaraPlaybackService.applyRoomReverb(p)
    _ui.update { it.copy(reverbPct = p) }
}

fun SwaraViewModel.resetSoundStyle() {
    setSoundStyle("Normal")
}

fun SwaraViewModel.setPlaybackParams(speed: Float, pitch: Float) {
    val s = speed.coerceIn(0.5f, 2.0f)
    val p = pitch.coerceIn(0.5f, 2.0f)
    controller?.setPlaybackParameters(PlaybackParameters(s, p))
    prefs.edit().putString(
        "sound_style",
        "Custom"
    ).putFloat("playback_speed", s).putFloat("playback_pitch", p).apply()
    _ui.update { it.copy(soundStyle = "Custom", speed = s, pitch = p) }
}

fun SwaraViewModel.setPlayerVolume(vol: Float) {
    val v = vol.coerceIn(0f, 1f)
    SwaraPlaybackService.userVolume = v
    controller?.volume = v
    _ui.update { it.copy(volume = v) }
}

fun SwaraViewModel.selectEqPreset(presetId: String) {
    val preset = (BUILTIN_EQ_PRESETS + _ui.value.customEqPresets).find { it.id == presetId } ?: return
    _ui.update { it.copy(activeEqId = preset.id, eqBands = preset.bandsDb) }
    SwaraPlaybackService.applyEqualizerBands(preset.bandsDb)
}

fun SwaraViewModel.saveCustomEqPreset(name: String) {
    val clean = name.trim().take(28)
    if (clean.isBlank()) return
    val preset = com.swara.nativeapp.model.EqPreset(
        id = "ceq_${System.currentTimeMillis()}",
        name = clean,
        bandsDb = _ui.value.eqBands.toList()
    )
    val next = _ui.value.customEqPresets + preset
    prefs.edit().putString(
        "custom_eq_presets",
        com.swara.nativeapp.data.SwaraMediaEnhancements.encodeEqPresets(next)
    ).apply()
    _ui.update { it.copy(customEqPresets = next, activeEqId = preset.id) }
}

fun SwaraViewModel.deleteCustomEqPreset(id: String) {
    val next = _ui.value.customEqPresets.filterNot { it.id == id }
    prefs.edit().putString(
        "custom_eq_presets",
        com.swara.nativeapp.data.SwaraMediaEnhancements.encodeEqPresets(next)
    ).apply()
    _ui.update { st ->
        st.copy(
            customEqPresets = next,
            activeEqId = if (st.activeEqId == id) "custom" else st.activeEqId
        )
    }
}

fun SwaraViewModel.setEqBand(index: Int, gainDb: Float) {
    val next = _ui.value.eqBands.mapIndexed { i, v -> if (i == index) gainDb else v }
    _ui.update { it.copy(activeEqId = "custom", eqBands = next) }
    SwaraPlaybackService.applyEqualizerBands(next)
}

fun SwaraViewModel.setCrossfadeSeconds(seconds: Int) {
    val s = seconds.coerceIn(0, 12)
    prefs.edit().putInt("crossfade_sec", s).apply()
    SwaraPlaybackService.crossfadeSeconds = s
    _ui.update { it.copy(crossfadeSeconds = s) }
}

fun SwaraViewModel.setAutomix(enabled: Boolean) {
    prefs.edit().putBoolean("automix_enabled", enabled).apply()
    SwaraPlaybackService.automixEnabled = enabled
    _ui.update { it.copy(automixEnabled = enabled) }
    if (enabled && _ui.value.crossfadeSeconds == 0) {
        setCrossfadeSeconds(4)
    }
}

fun SwaraViewModel.setBitPerfectUsb(enabled: Boolean) {
    prefs.edit().putBoolean("bit_perfect_usb", enabled).apply()
    SwaraPlaybackService.applyBitPerfectUsb(enabled)
    _ui.update { it.copy(bitPerfectUsbEnabled = enabled) }
}

fun SwaraViewModel.setLosslessModuleUrl(url: String) {
    val clean = url.trim()
    prefs.edit().putString("lossless_module_url", clean).apply()
    SwaraPlaybackService.losslessModuleUrl = clean
    SwaraPlaybackService.clearStreamCache()
    _ui.update { it.copy(losslessModuleUrl = clean) }
}

fun SwaraViewModel.setNetworkAudioQuality(wifiQuality: String, mobileQuality: String) {
    prefs.edit()
        .putString("audio_quality_wifi", wifiQuality)
        .putString("audio_quality_mobile", mobileQuality)
        .apply()
    SwaraPlaybackService.audioQualityWifi = wifiQuality
    SwaraPlaybackService.audioQualityMobile = mobileQuality
    _ui.update { it.copy(audioQualityWifi = wifiQuality, audioQualityMobile = mobileQuality) }
}

fun SwaraViewModel.setSkipSilence(enabled: Boolean) {
    prefs.edit().putBoolean("skip_silence", enabled).apply()
    SwaraPlaybackService.applySkipSilence(enabled)
    _ui.update { it.copy(skipSilenceEnabled = enabled) }
}

fun SwaraViewModel.setAudioNormalization(enabled: Boolean) {
    prefs.edit().putBoolean("audio_norm", enabled).apply()
    SwaraPlaybackService.applyLoudnessNormalization(enabled)
    _ui.update { it.copy(audioNormalizationEnabled = enabled) }
}

fun SwaraViewModel.setSponsorBlock(enabled: Boolean) {
    prefs.edit().putBoolean("sponsor_block", enabled).apply()
    SwaraPlaybackService.sponsorBlockEnabled = enabled
    _ui.update { it.copy(sponsorBlockEnabled = enabled) }
}

fun SwaraViewModel.setAudioOffload(enabled: Boolean) {
    prefs.edit().putBoolean("audio_offload", enabled).apply()
    SwaraPlaybackService.applyAudioOffload(enabled)
    _ui.update { it.copy(audioOffloadEnabled = enabled) }
}
