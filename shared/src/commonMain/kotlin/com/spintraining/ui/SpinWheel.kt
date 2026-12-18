package com.spintraining.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spintraining.data.WorkoutEntity
import kotlin.random.Random

@Composable
fun SpinWheel(
    items: List<WorkoutEntity>,
    isSpinning: Boolean,
    onSpinFinished: (WorkoutEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val hapticManager = rememberAppHapticManager()
    val rotation = remember { Animatable(0f) }

    val segmentShades = listOf(
        Color(0xFF1E222D),
        Color(0xFF282F3E),
        Color(0xFF171A23),
        Color(0xFF2E3648)
    )

    // Déclenchement d'un cran haptique synchronisé à chaque passage de secteur pendant la rotation
    LaunchedEffect(isSpinning, items.size) {
        if (isSpinning && items.isNotEmpty()) {
            val sliceAngle = 360f / items.size
            var lastSector = (rotation.value / sliceAngle).toInt()

            snapshotFlow { (rotation.value / sliceAngle).toInt() }
                .collect { currentSector ->
                    if (currentSector != lastSector) {
                        lastSector = currentSector
                        hapticManager.perform(HapticType.TICK)
                    }
                }
        }
    }

    LaunchedEffect(isSpinning) {
        if (isSpinning && items.isNotEmpty()) {
            val winningIndex = Random.nextInt(items.size)
            val sliceAngle = 360f / items.size

            // Variation naturelle confinée au centre du secteur (évite les bordures)
            val maxJitter = sliceAngle * 0.20f
            val jitter = if (items.size > 1) {
                Random.nextDouble(-maxJitter.toDouble(), maxJitter.toDouble()).toFloat()
            } else 0f

            // Angle du centre du secteur gagnant dans le repère de la roue
            val sliceCenterAngle = (winningIndex * sliceAngle) + (sliceAngle / 2f) + jitter

            // Le pointeur est à 12h (270° dans le canvas Compose)
            val currentRotation = rotation.value
            val currentMod = ((currentRotation % 360f) + 360f) % 360f
            val desiredMod = ((270f - sliceCenterAngle) % 360f + 360f) % 360f

            var delta = desiredMod - currentMod
            if (delta < 0f) {
                delta += 360f
            }

            // 6 tours complets d'inertie + delta d'alignement
            val fullTurns = 6 * 360f
            val targetDegrees = currentRotation + fullTurns + delta

            rotation.animateTo(
                targetValue = targetDegrees,
                animationSpec = tween(
                    durationMillis = 3000,
                    easing = CubicBezierEasing(0.12f, 0.85f, 0.25f, 1.0f) // Décélération sportive
                )
            )

            // Vibration finale de tirage gagnant
            hapticManager.perform(HapticType.WINNER)
            onSpinFinished(items[winningIndex])
        }
    }

    Box(
        modifier = modifier.size(260.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(240.dp)) {
            val canvasSize = size.minDimension
            val radius = canvasSize / 2
            val center = Offset(size.width / 2, size.height / 2)

            // 1. Fond du cadran
            drawCircle(
                color = AppSurface,
                radius = radius,
                center = center
            )
            drawCircle(
                color = AppBorder,
                radius = radius,
                center = center,
                style = Stroke(width = 2.dp.toPx())
            )

            // 2. Secteurs rotatifs
            if (items.isNotEmpty()) {
                val sliceAngle = 360f / items.size

                rotate(rotation.value, pivot = center) {
                    items.indices.forEach { index ->
                        val startAngle = index * sliceAngle
                        drawArc(
                            color = segmentShades[index % segmentShades.size],
                            startAngle = startAngle,
                            sweepAngle = sliceAngle,
                            useCenter = true,
                            topLeft = Offset((size.width - canvasSize) / 2, (size.height - canvasSize) / 2),
                            size = Size(canvasSize, canvasSize)
                        )

                        // Lignes de séparation nettes
                        drawArc(
                            color = AppBackground,
                            startAngle = startAngle,
                            sweepAngle = sliceAngle,
                            useCenter = true,
                            topLeft = Offset((size.width - canvasSize) / 2, (size.height - canvasSize) / 2),
                            size = Size(canvasSize, canvasSize),
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }
                }
            }

            // 3. Moyeu central
            drawCircle(
                color = AppBackground,
                radius = radius * 0.55f,
                center = center
            )
            drawCircle(
                color = if (isSpinning) AccentPrimary else AppBorderBright,
                radius = radius * 0.55f,
                center = center,
                style = Stroke(width = if (isSpinning) 2.dp.toPx() else 1.dp.toPx())
            )

            // 4. Graduations techniques
            val tickCount = 24
            val tickAngle = 360f / tickCount
            for (i in 0 until tickCount) {
                val angleRad = (i * tickAngle) * (kotlin.math.PI / 180.0)
                val outerR = radius * 0.95f
                val innerR = if (i % 6 == 0) radius * 0.85f else radius * 0.90f
                val start = Offset(
                    center.x + (innerR * kotlin.math.cos(angleRad)).toFloat(),
                    center.y + (innerR * kotlin.math.sin(angleRad)).toFloat()
                )
                val end = Offset(
                    center.x + (outerR * kotlin.math.cos(angleRad)).toFloat(),
                    center.y + (outerR * kotlin.math.sin(angleRad)).toFloat()
                )
                drawLine(
                    color = if (i % 6 == 0) AccentPrimary else AppBorderBright,
                    start = start,
                    end = end,
                    strokeWidth = 1.5.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }

        // Texte au centre
        Text(
            text = if (isSpinning) "CALIBRAGE" else "DISPO : ${items.size}",
            color = if (isSpinning) AccentPrimary else TextMedium,
            fontSize = 11.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 1.5.sp
        )

        // Pointeur laser supérieur à 12h
        Canvas(modifier = Modifier.size(260.dp)) {
            val topCenter = Offset(size.width / 2, 4.dp.toPx())
            val pointerPath = Path().apply {
                moveTo(topCenter.x - 8.dp.toPx(), topCenter.y)
                lineTo(topCenter.x + 8.dp.toPx(), topCenter.y)
                lineTo(topCenter.x, topCenter.y + 18.dp.toPx())
                close()
            }
            drawPath(path = pointerPath, color = AccentPrimary)
        }
    }
}