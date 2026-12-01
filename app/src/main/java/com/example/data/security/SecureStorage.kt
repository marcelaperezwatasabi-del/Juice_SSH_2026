package com.example.data.security

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.example.data.model.SshAuthType
import com.example.data.model.SshConfig
import org.json.JSONArray

class SecureStorage(context: Context) {

    private val prefs: SharedPreferences = try {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

        EncryptedSharedPreferences.create(
            context,
            "termuxdeck_secure_prefs",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    } catch (e: Exception) {
        // Fallback to standard private preferences if Keystore has device-specific issues
        context.getSharedPreferences("termuxdeck_prefs_fallback", Context.MODE_PRIVATE)
    }

    @Synchronized
    private fun readDevicesInternal(): MutableList<SshConfig> {
        val raw = prefs.getString(KEY_DEVICES_JSON, null)
        if (!raw.isNullOrBlank()) {
            try {
                val arr = JSONArray(raw)
                val list = mutableListOf<SshConfig>()
                for (i in 0 until arr.length()) {
                    list.add(SshConfig.fromJson(arr.getJSONObject(i)))
                }
                if (list.isNotEmpty()) {
                    return list
                }
            } catch (_: Exception) {
                // Fall back to legacy migration if parsing fails
            }
        }

        // Migrate legacy single-device keys into multi-device encrypted storage
        val legacy = readLegacySshConfig()
        val initialList = mutableListOf(legacy)
        writeDevicesInternal(initialList)
        prefs.edit().putString(KEY_ACTIVE_DEVICE_ID, legacy.id).apply()
        return initialList
    }

    private fun readLegacySshConfig(): SshConfig {
        val host = prefs.getString(KEY_HOST, "100.122.88.44") ?: "100.122.88.44"
        val port = prefs.getInt(KEY_PORT, 8022)
        val username = prefs.getString(KEY_USER, "u0_a112") ?: "u0_a112"
        val authTypeStr = prefs.getString(KEY_AUTH_TYPE, SshAuthType.PASSWORD.name)
        val authType = try {
            SshAuthType.valueOf(authTypeStr ?: SshAuthType.PASSWORD.name)
        } catch (_: Exception) {
            SshAuthType.PASSWORD
        }
        val password = prefs.getString(KEY_PASSWORD, "") ?: ""
        val privateKey = prefs.getString(KEY_PRIVATE_KEY, "") ?: ""
        val passphrase = prefs.getString(KEY_PASSPHRASE, "") ?: ""
        val knownHostFingerprint = prefs.getString(KEY_FINGERPRINT, "") ?: ""

        return SshConfig(
            id = SshConfig.DEFAULT_DEVICE_ID,
            name = SshConfig.DEFAULT_DEVICE_NAME,
            host = host,
            port = port,
            username = username,
            authType = authType,
            password = password,
            privateKey = privateKey,
            passphrase = passphrase,
            knownHostFingerprint = knownHostFingerprint,
            colorHex = "#10B981"
        )
    }

    @Synchronized
    private fun writeDevicesInternal(devices: List<SshConfig>) {
        val arr = JSONArray()
        devices.forEach { arr.put(it.toJson()) }
        prefs.edit().putString(KEY_DEVICES_JSON, arr.toString()).apply()
    }

    @Synchronized
    fun getDevices(): List<SshConfig> {
        return readDevicesInternal()
    }

    @Synchronized
    fun getActiveDeviceId(): String {
        val devices = readDevicesInternal()
        val storedId = prefs.getString(KEY_ACTIVE_DEVICE_ID, null)
        val valid = devices.find { it.id == storedId }
        return if (valid != null) {
            valid.id
        } else {
            val fallbackId = devices.first().id
            prefs.edit().putString(KEY_ACTIVE_DEVICE_ID, fallbackId).apply()
            fallbackId
        }
    }

    @Synchronized
    fun getSshConfig(): SshConfig {
        val devices = readDevicesInternal()
        val activeId = prefs.getString(KEY_ACTIVE_DEVICE_ID, null)
        return devices.find { it.id == activeId } ?: devices.first()
    }

    @Synchronized
    fun setActiveDevice(deviceId: String): SshConfig {
        val devices = readDevicesInternal()
        val target = devices.find { it.id == deviceId } ?: devices.first()
        prefs.edit().putString(KEY_ACTIVE_DEVICE_ID, target.id).apply()
        return target
    }

    @Synchronized
    fun saveDevice(config: SshConfig, makeActive: Boolean = true): List<SshConfig> {
        val devices = readDevicesInternal()
        val targetId = config.id.ifBlank { SshConfig.newId() }
        val existingIdx = devices.indexOfFirst { it.id == targetId }
        val existing = if (existingIdx >= 0) devices[existingIdx] else null

        // Reset TOFU fingerprint automatically if host or port changed for the same profile
        val clearedFingerprintIfEndpointChanged = if (
            existing != null &&
            (existing.host != config.host || existing.port != config.port) &&
            existing.knownHostFingerprint == config.knownHostFingerprint
        ) {
            ""
        } else {
            config.knownHostFingerprint
        }

        val normalized = config.copy(
            id = targetId,
            name = config.name.trim().ifBlank { config.host.trim().ifBlank { SshConfig.DEFAULT_DEVICE_NAME } },
            host = config.host.trim(),
            username = config.username.trim(),
            privateKey = config.privateKey.trim(),
            knownHostFingerprint = clearedFingerprintIfEndpointChanged
        )

        if (existingIdx >= 0) {
            devices[existingIdx] = normalized
        } else {
            devices.add(normalized)
        }

        writeDevicesInternal(devices)
        if (makeActive) {
            prefs.edit().putString(KEY_ACTIVE_DEVICE_ID, normalized.id).apply()
        }
        return devices
    }

    @Synchronized
    fun deleteDevice(deviceId: String): List<SshConfig> {
        val devices = readDevicesInternal()
        if (devices.size <= 1) {
            return devices
        }
        val removed = devices.removeAll { it.id == deviceId }
        if (removed) {
            writeDevicesInternal(devices)
            val currentActive = prefs.getString(KEY_ACTIVE_DEVICE_ID, null)
            if (currentActive == deviceId || devices.none { it.id == currentActive }) {
                prefs.edit().putString(KEY_ACTIVE_DEVICE_ID, devices.first().id).apply()
            }
        }
        return devices
    }

    @Synchronized
    fun saveSshConfig(config: SshConfig) {
        saveDevice(config, makeActive = true)
    }

    @Synchronized
    fun saveFingerprint(fingerprint: String) {
        saveFingerprintForDevice(getActiveDeviceId(), fingerprint)
    }

    @Synchronized
    fun saveFingerprintForDevice(deviceId: String, fingerprint: String) {
        val devices = readDevicesInternal()
        val idx = devices.indexOfFirst { it.id == deviceId }
        if (idx >= 0) {
            devices[idx] = devices[idx].copy(knownHostFingerprint = fingerprint)
            writeDevicesInternal(devices)
        }
    }

    @Synchronized
    fun clearFingerprint(deviceId: String? = null) {
        val targetId = deviceId ?: getActiveDeviceId()
        saveFingerprintForDevice(targetId, "")
    }

    companion object {
        private const val KEY_DEVICES_JSON = "ssh_devices_json"
        private const val KEY_ACTIVE_DEVICE_ID = "ssh_active_device_id"

        // Legacy single-device keys (kept for seamless migration)
        private const val KEY_HOST = "ssh_host"
        private const val KEY_PORT = "ssh_port"
        private const val KEY_USER = "ssh_user"
        private const val KEY_AUTH_TYPE = "ssh_auth_type"
        private const val KEY_PASSWORD = "ssh_password"
        private const val KEY_PRIVATE_KEY = "ssh_private_key"
        private const val KEY_PASSPHRASE = "ssh_passphrase"
        private const val KEY_FINGERPRINT = "ssh_fingerprint"
    }
}
