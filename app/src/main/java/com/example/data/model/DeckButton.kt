package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import org.json.JSONObject

@Entity(tableName = "deck_buttons")
data class DeckButton(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val category: String = "General",
    val command: String,
    val colorHex: String = "#10B981",
    val isNohup: Boolean = false,
    val confirmBeforeRun: Boolean = false,
    val runOnAppOpen: Boolean = false,
    val timeoutSeconds: Int = 0,
    val sortOrder: Int = 0,
    val categoryId: Long = 0L,
    val deviceId: String = SshConfig.DEFAULT_DEVICE_ID
) {
    fun isSharedAcrossAllDevices(): Boolean = deviceId == ALL_DEVICES_ID

    fun toJson(): JSONObject {
        val json = JSONObject()
        json.put("id", id)
        json.put("name", name)
        json.put("category", category)
        json.put("categoryId", categoryId)
        json.put("command", command)
        json.put("colorHex", colorHex)
        json.put("isNohup", isNohup)
        json.put("confirmBeforeRun", confirmBeforeRun)
        json.put("runOnAppOpen", runOnAppOpen)
        json.put("timeoutSeconds", timeoutSeconds)
        json.put("sortOrder", sortOrder)
        json.put("deviceId", deviceId)
        return json
    }

    companion object {
        const val ALL_DEVICES_ID = "ALL"

        fun fromJson(json: JSONObject): DeckButton {
            val parsedDeviceId = json.optString("deviceId", SshConfig.DEFAULT_DEVICE_ID)
                .ifBlank { SshConfig.DEFAULT_DEVICE_ID }
            return DeckButton(
                id = json.optLong("id", 0L),
                name = json.optString("name", "Comando"),
                category = json.optString("category", "General"),
                categoryId = json.optLong("categoryId", 0L),
                command = json.optString("command", "echo 'Hola Termux'"),
                colorHex = json.optString("colorHex", "#10B981"),
                isNohup = json.optBoolean("isNohup", false),
                confirmBeforeRun = json.optBoolean("confirmBeforeRun", false),
                runOnAppOpen = json.optBoolean("runOnAppOpen", false),
                timeoutSeconds = json.optInt("timeoutSeconds", 0),
                sortOrder = json.optInt("sortOrder", 0),
                deviceId = parsedDeviceId
            )
        }
    }
}
