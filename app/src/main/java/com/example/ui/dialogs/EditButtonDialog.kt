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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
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
import com.example.data.model.Category
import com.example.data.model.DeckButton
import com.example.data.model.SshConfig
import com.example.ui.theme.PaletteColors
import com.example.ui.theme.TerminalCyan
import com.example.ui.theme.TerminalGreen
import com.example.ui.theme.parseHexColor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditButtonDialog(
    initialButton: DeckButton?,
    categories: List<Category>,
    devices: List<SshConfig>,
    activeDeviceId: String,
    onDismiss: () -> Unit,
    onSave: (DeckButton) -> Unit,
    onCreateCategory: (Category, (Category) -> Unit) -> Unit
) {
    var name by remember { mutableStateOf(initialButton?.name ?: "") }
    var selectedCategoryId by remember {
        mutableStateOf(
            initialButton?.categoryId?.takeIf { it > 0L } ?: categories.firstOrNull()?.id ?: 0L
        )
    }
    var selectedCategoryName by remember {
        mutableStateOf(
            initialButton?.category?.takeIf { it.isNotBlank() } ?: categories.firstOrNull()?.name ?: ""
        )
    }
    var isCategoryDropdownExpanded by remember { mutableStateOf(false) }
    var showInlineCreateCategory by remember { mutableStateOf(false) }

    var selectedDeviceId by remember {
        mutableStateOf(
            initialButton?.deviceId?.takeIf { it.isNotBlank() } ?: activeDeviceId
        )
    }
    var isDeviceDropdownExpanded by remember { mutableStateOf(false) }

    var command by remember { mutableStateOf(initialButton?.command ?: "") }
    var selectedColorHex by remember { mutableStateOf(initialButton?.colorHex ?: "#10B981") }
    var isNohup by remember { mutableStateOf(initialButton?.isNohup ?: false) }
    var confirmBeforeRun by remember { mutableStateOf(initialButton?.confirmBeforeRun ?: false) }
    var runOnAppOpen by remember { mutableStateOf(initialButton?.runOnAppOpen ?: false) }
    var timeoutStr by remember { mutableStateOf(if ((initialButton?.timeoutSeconds ?: 0) > 0) initialButton!!.timeoutSeconds.toString() else "0") }

    val isEdit = initialButton != null && initialButton.id != 0L

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isEdit) "Editar botón" else "Nuevo botón de comando",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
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
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("button_name_field")
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Category Dropdown
                ExposedDropdownMenuBox(
                    expanded = isCategoryDropdownExpanded,
                    onExpandedChange = { isCategoryDropdownExpanded = !isCategoryDropdownExpanded },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val categoryDisplayText = selectedCategoryName.ifBlank { "Sin pestaña (Solo en Todos)" }
                    OutlinedTextField(
                        value = categoryDisplayText,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Pestaña / Categoría") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = isCategoryDropdownExpanded) },
                        leadingIcon = {
                            val catColor = if (selectedCategoryId > 0L) {
                                parseHexColor(categories.find { it.id == selectedCategoryId }?.colorHex ?: "#10B981")
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .background(catColor, CircleShape)
                            )
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant
                        ),
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                            .fillMaxWidth()
                            .testTag("category_dropdown")
                    )

                    ExposedDropdownMenu(
                        expanded = isCategoryDropdownExpanded,
                        onDismissRequest = { isCategoryDropdownExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .background(MaterialTheme.colorScheme.onSurfaceVariant, CircleShape)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Sin pestaña (Solo en Todos)",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            },
                            onClick = {
                                selectedCategoryId = 0L
                                selectedCategoryName = ""
                                isCategoryDropdownExpanded = false
                            }
                        )

                        categories.forEach { cat ->
                            val color = parseHexColor(cat.colorHex)
                            DropdownMenuItem(
                                text = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .background(color, CircleShape)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(cat.name)
                                    }
                                },
                                onClick = {
                                    selectedCategoryId = cat.id
                                    selectedCategoryName = cat.name
                                    isCategoryDropdownExpanded = false
                                }
                            )
                        }

                        HorizontalDivider()

                        DropdownMenuItem(
                            text = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Nueva pestaña…", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                }
                            },
                            onClick = {
                                isCategoryDropdownExpanded = false
                                showInlineCreateCategory = true
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Device Scope Dropdown (Which SSH device owns this button, or All devices)
                val selectedDeviceObj = devices.find { it.id == selectedDeviceId }
                val deviceDisplayLabel = if (selectedDeviceId == DeckButton.ALL_DEVICES_ID) {
                    "Todos los dispositivos"
                } else {
                    selectedDeviceObj?.let { "${it.name} (${it.host})" } ?: "Dispositivo actual"
                }

                ExposedDropdownMenuBox(
                    expanded = isDeviceDropdownExpanded,
                    onExpandedChange = { isDeviceDropdownExpanded = !isDeviceDropdownExpanded },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = deviceDisplayLabel,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Disponible en dispositivo") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = isDeviceDropdownExpanded) },
                        leadingIcon = {
                            if (selectedDeviceId == DeckButton.ALL_DEVICES_ID) {
                                Icon(
                                    imageVector = Icons.Default.Devices,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else {
                                val devColor = parseHexColor(selectedDeviceObj?.colorHex ?: "#10B981")
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .background(devColor, CircleShape)
                                )
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant
                        ),
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                            .fillMaxWidth()
                            .testTag("button_device_dropdown")
                    )

                    ExposedDropdownMenu(
                        expanded = isDeviceDropdownExpanded,
                        onDismissRequest = { isDeviceDropdownExpanded = false }
                    ) {
                        devices.forEach { dev ->
                            val devColor = parseHexColor(dev.colorHex)
                            DropdownMenuItem(
                                text = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .background(devColor, CircleShape)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column {
                                            Text(dev.name, fontWeight = FontWeight.Medium)
                                            Text(
                                                "${dev.username}@${dev.host}:${dev.port}",
                                                fontSize = 11.sp,
                                                fontFamily = FontFamily.Monospace,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                },
                                onClick = {
                                    selectedDeviceId = dev.id
                                    isDeviceDropdownExpanded = false
                                }
                            )
                        }

                        HorizontalDivider()

                        DropdownMenuItem(
                            text = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Devices,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            "Todos los dispositivos",
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            "Visible en cualquier servidor",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            },
                            onClick = {
                                selectedDeviceId = DeckButton.ALL_DEVICES_ID
                                isDeviceDropdownExpanded = false
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Color Palette
                Text(
                    text = "Color del botón",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
                                Icon(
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
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant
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
                        Text("Ejecutar en segundo plano (nohup)", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                        Text("Envuelve en nohup ... > ~/logs/<nombre>.log 2>&1 &", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                        Text("Pedir confirmación antes de ejecutar", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                        Text("Muestra un diálogo de seguridad al pulsar", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                        Text("Ejecutar al abrir la app", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                        Text("Ideal para arrancar servicios al iniciar", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant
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
                        val updated = (initialButton ?: DeckButton(name = name, command = command)).copy(
                            name = name.trim(),
                            category = selectedCategoryName,
                            categoryId = selectedCategoryId,
                            deviceId = selectedDeviceId,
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
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier.testTag("save_button_submit")
            ) {
                Text("Guardar", color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp)
    )

    if (showInlineCreateCategory) {
        EditCategoryDialog(
            initialCategory = null,
            onDismiss = { showInlineCreateCategory = false },
            onSave = { newCat ->
                val targetDevice = if (selectedDeviceId == DeckButton.ALL_DEVICES_ID || selectedDeviceId.isBlank()) {
                    activeDeviceId
                } else {
                    selectedDeviceId
                }
                onCreateCategory(newCat.copy(deviceId = targetDevice)) { saved ->
                    selectedCategoryId = saved.id
                    selectedCategoryName = saved.name
                }
                showInlineCreateCategory = false
            }
        )
    }
}
