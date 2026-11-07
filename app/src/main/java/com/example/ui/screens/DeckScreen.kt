package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.ConnectionStatus
import com.example.data.model.DeckButton
import com.example.ui.components.ConsolePanel
import com.example.ui.components.DeckButtonCard
import com.example.ui.components.QuickCommandBar
import com.example.ui.dialogs.ConfirmExecutionDialog
import com.example.ui.dialogs.DeckDialog
import com.example.ui.dialogs.EditButtonDialog
import com.example.ui.theme.SlateDark800
import com.example.ui.theme.SlateDark900
import com.example.ui.theme.SlateDark950
import com.example.ui.theme.TerminalAmber
import com.example.ui.theme.TerminalCyan
import com.example.ui.theme.TerminalGreen
import com.example.ui.theme.TerminalRed
import com.example.ui.viewmodel.DeckViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeckScreen(
    viewModel: DeckViewModel,
    onNavigateToSettings: () -> Unit,
    onNavigateToHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val buttons by viewModel.filteredButtons.collectAsStateWithLifecycle()
    val allButtons by viewModel.buttons.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val connectionStatus by viewModel.connectionStatus.collectAsStateWithLifecycle()
    val isExecuting by viewModel.isExecuting.collectAsStateWithLifecycle()
    val activeExecutingButtonId by viewModel.activeExecutingButtonId.collectAsStateWithLifecycle()
    val activeExecutingName by viewModel.activeExecutingName.collectAsStateWithLifecycle()
    val consoleLines by viewModel.consoleLines.collectAsStateWithLifecycle()
    val isConsoleExpanded by viewModel.isConsoleExpanded.collectAsStateWithLifecycle()
    val quickCommand by viewModel.quickCommand.collectAsStateWithLifecycle()
    val activeDialog by viewModel.activeDialog.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(toastMessage) {
        toastMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearToastMessage()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = SlateDark950,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(SlateDark800),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Terminal,
                                contentDescription = null,
                                tint = TerminalCyan,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "TermuxDeck",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            // Connection status pill
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                val (statusColor, statusText) = when (connectionStatus) {
                                    ConnectionStatus.CONNECTED -> TerminalGreen to "Conectado (Tailscale)"
                                    ConnectionStatus.CONNECTING -> TerminalAmber to "Conectando..."
                                    ConnectionStatus.ERROR -> TerminalRed to "Error de conexión"
                                    ConnectionStatus.DISCONNECTED -> Color(0xFF8B949E) to "Desconectado"
                                }
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .background(statusColor, CircleShape)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = statusText,
                                    fontSize = 11.sp,
                                    color = statusColor
                                )
                            }
                        }
                    }
                },
                actions = {
                    // Quick test connection
                    IconButton(
                        onClick = { viewModel.testConnection() },
                        modifier = Modifier.testTag("action_test_connection")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Probar conexión",
                            tint = Color(0xFFC9D1D9)
                        )
                    }

                    // History
                    IconButton(
                        onClick = onNavigateToHistory,
                        modifier = Modifier.testTag("action_history")
                    ) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = "Historial",
                            tint = Color(0xFFC9D1D9)
                        )
                    }

                    // Settings
                    IconButton(
                        onClick = onNavigateToSettings,
                        modifier = Modifier.testTag("action_settings")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Ajustes",
                            tint = Color(0xFFC9D1D9)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = SlateDark900
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { viewModel.openDialog(DeckDialog.CreateButton) },
                containerColor = TerminalGreen,
                contentColor = Color(0xFF003822),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .padding(bottom = if (isConsoleExpanded) 290.dp else 100.dp)
                    .testTag("fab_add_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Nuevo botón",
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Category filter chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SlateDark900)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categories.forEach { category ->
                    val isSelected = category == selectedCategory
                    FilterChip(
                        selected = isSelected,
                        onClick = { viewModel.selectCategory(category) },
                        label = {
                            Text(
                                text = category,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                fontSize = 12.sp
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = SlateDark800,
                            labelColor = Color(0xFFC9D1D9),
                            selectedContainerColor = TerminalCyan.copy(alpha = 0.25f),
                            selectedLabelColor = TerminalCyan
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isSelected,
                            borderColor = Color(0xFF30363D),
                            selectedBorderColor = TerminalCyan
                        ),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.testTag("filter_chip_$category")
                    )
                }
            }

            // 2-Column Buttons Grid
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                if (buttons.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.Terminal,
                                contentDescription = null,
                                tint = Color(0xFF484F58),
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = if (allButtons.isEmpty()) "No hay botones guardados" else "No hay botones en esta categoría",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color(0xFF8B949E)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Pulsa '+' para crear un botón o prueba los comandos rápidos.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF6E7681)
                            )
                        }
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        contentPadding = PaddingValues(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("buttons_grid")
                    ) {
                        items(buttons, key = { it.id }) { button ->
                            val buttonIsExecuting = isExecuting && activeExecutingButtonId == button.id
                            DeckButtonCard(
                                button = button,
                                isExecuting = buttonIsExecuting,
                                onClick = { viewModel.onButtonClick(button) },
                                onEdit = { viewModel.openDialog(DeckDialog.EditButton(button)) },
                                onDuplicate = { viewModel.duplicateButton(button) },
                                onDelete = { viewModel.deleteButton(button) }
                            )
                        }
                    }
                }
            }

            // Quick Command Bar (above console)
            QuickCommandBar(
                command = quickCommand,
                onCommandChange = { viewModel.setQuickCommand(it) },
                onExecute = { viewModel.executeQuickCommand() },
                onSaveAsButton = {
                    val virtualBtn = DeckButton(
                        name = "Comando",
                        category = "General",
                        command = quickCommand
                    )
                    viewModel.openDialog(DeckDialog.CreateButton)
                },
                isExecuting = isExecuting
            )

            // Collapsible Monospace Console Panel
            ConsolePanel(
                lines = consoleLines,
                isExecuting = isExecuting,
                activeCommandName = activeExecutingName,
                isExpanded = isConsoleExpanded,
                onToggleExpand = { viewModel.toggleConsoleExpanded() },
                onCancelCommand = { viewModel.cancelActiveExecution() },
                onClearConsole = { viewModel.clearConsole() }
            )
        }
    }

    // Active Dialogs
    when (val dialog = activeDialog) {
        is DeckDialog.CreateButton -> {
            EditButtonDialog(
                initialButton = if (quickCommand.isNotBlank()) DeckButton(name = "", category = "General", command = quickCommand) else null,
                existingCategories = categories,
                onDismiss = { viewModel.dismissDialog() },
                onSave = {
                    viewModel.saveButton(it)
                    if (it.command == quickCommand) viewModel.setQuickCommand("")
                }
            )
        }
        is DeckDialog.EditButton -> {
            EditButtonDialog(
                initialButton = dialog.button,
                existingCategories = categories,
                onDismiss = { viewModel.dismissDialog() },
                onSave = { viewModel.saveButton(it) }
            )
        }
        is DeckDialog.ConfirmExecution -> {
            ConfirmExecutionDialog(
                button = dialog.button,
                onConfirm = { viewModel.executeButton(dialog.button) },
                onDismiss = { viewModel.dismissDialog() }
            )
        }
        else -> {}
    }
}
