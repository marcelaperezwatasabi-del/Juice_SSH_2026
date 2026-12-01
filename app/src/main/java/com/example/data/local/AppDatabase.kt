package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.Category
import com.example.data.model.DeckButton
import com.example.data.model.ExecutionHistory
import com.example.data.model.SshConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [DeckButton::class, ExecutionHistory::class, Category::class],
    version = 4,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun deckButtonDao(): DeckButtonDao
    abstract fun executionHistoryDao(): ExecutionHistoryDao
    abstract fun categoryDao(): CategoryDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // 1. Create categories table
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `categories` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `colorHex` TEXT NOT NULL,
                        `sortOrder` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )

                // 2. Add categoryId column to deck_buttons table
                db.execSQL("ALTER TABLE `deck_buttons` ADD COLUMN `categoryId` INTEGER NOT NULL DEFAULT 0")

                // 3. Populate categories from existing deck_buttons distinct category values
                db.execSQL(
                    """
                    INSERT INTO `categories` (`name`, `colorHex`, `sortOrder`)
                    SELECT DISTINCT `category`, '#10B981', 0 FROM `deck_buttons`
                    WHERE `category` IS NOT NULL AND TRIM(`category`) != ''
                    """.trimIndent()
                )

                // 4. Update categoryId in deck_buttons matching category name
                db.execSQL(
                    """
                    UPDATE `deck_buttons`
                    SET `categoryId` = (
                        SELECT `categories`.`id` FROM `categories`
                        WHERE `categories`.`name` = `deck_buttons`.`category`
                        LIMIT 1
                    )
                    WHERE EXISTS (
                        SELECT 1 FROM `categories`
                        WHERE `categories`.`name` = `deck_buttons`.`category`
                    )
                    """.trimIndent()
                )

                // 5. Ensure any unassigned buttons belong to 'General'
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO `categories` (`name`, `colorHex`, `sortOrder`)
                    SELECT 'General', '#10B981', 0
                    WHERE EXISTS (SELECT 1 FROM `deck_buttons` WHERE `categoryId` = 0)
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    UPDATE `deck_buttons`
                    SET `categoryId` = (
                        SELECT `id` FROM `categories` WHERE `name` = 'General' LIMIT 1
                    )
                    WHERE `categoryId` = 0
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `deck_buttons` ADD COLUMN `deviceId` TEXT NOT NULL DEFAULT '${SshConfig.DEFAULT_DEVICE_ID}'"
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `categories` ADD COLUMN `deviceId` TEXT NOT NULL DEFAULT '${SshConfig.DEFAULT_DEVICE_ID}'"
                )
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "termuxdeck_database"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            // Populate default sample categories and buttons on fresh install
                            CoroutineScope(Dispatchers.IO).launch {
                                val database = getInstance(context)
                                database.categoryDao().insertAll(getPreloadedCategories())
                                database.deckButtonDao().insertAll(getPreloadedButtons())
                            }
                        }
                    })
                    .build()
                INSTANCE = instance
                instance
            }
        }

        fun getPreloadedCategories(): List<Category> {
            return listOf(
                Category(id = 1, name = "ntfy", colorHex = "#10B981", sortOrder = 0),
                Category(id = 2, name = "Sistema", colorHex = "#6366F1", sortOrder = 1),
                Category(id = 3, name = "Bots", colorHex = "#8B5CF6", sortOrder = 2)
            )
        }

        fun getPreloadedButtons(): List<DeckButton> {
            return listOf(
                DeckButton(
                    id = 1,
                    name = "Iniciar ntfy",
                    category = "ntfy",
                    categoryId = 1,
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
                    categoryId = 1,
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
                    categoryId = 1,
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
                    categoryId = 1,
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
                    categoryId = 2,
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
                    categoryId = 3,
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
                    categoryId = 2,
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
                    categoryId = 2,
                    command = "uptime; df -h ~ | tail -n 1",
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
