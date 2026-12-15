package net.filltech.smsforwarder.ui

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Icon
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import net.filltech.smsforwarder.ui.theme.DiscordColors

@Composable
fun ConfirmDialog(title: String, message: String, confirmLabel: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DiscordColors.Background,
        title = { Text(title, color = DiscordColors.Title) },
        text = { Text(message, color = DiscordColors.Text) },
        confirmButton = {
            Button(onClick = onConfirm, shape = ControlShape, colors = ButtonDefaults.buttonColors(containerColor = DiscordColors.Red, contentColor = DiscordColors.Title)) {
                Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(confirmLabel)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal", color = DiscordColors.Text) } },
    )
}
