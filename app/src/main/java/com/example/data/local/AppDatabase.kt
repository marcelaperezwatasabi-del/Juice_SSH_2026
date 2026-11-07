package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.DeckButton
import com.example.data.model.ExecutionHistory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [DeckButton::class, ExecutionHistory::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun deckButtonDao(): DeckButtonDao
    abstract fun executionHistoryDao(): ExecutionHistoryDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "termuxdeck_database"
                )
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            // Populate default sample buttons on first run
                            CoroutineScope(Dispatchers.IO).launch {
                                getInstance(context).deckButtonDao().insertAll(getPreloadedButtons())
                            }
                        }
                    })
                    .build()
                INSTANCE = instance
                instance
            }
        }

        fun getPreloadedButtons(): List<DeckButton> {
            return listOf(
                DeckButton(
                    id = 1,
                    name = "Iniciar ntfy",
                    category = "ntfy",
                    command = "termux-wake-lock; proot-distro login debian -- bash -c \"pkill ntfy; nohup ntfy serve > /var/log/ntfy.log 2>&1 &\"; sleep 3; curl -s http://127.0.0.1:8080/v1/health",
                    colorHex = "#10B981",
                    isNohup = false,
                    confirmBeforeRun = false,
                    runOnAppOpen = false,
                    timeoutSeconds = 30,
                    sortOrder = 0
                ),
                DeckButton(
                    id = 2,
                    name = "Estado ntfy",
                    category = "ntfy",
                    command = "curl -s http://127.0.0.1:8080/v1/health",
                    colorHex = "#06B6D4",
                    isNohup = false,
                    confirmBeforeRun = false,
                    runOnAppOpen = false,
                    timeoutSeconds = 10,
                    sortOrder = 1
                ),
                DeckButton(
                    id = 3,
                    name = "Detener ntfy",
                    category = "ntfy",
                    command = "proot-distro login debian -- pkill ntfy",
                    colorHex = "#EF4444",
                    isNohup = false,
                    confirmBeforeRun = true,
                    runOnAppOpen = false,
                    timeoutSeconds = 10,
                    sortOrder = 2
                ),
                DeckButton(
                    id = 4,
                    name = "Ver log ntfy",
                    category = "ntfy",
                    command = "proot-distro login debian -- tail -n 50 /var/log/ntfy.log",
                    colorHex = "#F59E0B",
                    isNohup = false,
                    confirmBeforeRun = false,
                    runOnAppOpen = false,
                    timeoutSeconds = 10,
                    sortOrder = 3
                ),
                DeckButton(
                    id = 5,
                    name = "Actualizar paquetes",
                    category = "Sistema",
                    command = "pkg update -y && pkg upgrade -y",
                    colorHex = "#6366F1",
                    isNohup = false,
                    confirmBeforeRun = true,
                    runOnAppOpen = false,
                    timeoutSeconds = 180,
                    sortOrder = 4
                ),
                DeckButton(
                    id = 6,
                    name = "Procesos node",
                    category = "Bots",
                    command = "ps aux | grep -i node | grep -v grep",
                    colorHex = "#8B5CF6",
                    isNohup = false,
                    confirmBeforeRun = false,
                    runOnAppOpen = false,
                    timeoutSeconds = 10,
                    sortOrder = 5
                ),
                DeckButton(
                    id = 7,
                    name = "Espacio en disco",
                    category = "Sistema",
                    command = "df -h ~",
                    colorHex = "#14B8A6",
                    isNohup = false,
                    confirmBeforeRun = false,
                    runOnAppOpen = false,
                    timeoutSeconds = 10,
                    sortOrder = 6
                ),
                DeckButton(
                    id = 8,
                    name = "IP y uptime",
                    category = "Sistema",
                    command = "ip -4 addr show | grep inet; uptime",
                    colorHex = "#3B82F6",
                    isNohup = false,
                    confirmBeforeRun = false,
                    runOnAppOpen = false,
                    timeoutSeconds = 10,
                    sortOrder = 7
                )
            )
        }
    }
}
