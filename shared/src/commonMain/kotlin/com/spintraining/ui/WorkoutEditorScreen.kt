package com.spintraining.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spintraining.data.WorkoutEntity
import com.spintraining.data.WorkoutRepository
import com.spintraining.model.ExerciseBlock
import com.spintraining.model.ExerciseHelper
import com.spintraining.model.SportType
import com.spintraining.model.WorkoutTextParser
import kotlinx.coroutines.launch

private enum class EntryMode { TEXT, BLOCKS }

private const val DEFAULT_CATEGORY = "Général"
private const val DEFAULT_DURATION = 45
private val DURATION_PRESETS = listOf(20, 30, 45, 60, 90)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorkoutEditorScreen(
    repository: WorkoutRepository,
    sportType: SportType,
    initialWorkout: WorkoutEntity?,
    onDismiss: () -> Unit,
    onConfirm: (id: Long, name: String, category: String, duration: Int, exercises: List<ExerciseBlock>) -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    val haptics = rememberAppHapticManager()
    val scrollState = rememberScrollState()
    val isEditing = initialWorkout != null

    val initialExercises = remember(initialWorkout) {
        initialWorkout?.let { ExerciseHelper.decode(it.detailsJson) } ?: emptyList()
    }
    val initialName = initialWorkout?.name ?: ""
    val initialCategory = initialWorkout?.category ?: DEFAULT_CATEGORY
    val initialDuration = initialWorkout?.durationMinutes ?: DEFAULT_DURATION

    // --- Infos générales ---
    var name by remember { mutableStateOf(initialName) }
    var nameError by remember { mutableStateOf(false) }

    val workoutCategories = remember { mutableStateListOf<String>() }
    val exerciseCategories = remember { mutableStateListOf<String>() }
    var selectedCategory by remember { mutableStateOf(initialCategory.takeIf { it != DEFAULT_CATEGORY }) }
    var customCategoryMode by remember { mutableStateOf(false) }
    var customCategory by remember { mutableStateOf("") }

    var selectedDuration by remember { mutableStateOf(initialDuration.takeIf { it in DURATION_PRESETS }) }
    var customDuration by remember { mutableStateOf(if (initialDuration in DURATION_PRESETS) "" else initialDuration.toString()) }

    LaunchedEffect(sportType) {
        val saved = repository.getCustomCategories(sportType)
        workoutCategories.clear()
        workoutCategories.addAll(saved)
        // Une catégorie supprimée des réglages doit rester visible et sélectionnée sur la séance qui l'utilise.
        selectedCategory?.let { if (it !in workoutCategories) workoutCategories.add(it) }

        exerciseCategories.clear()
        exerciseCategories.addAll(repository.getCustomExerciseCategories(sportType))
    }

    // --- Exercices ---
    var mode by remember { mutableStateOf(if (initialExercises.isEmpty()) EntryMode.TEXT else EntryMode.BLOCKS) }
    var rawText by remember { mutableStateOf(TextFieldValue("")) }
    val exerciseList = remember { mutableStateListOf<ExerciseBlock>().apply { addAll(initialExercises) } }
    val blockForm = remember { BlockFormState() }

    val parsedText = remember(rawText.text, exerciseCategories.toList()) {
        WorkoutTextParser.parse(rawText.text, exerciseCategories)
    }

    fun currentCategory(): String =
        if (customCategoryMode) customCategory.trim().ifBlank { DEFAULT_CATEGORY }
        else selectedCategory ?: DEFAULT_CATEGORY

    fun currentDuration(): Int =
        selectedDuration ?: customDuration.toIntOrNull()?.coerceIn(1, 600) ?: DEFAULT_DURATION

    // Un bloc rempli mais pas encore ajouté compte comme ajouté : rien n'est perdu à l'enregistrement.
    fun currentExercises(): List<ExerciseBlock> = when (mode) {
        EntryMode.TEXT -> parsedText.blocks
        EntryMode.BLOCKS -> {
            val pending = blockForm.toBlockOrNull()
            val index = blockForm.editingIndex
            when {
                pending == null -> exerciseList.toList()
                index != null && index in exerciseList.indices -> exerciseList.toMutableList().also { it[index] = pending }
                else -> exerciseList + pending
            }
        }
    }

    fun hasChanges(): Boolean =
        name.trim() != initialName ||
            currentCategory() != initialCategory ||
            currentDuration() != initialDuration ||
            currentExercises() != initialExercises

    fun switchMode(target: EntryMode) {
        if (target == mode) return
        if (target == EntryMode.BLOCKS) {
            exerciseList.clear()
            exerciseList.addAll(parsedText.blocks)
        } else {
            val all = currentExercises()
            exerciseList.clear()
            exerciseList.addAll(all)
            blockForm.reset()
            val text = WorkoutTextParser.format(all)
            rawText = TextFieldValue(text, TextRange(text.length))
        }
        mode = target
    }

    fun save() {
        if (name.isBlank()) {
            nameError = true
            coroutineScope.launch { scrollState.animateScrollTo(0) }
            return
        }
        val category = currentCategory()
        if (category != DEFAULT_CATEGORY && category !in workoutCategories) {
            val updated = workoutCategories + category
            coroutineScope.launch { repository.saveCustomCategories(sportType, updated) }
        }
        haptics.perform(HapticType.SUCCESS)
        onConfirm(initialWorkout?.id ?: 0L, name.trim(), category, currentDuration(), currentExercises())
    }

    var showDiscardDialog by remember { mutableStateOf(false) }
    fun requestClose() {
        if (hasChanges()) showDiscardDialog = true else onDismiss()
    }

    BackHandler(enabled = true) { requestClose() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        // Barre supérieure : fermer / titre / enregistrer, toujours visible même clavier ouvert
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(AppSurface)
                    .border(1.dp, AppBorder, CircleShape)
                    .clickable { requestClose() },
                contentAlignment = Alignment.Center
            ) {
                Text("✕", color = TextHigh, fontSize = 16.sp, fontWeight = FontWeight.Black)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = if (isEditing) "MODIFIER LA SÉANCE" else "NOUVELLE SÉANCE",
                    color = TextHigh,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp
                )
                Text(sportType.displayName, color = TextMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
            Button(
                onClick = { save() },
                colors = ButtonDefaults.buttonColors(containerColor = AccentPrimary),
                shape = ShapeButton,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Text("ENREGISTRER", color = TextHigh, fontSize = 12.sp, fontWeight = FontWeight.Black)
            }
        }
        HorizontalDivider(color = AppBorder, thickness = 1.dp)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    if (it.isNotBlank()) nameError = false
                },
                label = { Text("Nom de la séance") },
                placeholder = { Text("ex : Pecs & triceps force", color = TextMuted) },
                isError = nameError,
                supportingText = if (nameError) {
                    { Text("Donne un nom à ta séance pour l'enregistrer", color = AccentDanger) }
                } else null,
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                colors = appTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            // Catégorie : un seul choix, ou saisie libre via « + Autre »
            Section(title = "CATÉGORIE", hint = "facultatif") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    workoutCategories.forEach { cat ->
                        ChoiceChip(
                            label = cat,
                            selected = !customCategoryMode && selectedCategory == cat,
                            onClick = {
                                customCategoryMode = false
                                selectedCategory = if (selectedCategory == cat) null else cat
                            }
                        )
                    }
                    ChoiceChip(
                        label = "+ Autre",
                        selected = customCategoryMode,
                        accent = true,
                        onClick = { customCategoryMode = !customCategoryMode }
                    )
                }
                if (customCategoryMode) {
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = customCategory,
                        onValueChange = { customCategory = it },
                        label = { Text("Nouvelle catégorie") },
                        supportingText = { Text("Elle sera ajoutée à ta liste", color = TextMuted) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                        colors = appTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Section(title = "DURÉE", hint = "minutes") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DURATION_PRESETS.forEach { minutes ->
                        ChoiceChip(
                            label = "$minutes",
                            selected = selectedDuration == minutes,
                            onClick = { selectedDuration = minutes }
                        )
                    }
                    ChoiceChip(
                        label = if (selectedDuration == null && customDuration.isNotBlank()) "$customDuration" else "Autre",
                        selected = selectedDuration == null,
                        accent = true,
                        onClick = { selectedDuration = null }
                    )
                }
                if (selectedDuration == null) {
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = customDuration,
                        onValueChange = { input -> customDuration = input.filter { it.isDigit() }.take(3) },
                        label = { Text("Durée (min)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = appTextFieldColors(),
                        modifier = Modifier.width(160.dp)
                    )
                }
            }

            Section(title = "EXERCICES", hint = "${currentExercises().size} bloc(s)") {
                ModeToggle(mode = mode, onSelect = { switchMode(it) })
                Spacer(Modifier.height(12.dp))
                when (mode) {
                    EntryMode.TEXT -> TextEntry(
                        value = rawText,
                        onValueChange = { rawText = it },
                        sportType = sportType,
                        phases = exerciseCategories,
                        parsedBlocks = parsedText.blocks,
                        ignoredLines = parsedText.ignoredLines
                    )
                    EntryMode.BLOCKS -> BlocksEntry(
                        exerciseList = exerciseList,
                        form = blockForm,
                        phases = exerciseCategories,
                        onAddPhase = { phase ->
                            if (phase !in exerciseCategories) {
                                exerciseCategories.add(phase)
                                val updated = exerciseCategories.toList()
                                coroutineScope.launch { repository.saveCustomExerciseCategories(sportType, updated) }
                            }
                        }
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            containerColor = AppSurface,
            title = { Text("QUITTER SANS ENREGISTRER ?", color = TextHigh, fontSize = 15.sp, fontWeight = FontWeight.Black) },
            text = { Text("Tes modifications seront perdues.", color = TextMedium, fontSize = 13.sp) },
            confirmButton = {
                Button(
                    onClick = {
                        showDiscardDialog = false
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentDanger),
                    shape = ShapeButton
                ) { Text("QUITTER", color = TextHigh, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) {
                    Text("CONTINUER L'ÉDITION", color = TextMedium)
                }
            }
        )
    }
}

// ---------------------------------------------------------------------------
// Saisie rapide en texte
// ---------------------------------------------------------------------------

@Composable
private fun TextEntry(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    sportType: SportType,
    phases: List<String>,
    parsedBlocks: List<ExerciseBlock>,
    ignoredLines: List<Int>
) {
    val focusRequester = remember { FocusRequester() }
    // La ligne en cours de frappe (ex. « Série: » juste inséré) n'est pas encore une erreur.
    val cursorLine = value.text.take(value.selection.end).count { it == '\n' }
    val warnedLines = ignoredLines.filter { it != cursorLine }

    Text(
        text = buildAnnotatedString {
            append("Une ligne = un bloc. Seul le titre est obligatoire :\n")
            withStyle(SpanStyle(color = AccentPrimary, fontWeight = FontWeight.Bold)) { append("Phase: ") }
            withStyle(SpanStyle(color = TextHigh, fontWeight = FontWeight.Bold)) { append("titre") }
            withStyle(SpanStyle(color = TextMuted)) { append(" | ") }
            append("détail")
            withStyle(SpanStyle(color = TextMuted)) { append(" | ") }
            append("repos")
        },
        color = TextMedium,
        fontSize = 12.sp,
        lineHeight = 17.sp
    )

    Spacer(Modifier.height(10.dp))
    Text("Touche une phase pour commencer une ligne :", color = TextMuted, fontSize = 11.sp)
    Spacer(Modifier.height(6.dp))
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        phases.forEach { phase ->
            ChoiceChip(
                label = phase,
                selected = false,
                onClick = {
                    onValueChange(insertPhaseLine(value, phase))
                    focusRequester.requestFocus()
                }
            )
        }
    }

    Spacer(Modifier.height(10.dp))
    OutlinedTextField(
        value = value,
        onValueChange = { if (it.text.length <= WorkoutTextParser.MAX_INPUT_CHARS) onValueChange(it) },
        placeholder = { Text(textExample(sportType), color = TextMuted, fontSize = 13.sp, lineHeight = 19.sp) },
        textStyle = LocalTextStyle.current.copy(fontSize = 14.sp, lineHeight = 21.sp),
        minLines = 6,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        colors = appTextFieldColors(),
        modifier = Modifier.fillMaxWidth().focusRequester(focusRequester)
    )

    if (parsedBlocks.isNotEmpty() || warnedLines.isNotEmpty()) {
        Spacer(Modifier.height(14.dp))
        Text(
            text = "APERÇU",
            color = AccentPrimary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 1.sp
        )
        Spacer(Modifier.height(6.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(AppSurface, ShapeCard)
                .border(1.dp, AppBorder, ShapeCard)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            parsedBlocks.forEachIndexed { index, block -> BlockSummary(index, block) }
            if (warnedLines.isNotEmpty()) {
                val lineNumbers = warnedLines.take(5).joinToString(", ") { "${it + 1}" } + if (warnedLines.size > 5) "…" else ""
                Text(
                    text = if (parsedBlocks.size >= WorkoutTextParser.MAX_BLOCKS) {
                        "⚠ Limite de ${WorkoutTextParser.MAX_BLOCKS} blocs atteinte : lignes suivantes ignorées"
                    } else {
                        "⚠ Ligne(s) $lineNumbers ignorée(s) : il manque le titre après « : »"
                    },
                    color = AccentDanger,
                    fontSize = 11.sp
                )
            }
        }
    }
}

/** Starts a new "Phase: " line at the cursor (reusing the current line if it is empty). */
private fun insertPhaseLine(value: TextFieldValue, phase: String): TextFieldValue {
    val text = value.text
    val cursor = value.selection.end.coerceIn(0, text.length)
    val lineStart = text.lastIndexOf('\n', cursor - 1) + 1
    val lineEnd = text.indexOf('\n', cursor).let { if (it == -1) text.length else it }
    val prefix = "$phase: "

    return if (text.substring(lineStart, lineEnd).isBlank()) {
        val newText = text.substring(0, lineStart) + prefix + text.substring(lineEnd)
        TextFieldValue(newText, TextRange(lineStart + prefix.length))
    } else {
        val insertion = "\n$prefix"
        val newText = text.substring(0, lineEnd) + insertion + text.substring(lineEnd)
        TextFieldValue(newText, TextRange(lineEnd + insertion.length))
    }
}

private fun textExample(sport: SportType): String = when (sport) {
    SportType.NATATION -> "Échauffement: 400m 4 nages | 60s\nSérie: 4x100m crawl | 1 souple, 2 allures | 30s\nRécupération: 200m souple"
    SportType.MUSCULATION -> "Échauffement: Dips légers | 2x12 | 45s\nPrincipal: Développé couché | 4x8 @ 80kg | 1min30\nFinisher: Écartés poulie | 3x15 | 45s"
    SportType.COURSE -> "Échauffement: 15 min footing\nFractionné: 10x400m | allure VMA | 1min\nRetour au calme: 10 min souple"
    SportType.AUTRE -> "Échauffement: 5 min corde à sauter\nCircuit: 5 tours | 10 burpees, 15 squats | 1min\nRécupération: Étirements 10 min"
}

// ---------------------------------------------------------------------------
// Saisie bloc par bloc
// ---------------------------------------------------------------------------

private class BlockFormState {
    var editingIndex by mutableStateOf<Int?>(null)
    var phase by mutableStateOf(WorkoutTextParser.DEFAULT_PHASE)
    var title by mutableStateOf("")
    var details by mutableStateOf("")
    var rest by mutableStateOf("")

    fun toBlockOrNull(): ExerciseBlock? {
        if (title.isBlank()) return null
        return ExerciseBlock(
            phase = phase.trim().ifBlank { WorkoutTextParser.DEFAULT_PHASE },
            title = title.trim(),
            details = details.trim(),
            restSeconds = parsedRest()?.takeIf { it > 0 }
        )
    }

    fun parsedRest(): Int? = rest.trim().let { WorkoutTextParser.parseRest(it) ?: it.toIntOrNull() }

    fun load(index: Int, block: ExerciseBlock) {
        editingIndex = index
        phase = block.phase
        title = block.title
        details = block.details
        rest = block.restSeconds?.let { WorkoutTextParser.formatRest(it) } ?: ""
    }

    fun reset() {
        editingIndex = null
        phase = WorkoutTextParser.DEFAULT_PHASE
        title = ""
        details = ""
        rest = ""
    }
}

@Composable
private fun BlocksEntry(
    exerciseList: MutableList<ExerciseBlock>,
    form: BlockFormState,
    phases: List<String>,
    onAddPhase: (String) -> Unit
) {
    var showNewPhaseDialog by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (exerciseList.isNotEmpty()) {
            Text("Touche un bloc pour le modifier", color = TextMuted, fontSize = 11.sp)
        }

        exerciseList.forEachIndexed { index, block ->
            val isEdited = form.editingIndex == index
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(ShapeCard)
                    .background(if (isEdited) AccentPrimaryDim else AppSurface)
                    .border(1.dp, if (isEdited) AccentPrimary else AppBorder, ShapeCard)
                    .clickable { if (isEdited) form.reset() else form.load(index, block) }
                    .padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.weight(1f)) { BlockSummary(index, block) }
                SmallIconButton("↑", enabled = index > 0) {
                    exerciseList.add(index - 1, exerciseList.removeAt(index))
                    if (form.editingIndex == index) form.editingIndex = index - 1
                    else if (form.editingIndex == index - 1) form.editingIndex = index
                }
                SmallIconButton("↓", enabled = index < exerciseList.size - 1) {
                    exerciseList.add(index + 1, exerciseList.removeAt(index))
                    if (form.editingIndex == index) form.editingIndex = index + 1
                    else if (form.editingIndex == index + 1) form.editingIndex = index
                }
                SmallIconButton("✕", color = AccentDanger) {
                    exerciseList.removeAt(index)
                    val edited = form.editingIndex
                    when {
                        edited == index -> form.reset()
                        edited != null && edited > index -> form.editingIndex = edited - 1
                    }
                }
            }
        }

        // Formulaire d'ajout / modification
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(AppSurface, ShapeCard)
                .border(1.dp, if (form.editingIndex != null) AccentPrimary else AppBorder, ShapeCard)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = form.editingIndex?.let { "MODIFIER LE BLOC ${it + 1}" } ?: "NOUVEAU BLOC",
                    color = AccentPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp,
                    modifier = Modifier.weight(1f)
                )
                if (form.editingIndex != null) {
                    TextButton(onClick = { form.reset() }, contentPadding = PaddingValues(horizontal = 8.dp)) {
                        Text("ANNULER", color = TextMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                phases.forEach { phase ->
                    ChoiceChip(
                        label = phase,
                        selected = form.phase.equals(phase, ignoreCase = true),
                        onClick = { form.phase = phase }
                    )
                }
                ChoiceChip(label = "+ Nouvelle", selected = false, accent = true, onClick = { showNewPhaseDialog = true })
            }

            OutlinedTextField(
                value = form.title,
                onValueChange = { form.title = it },
                label = { Text("Titre / volume") },
                placeholder = { Text("ex : 4x100m crawl", color = TextMuted) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                colors = appTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = form.details,
                onValueChange = { form.details = it },
                label = { Text("Consignes (facultatif)") },
                placeholder = { Text("ex : 1 souple, 2 allures", color = TextMuted) },
                minLines = 2,
                maxLines = 4,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                colors = appTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            val restInvalid = form.rest.isNotBlank() && form.parsedRest() == null
            OutlinedTextField(
                value = form.rest,
                onValueChange = { form.rest = it.take(12) },
                label = { Text("Repos (facultatif)") },
                placeholder = { Text("ex : 30s, 1min30", color = TextMuted) },
                isError = restInvalid,
                supportingText = if (restInvalid) {
                    { Text("Format non reconnu (ex : 45, 45s, 1min30)", color = AccentDanger) }
                } else null,
                singleLine = true,
                colors = appTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    val block = form.toBlockOrNull() ?: return@Button
                    val index = form.editingIndex
                    if (index != null && index in exerciseList.indices) exerciseList[index] = block
                    else exerciseList.add(block)
                    form.reset()
                },
                enabled = form.title.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = AccentPrimary, disabledContainerColor = AppSurfaceElevated),
                shape = ShapeButton,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (form.editingIndex != null) "VALIDER LA MODIFICATION" else "+ AJOUTER CE BLOC",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (form.title.isNotBlank()) TextHigh else TextMuted
                )
            }
            if (form.title.isNotBlank()) {
                Text(
                    text = "Ce bloc sera aussi pris en compte si tu enregistres directement.",
                    color = TextMuted,
                    fontSize = 11.sp
                )
            }
        }
    }

    if (showNewPhaseDialog) {
        var newPhase by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewPhaseDialog = false },
            containerColor = AppSurface,
            title = { Text("NOUVELLE PHASE", color = TextHigh, fontSize = 15.sp, fontWeight = FontWeight.Black) },
            text = {
                OutlinedTextField(
                    value = newPhase,
                    onValueChange = { newPhase = it },
                    label = { Text("Nom (ex : Pyramide, Drop-set)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    colors = appTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = newPhase.trim()
                        if (trimmed.isNotBlank()) {
                            onAddPhase(trimmed)
                            form.phase = trimmed
                            showNewPhaseDialog = false
                        }
                    },
                    enabled = newPhase.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = AccentPrimary),
                    shape = ShapeButton
                ) { Text("AJOUTER", color = TextHigh, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showNewPhaseDialog = false }) { Text("ANNULER", color = TextMedium) }
            }
        )
    }
}

// ---------------------------------------------------------------------------
// Composants partagés de l'éditeur
// ---------------------------------------------------------------------------

@Composable
private fun Section(title: String, hint: String? = null, content: @Composable ColumnScope.() -> Unit) {
    Column {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(title, color = TextHigh, fontSize = 12.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
            if (hint != null) {
                Spacer(Modifier.width(8.dp))
                Text(hint, color = TextMuted, fontSize = 11.sp)
            }
        }
        Spacer(Modifier.height(10.dp))
        content()
    }
}

@Composable
private fun ChoiceChip(label: String, selected: Boolean, accent: Boolean = false, onClick: () -> Unit) {
    val borderColor = when {
        selected -> AccentPrimary
        accent -> AccentPrimary.copy(alpha = 0.5f)
        else -> AppBorderBright
    }
    Box(
        modifier = Modifier
            .heightIn(min = 36.dp)
            .clip(ShapePill)
            .background(if (selected) AccentPrimary else AppSurface)
            .border(1.dp, borderColor, ShapePill)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = when {
                selected -> TextHigh
                accent -> AccentPrimary
                else -> TextMedium
            },
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun ModeToggle(mode: EntryMode, onSelect: (EntryMode) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(ShapeButton)
            .background(AppSurface)
            .border(1.dp, AppBorder, ShapeButton)
            .padding(4.dp)
    ) {
        listOf(EntryMode.TEXT to "Texte rapide", EntryMode.BLOCKS to "Bloc par bloc").forEach { (m, label) ->
            val selected = m == mode
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(38.dp)
                    .clip(ShapeButton)
                    .background(if (selected) AccentPrimary else AppSurface)
                    .clickable { onSelect(m) },
                contentAlignment = Alignment.Center
            ) {
                Text(label, color = if (selected) TextHigh else TextMedium, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun BlockSummary(index: Int, block: ExerciseBlock) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "${index + 1}. ${block.phase.uppercase()}",
                color = AccentPrimary,
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.5.sp
            )
            block.restSeconds?.let {
                Text(
                    text = "  •  repos ${WorkoutTextParser.formatRest(it)}",
                    color = TextMuted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Text(block.title, color = TextHigh, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        if (block.details.isNotBlank()) {
            Text(block.details, color = TextMedium, fontSize = 12.sp, lineHeight = 16.sp, maxLines = 3)
        }
    }
}

@Composable
private fun SmallIconButton(symbol: String, enabled: Boolean = true, color: androidx.compose.ui.graphics.Color = TextHigh, onClick: () -> Unit) {
    IconButton(onClick = onClick, enabled = enabled, modifier = Modifier.size(40.dp)) {
        Text(symbol, color = if (enabled) color else TextMuted.copy(alpha = 0.4f), fontSize = 15.sp, fontWeight = FontWeight.Black)
    }
}
