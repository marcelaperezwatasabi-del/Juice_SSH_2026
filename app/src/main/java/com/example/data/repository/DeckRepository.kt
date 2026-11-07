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
        // Ensure categoryId is valid
        var targetButton = button
        if (targetButton.categoryId == 0L && targetButton.category.isNotBlank()) {
            val existing = categoryDao.getCategoryByName(targetButton.category)
            if (existing != null) {
                targetButton = targetButton.copy(categoryId = existing.id)
            } else {
                val newCatId = categoryDao.insert(
                    Category(name = targetButton.category, colorHex = targetButton.colorHex)
                )
                targetButton = targetButton.copy(categoryId = newCatId)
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
        return if (category.id == 0L) {
            val existingCount = categoryDao.count()
            categoryDao.insert(category.copy(sortOrder = existingCount))
        } else {
            categoryDao.update(category)
            category.id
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
            // Find or create "Sin categoría"
            var uncategorized = categoryDao.getCategoryByName("Sin categoría")
            if (uncategorized == null) {
                val newId = categoryDao.insert(
                    Category(
                        name = "Sin categoría",
                        colorHex = "#64748B",
                        sortOrder = 999
                    )
                )
                uncategorized = Category(id = newId, name = "Sin categoría", colorHex = "#64748B", sortOrder = 999)
            }
            buttonDao.moveButtonsToCategory(category.id, uncategorized.id, uncategorized.name)
        } else {
            buttonDao.deleteByCategoryId(category.id)
        }
        categoryDao.delete(category)
    }

    suspend fun restoreDefaultButtons() {
        val defaultCategories = AppDatabase.getPreloadedCategories()
        categoryDao.insertAll(defaultCategories)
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
        val trimmed = jsonStr.trim()
        if (trimmed.startsWith("{")) {
            val root = JSONObject(trimmed)
            if (root.has("categories")) {
                val catArray = root.getJSONArray("categories")
                val importedCats = mutableListOf<Category>()
                for (i in 0 until catArray.length()) {
                    importedCats.add(Category.fromJson(catArray.getJSONObject(i)))
                }
                if (importedCats.isNotEmpty()) {
                    categoryDao.insertAll(importedCats)
                }
            }
            if (root.has("buttons")) {
                val btnArray = root.getJSONArray("buttons")
                val importedBtns = mutableListOf<DeckButton>()
                for (i in 0 until btnArray.length()) {
                    importedBtns.add(DeckButton.fromJson(btnArray.getJSONObject(i)))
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
                list.add(btn)
            }
            if (list.isNotEmpty()) {
                // Ensure categories exist
                list.forEach { btn ->
                    if (btn.category.isNotBlank() && categoryDao.getCategoryByName(btn.category) == null) {
                        categoryDao.insert(Category(name = btn.category, colorHex = btn.colorHex))
                    }
                }
                buttonDao.insertAll(list)
            }
            return list.size
        }
    }
}
