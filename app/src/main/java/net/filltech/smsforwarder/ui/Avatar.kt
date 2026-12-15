package net.filltech.smsforwarder.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import net.filltech.smsforwarder.ui.theme.DiscordColors

private val avatarColors = listOf(
    Color(0xFF5865F2), Color(0xFF3BA55C), Color(0xFFED4245), Color(0xFFFAA61A), Color(0xFFEB459E), Color(0xFF747F8D),
)

@Composable
fun Avatar(label: String, size: Dp = 40.dp, statusColor: Color? = null) {
    Box(Modifier.size(size)) {
        Box(
            Modifier.size(size).background(avatarColors[abs(label.hashCode()) % avatarColors.size], CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(label.trim().take(1).uppercase().ifEmpty { "?" }, color = Color.White, fontWeight = FontWeight.Bold, fontSize = (size.value * 0.4f).sp)
        }
        if (statusColor != null) {
            Box(
                Modifier.align(Alignment.BottomEnd).size(size * 0.35f)
                    .border(3.dp, DiscordColors.Panel, CircleShape)
                    .background(statusColor, CircleShape),
            )
        }
    }
}
