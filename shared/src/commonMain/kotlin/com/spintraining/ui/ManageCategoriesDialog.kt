package com.spintraining.ui

import com.spintraining.model.InputSanitizer
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.Icons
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

@Composable
fun ManageCategoriesDialog(
    title: String,
    initialCategories: List<String>,
    onDismiss: () -> Unit,
    onSave: (List<String>) -> Unit
) {
    val categoryList = remember { mutableStateListOf<String>().apply { addAll(initialCategories) } }
    var newCategoryName by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AppSurface,
        title = {
            Text(
                text = title,
                color = TextHigh,
                fontSize = 15.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.sp
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                categoryList.forEachIndexed { index, cat ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(AppBackground, ShapeCard)
                            .border(1.dp, AppBorder, ShapeCard)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = cat.uppercase(),
                            color = TextHigh,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )

                        ActionIcon(
                            Icons.Default.Delete,
                            "Supprimer",
                            onClick = { categoryList.removeAt(index) },
                            enabled = categoryList.size > 1,
                            tint = AccentDanger
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                OutlinedTextField(
                    value = newCategoryName,
                    onValueChange = { newCategoryName = InputSanitizer.filterLabelInput(it) },
                    label = { Text("Nouvelle catégorie") },
                    singleLine = true,
                    colors = appTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = {
                        val trimmed = newCategoryName.trim()
                        if (trimmed.isNotBlank() && !categoryList.contains(trimmed)) {
                            categoryList.add(trimmed)
                            newCategoryName = ""
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(42.dp),
                    shape = ShapeButton,
                    colors = ButtonDefaults.buttonColors(containerColor = AppSurfaceElevated)
                ) {
                    Text("+ AJOUTER", color = TextHigh, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(categoryList.toList()) },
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