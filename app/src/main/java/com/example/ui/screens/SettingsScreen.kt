package com.example.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.SshAuthType
import com.example.data.model.SshConfig
import com.example.ui.dialogs.DeckDialog
import com.example.ui.dialogs.ExportJsonDialog
import com.example.ui.dialogs.ImportJsonDialog
import com.example.ui.theme.SlateDark800
import com.example.ui.theme.SlateDark900
import com.example.ui.theme.SlateDark950
import com.example.ui.theme.TerminalAmber
import com.example.ui.theme.TerminalCyan
import com.example.ui.theme.TerminalGreen
import com.example.ui.theme.TerminalRed
import com.example.ui.viewmodel.DeckViewModel
import java.io.InputStreamReader

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: DeckViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val currentConfig by viewModel.sshConfig.collectAsStateWithLifecycle()
    val isTesting by viewModel.isTestingConnection.collectAsStateWithLifecycle()
    val testResult by viewModel.testConnectionResult.collectAsStateWithLifecycle()
    val activeDialog by viewModel.activeDialog.collectAsStateWithLifecycle()

    var host by remember(currentConfig) { mutableStateOf(currentConfig.host) }
    var portStr by remember(currentConfig) { mutableStateOf(currentConfig.port.toString()) }
    var username by remember(currentConfig) { mutableStateOf(currentConfig.username) }
    var authType by remember(currentConfig) { mutableStateOf(currentConfig.authType) }
    var password by remember(currentConfig) { mutableStateOf(currentConfig.password) }
    var privateKey by remember(currentConfig) { mutableStateOf(currentConfig.privateKey) }
    var passphrase by remember(currentConfig) { mutableStateOf(currentConfig.passphrase) }
    var showPassword by remember { mutableStateOf(false) }

    // File picker launcher for private key
    val pickKeyLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val content = InputStreamReader(stream).readText()
                    privateKey = content
                    Toast.makeText(context, "Llave privada importada", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(context, "Error al leer archivo: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = SlateDark950,
        topBar = {
            TopAppBar(
                title = { Text("Ajustes de Conexión SSH", fontWeight = FontWeight.Bold, color = Color.White) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver",
                            tint = Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SlateDark900)
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            // Tailscale banner reminder
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(TerminalCyan.copy(alpha = 0.1f))
                    .border(1.dp, TerminalCyan.copy(alpha = 0.3f), RoundedCornerShape(10.dp))
                    .padding(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Security,
                        contentDescription = null,
                        tint = TerminalCyan,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Recuerda tener Tailscale activo en este teléfono y sshd corriendo en Termux con 'sshd'.",
                        fontSize = 12.sp,
                        color = Color(0xFFC9D1D9)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Server connection fields
            Text(
                text = "Servidor Termux",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Host & Port Row
            Row(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = host,
                    onValueChange = { host = it },
                    label = { Text("Host / IP Tailscale") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = TerminalCyan,
                        focusedContainerColor = SlateDark800,
                        unfocusedContainerColor = SlateDark800
                    ),
                    modifier = Modifier
                        .weight(2f)
                        .testTag("ssh_host_input")
                )

                Spacer(modifier = Modifier.width(8.dp))

                OutlinedTextField(
                    value = portStr,
                    onValueChange = { portStr = it.filter { c -> c.isDigit() } },
                    label = { Text("Puerto") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = TerminalCyan,
                        focusedContainerColor = SlateDark800,
                        unfocusedContainerColor = SlateDark800
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ssh_port_input")
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Username
            OutlinedTextField(
                value = username,
                onValueChange = { username = it },
                label = { Text("Usuario Termux (ej: u0_a112 o whoami)") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = TerminalCyan,
                    focusedContainerColor = SlateDark800,
                    unfocusedContainerColor = SlateDark800
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ssh_user_input")
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Auth Type selector
            Text(
                text = "Método de Autenticación",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clickable { authType = SshAuthType.PASSWORD }
                        .padding(vertical = 4.dp)
                ) {
                    RadioButton(
                        selected = authType == SshAuthType.PASSWORD,
                        onClick = { authType = SshAuthType.PASSWORD },
                        colors = RadioButtonDefaults.colors(selectedColor = TerminalCyan)
                    )
                    Text("Contraseña", color = Color.White, fontSize = 14.sp)
                }

                Spacer(modifier = Modifier.width(16.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clickable { authType = SshAuthType.PRIVATE_KEY }
                        .padding(vertical = 4.dp)
                ) {
                    RadioButton(
                        selected = authType == SshAuthType.PRIVATE_KEY,
                        onClick = { authType = SshAuthType.PRIVATE_KEY },
                        colors = RadioButtonDefaults.colors(selectedColor = TerminalCyan)
                    )
                    Text("Llave privada SSH", color = Color.White, fontSize = 14.sp)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (authType == SshAuthType.PASSWORD) {
                // Password field
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Contraseña (almacenada cifrada)") },
                    singleLine = true,
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(
                                imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (showPassword) "Ocultar" else "Mostrar",
                                tint = Color(0xFF8B949E)
                            )
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = TerminalCyan,
                        focusedContainerColor = SlateDark800,
                        unfocusedContainerColor = SlateDark800
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ssh_password_input")
                )
            } else {
                // Private Key fields
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Llave privada (OpenSSH / RSA / Ed25519)", fontSize = 12.sp, color = Color(0xFF8B949E))
                    OutlinedButton(
                        onClick = { pickKeyLauncher.launch(arrayOf("*/*")) },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TerminalCyan),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Default.FileOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Importar archivo")
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                OutlinedTextField(
                    value = privateKey,
                    onValueChange = { privateKey = it },
                    placeholder = {
                        Text(
                            text = "-----BEGIN OPENSSH PRIVATE KEY-----\n...\n-----END OPENSSH PRIVATE KEY-----",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = Color(0xFF6E7681)
                        )
                    },
                    minLines = 4,
                    maxLines = 8,
                    textStyle = androidx.compose.ui.text.TextStyle(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = Color.White
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = TerminalCyan,
                        focusedContainerColor = SlateDark800,
                        unfocusedContainerColor = SlateDark800
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(6.dp))

                OutlinedTextField(
                    value = passphrase,
                    onValueChange = { passphrase = it },
                    label = { Text("Passphrase de la llave (opcional)") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = TerminalCyan,
                        focusedContainerColor = SlateDark800,
                        unfocusedContainerColor = SlateDark800
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Action: Save Settings
            Button(
                onClick = {
                    val port = portStr.toIntOrNull() ?: 8022
                    val newConfig = currentConfig.copy(
                        host = host.trim(),
                        port = port,
                        username = username.trim(),
                        authType = authType,
                        password = password,
                        privateKey = privateKey.trim(),
                        passphrase = passphrase
                    )
                    viewModel.saveSshConfig(newConfig)
                },
                colors = ButtonDefaults.buttonColors(containerColor = TerminalGreen),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("save_settings_button")
            ) {
                Icon(Icons.Default.Save, contentDescription = null, tint = Color(0xFF003822))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Guardar ajustes", color = Color(0xFF003822), fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Action: Test Connection
            Button(
                onClick = {
                    // Save first, then test
                    val port = portStr.toIntOrNull() ?: 8022
                    viewModel.saveSshConfig(
                        currentConfig.copy(
                            host = host.trim(),
                            port = port,
                            username = username.trim(),
                            authType = authType,
                            password = password,
                            privateKey = privateKey.trim(),
                            passphrase = passphrase
                        )
                    )
                    viewModel.testConnection()
                },
                enabled = !isTesting,
                colors = ButtonDefaults.buttonColors(containerColor = SlateDark800),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("test_connection_button")
            ) {
                if (isTesting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = TerminalCyan,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Probando conexión SSH...", color = Color.White)
                } else {
                    Icon(Icons.Default.Refresh, contentDescription = null, tint = TerminalCyan)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Probar conexión SSH", color = Color.White)
                }
            }

            // Connection Test Output Banner
            testResult?.let { result ->
                Spacer(modifier = Modifier.height(12.dp))
                val isSuccess = !result.startsWith("Error:")
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSuccess) TerminalGreen.copy(alpha = 0.15f) else TerminalRed.copy(alpha = 0.15f)
                    ),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = if (isSuccess) Icons.Default.CheckCircle else Icons.Default.Error,
                            contentDescription = null,
                            tint = if (isSuccess) TerminalGreen else TerminalRed,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = result,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            color = Color.White
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // TOFU Fingerprint Section
            Text(
                text = "Validación de Huella del Servidor (TOFU)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )

            Spacer(modifier = Modifier.height(8.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = SlateDark900),
                shape = RoundedCornerShape(10.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "Huella registrada:",
                        fontSize = 12.sp,
                        color = Color(0xFF8B949E)
                    )
                    Text(
                        text = currentConfig.knownHostFingerprint.ifBlank { "Sin registrar (se guardará en la 1ª conexión exitosa)" },
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = if (currentConfig.knownHostFingerprint.isNotBlank()) TerminalCyan else Color(0xFF6E7681),
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                    if (currentConfig.knownHostFingerprint.isNotBlank()) {
                        OutlinedButton(
                            onClick = { viewModel.clearFingerprint() },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = TerminalAmber),
                            modifier = Modifier.padding(top = 4.dp)
                        ) {
                            Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Olvidar huella guardada")
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Backup & Restore
            Text(
                text = "Respaldo y Botones",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val json = viewModel.exportButtonsJson()
                        viewModel.openDialog(DeckDialog.ExportJson(json))
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Exportar JSON", fontSize = 12.sp)
                }

                OutlinedButton(
                    onClick = { viewModel.openDialog(DeckDialog.ImportJson) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Importar JSON", fontSize = 12.sp)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedButton(
                onClick = { viewModel.restorePreloadedButtons() },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFC9D1D9)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Restaurar botones de ejemplo predeterminados")
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    // Export & Import Dialogs
    when (val dialog = activeDialog) {
        is DeckDialog.ExportJson -> {
            ExportJsonDialog(
                jsonContent = dialog.jsonContent,
                onDismiss = { viewModel.dismissDialog() }
            )
        }
        is DeckDialog.ImportJson -> {
            ImportJsonDialog(
                onDismiss = { viewModel.dismissDialog() },
                onImport = { viewModel.importButtonsJson(it) }
            )
        }
        else -> {}
    }
}
