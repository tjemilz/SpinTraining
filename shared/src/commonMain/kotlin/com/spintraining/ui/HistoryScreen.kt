package com.spintraining.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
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
import com.spintraining.data.WorkoutHistoryEntity
import com.spintraining.data.WorkoutRepository
import com.spintraining.model.HistoryStats
import com.spintraining.model.SessionRecord
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime

@Composable
fun HistoryScreen(repository: WorkoutRepository, onBack: () -> Unit) {
    BackHandler(enabled = true) { onBack() }

    val coroutineScope = rememberCoroutineScope()
    val tz = remember { TimeZone.currentSystemDefault() }
    val today = remember { HistoryStats.localDate(nowMs(), tz) }
    val history by repository.observeHistory().collectAsState(initial = null)

    var shownMonth by remember { mutableStateOf(LocalDate(today.year, today.monthNumber, 1)) }
    var selectedDay by remember { mutableStateOf<Int?>(null) }
    var entryToEdit by remember { mutableStateOf<WorkoutHistoryEntity?>(null) }
    var entryToDelete by remember { mutableStateOf<WorkoutHistoryEntity?>(null) }

    val all = history ?: emptyList()
    val records = remember(all) { all.map { SessionRecord(it.completedAt, it.sportType, it.durationSeconds) } }
    val stats = remember(records, shownMonth) { HistoryStats.monthStats(records, shownMonth.year, shownMonth.monthNumber, tz) }
    val streak = remember(all) { HistoryStats.weekStreak(all.map { it.completedAt }, nowMs(), tz) }
    val monthEntries = remember(all, shownMonth, selectedDay) {
        all.filter {
            val d = HistoryStats.localDate(it.completedAt, tz)
            d.year == shownMonth.year && d.monthNumber == shownMonth.monthNumber &&
                (selectedDay == null || d.dayOfMonth == selectedDay)
        }
    }

    fun changeMonth(delta: Int) {
        shownMonth = if (delta > 0) shownMonth.plus(1, DateTimeUnit.MONTH) else shownMonth.minus(1, DateTimeUnit.MONTH)
        selectedDay = null
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            RoundTextButton("←", onClick = onBack)
            Spacer(Modifier.width(12.dp))
            Text("HISTORIQUE", color = TextHigh, fontSize = 16.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
        }

        if (history != null && all.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                Text(
                    "Aucune séance terminée pour l'instant.\nLance la roue et termine ta première séance : elle apparaîtra ici.",
                    color = TextMuted,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    textAlign = TextAlign.Center
                )
            }
            return@Column
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    StatTile("SÉANCES", "${stats.sessions}", Modifier.weight(1f), hint = monthName(shownMonth.monthNumber))
                    StatTile("TEMPS", formatDuration(stats.totalSeconds), Modifier.weight(1f), hint = "au total")
                    StatTile("SÉRIE", "$streak", Modifier.weight(1f), hint = if (streak > 1) "semaines" else "semaine")
                }
            }
            if (stats.perSport.isNotEmpty()) {
                item { SportBreakdown(stats.perSport, stats.sessions) }
            }
            item {
                MonthCalendar(
                    month = shownMonth,
                    today = today,
                    trainingDays = stats.trainingDays,
                    selectedDay = selectedDay,
                    onSelectDay = { day -> selectedDay = if (selectedDay == day) null else day },
                    onPrevious = { changeMonth(-1) },
                    onNext = { changeMonth(1) }
                )
            }
            item {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
                    Text(
                        text = selectedDay?.let { formatDayTitle(LocalDate(shownMonth.year, shownMonth.monthNumber, it)).uppercase() }
                            ?: "SÉANCES DE ${monthName(shownMonth.monthNumber).uppercase()}",
                        color = AccentPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.sp,
                        modifier = Modifier.weight(1f)
                    )
                    if (selectedDay != null) {
                        TextButton(onClick = { selectedDay = null }) {
                            Text("TOUT LE MOIS", color = TextMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            if (monthEntries.isEmpty()) {
                item { Text("Aucune séance sur cette période.", color = TextMuted, fontSize = 13.sp) }
            }
            items(monthEntries, key = { it.id }) { entry ->
                HistoryRow(
                    entry = entry,
                    tz = tz,
                    onClick = { entryToEdit = entry },
                    onDelete = { entryToDelete = entry }
                )
            }
            item {
                Text(
                    "Touche une séance pour noter ton ressenti.",
                    color = TextMuted,
                    fontSize = 11.sp,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center
                )
            }
        }
    }

    entryToEdit?.let { entry ->
        FeedbackDialog(
            entry = entry,
            onDismiss = { entryToEdit = null },
            onSave = { rpe, note ->
                entryToEdit = null
                coroutineScope.launch { repository.updateHistoryFeedback(entry.id, rpe, note) }
            }
        )
    }

    entryToDelete?.let { entry ->
        AlertDialog(
            onDismissRequest = { entryToDelete = null },
            containerColor = AppSurface,
            title = { Text("RETIRER DE L'HISTORIQUE ?", color = TextHigh, fontSize = 15.sp, fontWeight = FontWeight.Black) },
            text = {
                Text(
                    "« ${entry.workoutName.ifBlank { "Séance" }} » ne sera plus comptée dans tes statistiques et redeviendra disponible dans la roue si elle est dans ton cycle.",
                    color = TextMedium,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        entryToDelete = null
                        coroutineScope.launch { repository.deleteHistoryEntry(entry.id) }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentDanger),
                    shape = ShapeButton
                ) { Text("RETIRER", color = TextHigh, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { entryToDelete = null }) { Text("ANNULER", color = TextMedium) }
            }
        )
    }
}

@Composable
private fun SportBreakdown(perSport: Map<com.spintraining.model.SportType?, Int>, total: Int) {
    val sorted = perSport.entries.sortedByDescending { it.value }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(AppSurface, ShapeCard)
            .border(1.dp, AppBorder, ShapeCard)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(Modifier.fillMaxWidth().height(10.dp).clip(ShapePill)) {
            sorted.forEach { (sport, count) ->
                Box(Modifier.weight(count.toFloat() / total).fillMaxHeight().background(sportColor(sport)))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            sorted.forEach { (sport, count) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(sportColor(sport)))
                    Spacer(Modifier.width(6.dp))
                    Text("${sport?.tag ?: "?"} $count", color = TextMedium, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun MonthCalendar(
    month: LocalDate,
    today: LocalDate,
    trainingDays: Map<Int, List<com.spintraining.model.SportType?>>,
    selectedDay: Int?,
    onSelectDay: (Int) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit
) {
    val daysInMonth = month.plus(1, DateTimeUnit.MONTH).minus(1, DateTimeUnit.DAY).dayOfMonth
    val leadingBlanks = month.dayOfWeek.isoDayNumber - 1
    val isCurrentOrFuture = month.year > today.year || (month.year == today.year && month.monthNumber >= today.monthNumber)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(AppSurface, ShapeCard)
            .border(1.dp, AppBorder, ShapeCard)
            .padding(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            RoundTextButton("‹", onClick = onPrevious)
            Text(
                "${monthName(month.monthNumber).replaceFirstChar { it.uppercase() }} ${month.year}",
                color = TextHigh,
                fontSize = 15.sp,
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f)
            )
            RoundTextButton("›", enabled = !isCurrentOrFuture, onClick = onNext)
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth()) {
            WEEKDAY_INITIALS.forEach {
                Text(it, color = TextMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
            }
        }
        Spacer(Modifier.height(6.dp))
        val cells = List(leadingBlanks) { null } + (1..daysInMonth).toList()
        cells.chunked(7).forEach { week ->
            Row(Modifier.fillMaxWidth()) {
                week.forEach { day ->
                    Box(Modifier.weight(1f).aspectRatio(1f).padding(2.dp), contentAlignment = Alignment.Center) {
                        if (day != null) {
                            val sports = trainingDays[day].orEmpty()
                            val isToday = month.year == today.year && month.monthNumber == today.monthNumber && day == today.dayOfMonth
                            val isSelected = day == selectedDay
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(ShapeButton)
                                    .background(if (isSelected) AccentPrimaryDim else androidx.compose.ui.graphics.Color.Transparent)
                                    .border(1.dp, if (isToday) AccentPrimary else androidx.compose.ui.graphics.Color.Transparent, ShapeButton)
                                    .clickable(enabled = sports.isNotEmpty()) { onSelectDay(day) },
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    "$day",
                                    color = if (sports.isNotEmpty()) TextHigh else TextMuted,
                                    fontSize = 13.sp,
                                    fontWeight = if (sports.isNotEmpty()) FontWeight.Black else FontWeight.Normal
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.height(8.dp)) {
                                    sports.take(3).forEach { sport ->
                                        Box(Modifier.padding(top = 2.dp).size(6.dp).clip(CircleShape).background(sportColor(sport)))
                                    }
                                }
                            }
                        }
                    }
                }
                repeat(7 - week.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun HistoryRow(entry: WorkoutHistoryEntity, tz: TimeZone, onClick: () -> Unit, onDelete: () -> Unit) {
    val dateTime = remember(entry.completedAt) { Instant.fromEpochMilliseconds(entry.completedAt).toLocalDateTime(tz) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(ShapeCard)
            .background(AppSurface)
            .border(1.dp, AppBorder, ShapeCard)
            .clickable(onClick = onClick)
            .padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.width(4.dp).height(40.dp).clip(ShapePill).background(sportColor(entry.sportType)))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(formatSessionDate(dateTime), color = TextMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text(entry.workoutName.ifBlank { "Séance supprimée" }, color = TextHigh, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    listOfNotNull(entry.sportType?.tag, entry.category.ifBlank { null }).joinToString(" • "),
                    color = TextMedium,
                    fontSize = 12.sp
                )
                entry.durationSeconds?.let { Text(formatDuration(it.toLong()), color = TextMedium, fontSize = 12.sp) }
                entry.rpe?.let {
                    Text(
                        "RPE $it",
                        color = AppBackground,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.background(rpeColor(it), ShapePill).padding(horizontal = 6.dp, vertical = 1.dp)
                    )
                }
            }
            if (entry.note.isNotBlank()) {
                Text(entry.note, color = TextMuted, fontSize = 12.sp, maxLines = 2, modifier = Modifier.padding(top = 2.dp))
            }
        }
        IconButton(onClick = onDelete, modifier = Modifier.size(40.dp)) {
            Text("✕", color = AccentDanger, fontSize = 14.sp, fontWeight = FontWeight.Black)
        }
    }
}

@Composable
private fun FeedbackDialog(entry: WorkoutHistoryEntity, onDismiss: () -> Unit, onSave: (Int?, String) -> Unit) {
    var rpe by remember { mutableStateOf(entry.rpe) }
    var note by remember { mutableStateOf(entry.note) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AppSurface,
        title = { Text(entry.workoutName.ifBlank { "Séance" }.uppercase(), color = TextHigh, fontSize = 15.sp, fontWeight = FontWeight.Black) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("RESSENTI (1 à 10)", color = TextMuted, fontSize = 11.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                RpeSelector(value = rpe, onChange = { rpe = it })
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(1_000) },
                    label = { Text("Note") },
                    minLines = 2,
                    maxLines = 5,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    colors = appTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(rpe, note) },
                colors = ButtonDefaults.buttonColors(containerColor = AccentPrimary),
                shape = ShapeButton
            ) { Text("ENREGISTRER", color = TextHigh, fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("ANNULER", color = TextMedium) }
        }
    )
}

@Composable
internal fun RoundTextButton(symbol: String, enabled: Boolean = true, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(AppSurface)
            .border(1.dp, AppBorder, CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(symbol, color = if (enabled) TextHigh else TextMuted.copy(alpha = 0.4f), fontSize = 18.sp, fontWeight = FontWeight.Black)
    }
}
