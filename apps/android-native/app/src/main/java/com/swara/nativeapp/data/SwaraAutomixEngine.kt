package com.swara.nativeapp.data

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class AutomixProfile(
    val trackId: String,
    val estimatedBpm: Float,
    val trailingFadeMs: Long
)

data class AutomixTransition(
    val outgoingVolume: Float,
    val incomingVolume: Float,
    val speedFactor: Float
)

/**
 * Computes equal-power S-curve transitions, RMS energy-based BPM estimates, and smooth tempo ramps.
 */
object SwaraAutomixEngine {
    fun estimateBpmFromPcm(samples: ShortArray, sampleRateHz: Int): Float {
        if (samples.isEmpty() || sampleRateHz <= 0) return 120f
        val window = (sampleRateHz / 20).coerceAtLeast(1) // 50ms energy frames
        val frameCount = samples.size / window
        if (frameCount < 16) return 120f
        val energies = FloatArray(frameCount)
        for (f in 0 until frameCount) {
            var sumSq = 0.0
            val base = f * window
            for (i in 0 until window) {
                val s = samples[base + i].toDouble()
                sumSq += s * s
            }
            energies[f] = sqrt(sumSq / window).toFloat()
        }
        val flux = FloatArray(frameCount)
        var meanFlux = 0f
        for (f in 1 until frameCount) {
            val diff = (energies[f] - energies[f - 1]).coerceAtLeast(0f)
            flux[f] = diff
            meanFlux += diff
        }
        meanFlux /= frameCount
        val peaks = mutableListOf<Int>()
        for (f in 2 until frameCount - 1) {
            if (flux[f] > meanFlux * 1.6f && flux[f] >= flux[f - 1] && flux[f] >= flux[f + 1]) {
                if (peaks.isEmpty() || (f - peaks.last()) >= 5) { // >= 250ms apart (<= 240 BPM)
                    peaks.add(f)
                }
            }
        }
        if (peaks.size < 3) return 120f
        val intervalsMs = peaks.zipWithNext { a, b -> (b - a) * 50f }
        val sorted = intervalsMs.sorted()
        val medianMs = sorted[sorted.size / 2].coerceAtLeast(250f)
        var bpm = 60_000f / medianMs
        while (bpm < 70f) bpm *= 2f
        while (bpm > 170f) bpm /= 2f
        return bpm
    }

    fun computeTransition(
        rawFrac: Float,
        outgoingBpm: Float = 120f,
        incomingBpm: Float = 120f
    ): AutomixTransition {
        val f = rawFrac.coerceIn(0f, 1f)
        val outVol = sin(f * PI / 2.0).toFloat().coerceIn(0.05f, 1f)
        val inVol = cos(f * PI / 2.0).toFloat().coerceIn(0.05f, 1f)
        val speed = if (outgoingBpm > 40f && incomingBpm > 40f && abs(outgoingBpm - incomingBpm) <= 14f) {
            val ratio = (incomingBpm / outgoingBpm).coerceIn(0.92f, 1.08f)
            1.0f + (ratio - 1.0f) * (1.0f - f)
        } else {
            1.0f
        }
        return AutomixTransition(
            outgoingVolume = outVol,
            incomingVolume = inVol,
            speedFactor = speed
        )
    }
}
