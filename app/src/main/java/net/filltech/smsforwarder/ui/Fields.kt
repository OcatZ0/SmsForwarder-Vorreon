package net.filltech.smsforwarder.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import kotlinx.coroutines.launch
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
    info: String,
    icon: ImageVector,
    placeholder: String,
    value: String,
    onChange: (String) -> Unit,
    error: String? = null,
    singleLine: Boolean = true,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    isPhone: Boolean = false,
) {
    Column(Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
        Row(verticalAlignment = Alignment.Top) {
            SectionLabel(label)
            InfoButton(info)
        }
        TextField(
            value = value,
            // Phone fields drop letters as they are typed or pasted.
            onValueChange = { onChange(if (isPhone) it.filter { c -> c.isDigit() || c in " +-\n" } else it) },
            keyboardOptions = if (isPhone) KeyboardOptions(keyboardType = KeyboardType.Phone) else KeyboardOptions.Default,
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InfoButton(text: String) {
    val state = rememberTooltipState(isPersistent = true)
    val scope = rememberCoroutineScope()
    TooltipBox(
        positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
        tooltip = { PlainTooltip(containerColor = DiscordColors.Bar, contentColor = DiscordColors.Text) { Text(text) } },
        state = state,
    ) {
        Icon(
            Icons.Outlined.Info,
            contentDescription = "Info",
            tint = DiscordColors.Muted,
            modifier = Modifier.padding(start = 4.dp).size(16.dp).clickable { scope.launch { state.show() } },
        )
    }
}
