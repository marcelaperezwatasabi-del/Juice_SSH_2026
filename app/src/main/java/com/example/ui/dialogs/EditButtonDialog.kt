package com.example.ui.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DeckButton
import com.example.ui.theme.PaletteColors
import com.example.ui.theme.SlateDark800
import com.example.ui.theme.SlateDark900
import com.example.ui.theme.TerminalCyan
import com.example.ui.theme.TerminalGreen
import com.example.ui.theme.parseHexColor

@Composable
fun EditButtonDialog(
    initialButton: DeckButton?,
    existingCategories: List<String>,
    onDismiss: () -> Unit,
    onSave: (DeckButton) -> Unit
) {
    var name by remember { mutableStateOf(initialButton?.name ?: "") }
    var category by remember { mutableStateOf(initialButton?.category ?: "General") }
    var command by remember { mutableStateOf(initialButton?.command ?: "") }
    var selectedColorHex by remember { mutableStateOf(initialButton?.colorHex ?: "#10B981") }
    var isNohup by remember { mutableStateOf(initialButton?.isNohup ?: false) }
    var confirmBeforeRun by remember { mutableStateOf(initialButton?.confirmBeforeRun ?: false) }
    var runOnAppOpen by remember { mutableStateOf(initialButton?.runOnAppOpen ?: false) }
    var timeoutStr by remember { mutableStateOf(if ((initialButton?.timeoutSeconds ?: 0) > 0) initialButton!!.timeoutSeconds.toString() else "0") }

    val isEdit = initialButton != null

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isEdit) "Editar botón" else "Nuevo botón de comando",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                // Name
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre del botón") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = TerminalCyan,
                        focusedContainerColor = SlateDark800,
                        unfocusedContainerColor = SlateDark800
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("button_name_field")
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Category with suggestions
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("Categoría (ej: ntfy, Sistema, Bots)") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = TerminalCyan,
                        focusedContainerColor = SlateDark800,
                        unfocusedContainerColor = SlateDark800
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                // Category chips quick select
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val quickCats = (listOf("ntfy", "Sistema", "Bots", "Red") + existingCategories)
                        .filter { it != "Todos" }
                        .distinct()
                    quickCats.forEach { cat ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (category == cat) TerminalCyan.copy(alpha = 0.25f) else SlateDark800)
                                .clickable { category = cat }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = cat,
                                fontSize = 11.sp,
                                color = if (category == cat) TerminalCyan else Color(0xFFC9D1D9)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Color Palette
                Text(
                    text = "Color del botón",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFF8B949E)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PaletteColors.forEach { hex ->
                        val col = parseHexColor(hex)
                        val isSelected = hex.equals(selectedColorHex, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(col)
                                .border(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) Color.White else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { selectedColorHex = hex },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                androidx.compose.material3.Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Seleccionado",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Command multiline editor
                OutlinedTextField(
                    value = command,
                    onValueChange = { command = it },
                    label = { Text("Comando o Script SSH") },
                    placeholder = {
                        Text(
                            text = "curl -s http://127.0.0.1:8080/v1/health\n# O cualquier script multilínea...",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            color = Color(0xFF6E7681)
                        )
                    },
                    minLines = 4,
                    maxLines = 10,
                    textStyle = androidx.compose.ui.text.TextStyle(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        color = Color.White
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = TerminalCyan,
                        focusedContainerColor = SlateDark800,
                        unfocusedContainerColor = SlateDark800
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("button_command_field")
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Switch: Nohup background
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Ejecutar en segundo plano (nohup)", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = Color.White)
                        Text("Envuelve en nohup ... > ~/logs/<nombre>.log 2>&1 &", fontSize = 11.sp, color = Color(0xFF8B949E))
                    }
                    Switch(
                        checked = isNohup,
                        onCheckedChange = { isNohup = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = TerminalGreen)
                    )
                }

                // Switch: Confirmation before run
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Pedir confirmación antes de ejecutar", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = Color.White)
                        Text("Muestra un diálogo de seguridad al pulsar", fontSize = 11.sp, color = Color(0xFF8B949E))
                    }
                    Switch(
                        checked = confirmBeforeRun,
                        onCheckedChange = { confirmBeforeRun = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = TerminalGreen)
                    )
                }

                // Switch: Run on app open
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Ejecutar al abrir la app", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = Color.White)
                        Text("Ideal para arrancar servicios al iniciar", fontSize = 11.sp, color = Color(0xFF8B949E))
                    }
                    Switch(
                        checked = runOnAppOpen,
                        onCheckedChange = { runOnAppOpen = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = TerminalGreen)
                    )
                }

                // Timeout in seconds
                OutlinedTextField(
                    value = timeoutStr,
                    onValueChange = { timeoutStr = it.filter { char -> char.isDigit() } },
                    label = { Text("Timeout en segundos (0 = sin límite)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = TerminalCyan,
                        focusedContainerColor = SlateDark800,
                        unfocusedContainerColor = SlateDark800
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank() && command.isNotBlank()) {
                        val timeout = timeoutStr.toIntOrNull() ?: 0
                        val updated = (initialButton ?: DeckButton(name = name, category = category, command = command)).copy(
                            name = name.trim(),
                            category = category.trim().ifBlank { "General" },
                            command = command.trim(),
                            colorHex = selectedColorHex,
                            isNohup = isNohup,
                            confirmBeforeRun = confirmBeforeRun,
                            runOnAppOpen = runOnAppOpen,
                            timeoutSeconds = timeout
                        )
                        onSave(updated)
                        onDismiss()
                    }
                },
                enabled = name.isNotBlank() && command.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = TerminalGreen),
                modifier = Modifier.testTag("save_button_submit")
            ) {
                Text("Guardar", color = Color(0xFF003822), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = Color(0xFF8B949E))
            }
        },
        containerColor = SlateDark900,
        shape = RoundedCornerShape(16.dp)
    )
}
