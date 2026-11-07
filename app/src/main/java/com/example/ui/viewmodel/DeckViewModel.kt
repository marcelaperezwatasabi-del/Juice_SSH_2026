package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.model.ConnectionStatus
import com.example.data.model.ConsoleLine
import com.example.data.model.DeckButton
import com.example.data.model.ExecutionHistory
import com.example.data.model.SshConfig
import com.example.data.repository.DeckRepository
import com.example.data.security.SecureStorage
import com.example.data.ssh.SshClientManager
import com.example.util.HapticManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import com.example.ui.dialogs.DeckDialog

class DeckViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: DeckRepository
    private val hapticManager: HapticManager = HapticManager(application)

    init {
        val database = AppDatabase.getInstance(application)
        val secureStorage = SecureStorage(application)
        val sshClientManager = SshClientManager(secureStorage)
        repository = DeckRepository(database, secureStorage, sshClientManager)
    }

    val buttons: StateFlow<List<DeckButton>> = repository.allButtons
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val history: StateFlow<List<ExecutionHistory>> = repository.allHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedCategory = MutableStateFlow("Todos")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    val filteredButtons: StateFlow<List<DeckButton>> = combine(buttons, _selectedCategory) { list, cat ->
        if (cat == "Todos") list else list.filter { it.category.equals(cat, ignoreCase = true) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val categories: StateFlow<List<String>> = buttons.combine(MutableStateFlow(Unit)) { list, _ ->
        val cats = list.map { it.category.trim() }.filter { it.isNotBlank() }.distinct()
        listOf("Todos") + cats
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), listOf("Todos"))

    private val _connectionStatus = MutableStateFlow(ConnectionStatus.DISCONNECTED)
    val connectionStatus: StateFlow<ConnectionStatus> = _connectionStatus.asStateFlow()

    private val _isExecuting = MutableStateFlow(false)
    val isExecuting: StateFlow<Boolean> = _isExecuting.asStateFlow()

    private val _activeExecutingButtonId = MutableStateFlow<Long?>(null)
    val activeExecutingButtonId: StateFlow<Long?> = _activeExecutingButtonId.asStateFlow()

    private val _activeExecutingName = MutableStateFlow<String?>(null)
    val activeExecutingName: StateFlow<String?> = _activeExecutingName.asStateFlow()

    private val _consoleLines = MutableStateFlow<List<ConsoleLine>>(emptyList())
    val consoleLines: StateFlow<List<ConsoleLine>> = _consoleLines.asStateFlow()

    private val _isConsoleExpanded = MutableStateFlow(false)
    val isConsoleExpanded: StateFlow<Boolean> = _isConsoleExpanded.asStateFlow()

    private val _quickCommand = MutableStateFlow("")
    val quickCommand: StateFlow<String> = _quickCommand.asStateFlow()

    private val _sshConfig = MutableStateFlow(repository.getSshConfig())
    val sshConfig: StateFlow<SshConfig> = _sshConfig.asStateFlow()

    private val _activeDialog = MutableStateFlow<DeckDialog?>(null)
    val activeDialog: StateFlow<DeckDialog?> = _activeDialog.asStateFlow()

    private val _isTestingConnection = MutableStateFlow(false)
    val isTestingConnection: StateFlow<Boolean> = _isTestingConnection.asStateFlow()

    private val _testConnectionResult = MutableStateFlow<String?>(null)
    val testConnectionResult: StateFlow<String?> = _testConnectionResult.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private var activeJob: Job? = null
    private var hasTriggeredAppOpen = false

    init {
        // Run button marked with runOnAppOpen if configured
        viewModelScope.launch {
            buttons.collect { list ->
                if (!hasTriggeredAppOpen && list.isNotEmpty()) {
                    hasTriggeredAppOpen = true
                    val autoButton = list.find { it.runOnAppOpen }
                    if (autoButton != null) {
                        executeButton(autoButton)
                    }
                }
            }
        }
    }

    fun selectCategory(category: String) {
        _selectedCategory.value = category
    }

    fun setQuickCommand(command: String) {
        _quickCommand.value = command
    }

    fun toggleConsoleExpanded() {
        _isConsoleExpanded.value = !_isConsoleExpanded.value
    }

    fun setConsoleExpanded(expanded: Boolean) {
        _isConsoleExpanded.value = expanded
    }

    fun openDialog(dialog: DeckDialog) {
        _activeDialog.value = dialog
    }

    fun dismissDialog() {
        _activeDialog.value = null
    }

    fun clearToastMessage() {
        _toastMessage.value = null
    }

    fun clearConsole() {
        _consoleLines.value = emptyList()
    }

    fun onButtonClick(button: DeckButton) {
        if (button.confirmBeforeRun) {
            _activeDialog.value = DeckDialog.ConfirmExecution(button)
        } else {
            executeButton(button)
        }
    }

    fun executeButton(button: DeckButton) {
        if (_isExecuting.value) {
            _toastMessage.value = "Ya hay un comando en ejecución. Deténlo antes de iniciar otro."
            return
        }

        hapticManager.vibrateStart()
        _isConsoleExpanded.value = true
        _activeExecutingButtonId.value = button.id
        _activeExecutingName.value = button.name
        _isExecuting.value = true
        _connectionStatus.value = ConnectionStatus.CONNECTING

        val startTime = System.currentTimeMillis()
        val accumulatedOutput = StringBuilder()

        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            repository.executeStream(
                command = button.command,
                isNohup = button.isNohup,
                timeoutSeconds = button.timeoutSeconds
            ).catch { e ->
                _connectionStatus.value = ConnectionStatus.ERROR
                val errText = e.message ?: "Error desconocido"
                val errLine = ConsoleLine(text = "✗ $errText", isError = true, isSystem = true)
                appendConsoleLine(errLine)
                accumulatedOutput.appendLine(errLine.text)

                hapticManager.vibrateError()
                _isExecuting.value = false
                _activeExecutingButtonId.value = null
                _activeExecutingName.value = null

                repository.recordHistory(
                    ExecutionHistory(
                        buttonId = button.id,
                        buttonName = button.name,
                        command = button.command,
                        timestamp = startTime,
                        durationMs = System.currentTimeMillis() - startTime,
                        exitCode = -1,
                        output = accumulatedOutput.toString(),
                        status = "FAILED"
                    )
                )
            }.collect { line ->
                _connectionStatus.value = ConnectionStatus.CONNECTED
                appendConsoleLine(line)
                accumulatedOutput.appendLine(line.text)

                if (line.isSystem && line.text.contains("Finalizado con éxito")) {
                    hapticManager.vibrateSuccess()
                } else if (line.isSystem && (line.text.contains("Finalizado con código de salida") || line.text.contains("cancelado") || line.text.contains("Tiempo de espera"))) {
                    hapticManager.vibrateError()
                }
            }

            val finalDuration = System.currentTimeMillis() - startTime
            val isSuccess = !accumulatedOutput.contains("código de salida") || accumulatedOutput.contains("código 0")

            repository.recordHistory(
                ExecutionHistory(
                    buttonId = button.id,
                    buttonName = button.name,
                    command = button.command,
                    timestamp = startTime,
                    durationMs = finalDuration,
                    exitCode = if (isSuccess) 0 else 1,
                    output = accumulatedOutput.toString(),
                    status = if (isSuccess) "SUCCESS" else "FAILED"
                )
            )

            _isExecuting.value = false
            _activeExecutingButtonId.value = null
            _activeExecutingName.value = null
        }
    }

    fun executeQuickCommand() {
        val cmd = _quickCommand.value.trim()
        if (cmd.isBlank()) return
        if (_isExecuting.value) {
            _toastMessage.value = "Ya hay un comando en ejecución."
            return
        }

        val virtualButton = DeckButton(
            id = -1,
            name = "Comando rápido",
            category = "Rápido",
            command = cmd,
            colorHex = "#06B6D4"
        )
        executeButton(virtualButton)
    }

    fun cancelActiveExecution() {
        if (_isExecuting.value) {
            repository.cancelActiveCommand()
            activeJob?.cancel()
            _isExecuting.value = false
            _activeExecutingButtonId.value = null
            _activeExecutingName.value = null
            hapticManager.vibrateError()
            appendConsoleLine(ConsoleLine(text = "⏹ Ejecución cancelada por el usuario.", isError = true, isSystem = true))
        }
    }

    private fun appendConsoleLine(line: ConsoleLine) {
        val current = _consoleLines.value
        // Keep max 600 lines in console buffer to ensure high performance
        val updated = if (current.size > 600) {
            current.drop(100) + line
        } else {
            current + line
        }
        _consoleLines.value = updated
    }

    fun saveButton(button: DeckButton) {
        viewModelScope.launch {
            repository.saveButton(button)
            _toastMessage.value = "Botón '${button.name}' guardado"
        }
    }

    fun duplicateButton(button: DeckButton) {
        viewModelScope.launch {
            repository.duplicateButton(button)
            _toastMessage.value = "Botón duplicado"
        }
    }

    fun deleteButton(button: DeckButton) {
        viewModelScope.launch {
            repository.deleteButton(button)
            _toastMessage.value = "Botón eliminado"
        }
    }

    fun saveSshConfig(config: SshConfig) {
        repository.saveSshConfig(config)
        _sshConfig.value = config
        _connectionStatus.value = ConnectionStatus.DISCONNECTED
        _toastMessage.value = "Configuración SSH guardada"
    }

    fun testConnection() {
        _isTestingConnection.value = true
        _testConnectionResult.value = null
        viewModelScope.launch {
            val result = repository.testConnection()
            _isTestingConnection.value = false
            result.onSuccess {
                _testConnectionResult.value = it
                _connectionStatus.value = ConnectionStatus.CONNECTED
                hapticManager.vibrateSuccess()
            }.onFailure {
                _testConnectionResult.value = "Error: ${it.message}"
                _connectionStatus.value = ConnectionStatus.ERROR
                hapticManager.vibrateError()
            }
        }
    }

    fun clearFingerprint() {
        repository.clearHostFingerprint()
        _sshConfig.value = repository.getSshConfig()
        _toastMessage.value = "Huella de host olvidada"
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearHistory()
            _toastMessage.value = "Historial borrado"
        }
    }

    fun exportButtonsJson(): String {
        return repository.exportButtonsToJson(buttons.value)
    }

    fun importButtonsJson(jsonStr: String) {
        viewModelScope.launch {
            try {
                val count = repository.importButtonsFromJson(jsonStr)
                _toastMessage.value = "Se importaron $count botones con éxito"
            } catch (e: Exception) {
                _toastMessage.value = "Error al importar JSON: ${e.message}"
            }
        }
    }

    fun restorePreloadedButtons() {
        viewModelScope.launch {
            repository.restoreDefaultButtons()
            _toastMessage.value = "Botones predeterminados restaurados"
        }
    }
}
