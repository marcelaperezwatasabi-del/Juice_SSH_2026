package com.example.ui.screens

/**
 * TermuxDeck main screen with scrollable category tabs, HorizontalPager and 2-column command buttons grid.
 */
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.Category
import com.example.data.model.ConnectionStatus
import com.example.data.model.DeckButton
import com.example.ui.components.ConsolePanel
import com.example.ui.components.DeckButtonCard
import com.example.ui.components.QuickCommandBar
import com.example.ui.dialogs.ConfirmExecutionDialog
import com.example.ui.dialogs.DeckDialog
import com.example.ui.dialogs.DeleteCategoryDialog
import com.example.ui.dialogs.DeviceSwitcherDialog
import com.example.ui.dialogs.EditButtonDialog
import com.example.ui.dialogs.EditCategoryDialog
import com.example.ui.dialogs.EditDeviceDialog
import com.example.ui.dialogs.MoveButtonDialog
import com.example.ui.theme.PaletteColors
import com.example.ui.theme.TerminalAmber
import com.example.ui.theme.TerminalCyan
import com.example.ui.theme.TerminalGreen
import com.example.ui.theme.TerminalRed
import com.example.ui.theme.parseHexColor
import com.example.ui.viewmodel.DeckViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun DeckScreen(
    viewModel: DeckViewModel,
    onNavigateToSettings: () -> Unit,
    onNavigateToHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val allButtons by viewModel.buttons.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val devices by viewModel.devices.collectAsStateWithLifecycle()
    val activeDevice by viewModel.sshConfig.collectAsStateWithLifecycle()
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
    val coroutineScope = rememberCoroutineScope()

    // Fixed "Todos" tab followed by dynamic Category tabs
    val allCategoryItem = remember {
        Category(id = Category.ALL_CATEGORY_ID, name = "Todos", colorHex = "#10B981", sortOrder = -1)
    }
    val tabItems = remember(categories) {
        listOf(allCategoryItem) + categories
    }

    val pagerState = rememberPagerState(initialPage = 0) { tabItems.size }

    // Reset pager to "Todos" whenever the user switches devices or when tab count shrinks
    LaunchedEffect(activeDevice.id) {
        if (pagerState.currentPage != 0) {
            pagerState.scrollToPage(0)
        }
    }

    LaunchedEffect(tabItems.size) {
        if (pagerState.currentPage >= tabItems.size) {
            pagerState.scrollToPage((tabItems.size - 1).coerceAtLeast(0))
        }
    }

    // Sync selected category in ViewModel when pager changes
    LaunchedEffect(pagerState.currentPage, tabItems) {
        if (pagerState.currentPage < tabItems.size) {
            viewModel.selectCategory(tabItems[pagerState.currentPage].id)
        }
    }

    LaunchedEffect(toastMessage) {
        toastMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearToastMessage()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Terminal,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "TermuxDeck",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            // Connection status pill
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                val (statusColor, statusText) = when (connectionStatus) {
                                    ConnectionStatus.CONNECTED -> TerminalGreen to "Conectado (Tailscale)"
                                    ConnectionStatus.CONNECTING -> TerminalAmber to "Conectando..."
                                    ConnectionStatus.ERROR -> TerminalRed to "Error de conexión"
                                    ConnectionStatus.DISCONNECTED -> MaterialTheme.colorScheme.onSurfaceVariant to "Desconectado"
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
                    IconButton(
                        onClick = { viewModel.testConnection() },
                        modifier = Modifier.testTag("action_test_connection")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Probar conexión",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    IconButton(
                        onClick = onNavigateToHistory,
                        modifier = Modifier.testTag("action_history")
                    ) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = "Historial",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    IconButton(
                        onClick = onNavigateToSettings,
                        modifier = Modifier.testTag("action_settings")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Ajustes",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Active Device Quick Switcher Bar
            val activeDeviceColor = parseHexColor(activeDevice.colorHex)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { viewModel.openDialog(DeckDialog.DeviceSwitcher) }
                    .testTag("active_device_switcher_bar"),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .background(activeDeviceColor, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.Default.Dns,
                        contentDescription = null,
                        tint = activeDeviceColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = activeDevice.name,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${activeDevice.username}@${activeDevice.host}:${activeDevice.port}",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (devices.size > 1) "Cambiar (${devices.size})" else "Dispositivos",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = "Cambiar dispositivo",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)

            // Scrollable Category Tabs Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val safeSelectedTabIndex = pagerState.currentPage.coerceIn(0, (tabItems.size - 1).coerceAtLeast(0))
                ScrollableTabRow(
                    selectedTabIndex = safeSelectedTabIndex,
                    modifier = Modifier.weight(1f),
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.primary,
                    edgePadding = 8.dp,
                    indicator = { tabPositions ->
                        val indicatorIdx = safeSelectedTabIndex.coerceIn(0, (tabPositions.size - 1).coerceAtLeast(0))
                        if (tabPositions.isNotEmpty()) {
                            TabRowDefaults.SecondaryIndicator(
                                modifier = Modifier.tabIndicatorOffset(tabPositions[indicatorIdx]),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                ) {
                    tabItems.forEachIndexed { index, categoryItem ->
                        val isSelected = pagerState.currentPage == index
                        val isFixedAll = categoryItem.id == Category.ALL_CATEGORY_ID
                        var showTabMenu by remember { mutableStateOf(false) }
                        val catColor = parseHexColor(categoryItem.colorHex)

                        Tab(
                            selected = isSelected,
                            onClick = {
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(index)
                                }
                            },
                            modifier = Modifier
                                .combinedClickable(
                                    onClick = {
                                        coroutineScope.launch {
                                            pagerState.animateScrollToPage(index)
                                        }
                                    },
                                    onLongClick = {
                                        if (!isFixedAll) {
                                            showTabMenu = true
                                        }
                                    }
                                )
                                .testTag("tab_${categoryItem.name}"),
                            text = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .background(catColor, CircleShape)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = categoryItem.name,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 13.sp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                // Long press dropdown menu for categories (except 'Todos')
                                if (!isFixedAll) {
                                    DropdownMenu(
                                        expanded = showTabMenu,
                                        onDismissRequest = { showTabMenu = false }
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text("Renombrar") },
                                            leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                            onClick = {
                                                showTabMenu = false
                                                viewModel.openDialog(DeckDialog.EditCategory(categoryItem))
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Cambiar color") },
                                            leadingIcon = { Icon(Icons.Default.ColorLens, contentDescription = null, tint = catColor) },
                                            onClick = {
                                                showTabMenu = false
                                                viewModel.openDialog(DeckDialog.EditCategory(categoryItem))
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Mover a la izquierda") },
                                            leadingIcon = { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null) },
                                            enabled = index > 1, // index 0 is 'Todos', index 1 is first custom
                                            onClick = {
                                                showTabMenu = false
                                                viewModel.moveCategoryLeft(categoryItem)
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Mover a la derecha") },
                                            leadingIcon = { Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null) },
                                            enabled = index < tabItems.size - 1,
                                            onClick = {
                                                showTabMenu = false
                                                viewModel.moveCategoryRight(categoryItem)
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Borrar", color = TerminalRed) },
                                            leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = TerminalRed) },
                                            onClick = {
                                                showTabMenu = false
                                                viewModel.promptDeleteCategory(categoryItem)
                                            }
                                        )
                                    }
                                }
                            }
                        )
                    }
                }

                // Add Category (+) button at the end of the tabs row
                IconButton(
                    onClick = { viewModel.openDialog(DeckDialog.CreateCategory) },
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .size(36.dp)
                        .testTag("add_category_tab_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Nueva pestaña",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Action strip directly below category tabs for adding a new button without overlapping command input
            val currentTab = tabItems.getOrNull(pagerState.currentPage)
            val currentTabButtonCount = if (currentTab == null || currentTab.id == Category.ALL_CATEGORY_ID) {
                allButtons.size
            } else {
                allButtons.count { it.categoryId == currentTab.id }
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surface
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (currentTab == null || currentTab.id == Category.ALL_CATEGORY_ID) {
                            "Todos • $currentTabButtonCount botón(es)"
                        } else {
                            "${currentTab.name} • $currentTabButtonCount botón(es)"
                        },
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FilledTonalButton(
                        onClick = { viewModel.openDialog(DeckDialog.CreateButton) },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                            contentColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.testTag("add_button_below_tabs")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Nuevo botón",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)

            // Horizontal Pager with 2-Column Buttons Grid per tab
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize()
                ) { pageIndex ->
                    val currentTabCategory = tabItems.getOrNull(pageIndex) ?: allCategoryItem
                    val pageButtons = if (currentTabCategory.id == Category.ALL_CATEGORY_ID) {
                        allButtons
                    } else {
                        allButtons.filter { it.categoryId == currentTabCategory.id }
                    }

                    if (pageButtons.isEmpty()) {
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
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                    modifier = Modifier.size(48.dp)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = if (currentTabCategory.id == Category.ALL_CATEGORY_ID) "Sin botones en ${activeDevice.name}" else "Pestaña '${currentTabCategory.name}' sin botones",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Pulsa 'Nuevo botón' o usa '+' arriba para crear una pestaña.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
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
                                .testTag("buttons_grid_page_$pageIndex")
                        ) {
                            items(pageButtons, key = { it.id }) { button ->
                                val buttonIsExecuting = isExecuting && activeExecutingButtonId == button.id
                                DeckButtonCard(
                                    button = button,
                                    isExecuting = buttonIsExecuting,
                                    onClick = { viewModel.onButtonClick(button) },
                                    onEdit = { viewModel.openDialog(DeckDialog.EditButton(button)) },
                                    onDuplicate = { viewModel.duplicateButton(button) },
                                    onDelete = { viewModel.deleteButton(button) },
                                    onMoveToCategory = { viewModel.openDialog(DeckDialog.MoveButton(button)) }
                                )
                            }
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
            val activeTab = tabItems.getOrNull(pagerState.currentPage)
            val prefillCat = if (activeTab != null && activeTab.id != Category.ALL_CATEGORY_ID) activeTab else null
            val initialPrefill = if (quickCommand.isNotBlank() || prefillCat != null) {
                DeckButton(
                    name = "",
                    command = quickCommand,
                    categoryId = prefillCat?.id ?: 0L,
                    category = prefillCat?.name ?: "",
                    deviceId = activeDevice.id
                )
            } else null

            EditButtonDialog(
                initialButton = initialPrefill,
                categories = categories,
                devices = devices,
                activeDeviceId = activeDevice.id,
                onDismiss = { viewModel.dismissDialog() },
                onSave = {
                    viewModel.saveButton(it)
                    if (it.command == quickCommand) viewModel.setQuickCommand("")
                },
                onCreateCategory = { newCategory, onCreated ->
                    viewModel.saveCategory(
                        category = newCategory.copy(deviceId = newCategory.deviceId.ifBlank { activeDevice.id }),
                        selectTabOnSave = false,
                        onSaved = onCreated
                    )
                }
            )
        }
        is DeckDialog.EditButton -> {
            EditButtonDialog(
                initialButton = dialog.button,
                categories = categories,
                devices = devices,
                activeDeviceId = activeDevice.id,
                onDismiss = { viewModel.dismissDialog() },
                onSave = { viewModel.saveButton(it) },
                onCreateCategory = { newCategory, onCreated ->
                    viewModel.saveCategory(
                        category = newCategory.copy(deviceId = newCategory.deviceId.ifBlank { activeDevice.id }),
                        selectTabOnSave = false,
                        onSaved = onCreated
                    )
                }
            )
        }
        is DeckDialog.ConfirmExecution -> {
            ConfirmExecutionDialog(
                button = dialog.button,
                onConfirm = { viewModel.executeButton(dialog.button) },
                onDismiss = { viewModel.dismissDialog() }
            )
        }
        is DeckDialog.CreateCategory -> {
            EditCategoryDialog(
                initialCategory = null,
                onDismiss = { viewModel.dismissDialog() },
                onSave = { viewModel.saveCategory(it.copy(deviceId = activeDevice.id)) }
            )
        }
        is DeckDialog.EditCategory -> {
            EditCategoryDialog(
                initialCategory = dialog.category,
                onDismiss = { viewModel.dismissDialog() },
                onSave = { viewModel.saveCategory(it) }
            )
        }
        is DeckDialog.DeleteCategory -> {
            DeleteCategoryDialog(
                category = dialog.category,
                buttonCount = dialog.buttonCount,
                onDismiss = { viewModel.dismissDialog() },
                onConfirmDelete = { moveButtonsToUncategorized ->
                    viewModel.deleteCategory(dialog.category, moveButtonsToUncategorized)
                }
            )
        }
        is DeckDialog.MoveButton -> {
            MoveButtonDialog(
                button = dialog.button,
                categories = categories,
                onDismiss = { viewModel.dismissDialog() },
                onSelectCategory = { targetCategory ->
                    viewModel.moveButtonToCategory(dialog.button.id, targetCategory)
                }
            )
        }
        is DeckDialog.DeviceSwitcher -> {
            DeviceSwitcherDialog(
                devices = devices,
                activeDeviceId = activeDevice.id,
                onSelectDevice = { deviceId -> viewModel.selectDevice(deviceId) },
                onAddNewDevice = { viewModel.openDialog(DeckDialog.EditDevice(null)) },
                onEditDevice = { device -> viewModel.openDialog(DeckDialog.EditDevice(device)) },
                onDeleteDevice = { deviceId -> viewModel.deleteDevice(deviceId) },
                onDismiss = { viewModel.dismissDialog() }
            )
        }
        is DeckDialog.EditDevice -> {
            EditDeviceDialog(
                initialDevice = dialog.device,
                suggestedColorHex = PaletteColors[devices.size % PaletteColors.size],
                onDismiss = { viewModel.dismissDialog() },
                onSave = { savedDevice -> viewModel.saveDevice(savedDevice, makeActive = true) }
            )
        }
        else -> {}
    }
}
