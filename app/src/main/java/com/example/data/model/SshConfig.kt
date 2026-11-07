package com.example.data.model

enum class SshAuthType {
    PASSWORD,
    PRIVATE_KEY
}

data class SshConfig(
    val host: String = "100.122.88.44",
    val port: Int = 8022,
    val username: String = "u0_a112",
    val authType: SshAuthType = SshAuthType.PASSWORD,
    val password: String = "",
    val privateKey: String = "",
    val passphrase: String = "",
    val knownHostFingerprint: String = ""
)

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
