package com.example.ui.dialogs

import com.example.data.model.Category
import com.example.data.model.DeckButton
import com.example.data.model.ExecutionHistory
import com.example.data.model.SshConfig

sealed class DeckDialog {
    object CreateButton : DeckDialog()
    data class EditButton(val button: DeckButton) : DeckDialog()
    data class ConfirmExecution(val button: DeckButton) : DeckDialog()
    data class HistoryDetail(val item: ExecutionHistory) : DeckDialog()
    data class ExportJson(val jsonContent: String) : DeckDialog()
    object ImportJson : DeckDialog()

    // Category dialogs
    object CreateCategory : DeckDialog()
    data class EditCategory(val category: Category) : DeckDialog()
    data class DeleteCategory(val category: Category, val buttonCount: Int) : DeckDialog()
    data class MoveButton(val button: DeckButton) : DeckDialog()

    // Multi-device SSH dialogs
    object DeviceSwitcher : DeckDialog()
    data class EditDevice(val device: SshConfig?) : DeckDialog()
}
