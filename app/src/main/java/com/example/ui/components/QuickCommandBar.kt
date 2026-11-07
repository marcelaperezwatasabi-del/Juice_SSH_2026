package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.SlateDark800
import com.example.ui.theme.SlateDark900
import com.example.ui.theme.TerminalCyan
import com.example.ui.theme.TerminalGreen

@Composable
fun QuickCommandBar(
    command: String,
    onCommandChange: (String) -> Unit,
    onExecute: () -> Unit,
    onSaveAsButton: () -> Unit,
    isExecuting: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(SlateDark900)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedTextField(
            value = command,
            onValueChange = onCommandChange,
            placeholder = {
                Text(
                    text = "Comando rápido (ej: whoami)...",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 13.sp,
                    color = Color(0xFF6E7681)
                )
            },
            singleLine = true,
            textStyle = androidx.compose.ui.text.TextStyle(
                fontFamily = FontFamily.Monospace,
                fontSize = 13.sp,
                color = Color.White
            ),
            shape = RoundedCornerShape(10.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = TerminalCyan,
                unfocusedBorderColor = Color(0xFF30363D),
                focusedContainerColor = SlateDark800,
                unfocusedContainerColor = SlateDark800
            ),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
            keyboardActions = KeyboardActions(onGo = { onExecute() }),
            modifier = Modifier
                .weight(1f)
                .height(50.dp)
                .testTag("quick_command_input")
        )

        Spacer(modifier = Modifier.width(6.dp))

        // Save as button
        FilledIconButton(
            onClick = onSaveAsButton,
            enabled = command.isNotBlank(),
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = SlateDark800,
                contentColor = TerminalCyan,
                disabledContainerColor = SlateDark800.copy(alpha = 0.5f),
                disabledContentColor = Color(0xFF484F58)
            ),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .size(46.dp)
                .testTag("save_quick_command_button")
        ) {
            Icon(
                imageVector = Icons.Default.BookmarkAdd,
                contentDescription = "Guardar como botón",
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.width(6.dp))

        // Execute button
        FilledIconButton(
            onClick = onExecute,
            enabled = command.isNotBlank() && !isExecuting,
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = TerminalGreen,
                contentColor = Color(0xFF003822),
                disabledContainerColor = Color(0xFF238636).copy(alpha = 0.3f),
                disabledContentColor = Color(0xFF8B949E)
            ),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .size(46.dp)
                .testTag("execute_quick_command_button")
        ) {
            Icon(
                imageVector = Icons.Default.PlayArrow,
                contentDescription = "Ejecutar comando",
                modifier = Modifier.size(24.dp)
            )
        }
    }
}
