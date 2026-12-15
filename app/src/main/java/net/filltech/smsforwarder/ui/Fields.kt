package net.filltech.smsforwarder.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.filltech.smsforwarder.ui.theme.DiscordColors

val ControlShape = RoundedCornerShape(4.dp)

@Composable
fun SectionLabel(text: String) =
    Text(text.uppercase(), color = DiscordColors.Muted, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 8.dp))

@Composable
fun LabeledField(
    label: String,
    icon: ImageVector,
    placeholder: String,
    value: String,
    onChange: (String) -> Unit,
    error: String? = null,
    singleLine: Boolean = true,
    visualTransformation: VisualTransformation = VisualTransformation.None,
) {
    Column(Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
        SectionLabel(label)
        TextField(
            value = value,
            onValueChange = onChange,
            singleLine = singleLine,
            leadingIcon = { Icon(icon, contentDescription = null) },
            placeholder = { Text(placeholder) },
            minLines = if (singleLine) 1 else 3,
            isError = error != null,
            visualTransformation = visualTransformation,
            modifier = Modifier.fillMaxWidth(),
            shape = ControlShape,
            colors = TextFieldDefaults.colors(
                focusedContainerColor = DiscordColors.Input,
                unfocusedContainerColor = DiscordColors.Input,
                errorContainerColor = DiscordColors.Input,
                focusedTextColor = DiscordColors.Text,
                unfocusedTextColor = DiscordColors.Text,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                errorIndicatorColor = DiscordColors.Red,
                cursorColor = DiscordColors.Text,
                focusedLeadingIconColor = DiscordColors.Muted,
                unfocusedLeadingIconColor = DiscordColors.Muted,
                errorLeadingIconColor = DiscordColors.Red,
                focusedPlaceholderColor = DiscordColors.Muted,
                unfocusedPlaceholderColor = DiscordColors.Muted,
            ),
        )
        if (error != null) Text(error, color = DiscordColors.Red, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
    }
}
