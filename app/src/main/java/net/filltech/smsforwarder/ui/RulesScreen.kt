package net.filltech.smsforwarder.ui

import android.widget.Toast
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.runtime.produceState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.filltech.smsforwarder.core.Rule
import net.filltech.smsforwarder.data.Store
import net.filltech.smsforwarder.ui.theme.DiscordColors

@Composable
fun RulesScreen() {
    val ctx = LocalContext.current
    val version by Store.changes.collectAsState()
    // Read off the main thread so a write (fsync) in the worker never stalls a frame.
    val rules by produceState<List<Rule>?>(null, version) { value = withContext(Dispatchers.IO) { runCatching { Store.rules(ctx) }.getOrDefault(emptyList()) } }
    var isAdding by remember { mutableStateOf(false) }
    var toEdit by remember { mutableStateOf<Rule?>(null) }
    val scope = rememberCoroutineScope()
    fun save(action: () -> Unit) = scope.launch {
        val isSaved = withContext(Dispatchers.IO) { runCatching(action).isSuccess }
        if (!isSaved) Toast.makeText(ctx, "Gagal menyimpan: data aturan tidak terbaca", Toast.LENGTH_LONG).show()
    }
    var toDelete by remember { mutableStateOf<Rule?>(null) }

    Box(Modifier.fillMaxSize()) {
        if (rules?.isEmpty() == true) {
            Text("Belum ada aturan. Tekan + untuk menambah.", color = DiscordColors.Muted, modifier = Modifier.align(Alignment.Center))
        }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(vertical = 12.dp)) {
            items(rules.orEmpty(), key = { it.id }) { rule ->
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Avatar(rule.senderPattern, statusColor = if (rule.isActive) DiscordColors.Green else DiscordColors.Muted)
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text(rule.name, color = DiscordColors.Title, fontWeight = FontWeight.SemiBold)
                        Text(
                            "${rule.senderPattern}${if (rule.bodyKeyword.isNotBlank()) " + \"${rule.bodyKeyword}\"" else ""} -> ${rule.destinations.joinToString(", ")}",
                            color = DiscordColors.Muted, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(onClick = { toEdit = rule }) {
                        Icon(Icons.Filled.Edit, contentDescription = "Ubah ${rule.name}", tint = DiscordColors.Muted)
                    }
                    IconButton(onClick = { toDelete = rule }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Hapus ${rule.name}", tint = DiscordColors.Red)
                    }
                }
            }
        }
        FloatingActionButton(
            onClick = { isAdding = true },
            shape = CircleShape,
            containerColor = DiscordColors.Blurple,
            contentColor = DiscordColors.Title,
            modifier = Modifier.align(Alignment.BottomEnd).padding(24.dp),
        ) { Icon(Icons.Filled.Add, contentDescription = "Tambah aturan") }
    }

    if (isAdding || toEdit != null) RuleSheet(
        initial = toEdit,
        onSave = { rule -> save { Store.saveRule(ctx, rule) }; isAdding = false; toEdit = null },
        onDismiss = { isAdding = false; toEdit = null },
    )

    toDelete?.let { rule ->
        ConfirmDialog(
            title = "Hapus aturan",
            message = "Aturan \"${rule.name}\" akan dihapus dan SMS dari pengirim ini tidak diteruskan lagi.",
            confirmLabel = "Hapus",
            onConfirm = { save { Store.deleteRule(ctx, rule.id) }; toDelete = null },
            onDismiss = { toDelete = null },
        )
    }
}
