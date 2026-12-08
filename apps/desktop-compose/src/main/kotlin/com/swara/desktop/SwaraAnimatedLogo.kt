package com.swara.desktop

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.Stroke

private val KoralSenja = Color(0xFFE54B4B)
private val KuningKunyit = Color(0xFFF7B538)
private val ToskaPesisir = Color(0xFF1C9B90)
private val UnguPlum = Color(0xFF7C3E66)
private val PutihPasir = Color(0xFFF2F1E8)

private val DrawEasing = CubicBezierEasing(0.33f, 1f, 0.68f, 1f)

private data class LogoStrokeSpec(
    val color: Color,
    val width: Float,
    val delayMs: Int,
    val durationMs: Int,
    val buildPath: (s: Float) -> Path,
)

private data class LogoFillSpec(
    val color: Color,
    val delayMs: Int,
    val buildPath: (s: Float) -> Path,
)

private val logoStrokes = listOf(
    LogoStrokeSpec(KoralSenja, 15.5f, 300, 1050) { s ->
        Path().apply {
            moveTo(16f * s, 86f * s)
            cubicTo(18f * s, 42f * s, 68f * s, 20f * s, 106f * s, 46f * s)
        }
    },
    LogoStrokeSpec(KuningKunyit, 15f, 420, 1000) { s ->
        Path().apply {
            moveTo(38f * s, 82f * s)
            cubicTo(42f * s, 54f * s, 76f * s, 44f * s, 96f * s, 62f * s)
        }
    },
    LogoStrokeSpec(ToskaPesisir, 14f, 540, 900) { s ->
        Path().apply {
            moveTo(59f * s, 80f * s)
            cubicTo(62f * s, 67f * s, 78f * s, 63f * s, 86f * s, 73f * s)
        }
    },
    LogoStrokeSpec(KoralSenja, 16f, 380, 1250) { s ->
        Path().apply {
            moveTo(66f * s, 113f * s)
            cubicTo(96f * s, 112f * s, 114f * s, 55f * s, 186f * s, 66f * s)
        }
    },
    LogoStrokeSpec(KuningKunyit, 16f, 480, 1300) { s ->
        Path().apply {
            moveTo(14f * s, 102f * s)
            cubicTo(32f * s, 82f * s, 54f * s, 88f * s, 52f * s, 108f * s)
            cubicTo(50f * s, 132f * s, 82f * s, 138f * s, 105f * s, 112f * s)
            cubicTo(128f * s, 86f * s, 152f * s, 82f * s, 186f * s, 91f * s)
        }
    },
    LogoStrokeSpec(ToskaPesisir, 16.5f, 580, 1300) { s ->
        Path().apply {
            moveTo(34f * s, 108f * s)
            cubicTo(24f * s, 134f * s, 48f * s, 162f * s, 82f * s, 152f * s)
            cubicTo(112f * s, 143f * s, 122f * s, 108f * s, 154f * s, 108f * s)
            cubicTo(172f * s, 108f * s, 184f * s, 118f * s, 186f * s, 134f * s)
        }
    },
    LogoStrokeSpec(KoralSenja, 13.5f, 720, 950) { s ->
        Path().apply {
            moveTo(122f * s, 136f * s)
            cubicTo(122f * s, 146f * s, 134f * s, 150f * s, 140f * s, 142f * s)
        }
    },
    LogoStrokeSpec(UnguPlum, 15.5f, 660, 1150) { s ->
        Path().apply {
            moveTo(76f * s, 168f * s)
            cubicTo(92f * s, 184f * s, 134f * s, 184f * s, 152f * s, 162f * s)
            cubicTo(166f * s, 144f * s, 154f * s, 122f * s, 134f * s, 126f * s)
        }
    },
    LogoStrokeSpec(PutihPasir, 15.5f, 620, 1200) { s ->
        Path().apply {
            moveTo(98f * s, 154f * s)
            cubicTo(118f * s, 178f * s, 162f * s, 176f * s, 172f * s, 148f * s)
            cubicTo(180f * s, 124f * s, 156f * s, 106f * s, 136f * s, 116f * s)
        }
    },
)

private val logoFills = listOf(
    LogoFillSpec(KoralSenja, 950) { s ->
        Path().apply {
            moveTo(102f * s, 12f * s)
            lineTo(182f * s, 12f * s)
            lineTo(178f * s, 48f * s)
            cubicTo(148f * s, 45f * s, 122f * s, 33f * s, 102f * s, 12f * s)
            close()
        }
    },
    LogoFillSpec(PutihPasir, 1050) { s ->
        Path().apply {
            moveTo(36f * s, 154f * s)
            cubicTo(54f * s, 164f * s, 72f * s, 173f * s, 88f * s, 186f * s)
            lineTo(34f * s, 186f * s)
            close()
        }
    },
)

/**
 * Native Compose Canvas logo replicating the exact vector paths & draw-in animation.
 */
@Composable
fun SwaraAnimatedLogo(
    modifier: Modifier = Modifier,
    replayKey: Int = 0,
    onAnimationFinished: (() -> Unit)? = null,
) {
    val elapsedMs = remember { Animatable(0f) }

    LaunchedEffect(replayKey) {
        elapsedMs.snapTo(0f)
        elapsedMs.animateTo(
            targetValue = 2600f,
            animationSpec = tween(durationMillis = 2600, easing = { it })
        )
        onAnimationFinished?.invoke()
    }

    val t = elapsedMs.value
    // Calm settle pulse between 1750ms and 2600ms (1.0 -> 1.045 -> 1.0)
    val settleScale = if (t >= 1750f) {
        val p = ((t - 1750f) / 850f).coerceIn(0f, 1f)
        if (p < 0.4f) 1f + 0.045f * (p / 0.4f)
        else 1.045f - 0.045f * ((p - 0.4f) / 0.6f)
    } else {
        1f
    }

    Canvas(modifier = modifier) {
        val s = minOf(size.width, size.height) / 200f
        val clip = Path().apply {
            addRoundRect(
                RoundRect(
                    left = 16f * s,
                    top = 16f * s,
                    right = 184f * s,
                    bottom = 184f * s,
                    cornerRadius = CornerRadius(54f * s, 54f * s)
                )
            )
        }

        scale(scale = settleScale) {
            clipPath(clip) {
                // Draw fills with scale & fade-in
                logoFills.forEach { fillSpec ->
                    val raw = ((t - fillSpec.delayMs) / 550f).coerceIn(0f, 1f)
                    if (raw > 0f) {
                        val alpha = raw.coerceIn(0f, 1f)
                        val fScale = 0.85f + 0.15f * DrawEasing.transform(raw)
                        scale(scale = fScale) {
                            drawPath(
                                path = fillSpec.buildPath(s),
                                color = fillSpec.color.copy(alpha = alpha)
                            )
                        }
                    }
                }

                // Draw strokes progressively via PathMeasure
                val pm = PathMeasure()
                val seg = Path()
                logoStrokes.forEach { spec ->
                    val raw = ((t - spec.delayMs) / spec.durationMs.toFloat()).coerceIn(0f, 1f)
                    if (raw > 0f) {
                        val full = spec.buildPath(s)
                        pm.setPath(full, false)
                        seg.reset()
                        val eased = DrawEasing.transform(raw)
                        pm.getSegment(0f, pm.length * eased, seg, true)
                        drawPath(
                            path = seg,
                            color = spec.color,
                            style = Stroke(
                                width = spec.width * s,
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }
                }
            }
        }
    }
}
