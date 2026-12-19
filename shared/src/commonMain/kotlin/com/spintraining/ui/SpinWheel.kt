package com.spintraining.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spintraining.data.WorkoutEntity
import kotlin.random.Random

private val WHEEL_RADIUS = 120.dp
private const val HUB_RATIO = 0.34f
private const val LABEL_START = 0.40f
private const val LABEL_END = 0.82f
private const val MAX_LABELED_SEGMENTS = 12

private val CATEGORY_PALETTE = listOf(
    Color(0xFFB8461C),
    Color(0xFF2F6F8F),
    Color(0xFF6B4FA0),
    Color(0xFF2F7D5B),
    Color(0xFF9C3D5E),
    Color(0xFF8A6D1F),
    Color(0xFF3C5A9A),
    Color(0xFF5E6B2B)
)

@Composable
fun SpinWheel(
    items: List<WorkoutEntity>,
    isSpinning: Boolean,
    onSpinFinished: (WorkoutEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val hapticManager = rememberAppHapticManager()
    val rotation = remember { Animatable(0f) }

    // Une teinte par catégorie (ordre alphabétique stable) pour repérer d'un coup d'œil le type de séance
    val categoryColors = remember(items) {
        val categories = items.map { it.category }.distinct().sorted()
        items.map { CATEGORY_PALETTE[categories.indexOf(it.category) % CATEGORY_PALETTE.size] }
    }
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val labels = remember(items, density) {
        if (items.size > MAX_LABELED_SEGMENTS) emptyList()
        else {
            val maxWidthPx = with(density) { (WHEEL_RADIUS * (LABEL_END - LABEL_START)).roundToPx() }
            items.map {
                textMeasurer.measure(
                    text = it.name,
                    style = TextStyle(color = TextHigh, fontSize = if (items.size > 8) 9.sp else 10.sp, fontWeight = FontWeight.Bold),
                    overflow = TextOverflow.Ellipsis,
                    maxLines = 1,
                    constraints = Constraints(maxWidth = maxWidthPx)
                )
            }
        }
    }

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
        Canvas(modifier = Modifier.size(WHEEL_RADIUS * 2)) {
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
                            color = categoryColors[index],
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

                    // Noms centrés dans chaque secteur, retournés sur la moitié gauche pour rester lisibles
                    labels.forEachIndexed { index, label ->
                        val midAngle = index * sliceAngle + sliceAngle / 2f
                        val screenAngle = ((rotation.value + midAngle) % 360f + 360f) % 360f
                        val labelCenter = Offset(center.x + radius * (LABEL_START + LABEL_END) / 2f, center.y)
                        rotate(midAngle, pivot = center) {
                            rotate(if (screenAngle in 90f..270f) 180f else 0f, pivot = labelCenter) {
                                drawText(
                                    textLayoutResult = label,
                                    topLeft = Offset(labelCenter.x - label.size.width / 2f, labelCenter.y - label.size.height / 2f)
                                )
                            }
                        }
                    }
                }
            }

            // 3. Moyeu central
            drawCircle(
                color = AppBackground,
                radius = radius * HUB_RATIO,
                center = center
            )
            drawCircle(
                color = if (isSpinning) AccentPrimary else AppBorderBright,
                radius = radius * HUB_RATIO,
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
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = if (isSpinning) "···" else "${items.size}",
                color = if (isSpinning) AccentPrimary else TextHigh,
                fontSize = 18.sp,
                fontWeight = FontWeight.Black
            )
            Text("DISPO", color = TextMuted, fontSize = 8.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
        }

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