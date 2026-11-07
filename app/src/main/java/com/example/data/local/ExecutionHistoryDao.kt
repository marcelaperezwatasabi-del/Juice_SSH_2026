package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.ExecutionHistory
import kotlinx.coroutines.flow.Flow

@Dao
interface ExecutionHistoryDao {
    @Query("SELECT * FROM execution_history ORDER BY timestamp DESC LIMIT 100")
    fun getAllHistory(): Flow<List<ExecutionHistory>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(history: ExecutionHistory): Long

    @Query("DELETE FROM execution_history")
    suspend fun clearAll()

    @Query("DELETE FROM execution_history WHERE id = :id")
    suspend fun deleteById(id: Long)
}
