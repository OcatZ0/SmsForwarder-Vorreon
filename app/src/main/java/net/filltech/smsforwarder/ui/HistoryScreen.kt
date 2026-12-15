package net.filltech.smsforwarder.ui

import androidx.compose.runtime.produceState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import net.filltech.smsforwarder.data.DestinationStatus
import net.filltech.smsforwarder.data.HistoryEntry
import net.filltech.smsforwarder.data.Store
import net.filltech.smsforwarder.ui.theme.DiscordColors

private val dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy")
private val timeFormat = DateTimeFormatter.ofPattern("HH:mm")

private fun statusColor(status: DestinationStatus) = when (status) {
    DestinationStatus.SENT -> DiscordColors.Green
    DestinationStatus.FAILED -> DiscordColors.Red
    else -> DiscordColors.Yellow
}

private fun statusLabel(status: DestinationStatus) = when (status) {
    DestinationStatus.SENT -> "TERKIRIM"
    DestinationStatus.QUEUED -> "ANTRE"
    DestinationStatus.PENDING -> "MENUNGGU"
    DestinationStatus.FAILED -> "GAGAL"
}

@Composable
fun HistoryScreen() {
    val ctx = LocalContext.current
    val version by Store.changes.collectAsState()
    // Read off the main thread so a write (fsync) in the worker never stalls a frame.
    val history = produceState<List<HistoryEntry>?>(null, version) { value = withContext(Dispatchers.IO) { runCatching { Store.history(ctx) }.getOrDefault(emptyList()) } }.value ?: return

    if (history.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Belum ada SMS yang diteruskan", color = DiscordColors.Muted)
        }
        return
    }

    val zone = ZoneId.systemDefault()
    LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 12.dp)) {
        history.groupBy { Instant.ofEpochMilli(it.receivedAt).atZone(zone).toLocalDate() }.forEach { (date, entries) ->
            item(key = "d$date") { DateDivider(date.format(dateFormat)) }
            items(entries, key = { it.id }) { HistoryItem(it, zone) }
        }
    }
}

@Composable
private fun DateDivider(label: String) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f).height(1.dp).background(DiscordColors.Divider))
        Text(label, color = DiscordColors.Muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 8.dp))
        Box(Modifier.weight(1f).height(1.dp).background(DiscordColors.Divider))
    }
}

@Composable
private fun HistoryItem(entry: HistoryEntry, zone: ZoneId) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Avatar(entry.sender)
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(entry.sender, color = DiscordColors.Title, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.width(8.dp))
                Text(Instant.ofEpochMilli(entry.receivedAt).atZone(zone).format(timeFormat), color = DiscordColors.Muted, fontSize = 12.sp)
            }
            Text(entry.body, color = DiscordColors.Text, modifier = Modifier.padding(top = 2.dp))
            val worst = entry.statuses.values.maxByOrNull {
                when (it) { DestinationStatus.FAILED -> 3; DestinationStatus.PENDING, DestinationStatus.QUEUED -> 2; DestinationStatus.SENT -> 1 }
            } ?: DestinationStatus.PENDING
            Row(
                Modifier.padding(top = 8.dp).fillMaxWidth().height(IntrinsicSize.Min)
                    .clip(RoundedCornerShape(4.dp)).background(DiscordColors.Panel),
            ) {
                Box(Modifier.width(4.dp).fillMaxHeight().background(statusColor(worst)))
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    entry.statuses.forEach { (phone, status) ->
                        Row {
                            Text(phone, color = DiscordColors.Link, modifier = Modifier.weight(1f))
                            Text(statusLabel(status), color = statusColor(status), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
