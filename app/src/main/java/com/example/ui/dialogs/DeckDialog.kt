package com.example.ui.dialogs

import com.example.data.model.DeckButton
import com.example.data.model.ExecutionHistory

sealed class DeckDialog {
    object CreateButton : DeckDialog()
    data class EditButton(val button: DeckButton) : DeckDialog()
    data class ConfirmExecution(val button: DeckButton) : DeckDialog()
    data class HistoryDetail(val item: ExecutionHistory) : DeckDialog()
    data class ExportJson(val jsonContent: String) : DeckDialog()
    object ImportJson : DeckDialog()
}
