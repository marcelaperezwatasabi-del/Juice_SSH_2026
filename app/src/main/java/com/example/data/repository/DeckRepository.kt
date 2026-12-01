package com.example.data.repository

import com.example.data.local.AppDatabase
import com.example.data.local.CategoryDao
import com.example.data.local.DeckButtonDao
import com.example.data.local.ExecutionHistoryDao
import com.example.data.model.Category
import com.example.data.model.ConsoleLine
import com.example.data.model.DeckButton
import com.example.data.model.ExecutionHistory
import com.example.data.model.SshConfig
import com.example.data.preferences.AppThemeMode
import com.example.data.preferences.ThemePreferences
import com.example.data.security.SecureStorage
import com.example.data.ssh.SshClientManager
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject

class DeckRepository(
    private val database: AppDatabase,
    val secureStorage: SecureStorage,
    val sshClientManager: SshClientManager,
    private val themePreferences: ThemePreferences
) {
    private val buttonDao: DeckButtonDao = database.deckButtonDao()
    private val historyDao: ExecutionHistoryDao = database.executionHistoryDao()
    private val categoryDao: CategoryDao = database.categoryDao()

    val allButtons: Flow<List<DeckButton>> = buttonDao.getAllButtons()
    val allHistory: Flow<List<ExecutionHistory>> = historyDao.getAllHistory()
    val allCategories: Flow<List<Category>> = categoryDao.getAllCategories()
    val themeMode: Flow<AppThemeMode> = themePreferences.themeMode

    suspend fun setThemeMode(mode: AppThemeMode) {
        themePreferences.setThemeMode(mode)
    }

    suspend fun getButtonById(id: Long): DeckButton? = buttonDao.getButtonById(id)

    suspend fun getAppOpenButton(): DeckButton? = buttonDao.getAppOpenButton()

    suspend fun saveButton(button: DeckButton): Long {
        val activeId = secureStorage.getActiveDeviceId()
        val resolvedDeviceId = button.deviceId.ifBlank { activeId }
        var targetButton = button.copy(deviceId = resolvedDeviceId)

        if (targetButton.category.isBlank()) {
            // Intentionally no tab ("Sin pestaña / Solo en Todos")
            targetButton = targetButton.copy(categoryId = 0L, category = "")
        } else {
            val categoryScopeDeviceId = if (resolvedDeviceId == DeckButton.ALL_DEVICES_ID) {
                activeId
            } else {
                resolvedDeviceId
            }
            val existingById = if (targetButton.categoryId > 0L) {
                categoryDao.getCategoryById(targetButton.categoryId)
            } else {
                null
            }
            val needsRelink = existingById == null ||
                (resolvedDeviceId != DeckButton.ALL_DEVICES_ID && existingById.deviceId != categoryScopeDeviceId)

            if (needsRelink) {
                val matching = categoryDao.getCategoryByNameForDevice(targetButton.category, categoryScopeDeviceId)
                if (matching != null) {
                    targetButton = targetButton.copy(categoryId = matching.id, category = matching.name)
                } else {
                    val nextOrder = categoryDao.countForDevice(categoryScopeDeviceId)
                    val newCatId = categoryDao.insert(
                        Category(
                            name = targetButton.category,
                            colorHex = targetButton.colorHex,
                            sortOrder = nextOrder,
                            deviceId = categoryScopeDeviceId
                        )
                    )
                    targetButton = targetButton.copy(categoryId = newCatId)
                }
            }
        }

        return if (targetButton.id == 0L) {
            buttonDao.insert(targetButton)
        } else {
            buttonDao.update(targetButton)
            targetButton.id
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

    suspend fun moveButtonToCategory(buttonId: Long, targetCategory: Category) {
        buttonDao.updateButtonCategory(buttonId, targetCategory.id, targetCategory.name)
    }

    // --- Category Operations ---

    suspend fun saveCategory(category: Category): Long {
        val targetDeviceId = category.deviceId.ifBlank { secureStorage.getActiveDeviceId() }
        return if (category.id == 0L) {
            val existingCount = categoryDao.countForDevice(targetDeviceId)
            categoryDao.insert(
                category.copy(
                    deviceId = targetDeviceId,
                    sortOrder = existingCount
                )
            )
        } else {
            val normalized = category.copy(deviceId = targetDeviceId)
            categoryDao.update(normalized)
            normalized.id
        }
    }

    suspend fun updateCategory(category: Category) {
        categoryDao.update(category)
    }

    suspend fun reorderCategories(categories: List<Category>) {
        categories.forEachIndexed { index, cat ->
            categoryDao.update(cat.copy(sortOrder = index))
        }
    }

    suspend fun getButtonsCountForCategory(categoryId: Long): Int {
        return buttonDao.countByCategoryId(categoryId)
    }

    suspend fun deleteCategory(category: Category, moveButtonsToUncategorized: Boolean) {
        if (moveButtonsToUncategorized) {
            val scopeDeviceId = category.deviceId.ifBlank { secureStorage.getActiveDeviceId() }
            var uncategorized = categoryDao.getCategoryByNameForDevice("Sin categoría", scopeDeviceId)
            if (uncategorized == null) {
                val newId = categoryDao.insert(
                    Category(
                        name = "Sin categoría",
                        colorHex = "#64748B",
                        sortOrder = 999,
                        deviceId = scopeDeviceId
                    )
                )
                uncategorized = Category(
                    id = newId,
                    name = "Sin categoría",
                    colorHex = "#64748B",
                    sortOrder = 999,
                    deviceId = scopeDeviceId
                )
            }
            buttonDao.moveButtonsToCategory(category.id, uncategorized.id, uncategorized.name)
        } else {
            buttonDao.deleteByCategoryId(category.id)
        }
        categoryDao.delete(category)
    }

    suspend fun restoreDefaultButtons() {
        val activeId = secureStorage.getActiveDeviceId()
        val catIdMap = mutableMapOf<Long, Long>()
        var nextSortOrder = categoryDao.countForDevice(activeId)

        for (defCat in AppDatabase.getPreloadedCategories()) {
            val existing = categoryDao.getCategoryByNameForDevice(defCat.name, activeId)
            val realId = if (existing != null) {
                existing.id
            } else {
                categoryDao.insert(
                    defCat.copy(
                        id = 0L,
                        deviceId = activeId,
                        sortOrder = nextSortOrder++
                    )
                )
            }
            catIdMap[defCat.id] = realId
        }

        val defaults = AppDatabase.getPreloadedButtons().map { defBtn ->
            defBtn.copy(
                id = 0L,
                deviceId = activeId,
                categoryId = catIdMap[defBtn.categoryId] ?: 0L
            )
        }
        buttonDao.insertAll(defaults)
    }

    suspend fun ensureInitialData() {
        val catCount = categoryDao.count()
        val btnCount = buttonDao.count()
        if (catCount == 0 && btnCount == 0) {
            categoryDao.insertAll(AppDatabase.getPreloadedCategories())
            buttonDao.insertAll(AppDatabase.getPreloadedButtons())
        } else if (btnCount > 0) {
            // Only backfill buttons that have an explicit non-blank category name missing a valid categoryId
            val existingCats = categoryDao.getAllCategoriesList().toMutableList()
            val allBtns = buttonDao.getAllButtonsList()
            allBtns.forEach { btn ->
                if (btn.category.isNotBlank() && (btn.categoryId == 0L || existingCats.none { it.id == btn.categoryId })) {
                    val scopeDeviceId = if (btn.deviceId == DeckButton.ALL_DEVICES_ID || btn.deviceId.isBlank()) {
                        SshConfig.DEFAULT_DEVICE_ID
                    } else {
                        btn.deviceId
                    }
                    val matchingCat = existingCats.firstOrNull {
                        it.name == btn.category && it.deviceId == scopeDeviceId
                    }
                    if (matchingCat != null) {
                        buttonDao.updateButtonCategory(btn.id, matchingCat.id, matchingCat.name)
                    } else {
                        val order = existingCats.count { it.deviceId == scopeDeviceId }
                        val newCat = Category(
                            name = btn.category,
                            colorHex = btn.colorHex,
                            sortOrder = order,
                            deviceId = scopeDeviceId
                        )
                        val newId = categoryDao.insert(newCat)
                        existingCats.add(newCat.copy(id = newId))
                        buttonDao.updateButtonCategory(btn.id, newId, btn.category)
                    }
                }
            }
        }
    }

    suspend fun recordHistory(history: ExecutionHistory): Long {
        return historyDao.insert(history)
    }

    suspend fun clearHistory() {
        historyDao.clearAll()
    }

    fun getDevices(): List<SshConfig> = secureStorage.getDevices()

    fun getSshConfig(): SshConfig = secureStorage.getSshConfig()

    fun selectDevice(deviceId: String): SshConfig {
        val active = secureStorage.setActiveDevice(deviceId)
        sshClientManager.resetSession()
        return active
    }

    fun saveDevice(config: SshConfig, makeActive: Boolean = true): List<SshConfig> {
        val updated = secureStorage.saveDevice(config, makeActive)
        sshClientManager.resetSession()
        return updated
    }

    suspend fun deleteDevice(deviceId: String): List<SshConfig> {
        val existingDevices = secureStorage.getDevices()
        if (existingDevices.size <= 1) {
            return existingDevices
        }
        buttonDao.deleteByDeviceId(deviceId)
        categoryDao.deleteByDeviceId(deviceId)
        val updated = secureStorage.deleteDevice(deviceId)
        sshClientManager.resetSession()
        return updated
    }

    fun saveSshConfig(config: SshConfig) {
        secureStorage.saveSshConfig(config)
        sshClientManager.resetSession()
    }

    fun clearHostFingerprint(deviceId: String? = null) {
        secureStorage.clearFingerprint(deviceId)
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
     * Export categories and buttons to JSON string.
     */
    fun exportDataToJson(categories: List<Category>, buttons: List<DeckButton>): String {
        val root = JSONObject()
        val catArray = JSONArray()
        for (cat in categories) {
            catArray.put(cat.toJson())
        }
        val btnArray = JSONArray()
        for (btn in buttons) {
            btnArray.put(btn.toJson())
        }
        root.put("categories", catArray)
        root.put("buttons", btnArray)
        return root.toString(2)
    }

    /**
     * Backward-compatible export buttons.
     */
    fun exportButtonsToJson(buttons: List<DeckButton>): String {
        val array = JSONArray()
        for (btn in buttons) {
            array.put(btn.toJson())
        }
        return array.toString(2)
    }

    /**
     * Import buttons and categories from JSON string.
     */
    suspend fun importDataFromJson(jsonStr: String): Int {
        val activeId = secureStorage.getActiveDeviceId()
        val trimmed = jsonStr.trim()
        if (trimmed.startsWith("{")) {
            val root = JSONObject(trimmed)
            val categoryIdMap = mutableMapOf<Long, Long>()
            if (root.has("categories")) {
                val catArray = root.getJSONArray("categories")
                for (i in 0 until catArray.length()) {
                    val cat = Category.fromJson(catArray.getJSONObject(i))
                    val targetDeviceId = cat.deviceId.ifBlank { activeId }
                    val existing = categoryDao.getCategoryByNameForDevice(cat.name, targetDeviceId)
                    val newId = if (existing != null) {
                        existing.id
                    } else {
                        val nextOrder = categoryDao.countForDevice(targetDeviceId)
                        categoryDao.insert(
                            cat.copy(
                                id = 0L,
                                deviceId = targetDeviceId,
                                sortOrder = nextOrder
                            )
                        )
                    }
                    if (cat.id != 0L) {
                        categoryIdMap[cat.id] = newId
                    }
                }
            }
            if (root.has("buttons")) {
                val btnArray = root.getJSONArray("buttons")
                val importedBtns = mutableListOf<DeckButton>()
                for (i in 0 until btnArray.length()) {
                    val btn = DeckButton.fromJson(btnArray.getJSONObject(i))
                    val targetDeviceId = btn.deviceId.ifBlank { activeId }
                    val remappedCatId = categoryIdMap[btn.categoryId] ?: if (btn.category.isNotBlank()) {
                        val scopeDevice = if (targetDeviceId == DeckButton.ALL_DEVICES_ID) activeId else targetDeviceId
                        categoryDao.getCategoryByNameForDevice(btn.category, scopeDevice)?.id ?: 0L
                    } else {
                        0L
                    }
                    importedBtns.add(
                        btn.copy(
                            id = 0L,
                            deviceId = targetDeviceId,
                            categoryId = remappedCatId
                        )
                    )
                }
                if (importedBtns.isNotEmpty()) {
                    buttonDao.insertAll(importedBtns)
                    return importedBtns.size
                }
            }
            return 0
        } else {
            // Backward-compatible JSONArray of buttons
            val array = JSONArray(trimmed)
            val list = mutableListOf<DeckButton>()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val btn = DeckButton.fromJson(obj)
                val targetDeviceId = btn.deviceId.ifBlank { activeId }
                val catScopeDeviceId = if (targetDeviceId == DeckButton.ALL_DEVICES_ID) activeId else targetDeviceId
                val resolvedCatId = if (btn.category.isNotBlank()) {
                    val existing = categoryDao.getCategoryByNameForDevice(btn.category, catScopeDeviceId)
                    existing?.id ?: categoryDao.insert(
                        Category(
                            name = btn.category,
                            colorHex = btn.colorHex,
                            sortOrder = categoryDao.countForDevice(catScopeDeviceId),
                            deviceId = catScopeDeviceId
                        )
                    )
                } else {
                    0L
                }
                list.add(
                    btn.copy(
                        id = 0L,
                        deviceId = targetDeviceId,
                        categoryId = resolvedCatId
                    )
                )
            }
            if (list.isNotEmpty()) {
                buttonDao.insertAll(list)
            }
            return list.size
        }
    }
}
