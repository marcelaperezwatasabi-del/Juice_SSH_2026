package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.DeckButton
import kotlinx.coroutines.flow.Flow

@Dao
interface DeckButtonDao {
    @Query("SELECT * FROM deck_buttons ORDER BY sortOrder ASC, id ASC")
    fun getAllButtons(): Flow<List<DeckButton>>

    @Query("SELECT * FROM deck_buttons ORDER BY sortOrder ASC, id ASC")
    suspend fun getAllButtonsList(): List<DeckButton>

    @Query("SELECT * FROM deck_buttons WHERE deviceId = :deviceId OR deviceId = 'ALL' ORDER BY sortOrder ASC, id ASC")
    fun getButtonsForDevice(deviceId: String): Flow<List<DeckButton>>

    @Query("SELECT * FROM deck_buttons WHERE categoryId = :categoryId ORDER BY sortOrder ASC, id ASC")
    fun getButtonsByCategoryId(categoryId: Long): Flow<List<DeckButton>>

    @Query("SELECT * FROM deck_buttons WHERE id = :id LIMIT 1")
    suspend fun getButtonById(id: Long): DeckButton?

    @Query("SELECT * FROM deck_buttons WHERE runOnAppOpen = 1 LIMIT 1")
    suspend fun getAppOpenButton(): DeckButton?

    @Query("SELECT COUNT(*) FROM deck_buttons")
    suspend fun count(): Int

    @Query("SELECT COUNT(*) FROM deck_buttons WHERE categoryId = :categoryId")
    suspend fun countByCategoryId(categoryId: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(button: DeckButton): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(buttons: List<DeckButton>)

    @Update
    suspend fun update(button: DeckButton)

    @Delete
    suspend fun delete(button: DeckButton)

    @Query("DELETE FROM deck_buttons WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM deck_buttons WHERE categoryId = :categoryId")
    suspend fun deleteByCategoryId(categoryId: Long)

    @Query("DELETE FROM deck_buttons WHERE deviceId = :deviceId")
    suspend fun deleteByDeviceId(deviceId: String)

    @Query("UPDATE deck_buttons SET categoryId = :newCategoryId, category = :newCategoryName WHERE categoryId = :oldCategoryId")
    suspend fun moveButtonsToCategory(oldCategoryId: Long, newCategoryId: Long, newCategoryName: String)

    @Query("UPDATE deck_buttons SET categoryId = :newCategoryId, category = :newCategoryName WHERE id = :buttonId")
    suspend fun updateButtonCategory(buttonId: Long, newCategoryId: Long, newCategoryName: String)

    @Query("DELETE FROM deck_buttons")
    suspend fun clearAll()
}
