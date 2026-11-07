package com.example.data.repository

import com.example.data.local.AppDatabase
import com.example.data.local.DeckButtonDao
import com.example.data.local.ExecutionHistoryDao
import com.example.data.model.ConsoleLine
import com.example.data.model.DeckButton
import com.example.data.model.ExecutionHistory
import com.example.data.model.SshConfig
import com.example.data.security.SecureStorage
import com.example.data.ssh.SshClientManager
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray

class DeckRepository(
    private val database: AppDatabase,
    val secureStorage: SecureStorage,
    val sshClientManager: SshClientManager
) {
    private val buttonDao: DeckButtonDao = database.deckButtonDao()
    private val historyDao: ExecutionHistoryDao = database.executionHistoryDao()

    val allButtons: Flow<List<DeckButton>> = buttonDao.getAllButtons()
    val allHistory: Flow<List<ExecutionHistory>> = historyDao.getAllHistory()

    suspend fun getButtonById(id: Long): DeckButton? = buttonDao.getButtonById(id)

    suspend fun getAppOpenButton(): DeckButton? = buttonDao.getAppOpenButton()

    suspend fun saveButton(button: DeckButton): Long {
        return if (button.id == 0L) {
            buttonDao.insert(button)
        } else {
            buttonDao.update(button)
            button.id
        }
    }

    suspend fun duplicateButton(button: DeckButton): Long {
        val copy = button.copy(
            id = 0,
            name = "${button.name} (copia)",
            runOnAppOpen = false
        )
        return buttonDao.insert(copy)
    }

    suspend fun deleteButton(button: DeckButton) {
        buttonDao.delete(button)
    }

    suspend fun deleteButtonById(id: Long) {
        buttonDao.deleteById(id)
    }

    suspend fun restoreDefaultButtons() {
        val defaults = AppDatabase.getPreloadedButtons()
        buttonDao.insertAll(defaults)
    }

    suspend fun recordHistory(history: ExecutionHistory): Long {
        return historyDao.insert(history)
    }

    suspend fun clearHistory() {
        historyDao.clearAll()
    }

    fun getSshConfig(): SshConfig = secureStorage.getSshConfig()

    fun saveSshConfig(config: SshConfig) {
        secureStorage.saveSshConfig(config)
        sshClientManager.resetSession()
    }

    fun clearHostFingerprint() {
        secureStorage.clearFingerprint()
        sshClientManager.resetSession()
    }

    suspend fun testConnection(): Result<String> = sshClientManager.testConnection()

    fun executeStream(command: String, isNohup: Boolean, timeoutSeconds: Int): Flow<ConsoleLine> {
        return sshClientManager.executeCommandStream(command, isNohup, timeoutSeconds)
    }

    fun cancelActiveCommand() {
        sshClientManager.cancelActiveCommand()
    }

    /**
     * Export buttons to JSON string.
     */
    fun exportButtonsToJson(buttons: List<DeckButton>): String {
        val array = JSONArray()
        for (btn in buttons) {
            array.put(btn.toJson())
        }
        return array.toString(2)
    }

    /**
     * Import buttons from JSON string.
     */
    suspend fun importButtonsFromJson(jsonStr: String): Int {
        val array = JSONArray(jsonStr)
        val list = mutableListOf<DeckButton>()
        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            list.add(DeckButton.fromJson(obj))
        }
        if (list.isNotEmpty()) {
            buttonDao.insertAll(list)
        }
        return list.size
    }
}
