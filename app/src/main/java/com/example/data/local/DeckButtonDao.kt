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

    @Query("SELECT * FROM deck_buttons WHERE id = :id LIMIT 1")
    suspend fun getButtonById(id: Long): DeckButton?

    @Query("SELECT * FROM deck_buttons WHERE runOnAppOpen = 1 LIMIT 1")
    suspend fun getAppOpenButton(): DeckButton?

    @Query("SELECT COUNT(*) FROM deck_buttons")
    suspend fun count(): Int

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

    @Query("DELETE FROM deck_buttons")
    suspend fun clearAll()
}
