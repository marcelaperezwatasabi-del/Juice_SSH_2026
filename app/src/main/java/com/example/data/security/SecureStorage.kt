package com.example.data.security

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.example.data.model.SshAuthType
import com.example.data.model.SshConfig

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

    fun getSshConfig(): SshConfig {
        val host = prefs.getString(KEY_HOST, "100.122.88.44") ?: "100.122.88.44"
        val port = prefs.getInt(KEY_PORT, 8022)
        val username = prefs.getString(KEY_USER, "u0_a112") ?: "u0_a112"
        val authTypeStr = prefs.getString(KEY_AUTH_TYPE, SshAuthType.PASSWORD.name)
        val authType = try {
            SshAuthType.valueOf(authTypeStr ?: SshAuthType.PASSWORD.name)
        } catch (e: Exception) {
            SshAuthType.PASSWORD
        }
        val password = prefs.getString(KEY_PASSWORD, "") ?: ""
        val privateKey = prefs.getString(KEY_PRIVATE_KEY, "") ?: ""
        val passphrase = prefs.getString(KEY_PASSPHRASE, "") ?: ""
        val knownHostFingerprint = prefs.getString(KEY_FINGERPRINT, "") ?: ""

        return SshConfig(
            host = host,
            port = port,
            username = username,
            authType = authType,
            password = password,
            privateKey = privateKey,
            passphrase = passphrase,
            knownHostFingerprint = knownHostFingerprint
        )
    }

    fun saveSshConfig(config: SshConfig) {
        prefs.edit()
            .putString(KEY_HOST, config.host)
            .putInt(KEY_PORT, config.port)
            .putString(KEY_USER, config.username)
            .putString(KEY_AUTH_TYPE, config.authType.name)
            .putString(KEY_PASSWORD, config.password)
            .putString(KEY_PRIVATE_KEY, config.privateKey)
            .putString(KEY_PASSPHRASE, config.passphrase)
            .putString(KEY_FINGERPRINT, config.knownHostFingerprint)
            .apply()
    }

    fun saveFingerprint(fingerprint: String) {
        prefs.edit().putString(KEY_FINGERPRINT, fingerprint).apply()
    }

    fun clearFingerprint() {
        prefs.edit().remove(KEY_FINGERPRINT).apply()
    }

    companion object {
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
