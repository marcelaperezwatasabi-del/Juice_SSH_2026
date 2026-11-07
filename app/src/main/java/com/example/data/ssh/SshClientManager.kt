package com.example.data.ssh

import com.example.data.model.ConnectionStatus
import com.example.data.model.ConsoleLine
import com.example.data.model.SshAuthType
import com.example.data.model.SshConfig
import com.example.data.security.SecureStorage
import com.jcraft.jsch.ChannelExec
import com.jcraft.jsch.JSch
import com.jcraft.jsch.Session
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.ByteArrayInputStream
import java.io.InputStreamReader
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.nio.charset.StandardCharsets
import java.util.Properties

data class SshExecutionResult(
    val exitCode: Int,
    val output: String,
    val durationMs: Long,
    val isCancelled: Boolean = false,
    val errorMessage: String? = null
)

class SshClientManager(
    private val secureStorage: SecureStorage
) {
    private var jsch: JSch = JSch()
    private var currentSession: Session? = null
    private var currentChannel: ChannelExec? = null
    private var activeConfig: SshConfig? = null

    @Volatile
    private var isCancelled = false

    private fun getOrInitJSch(): JSch {
        return jsch
    }

    /**
     * Resets any existing session, for instance after config update.
     */
    fun resetSession() {
        try {
            currentChannel?.disconnect()
        } catch (_: Exception) {}
        currentChannel = null

        try {
            currentSession?.disconnect()
        } catch (_: Exception) {}
        currentSession = null
        activeConfig = null
    }

    /**
     * Connects or reuses an existing active SSH session.
     */
    @Synchronized
    private fun getConnectedSession(config: SshConfig): Session {
        val session = currentSession
        if (session != null && session.isConnected && activeConfig == config) {
            return session
        }

        // Clean up previous stale session
        resetSession()

        val jschInstance = getOrInitJSch()
        jschInstance.removeAllIdentity()

        if (config.authType == SshAuthType.PRIVATE_KEY && config.privateKey.isNotBlank()) {
            val keyBytes = config.privateKey.trim().toByteArray(StandardCharsets.UTF_8)
            val passBytes = if (config.passphrase.isNotBlank()) {
                config.passphrase.toByteArray(StandardCharsets.UTF_8)
            } else null
            jschInstance.addIdentity("custom_key", keyBytes, null, passBytes)
        }

        val newSession = jschInstance.getSession(config.username, config.host, config.port)

        if (config.authType == SshAuthType.PASSWORD && config.password.isNotBlank()) {
            newSession.setPassword(config.password)
        }

        val properties = Properties().apply {
            put("StrictHostKeyChecking", "no")
            put("PreferredAuthentications", if (config.authType == SshAuthType.PASSWORD) "password,keyboard-interactive" else "publickey,password")
            put("ConnectTimeout", "8000")
        }
        newSession.setConfig(properties)
        newSession.serverAliveInterval = 15000 // Send keep-alive every 15s
        newSession.serverAliveCountMax = 3

        newSession.connect(10000)

        // TOFU (Trust On First Use) Host key verification
        val hostKey = newSession.hostKey
        if (hostKey != null) {
            val fingerprint = hostKey.getFingerPrint(jschInstance)
            val storedFingerprint = config.knownHostFingerprint

            if (storedFingerprint.isBlank()) {
                // First time connecting: store fingerprint
                secureStorage.saveFingerprint(fingerprint)
                val updatedConfig = config.copy(knownHostFingerprint = fingerprint)
                secureStorage.saveSshConfig(updatedConfig)
            } else if (storedFingerprint != fingerprint) {
                // Fingerprint mismatch warning!
                newSession.disconnect()
                throw SecurityException(
                    "¡Alerta de seguridad TOFU! La huella del servidor ($fingerprint) no coincide con la guardada previamente ($storedFingerprint). Podría ser un ataque MITM o reinstalación de SSH en Termux."
                )
            }
        }

        currentSession = newSession
        activeConfig = config
        return newSession
    }

    /**
     * Test connection to SSH server.
     */
    suspend fun testConnection(): Result<String> = withContext(Dispatchers.IO) {
        try {
            val config = secureStorage.getSshConfig()
            val session = getConnectedSession(config)
            val channel = session.openChannel("exec") as ChannelExec

            val testCmd = "export PATH=/data/data/com.termux/files/usr/bin:\$PATH; uname -a"
            channel.setCommand("bash -lc '$testCmd'")
            channel.inputStream = null
            val inputStream = channel.inputStream
            channel.connect(5000)

            val output = inputStream.bufferedReader().use { it.readText() }
            channel.disconnect()

            val fingerprint = session.hostKey?.getFingerPrint(getOrInitJSch()) ?: "N/A"
            Result.success("Conexión SSH exitosa a ${config.host}:${config.port}\nServidor: ${output.trim()}\nHuella TOFU: $fingerprint")
        } catch (e: Exception) {
            Result.failure(mapExceptionToHumanMessage(e))
        }
    }

    /**
     * Executes a command on the remote Termux server, streaming output lines via Flow.
     */
    fun executeCommandStream(
        command: String,
        isNohup: Boolean = false,
        timeoutSeconds: Int = 0
    ): Flow<ConsoleLine> = flow {
        isCancelled = false
        val startTime = System.currentTimeMillis()
        val config = secureStorage.getSshConfig()

        emit(ConsoleLine(text = "=== Conectando a ${config.host}:${config.port} (${config.username}) ===", isSystem = true))

        val session: Session
        try {
            session = getConnectedSession(config)
            emit(ConsoleLine(text = "✓ Sesión SSH establecida con éxito", isSystem = true))
        } catch (e: Exception) {
            val humanError = mapExceptionToHumanMessage(e)
            emit(ConsoleLine(text = "✗ Error de conexión: ${humanError.message}", isError = true, isSystem = true))
            throw humanError
        }

        val channel: ChannelExec
        try {
            channel = session.openChannel("exec") as ChannelExec
            currentChannel = channel
        } catch (e: Exception) {
            emit(ConsoleLine(text = "✗ No se pudo abrir canal de ejecución: ${e.message}", isError = true, isSystem = true))
            throw e
        }

        try {
            // Prepare command for Termux environment
            val termuxPathExport = "export PATH=/data/data/com.termux/files/usr/bin:\$PATH; "

            // Check if user requested nohup background execution
            val finalCommand = if (isNohup) {
                val cleanLogName = command.lines().firstOrNull()?.take(20)?.replace(Regex("[^a-zA-Z0-9_-]"), "_") ?: "cmd"
                "mkdir -p ~/logs && nohup bash -c ${escapeForBash(termuxPathExport + command)} > ~/logs/${cleanLogName}.log 2>&1 & " +
                        "echo '[TermuxDeck] Proceso lanzado en segundo plano con nohup.' && echo '[TermuxDeck] Log guardado en ~/logs/${cleanLogName}.log'"
            } else {
                command
            }

            // Decide execution mode: single line vs multiline script
            if (finalCommand.contains("\n") && !isNohup) {
                // Multiline script: pass via stdin to bash -s to avoid shell quoting breaks
                emit(ConsoleLine(text = "⚡ Ejecutando script multilínea en Termux...", isSystem = true))
                channel.setCommand("bash -lc 'export PATH=/data/data/com.termux/files/usr/bin:\$PATH; bash -s'")
                channel.inputStream = ByteArrayInputStream(finalCommand.toByteArray(StandardCharsets.UTF_8))
            } else {
                emit(ConsoleLine(text = "$ ${finalCommand.trim()}", isSystem = true))
                val shellWrapped = "bash -lc " + escapeForBash(termuxPathExport + finalCommand)
                channel.setCommand(shellWrapped)
                channel.inputStream = null
            }

            val stdoutStream = channel.inputStream
            val stderrStream = channel.errStream

            channel.connect(7000)

            val stdoutReader = BufferedReader(InputStreamReader(stdoutStream, StandardCharsets.UTF_8))
            val stderrReader = BufferedReader(InputStreamReader(stderrStream, StandardCharsets.UTF_8))

            val timeoutMillis = if (timeoutSeconds > 0) timeoutSeconds * 1000L else Long.MAX_VALUE

            while (!channel.isClosed || stdoutReader.ready() || stderrReader.ready()) {
                if (isCancelled) {
                    emit(ConsoleLine(text = "⚠ Comando cancelado por el usuario.", isError = true, isSystem = true))
                    channel.disconnect()
                    break
                }

                if (System.currentTimeMillis() - startTime > timeoutMillis) {
                    emit(ConsoleLine(text = "⏱ Tiempo de espera agotado (${timeoutSeconds}s). Cancelando...", isError = true, isSystem = true))
                    channel.disconnect()
                    throw SocketTimeoutException("Comando abortado por timeout (${timeoutSeconds}s)")
                }

                var readSomething = false

                if (stdoutReader.ready()) {
                    val line = stdoutReader.readLine()
                    if (line != null) {
                        emit(ConsoleLine(text = line, isError = false))
                        readSomething = true
                    }
                }

                if (stderrReader.ready()) {
                    val errLine = stderrReader.readLine()
                    if (errLine != null) {
                        emit(ConsoleLine(text = errLine, isError = true))
                        readSomething = true
                    }
                }

                if (!readSomething) {
                    if (channel.isClosed) break
                    Thread.sleep(50)
                }
            }

            // Flush remaining lines
            var remainingOut: String?
            while (stdoutReader.readLine().also { remainingOut = it } != null) {
                emit(ConsoleLine(text = remainingOut!!, isError = false))
            }
            var remainingErr: String?
            while (stderrReader.readLine().also { remainingErr = it } != null) {
                emit(ConsoleLine(text = remainingErr!!, isError = true))
            }

            val exitCode = if (isCancelled) -1 else channel.exitStatus
            val duration = (System.currentTimeMillis() - startTime) / 1000.0

            if (isCancelled) {
                emit(ConsoleLine(text = "⏹ Ejecución interrumpida.", isError = true, isSystem = true))
            } else if (exitCode == 0) {
                emit(ConsoleLine(text = "✓ Finalizado con éxito (código 0) en ${String.format("%.2f", duration)}s", isSystem = true))
            } else {
                emit(ConsoleLine(text = "✗ Finalizado con código de salida: $exitCode en ${String.format("%.2f", duration)}s", isError = true, isSystem = true))
            }

        } catch (e: Exception) {
            if (isCancelled) {
                emit(ConsoleLine(text = "⏹ Comando cancelado.", isError = true, isSystem = true))
            } else {
                val errorMsg = mapExceptionToHumanMessage(e).message ?: e.localizedMessage
                emit(ConsoleLine(text = "✗ Error durante ejecución: $errorMsg", isError = true, isSystem = true))
                throw e
            }
        } finally {
            try {
                channel.disconnect()
            } catch (_: Exception) {}
            currentChannel = null
        }
    }.flowOn(Dispatchers.IO)

    /**
     * Cancel currently executing command channel.
     */
    fun cancelActiveCommand() {
        isCancelled = true
        try {
            currentChannel?.disconnect()
        } catch (_: Exception) {}
        currentChannel = null
    }

    private fun escapeForBash(cmd: String): String {
        return "'" + cmd.replace("'", "'\\''") + "'"
    }

    private fun mapExceptionToHumanMessage(e: Throwable): Exception {
        val msg = e.message ?: ""
        return when {
            e is UnknownHostException || e is ConnectException || e is NoRouteToHostException || msg.contains("Connection refused") || msg.contains("Network is unreachable") || msg.contains("Host is down") -> {
                Exception("No se pudo alcanzar el host. Abre Tailscale y verifica que estés conectado a la VPN y que el servidor Termux tenga sshd activo.", e)
            }
            msg.contains("Auth fail") || msg.contains("USERAUTH") -> {
                Exception("Error de autenticación SSH: Verifica el usuario y contraseña o llave en la pantalla de Ajustes.", e)
            }
            e is SocketTimeoutException || msg.contains("timeout") || msg.contains("Timed out") -> {
                Exception("Tiempo de espera agotado al conectar. Verifica que Tailscale esté activo y que el puerto sea el correcto.", e)
            }
            e is SecurityException -> {
                Exception(e.message ?: "Alerta de seguridad TOFU en huella SSH", e)
            }
            else -> {
                Exception("Error de conexión SSH: ${e.message ?: "Desconocido"}", e)
            }
        }
    }
}
