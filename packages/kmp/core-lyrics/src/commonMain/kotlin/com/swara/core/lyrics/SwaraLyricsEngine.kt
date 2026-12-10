package com.swara.core.lyrics

import com.swara.core.model.SwaraLyricLine
import com.swara.core.model.SwaraLyricWord

object SwaraLyricsParser {
    private val lineRegex = Regex("""^\[(\d{1,2}):(\d{2})(?:\.(\d{1,3}))?](.*)$""")
    private val wordRegex = Regex("""<(\d{1,2}):(\d{2})(?:\.(\d{1,3}))?>([^<]*)""")

    fun parseLrc(raw: String, romanize: Boolean = false): List<SwaraLyricLine> {
        val result = mutableListOf<SwaraLyricLine>()
        for (rawLine in raw.lines()) {
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty()) continue
            val m = lineRegex.find(trimmed) ?: continue
            val min = m.groupValues[1].toLongOrNull() ?: 0L
            val sec = m.groupValues[2].toLongOrNull() ?: 0L
            val msRaw = m.groupValues[3]
            val ms = when (msRaw.length) {
                1 -> (msRaw.toLongOrNull() ?: 0L) * 100L
                2 -> (msRaw.toLongOrNull() ?: 0L) * 10L
                3 -> msRaw.toLongOrNull() ?: 0L
                else -> 0L
            }
            val startMs = (min * 60L + sec) * 1000L + ms
            val body = m.groupValues[4].trim()
            if (body.isEmpty()) continue

            val words = mutableListOf<SwaraLyricWord>()
            val wordMatches = wordRegex.findAll(body).toList()
            val cleanText = if (wordMatches.isNotEmpty()) {
                wordMatches.forEachIndexed { idx, wm ->
                    val wMin = wm.groupValues[1].toLongOrNull() ?: 0L
                    val wSec = wm.groupValues[2].toLongOrNull() ?: 0L
                    val wMsStr = wm.groupValues[3]
                    val wMs = when (wMsStr.length) {
                        1 -> (wMsStr.toLongOrNull() ?: 0L) * 100L
                        2 -> (wMsStr.toLongOrNull() ?: 0L) * 10L
                        3 -> wMsStr.toLongOrNull() ?: 0L
                        else -> 0L
                    }
                    val t = (wMin * 60L + wSec) * 1000L + wMs
                    val nextT = wordMatches.getOrNull(idx + 1)?.let { nm ->
                        val nMin = nm.groupValues[1].toLongOrNull() ?: 0L
                        val nSec = nm.groupValues[2].toLongOrNull() ?: 0L
                        (nMin * 60L + nSec) * 1000L
                    } ?: (t + 450L)
                    words += SwaraLyricWord(t, nextT.coerceAtLeast(t + 80L), wm.groupValues[4])
                }
                wordMatches.joinToString("") { it.groupValues[4] }.trim()
            } else {
                body
            }

            result += SwaraLyricLine(
                timeMs = startMs,
                text = cleanText,
                words = words,
                romanized = if (romanize) romanizeText(cleanText) else ""
            )
        }
        return result.sortedBy { it.timeMs }
    }

    fun romanizeText(text: String): String {
        val sb = StringBuilder(text.length)
        var changed = false
        for (ch in text) {
            when (ch) {
                in '\uAC00'..'\uD7A3' -> {
                    changed = true
                    val code = ch.code - 0xAC00
                    val l = code / (21 * 28)
                    val v = (code % (21 * 28)) / 28
                    val t = code % 28
                    sb.append(HANGUL_L[l]).append(HANGUL_V[v]).append(HANGUL_T[t])
                }
                in '\u3041'..'\u3096' -> {
                    changed = true
                    sb.append(KANA_MAP[ch] ?: ch.toString())
                }
                in '\u30A1'..'\u30F6' -> {
                    changed = true
                    val hira = (ch.code - 0x60).toChar()
                    sb.append(KANA_MAP[hira] ?: ch.toString())
                }
                else -> sb.append(ch)
            }
        }
        return if (changed) sb.toString() else ""
    }

    private val HANGUL_L = arrayOf("g", "kk", "n", "d", "tt", "r", "m", "b", "pp", "s", "ss", "", "j", "jj", "ch", "k", "t", "p", "h")
    private val HANGUL_V = arrayOf("a", "ae", "ya", "yae", "eo", "e", "yeo", "ye", "o", "wa", "wae", "oe", "yo", "u", "wo", "we", "wi", "yu", "eu", "ui", "i")
    private val HANGUL_T = arrayOf("", "k", "k", "ks", "n", "nj", "nh", "d", "l", "lg", "lm", "lb", "ls", "lt", "lp", "lh", "m", "b", "bs", "s", "ss", "ng", "j", "ch", "k", "t", "p", "h")
    private val KANA_MAP = mapOf(
        'あ' to "a", 'い' to "i", 'う' to "u", 'え' to "e", 'お' to "o",
        'か' to "ka", 'き' to "ki", 'く' to "ku", 'け' to "ke", 'こ' to "ko",
        'さ' to "sa", 'し' to "shi", 'す' to "su", 'せ' to "se", 'そ' to "so",
        'た' to "ta", 'ち' to "chi", 'つ' to "tsu", 'て' to "te", 'と' to "to",
        'な' to "na", 'に' to "ni", 'ぬ' to "nu", 'ね' to "ne", 'の' to "no",
        'は' to "ha", 'ひ' to "hi", 'ふ' to "fu", 'へ' to "he", 'ほ' to "ho",
        'ま' to "ma", 'み' to "mi", 'む' to "mu", 'め' to "me", 'も' to "mo",
        'や' to "ya", 'ゆ' to "yu", 'よ' to "yo",
        'ら' to "ra", 'り' to "ri", 'る' to "ru", 'れ' to "re", 'ろ' to "ro",
        'わ' to "wa", 'を' to "wo", 'ん' to "n",
        'が' to "ga", 'ぎ' to "gi", 'ぐ' to "gu", 'げ' to "ge", 'ご' to "go",
        'ざ' to "za", 'じ' to "ji", 'ず' to "zu", 'ぜ' to "ze", 'ぞ' to "zo",
        'だ' to "da", 'ぢ' to "ji", 'づ' to "zu", 'で' to "de", 'ど' to "do",
        'ば' to "ba", 'び' to "bi", 'ぶ' to "bu", 'べ' to "be", 'ぼ' to "bo",
        'ぱ' to "pa", 'ぴ' to "pi", 'ぷ' to "pu", 'ぺ' to "pe", 'ぽ' to "po",
        'っ' to "", 'ー' to "-"
    )
}
