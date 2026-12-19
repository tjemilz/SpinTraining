package com.spintraining.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private val CONFETTI_COLORS = listOf(
    AccentPrimary,
    AccentSuccess,
    Color(0xFFFACC15),
    Color(0xFF38BDF8),
    Color(0xFFC084FC),
    TextHigh
)

private class Particle(
    val angle: Float,
    val speed: Float,
    val size: Float,
    val spin: Float,
    val color: Color
)

/**
 * Short confetti burst from the center of [modifier]'s bounds, replayed each time [trigger] changes
 * to a non-null value. Draws outside its bounds, so it can sit on a small anchor.
 */
@Composable
fun ConfettiBurst(trigger: Any?, modifier: Modifier = Modifier, particleCount: Int = 70) {
    val progress = remember { Animatable(1f) }
    val particles = remember(trigger) {
        List(particleCount) {
            // Mostly upwards (-90° ± 75°) so gravity brings them back down through the screen
            val angle = (-90f + Random.nextFloat() * 150f - 75f) * (PI / 180f).toFloat()
            Particle(
                angle = angle,
                speed = 0.55f + Random.nextFloat() * 0.6f,
                size = 5f + Random.nextFloat() * 5f,
                spin = Random.nextFloat() * 720f - 360f,
                color = CONFETTI_COLORS[Random.nextInt(CONFETTI_COLORS.size)]
            )
        }
    }

    LaunchedEffect(trigger) {
        if (trigger == null) return@LaunchedEffect
        progress.snapTo(0f)
        progress.animateTo(1f, tween(durationMillis = 1400, easing = LinearEasing))
    }

    Canvas(modifier = modifier) {
        val t = progress.value
        if (t >= 1f) return@Canvas
        val origin = Offset(size.width / 2f, size.height / 2f)
        val reach = 260.dp.toPx()
        val gravity = 520.dp.toPx()
        val alpha = if (t < 0.7f) 1f else (1f - t) / 0.3f
        particles.forEach { p ->
            // Ballistic path with decelerating launch: fast burst, then fall
            val launch = 1f - (1f - t) * (1f - t)
            val x = origin.x + cos(p.angle) * p.speed * reach * launch
            val y = origin.y + sin(p.angle) * p.speed * reach * launch + gravity * t * t
            val w = p.size.dp.toPx()
            rotate(p.spin * t, pivot = Offset(x, y)) {
                drawRect(
                    color = p.color.copy(alpha = alpha),
                    topLeft = Offset(x - w / 2f, y - w / 4f),
                    size = Size(w, w / 2f)
                )
            }
        }
    }
}
