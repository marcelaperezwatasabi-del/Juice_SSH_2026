package com.example.data.model

import org.json.JSONObject
import java.util.UUID

enum class SshAuthType {
    PASSWORD,
    PRIVATE_KEY
}

data class SshConfig(
    val id: String = DEFAULT_DEVICE_ID,
    val name: String = DEFAULT_DEVICE_NAME,
    val host: String = "100.122.88.44",
    val port: Int = 8022,
    val username: String = "u0_a112",
    val authType: SshAuthType = SshAuthType.PASSWORD,
    val password: String = "",
    val privateKey: String = "",
    val passphrase: String = "",
    val knownHostFingerprint: String = "",
    val colorHex: String = "#10B981"
) {
    fun toJson(): JSONObject {
        return JSONObject().apply {
            put("id", id)
            put("name", name)
            put("host", host)
            put("port", port)
            put("username", username)
            put("authType", authType.name)
            put("password", password)
            put("privateKey", privateKey)
            put("passphrase", passphrase)
            put("knownHostFingerprint", knownHostFingerprint)
            put("colorHex", colorHex)
        }
    }

    companion object {
        const val DEFAULT_DEVICE_ID = "default_device"
        const val DEFAULT_DEVICE_NAME = "Termux Principal"

        fun newId(): String = UUID.randomUUID().toString()

        fun fromJson(json: JSONObject): SshConfig {
            val authTypeStr = json.optString("authType", SshAuthType.PASSWORD.name)
            val parsedAuth = try {
                SshAuthType.valueOf(authTypeStr)
            } catch (_: Exception) {
                SshAuthType.PASSWORD
            }
            return SshConfig(
                id = json.optString("id", "").ifBlank { newId() },
                name = json.optString("name", DEFAULT_DEVICE_NAME).ifBlank { DEFAULT_DEVICE_NAME },
                host = json.optString("host", "100.122.88.44"),
                port = json.optInt("port", 8022),
                username = json.optString("username", "u0_a112"),
                authType = parsedAuth,
                password = json.optString("password", ""),
                privateKey = json.optString("privateKey", ""),
                passphrase = json.optString("passphrase", ""),
                knownHostFingerprint = json.optString("knownHostFingerprint", ""),
                colorHex = json.optString("colorHex", "#10B981")
            )
        }
    }
}

enum class ConnectionStatus {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    ERROR
}

data class ConsoleLine(
    val text: String,
    val isError: Boolean = false,
    val isSystem: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)
