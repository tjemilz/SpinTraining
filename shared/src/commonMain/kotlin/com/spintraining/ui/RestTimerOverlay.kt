package com.spintraining.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spintraining.data.RestTimer
import com.spintraining.model.ExerciseBlock
import kotlinx.coroutines.delay
import kotlinx.datetime.Clock

internal fun nowMs(): Long = Clock.System.now().toEpochMilliseconds()

private const val ADJUST_STEP_SECONDS = 15

/**
 * Full-screen rest countdown. Remaining time is derived from the wall clock (not from ticks),
 * so it stays correct after the app was backgrounded or restored.
 */
@Composable
fun RestTimerOverlay(
    rest: RestTimer,
    nextBlock: ExerciseBlock?,
    onChange: (RestTimer) -> Unit,
    onFinish: () -> Unit
) {
    val haptics = rememberAppHapticManager()
    var now by remember { mutableStateOf(nowMs()) }

    LaunchedEffect(rest.endsAtMs) {
        while (true) {
            now = nowMs()
            if (now >= rest.endsAtMs) break
            delay(100)
        }
    }

    val remainingMs = (rest.endsAtMs - now).coerceAtLeast(0)
    val remainingSeconds = ((remainingMs + 999) / 1000).toInt()
    val isOver = remainingMs == 0L

    LaunchedEffect(remainingSeconds) {
        if (remainingSeconds in 1..3) haptics.perform(HapticType.CLICK)
    }
    LaunchedEffect(isOver) {
        if (isOver) {
            haptics.perform(HapticType.WINNER)
            delay(700)
            onFinish()
        }
    }

    KeepScreenOn()
    BackHandler(enabled = true) { onFinish() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground.copy(alpha = 0.97f))
            // Bloque les clics vers l'écran de séance en dessous.
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
            .safeDrawingPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = if (isOver) "C'EST REPARTI !" else "REPOS",
                color = if (isOver) AccentSuccess else TextMedium,
                fontSize = 16.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 3.sp
            )
            Spacer(Modifier.height(24.dp))

            val fraction = if (rest.totalSeconds > 0) {
                (remainingMs.toFloat() / (rest.totalSeconds * 1000f)).coerceIn(0f, 1f)
            } else 0f
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(260.dp)) {
                Canvas(Modifier.fillMaxSize()) {
                    val stroke = 14.dp.toPx()
                    val inset = stroke / 2
                    val arcSize = Size(size.width - stroke, size.height - stroke)
                    drawArc(AppSurfaceElevated, 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(stroke))
                    drawArc(
                        color = if (remainingSeconds <= 3) AccentSuccess else AccentPrimary,
                        startAngle = -90f,
                        sweepAngle = 360f * fraction,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(stroke, cap = StrokeCap.Round)
                    )
                }
                Text(
                    text = formatClock(remainingSeconds),
                    color = TextHigh,
                    fontSize = 68.sp,
                    fontWeight = FontWeight.Black
                )
            }

            Spacer(Modifier.height(28.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = {
                        val endsAt = rest.endsAtMs - ADJUST_STEP_SECONDS * 1000
                        onChange(rest.copy(endsAtMs = endsAt.coerceAtLeast(nowMs())))
                    },
                    enabled = !isOver,
                    shape = ShapeButton,
                    modifier = Modifier.weight(1f).height(56.dp)
                ) { Text("−${ADJUST_STEP_SECONDS}s", color = TextHigh, fontSize = 18.sp, fontWeight = FontWeight.Bold) }
                OutlinedButton(
                    onClick = {
                        onChange(
                            RestTimer(
                                endsAtMs = rest.endsAtMs + ADJUST_STEP_SECONDS * 1000,
                                totalSeconds = rest.totalSeconds + ADJUST_STEP_SECONDS
                            )
                        )
                    },
                    enabled = !isOver,
                    shape = ShapeButton,
                    modifier = Modifier.weight(1f).height(56.dp)
                ) { Text("+${ADJUST_STEP_SECONDS}s", color = TextHigh, fontSize = 18.sp, fontWeight = FontWeight.Bold) }
            }
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = onFinish,
                colors = ButtonDefaults.buttonColors(containerColor = AccentPrimary),
                shape = ShapeButton,
                modifier = Modifier.fillMaxWidth().height(56.dp)
            ) { Text("PASSER LE REPOS", color = TextHigh, fontSize = 15.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp) }

            if (nextBlock != null) {
                Spacer(Modifier.height(32.dp))
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(AppSurface, ShapeCard)
                        .border(1.dp, AppBorder, ShapeCard)
                        .padding(16.dp)
                ) {
                    Text(
                        text = "ENSUITE • ${nextBlock.phase.uppercase()}",
                        color = AccentPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.sp
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(nextBlock.title, color = TextHigh, fontSize = 18.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    if (nextBlock.details.isNotBlank()) {
                        Text(nextBlock.details, color = TextMedium, fontSize = 13.sp, textAlign = TextAlign.Center, maxLines = 3)
                    }
                }
            }
        }
    }
}

private fun formatClock(totalSeconds: Int): String {
    val m = totalSeconds / 60
    val s = totalSeconds % 60
    return "$m:${s.toString().padStart(2, '0')}"
}
