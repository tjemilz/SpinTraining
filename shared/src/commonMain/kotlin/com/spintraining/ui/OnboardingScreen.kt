package com.spintraining.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spintraining.model.SportType

@Composable
fun OnboardingScreen(
    onFinishOnboarding: (selectedSports: Set<SportType>, cycleDays: Int) -> Unit
) {
    var step by remember { mutableStateOf(1) }

    // Si on est à l'étape 2, le geste retour revient à l'étape 1
    BackHandler(enabled = step > 1) {
        step--
    }
    var selectedSports by remember { mutableStateOf(setOf(SportType.MUSCULATION)) }
    var cycleDays by remember { mutableStateOf(7) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground)
            .safeDrawingPadding()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "SPIN TRAINING",
                color = AccentPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 2.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "CONFIGURATION INITIALE (${step}/2)",
                color = TextMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
        }

        AnimatedContent(targetState = step) { currentStep ->
            when (currentStep) {
                1 -> StepMultiSportSelection(
                    selectedSports = selectedSports,
                    onToggleSport = { sport ->
                        selectedSports = if (selectedSports.contains(sport)) {
                            if (selectedSports.size > 1) selectedSports - sport else selectedSports
                        } else {
                            selectedSports + sport
                        }
                    }
                )
                2 -> StepCycleDuration(
                    cycleDays = cycleDays,
                    onCycleDaysChanged = { cycleDays = it }
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (step > 1) {
                OutlinedButton(
                    onClick = { step-- },
                    modifier = Modifier.weight(1f).height(50.dp),
                    shape = ShapeButton,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextHigh),
                    border = androidx.compose.foundation.BorderStroke(1.dp, AppBorder)
                ) {
                    Text("RETOUR", fontWeight = FontWeight.Bold)
                }
            }

            Button(
                onClick = {
                    if (step < 2) {
                        step++
                    } else {
                        onFinishOnboarding(selectedSports, cycleDays)
                    }
                },
                enabled = selectedSports.isNotEmpty(),
                modifier = Modifier.weight(if (step > 1) 1.5f else 1f).height(50.dp),
                shape = ShapeButton,
                colors = ButtonDefaults.buttonColors(containerColor = AccentPrimary)
            ) {
                Text(
                    text = if (step == 2) "DÉMARRER" else "SUIVANT (${selectedSports.size} DISCIPLINES)",
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp,
                    color = TextHigh
                )
            }
        }
    }
}

@Composable
private fun StepMultiSportSelection(
    selectedSports: Set<SportType>,
    onToggleSport: (SportType) -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "DISCIPLINES PRATIQUÉES",
            color = TextHigh,
            fontSize = 18.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 1.sp,
            textAlign = TextAlign.Center
        )
        Text(
            text = "Sélectionnez au moins une discipline à inclure dans vos tirages.",
            color = TextMedium,
            fontSize = 13.sp,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(6.dp))

        SportType.entries.forEach { sport ->
            val isSelected = selectedSports.contains(sport)
            Card(
                shape = ShapeCard,
                colors = CardDefaults.cardColors(
                    containerColor = if (isSelected) AccentPrimaryDim else AppSurface
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = 1.dp,
                        color = if (isSelected) AccentPrimary else AppBorder,
                        shape = ShapeCard
                    )
                    .clickable { onToggleSport(sport) }
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = sport.displayName.uppercase(),
                            color = if (isSelected) TextHigh else TextMedium,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        )
                        Text(
                            text = sport.subtext,
                            color = TextMuted,
                            fontSize = 11.sp
                        )
                    }

                    Text(
                        text = if (isSelected) "ACTIF" else "+",
                        color = if (isSelected) AccentPrimary else TextMuted,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun StepCycleDuration(
    cycleDays: Int,
    onCycleDaysChanged: (Int) -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "CYCLE GLISSANT",
            color = TextHigh,
            fontSize = 18.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 1.sp,
            textAlign = TextAlign.Center
        )
        Text(
            text = "Période de verrouillage d'une séance après son exécution.",
            color = TextMedium,
            fontSize = 13.sp,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(10.dp))

        Card(
            shape = ShapeCard,
            colors = CardDefaults.cardColors(containerColor = AppSurface),
            modifier = Modifier.border(1.dp, AppBorder, ShapeCard)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 48.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "$cycleDays",
                    fontSize = 56.sp,
                    fontWeight = FontWeight.Black,
                    color = AccentPrimary
                )
                Text(
                    text = if (cycleDays == 1) "JOUR" else "JOURS",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.5.sp,
                    color = TextMuted
                )
            }
        }

        Slider(
            value = cycleDays.toFloat(),
            onValueChange = { onCycleDaysChanged(it.toInt()) },
            valueRange = 1f..30f,
            steps = 28,
            colors = SliderDefaults.colors(
                thumbColor = AccentPrimary,
                activeTrackColor = AccentPrimary,
                inactiveTrackColor = AppSurface
            ),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)
        )
    }
}