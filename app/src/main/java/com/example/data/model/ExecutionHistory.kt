package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "execution_history")
data class ExecutionHistory(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val buttonId: Long? = null,
    val buttonName: String,
    val command: String,
    val timestamp: Long = System.currentTimeMillis(),
    val durationMs: Long = 0,
    val exitCode: Int = 0,
    val output: String = "",
    val status: String = "SUCCESS" // SUCCESS, FAILED, CANCELLED, TIMEOUT
)
