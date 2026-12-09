package com.swara.nativeapp.data

import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

data class DsdHeaderInfo(
    val format: String,
    val channels: Int,
    val sampleRateHz: Int,
    val bitsPerSample: Int,
    val dataOffset: Long,
    val dataBytes: Long,
    val blockSizePerChannel: Int,
    val isLsbFirst: Boolean
)

/**
 * Pure Kotlin DSD64/128/256 (.dsf / .dff) parser and FIR decimator to 24-bit / 88.2 kHz PCM WAV.
 */
object SwaraDsdAudio {
    // Symmetric 16-tap half-band low-pass coefficients scaled for 1-bit PDM -> 24-bit PCM decimation
    private val firWeights = intArrayOf(
        12, 34, 78, 152, 260, 402, 566, 728,
        856, 928, 928, 856, 728, 566, 402, 260
    )

    fun isDsdFileName(name: String): Boolean {
        val ext = name.substringAfterLast('.', "").lowercase()
        return ext == "dsf" || ext == "dff"
    }

    internal fun parseHeader(headerBytes: ByteArray): DsdHeaderInfo? {
        if (headerBytes.size < 92) return null
        val magic = String(headerBytes, 0, 4, Charsets.US_ASCII)
        return when (magic) {
            "DSD " -> parseDsfHeader(headerBytes)
            "FRM8" -> parseDffHeader(headerBytes)
            else -> null
        }
    }

    private fun parseDsfHeader(b: ByteArray): DsdHeaderInfo? {
        val bb = ByteBuffer.wrap(b).order(ByteOrder.LITTLE_ENDIAN)
        if (String(b, 0, 4, Charsets.US_ASCII) != "DSD ") return null
        val dsdChunkSize = bb.getLong(4)
        if (dsdChunkSize < 28L) return null
        if (b.size < 80 || String(b, 28, 4, Charsets.US_ASCII) != "fmt ") return null
        val channels = bb.getInt(52).coerceIn(1, 2)
        val sampleRate = bb.getInt(56)
        val bitsPerSample = bb.getInt(60)
        val blockSize = bb.getInt(68).coerceAtLeast(1)
        val dataChunkOffset = 28L + bb.getLong(32)
        val dataBytes = if (b.size >= dataChunkOffset.toInt() + 12) {
            (bb.getLong(dataChunkOffset.toInt() + 4) - 12L).coerceAtLeast(0L)
        } else {
            0L
        }
        return DsdHeaderInfo(
            format = "DSF",
            channels = channels,
            sampleRateHz = sampleRate,
            bitsPerSample = bitsPerSample,
            dataOffset = dataChunkOffset + 12L,
            dataBytes = dataBytes,
            blockSizePerChannel = blockSize,
            isLsbFirst = bitsPerSample == 1
        )
    }

    private fun parseDffHeader(b: ByteArray): DsdHeaderInfo? {
        val bb = ByteBuffer.wrap(b).order(ByteOrder.BIG_ENDIAN)
        if (String(b, 0, 4, Charsets.US_ASCII) != "FRM8") return null
        if (b.size < 16 || String(b, 12, 4, Charsets.US_ASCII) != "DSD ") return null
        var pos = 16
        var sampleRate = 2_822_400
        var channels = 2
        while (pos + 12 <= b.size) {
            val chunkId = String(b, pos, 4, Charsets.US_ASCII)
            val chunkSize = bb.getLong(pos + 4).toInt().coerceAtLeast(0)
            val bodyStart = pos + 12
            if (chunkId == "PROP" && bodyStart + 4 <= b.size) {
                var p = bodyStart + 4
                val propEnd = (bodyStart + chunkSize).coerceAtMost(b.size)
                while (p + 12 <= propEnd) {
                    val subId = String(b, p, 4, Charsets.US_ASCII)
                    val subSize = bb.getLong(p + 4).toInt().coerceAtLeast(0)
                    val subBody = p + 12
                    if (subId == "FS  " && subBody + 4 <= propEnd) {
                        sampleRate = bb.getInt(subBody)
                    } else if (subId == "CHNL" && subBody + 2 <= propEnd) {
                        channels = bb.getShort(subBody).toInt().coerceIn(1, 2)
                    }
                    p = subBody + subSize + (subSize and 1)
                }
            } else if (chunkId == "DSD ") {
                return DsdHeaderInfo(
                    format = "DFF",
                    channels = channels,
                    sampleRateHz = sampleRate,
                    bitsPerSample = 1,
                    dataOffset = bodyStart.toLong(),
                    dataBytes = chunkSize.toLong(),
                    blockSizePerChannel = 1,
                    isLsbFirst = false
                )
            }
            pos = bodyStart + chunkSize + (chunkSize and 1)
        }
        return null
    }

    /**
     * Decimates 1-bit DSD stream (DSF/DFF) into a standard 24-bit PCM WAV file for lossless ExoPlayer playback.
     */
    fun transcodeStreamToPcmWav(input: InputStream, outWav: File): DsdHeaderInfo? {
        val rawAll = input.readBytes()
        val hdr = parseHeader(rawAll) ?: return null
        val targetPcmRate = if (hdr.sampleRateHz >= 5_644_800) 176_400 else 88_200
        val decimationBytes = (hdr.sampleRateHz / targetPcmRate / 8).coerceIn(2, 8)
        val payloadStart = hdr.dataOffset.toInt().coerceIn(0, rawAll.size)
        val payloadEnd = if (hdr.dataBytes > 0) {
            (payloadStart + hdr.dataBytes.toInt()).coerceAtMost(rawAll.size)
        } else {
            rawAll.size
        }
        val chCount = hdr.channels.coerceIn(1, 2)
        val pcmSamples = mutableListOf<Byte>()
        val firGain = firWeights.take(decimationBytes * 8).sum().coerceAtLeast(1)

        if (hdr.format == "DSF") {
            val block = hdr.blockSizePerChannel.coerceAtLeast(1)
            val stride = block * chCount
            var offset = payloadStart
            while (offset + stride <= payloadEnd) {
                var bIdx = 0
                while (bIdx + decimationBytes <= block) {
                    for (ch in 0 until chCount) {
                        var acc = 0
                        var tap = 0
                        for (d in 0 until decimationBytes) {
                            val byteVal = rawAll[offset + ch * block + bIdx + d].toInt() and 0xFF
                            for (bit in 0..7) {
                                val bitOn = if (hdr.isLsbFirst) {
                                    (byteVal ushr bit) and 1
                                } else {
                                    (byteVal ushr (7 - bit)) and 1
                                }
                                val signed = if (bitOn == 1) 1 else -1
                                acc += signed * firWeights[tap % firWeights.size]
                                tap++
                            }
                        }
                        val sample24 = ((acc.toLong() * 8_388_607L) / firGain).toInt()
                            .coerceIn(-8_388_608, 8_388_607)
                        pcmSamples.add((sample24 and 0xFF).toByte())
                        pcmSamples.add(((sample24 ushr 8) and 0xFF).toByte())
                        pcmSamples.add(((sample24 ushr 16) and 0xFF).toByte())
                    }
                    bIdx += decimationBytes
                }
                offset += stride
            }
        } else {
            var offset = payloadStart
            val step = decimationBytes * chCount
            while (offset + step <= payloadEnd) {
                for (ch in 0 until chCount) {
                    var acc = 0
                    var tap = 0
                    for (d in 0 until decimationBytes) {
                        val byteVal = rawAll[offset + d * chCount + ch].toInt() and 0xFF
                        for (bit in 0..7) {
                            val bitOn = (byteVal ushr (7 - bit)) and 1
                            val signed = if (bitOn == 1) 1 else -1
                            acc += signed * firWeights[tap % firWeights.size]
                            tap++
                        }
                    }
                    val sample24 = ((acc.toLong() * 8_388_607L) / firGain).toInt()
                        .coerceIn(-8_388_608, 8_388_607)
                    pcmSamples.add((sample24 and 0xFF).toByte())
                    pcmSamples.add(((sample24 ushr 8) and 0xFF).toByte())
                    pcmSamples.add(((sample24 ushr 16) and 0xFF).toByte())
                }
                offset += step
            }
        }

        val dataLen = pcmSamples.size
        outWav.parentFile?.mkdirs()
        FileOutputStream(outWav).use { fos ->
            val hdrBuf = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
            hdrBuf.put("RIFF".toByteArray(Charsets.US_ASCII))
            hdrBuf.putInt(36 + dataLen)
            hdrBuf.put("WAVE".toByteArray(Charsets.US_ASCII))
            hdrBuf.put("fmt ".toByteArray(Charsets.US_ASCII))
            hdrBuf.putInt(16)
            hdrBuf.putShort(1) // PCM
            hdrBuf.putShort(chCount.toShort())
            hdrBuf.putInt(targetPcmRate)
            val byteRate = targetPcmRate * chCount * 3
            hdrBuf.putInt(byteRate)
            hdrBuf.putShort((chCount * 3).toShort())
            hdrBuf.putShort(24)
            hdrBuf.put("data".toByteArray(Charsets.US_ASCII))
            hdrBuf.putInt(dataLen)
            fos.write(hdrBuf.array())
            fos.write(pcmSamples.toByteArray())
        }
        return hdr
    }
}
