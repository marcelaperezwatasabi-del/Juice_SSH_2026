package com.example

import com.example.data.local.AppDatabase
import com.example.data.model.DeckButton
import com.example.data.model.SshConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

  @Test
  fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
  }

  @Test
  fun testPreloadedButtonsCountAndNames() {
    val buttons = AppDatabase.getPreloadedButtons()
    assertEquals(8, buttons.size)
    val names = buttons.map { it.name }
    assertTrue(names.contains("Iniciar ntfy"))
    assertTrue(names.contains("Estado ntfy"))
    assertTrue(names.contains("Detener ntfy"))
    assertTrue(names.contains("Ver log ntfy"))
    assertTrue(names.contains("Actualizar paquetes"))
    assertTrue(names.contains("Procesos node"))
    assertTrue(names.contains("Espacio en disco"))
    assertTrue(names.contains("IP y uptime"))
  }

  @Test
  fun testDeckButtonProperties() {
    val button = DeckButton(
      name = "Mi Comando",
      category = "Test",
      command = "echo '123'",
      colorHex = "#10B981",
      isNohup = true,
      confirmBeforeRun = true,
      timeoutSeconds = 30
    )

    assertEquals("Mi Comando", button.name)
    assertEquals("Test", button.category)
    assertEquals("echo '123'", button.command)
    assertEquals("#10B981", button.colorHex)
    assertTrue(button.isNohup)
    assertTrue(button.confirmBeforeRun)
    assertEquals(30, button.timeoutSeconds)
  }

  @Test
  fun testSshConfigDefaults() {
    val config = SshConfig()
    assertEquals("100.122.88.44", config.host)
    assertEquals(8022, config.port)
    assertEquals("u0_a112", config.username)
  }
}
