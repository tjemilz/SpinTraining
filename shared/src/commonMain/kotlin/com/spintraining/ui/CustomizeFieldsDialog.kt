package com.spintraining.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spintraining.model.FieldDefinition
import com.spintraining.model.SportFieldSchemaHelper
import com.spintraining.model.SportType
import kotlin.random.Random

@Composable
fun CustomizeFieldsDialog(
    sportType: SportType,
    currentFields: List<FieldDefinition>,
    onDismiss: () -> Unit,
    onSave: (List<FieldDefinition>) -> Unit
) {
    val fieldList = remember { mutableStateListOf<FieldDefinition>().apply { addAll(currentFields) } }
    var newFieldLabel by remember { mutableStateOf("") }
    var newFieldUnit by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AppSurface,
        title = {
            Text(
                text = "PARAMÈTRES DES CHAMPS (${sportType.tag})",
                color = TextHigh,
                fontSize = 15.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.sp
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Définissez les champs qui composent un exercice pour cette discipline :",
                    color = TextMedium,
                    fontSize = 12.sp
                )

                // Liste des champs actuels
                fieldList.forEachIndexed { index, field ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(AppBackground, ShapeCard)
                            .border(1.dp, AppBorder, ShapeCard)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = field.label.uppercase(),
                                color = TextHigh,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            if (field.unit.isNotBlank()) {
                                Text(
                                    text = "Unité : ${field.unit}",
                                    color = AccentPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        IconButton(
                            onClick = { fieldList.removeAt(index) },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Text("✕", color = AccentDanger, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "+ AJOUTER UN NOUVEAU CHAMP",
                    color = AccentPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp
                )

                // Formulaire d'ajout d'un champ
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = newFieldLabel,
                        onValueChange = { newFieldLabel = it },
                        label = { Text("Nom du champ (ex: Allure)") },
                        singleLine = true,
                        colors = appTextFieldColors(),
                        modifier = Modifier.weight(2f)
                    )
                    OutlinedTextField(
                        value = newFieldUnit,
                        onValueChange = { newFieldUnit = it },
                        label = { Text("Unité (/km)") },
                        singleLine = true,
                        colors = appTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                }

                Button(
                    onClick = {
                        if (newFieldLabel.isNotBlank()) {
                            fieldList.add(
                                FieldDefinition(
                                    id = "field_${Random.nextInt(10000)}",
                                    label = newFieldLabel.trim(),
                                    unit = newFieldUnit.trim()
                                )
                            )
                            newFieldLabel = ""
                            newFieldUnit = ""
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(42.dp),
                    shape = ShapeButton,
                    colors = ButtonDefaults.buttonColors(containerColor = AppSurfaceElevated)
                ) {
                    Text("+ AJOUTER LE CHAMP AU MODÈLE", color = TextHigh, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                TextButton(
                    onClick = {
                        fieldList.clear()
                        fieldList.addAll(SportFieldSchemaHelper.getDefaultSchema(sportType))
                    },
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text("Rétablir les champs par défaut", color = TextMuted, fontSize = 11.sp)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(fieldList.toList()) },
                colors = ButtonDefaults.buttonColors(containerColor = AccentPrimary),
                shape = ShapeButton
            ) {
                Text("ENREGISTRER", color = TextHigh, fontWeight = FontWeight.Black)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("ANNULER", color = TextMedium)
            }
        }
    )
}