package net.filltech.smsforwarder.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val colors = darkColorScheme(
    primary = DiscordColors.Blurple,
    onPrimary = DiscordColors.Title,
    secondary = DiscordColors.Blurple,
    background = DiscordColors.Background,
    onBackground = DiscordColors.Text,
    surface = DiscordColors.Background,
    onSurface = DiscordColors.Text,
    surfaceVariant = DiscordColors.Input,
    onSurfaceVariant = DiscordColors.Muted,
    surfaceContainer = DiscordColors.Panel,
    surfaceContainerLow = DiscordColors.Panel,
    surfaceContainerHigh = DiscordColors.Panel,
    surfaceContainerHighest = DiscordColors.Input,
    outline = DiscordColors.Divider,
    outlineVariant = DiscordColors.Divider,
    error = DiscordColors.Red,
)

private val shapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(8.dp),
)

@Composable
fun SmsForwarderTheme(content: @Composable () -> Unit) =
    MaterialTheme(colorScheme = colors, shapes = shapes, content = content)
