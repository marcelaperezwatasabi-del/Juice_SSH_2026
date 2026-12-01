package com.example

import com.example.data.local.AppDatabase
import com.example.data.model.Category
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

    // Check updated IP y uptime command
    val uptimeBtn = buttons.first { it.name == "IP y uptime" }
    assertEquals("uptime; df -h ~ | tail -n 1", uptimeBtn.command)
    assertEquals(2L, uptimeBtn.categoryId)
  }

  @Test
  fun testPreloadedCategories() {
    val categories = AppDatabase.getPreloadedCategories()
    assertEquals(3, categories.size)
    val names = categories.map { it.name }
    assertTrue(names.contains("ntfy"))
    assertTrue(names.contains("Sistema"))
    assertTrue(names.contains("Bots"))
  }

  @Test
  fun testDeckButtonProperties() {
    val button = DeckButton(
      name = "Mi Comando",
      category = "Test",
      categoryId = 5L,
      command = "echo '123'",
      colorHex = "#10B981",
      isNohup = true,
      confirmBeforeRun = true,
      timeoutSeconds = 30
    )

    assertEquals("Mi Comando", button.name)
    assertEquals("Test", button.category)
    assertEquals(5L, button.categoryId)
    assertEquals("echo '123'", button.command)
    assertEquals("#10B981", button.colorHex)
    assertTrue(button.isNohup)
    assertTrue(button.confirmBeforeRun)
    assertEquals(30, button.timeoutSeconds)
  }

  @Test
  fun testCategoryProperties() {
    val cat = Category(
      id = 10L,
      name = "Servidores",
      colorHex = "#3B82F6",
      sortOrder = 2
    )

    assertEquals(10L, cat.id)
    assertEquals("Servidores", cat.name)
    assertEquals("#3B82F6", cat.colorHex)
    assertEquals(2, cat.sortOrder)
  }

  @Test
  fun testSshConfigDefaults() {
    val config = SshConfig()
    assertEquals(SshConfig.DEFAULT_DEVICE_ID, config.id)
    assertEquals(SshConfig.DEFAULT_DEVICE_NAME, config.name)
    assertEquals("100.122.88.44", config.host)
    assertEquals(8022, config.port)
    assertEquals("u0_a112", config.username)
    assertEquals("#10B981", config.colorHex)
  }

  @Test
  fun testMultiDeviceSshConfigProfiles() {
    val dev1 = SshConfig(
      id = SshConfig.newId(),
      name = "VPS Ubuntu",
      host = "100.64.0.12",
      port = 22,
      username = "root",
      colorHex = "#3B82F6"
    )
    val dev2 = SshConfig(
      id = SshConfig.newId(),
      name = "Tablet Termux",
      host = "100.90.10.5",
      port = 8022,
      username = "u0_a205",
      colorHex = "#8B5CF6"
    )
    assertTrue(dev1.id.isNotBlank())
    assertTrue(dev2.id.isNotBlank())
    assertTrue(dev1.id != dev2.id)
    assertEquals("VPS Ubuntu", dev1.name)
    assertEquals(22, dev1.port)
    assertEquals("Tablet Termux", dev2.name)
    assertEquals("u0_a205", dev2.username)
  }

  @Test
  fun testDeviceScopedButtonsFiltering() {
    val dev1Id = "device_1"
    val dev2Id = "device_2"
    val buttons = listOf(
      DeckButton(id = 1, name = "Solo Dev 1", command = "ls", deviceId = dev1Id),
      DeckButton(id = 2, name = "Solo Dev 2", command = "pwd", deviceId = dev2Id),
      DeckButton(id = 3, name = "En Todos", command = "uptime", deviceId = DeckButton.ALL_DEVICES_ID)
    )

    val dev1Visible = buttons.filter { it.deviceId == dev1Id || it.deviceId == DeckButton.ALL_DEVICES_ID }
    val dev2Visible = buttons.filter { it.deviceId == dev2Id || it.deviceId == DeckButton.ALL_DEVICES_ID }

    assertEquals(listOf("Solo Dev 1", "En Todos"), dev1Visible.map { it.name })
    assertEquals(listOf("Solo Dev 2", "En Todos"), dev2Visible.map { it.name })
    assertTrue(buttons[2].isSharedAcrossAllDevices())
    assertTrue(!buttons[0].isSharedAcrossAllDevices())
  }

  @Test
  fun testDeviceScopedCategoriesStartsEmptyForNewDevice() {
    val defaultDeviceCats = AppDatabase.getPreloadedCategories()
    val newDeviceId = "brand_new_device_123"
    val allCategories = defaultDeviceCats + listOf(
      Category(id = 10L, name = "Docker", deviceId = "other_device")
    )

    val newDeviceTabs = allCategories.filter { it.deviceId == newDeviceId }
    val defaultDeviceTabs = allCategories.filter { it.deviceId == SshConfig.DEFAULT_DEVICE_ID }

    assertEquals(0, newDeviceTabs.size)
    assertEquals(3, defaultDeviceTabs.size)
  }
}
