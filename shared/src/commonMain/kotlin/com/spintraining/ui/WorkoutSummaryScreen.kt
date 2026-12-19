package com.spintraining.ui

import com.spintraining.model.InputSanitizer
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spintraining.data.WorkoutEntity
import com.spintraining.data.WorkoutHistoryEntity
import com.spintraining.data.WorkoutRepository
import com.spintraining.model.HistoryStats
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone

/** Shown right after "Terminer": the session is already saved, this screen only adds feedback. */
@Composable
fun WorkoutSummaryScreen(
    repository: WorkoutRepository,
    historyId: Long,
    workout: WorkoutEntity,
    completedBlocks: Int,
    totalBlocks: Int,
    onDone: () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    var entry by remember { mutableStateOf<WorkoutHistoryEntity?>(null) }
    var streak by remember { mutableStateOf(0) }
    var rpe by remember { mutableStateOf<Int?>(null) }
    var note by remember { mutableStateOf("") }

    LaunchedEffect(historyId) {
        entry = repository.getHistoryEntry(historyId)
        val timestamps = repository.observeHistory().first().map { it.completedAt }
        streak = HistoryStats.weekStreak(timestamps, nowMs(), TimeZone.currentSystemDefault())
    }

    fun finish() {
        coroutineScope.launch {
            if (rpe != null || note.isNotBlank()) repository.updateHistoryFeedback(historyId, rpe, note)
            onDone()
        }
    }

    BackHandler(enabled = true) { finish() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier.size(72.dp).clip(ShapePill).background(AccentSuccess.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, tint = AccentSuccess, modifier = Modifier.size(40.dp))
                }
                ConfettiBurst(trigger = historyId, modifier = Modifier.matchParentSize())
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("SÉANCE TERMINÉE", color = AccentSuccess, fontSize = 13.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                Spacer(Modifier.height(6.dp))
                Text(workout.name, color = TextHigh, fontSize = 22.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
                Text(
                    "${workout.sportType.displayName} • ${workout.category}",
                    color = TextMuted,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                val duration = entry?.durationSeconds
                StatTile(
                    label = "DURÉE",
                    value = duration?.let { formatDuration(it.toLong()) } ?: "—",
                    hint = "prévu ${workout.durationMinutes} min",
                    modifier = Modifier.weight(1f)
                )
                StatTile(label = "BLOCS", value = "$completedBlocks/$totalBlocks", hint = "validés", modifier = Modifier.weight(1f))
                StatTile(
                    label = "SÉRIE",
                    value = "$streak",
                    hint = if (streak > 1) "semaines" else "semaine",
                    modifier = Modifier.weight(1f)
                )
            }

            Column(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text("RESSENTI", color = TextHigh, fontSize = 12.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                    Spacer(Modifier.width(8.dp))
                    Text("facultatif · effort de 1 à 10", color = TextMuted, fontSize = 11.sp)
                }
                Spacer(Modifier.height(10.dp))
                RpeSelector(value = rpe, onChange = { rpe = it })
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it.take(InputSanitizer.MAX_NOTE) },
                label = { Text("Note (facultatif)") },
                placeholder = { Text("Charges, sensations, à retenir…", color = TextMuted) },
                minLines = 2,
                maxLines = 5,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                colors = appTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
        }

        Button(
            onClick = { finish() },
            colors = ButtonDefaults.buttonColors(containerColor = AccentPrimary),
            shape = ShapeButton,
            modifier = Modifier.fillMaxWidth().padding(16.dp).height(54.dp)
        ) {
            Text("RETOUR À L'ACCUEIL", color = TextHigh, fontSize = 14.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
        }
    }
}

@Composable
internal fun StatTile(label: String, value: String, modifier: Modifier = Modifier, hint: String? = null) {
    Column(
        modifier = modifier
            .background(AppSurface, ShapeCard)
            .border(1.dp, AppBorder, ShapeCard)
            .padding(vertical = 12.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
        Spacer(Modifier.height(4.dp))
        Text(value, color = TextHigh, fontSize = 20.sp, fontWeight = FontWeight.Black)
        if (hint != null) Text(hint, color = TextMuted, fontSize = 10.sp)
    }
}

/** 1-10 effort scale; tapping the selected value again clears it. */
@Composable
internal fun RpeSelector(value: Int?, onChange: (Int?) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(1..5, 6..10).forEach { range ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                range.forEach { n ->
                    val selected = value == n
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(ShapeButton)
                            .background(if (selected) rpeColor(n) else AppSurface)
                            .border(1.dp, if (selected) rpeColor(n) else AppBorder, ShapeButton)
                            .clickable { onChange(if (selected) null else n) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("$n", color = if (selected) AppBackground else TextMedium, fontSize = 15.sp, fontWeight = FontWeight.Black)
                    }
                }
            }
        }
        Text(
            text = value?.let { rpeLabel(it) } ?: " ",
            color = value?.let { rpeColor(it) } ?: TextMuted,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

internal fun rpeColor(rpe: Int) = when {
    rpe <= 4 -> AccentSuccess
    rpe <= 7 -> androidx.compose.ui.graphics.Color(0xFFF59E0B)
    else -> AccentDanger
}
