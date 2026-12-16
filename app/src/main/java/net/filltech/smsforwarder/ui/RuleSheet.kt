package net.filltech.smsforwarder.ui

import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Icon
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Search
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.filltech.smsforwarder.sms.InboxSender
import net.filltech.smsforwarder.sms.recentInboxSenders
import net.filltech.smsforwarder.core.Rule
import net.filltech.smsforwarder.core.normalizePhone
import net.filltech.smsforwarder.ui.theme.DiscordColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RuleSheet(initial: Rule?, onSave: (Rule) -> Unit, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var sender by remember { mutableStateOf(initial?.senderPattern ?: "") }
    var keyword by remember { mutableStateOf(initial?.bodyKeyword ?: "") }
    var phones by remember { mutableStateOf(initial?.destinations?.joinToString("\n") ?: "") }
    var isActive by remember { mutableStateOf(initial?.isActive ?: true) }
    var isSubmitted by remember { mutableStateOf(false) }
    var touched by remember { mutableStateOf(setOf<String>()) }
    fun shows(field: String) = isSubmitted || field in touched

    val ctx = LocalContext.current
    var permissionRound by remember { mutableStateOf(0) }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { permissionRound++ }
    LaunchedEffect(Unit) { permissionLauncher.launch(arrayOf(Manifest.permission.READ_SMS, Manifest.permission.READ_CONTACTS)) }
    val inboxSenders by produceState(emptyList<InboxSender>(), permissionRound) {
        value = withContext(Dispatchers.IO) { runCatching { recentInboxSenders(ctx) }.getOrDefault(emptyList()) }
    }

    val phoneLines = phones.lines().map { it.trim() }.filter { it.isNotEmpty() }
    val invalidPhones = phoneLines.filter { normalizePhone(it) == null }
    val nameError = if (shows("name") && name.isBlank()) "Nama wajib diisi" else null
    val senderError = if (shows("sender") && sender.isBlank()) "Pengirim wajib diisi" else null
    val phoneError = when {
        !shows("phones") -> null
        phoneLines.isEmpty() -> "Minimal satu nomor tujuan"
        invalidPhones.isNotEmpty() -> "Nomor tidak valid: ${invalidPhones.joinToString(", ")}"
        else -> null
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = DiscordColors.Panel) {
        Column(Modifier.padding(horizontal = 24.dp).padding(bottom = 32.dp).verticalScroll(rememberScrollState())) {
            Text(if (initial == null) "Tambah Aturan" else "Ubah Aturan", color = DiscordColors.Title, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 24.dp))
            LabeledField("Nama", "Nama bebas untuk mengenali aturan ini, misalnya OTP Bank.", Icons.AutoMirrored.Filled.Label, "OTP Bank", name, { name = it; touched = touched + "name" }, nameError)
            LabeledField("Pengirim mengandung", "SMS diteruskan bila nama atau nomor pengirim mengandung teks ini. Huruf besar-kecil tidak dibedakan.", Icons.Filled.Person, "BCA", sender, { sender = it; touched = touched + "sender" }, senderError)
            if (inboxSenders.isNotEmpty()) {
                Text("Pengirim terbaru di kotak masuk SMS, ketuk untuk memilih", color = DiscordColors.Muted, fontSize = 12.sp)
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(bottom = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    inboxSenders.forEach { s ->
                        SuggestionChip(
                            onClick = { sender = s.address; touched = touched + "sender" },
                            label = { Text(if (s.label == s.address) s.address else "${s.label} (${s.address})") },
                            shape = ControlShape,
                            colors = SuggestionChipDefaults.suggestionChipColors(labelColor = DiscordColors.Text),
                        )
                    }
                }
            }
            LabeledField("Kata kunci isi (opsional)", "Bila diisi, hanya SMS yang isinya mengandung kata ini yang diteruskan. Kosongkan untuk meneruskan semua SMS dari pengirim tadi.", Icons.Filled.Search, "OTP", keyword, { keyword = it })
            LabeledField("Nomor WA tujuan, satu per baris", "Nomor WhatsApp penerima. Tulis satu nomor per baris, boleh diawali 08, 62, atau +62.", Icons.Filled.Phone, "08xxxxxxxxxx", phones, { phones = it; touched = touched + "phones" }, phoneError, singleLine = false, isPhone = true)
            Row(Modifier.fillMaxWidth().padding(bottom = 24.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Aktif", color = DiscordColors.Text, modifier = Modifier.weight(1f))
                Switch(
                    checked = isActive,
                    onCheckedChange = { isActive = it },
                    colors = SwitchDefaults.colors(checkedTrackColor = DiscordColors.Green, checkedThumbColor = DiscordColors.Title),
                )
            }
            Button(
                onClick = {
                    isSubmitted = true
                    if (name.isBlank() || sender.isBlank() || phoneLines.isEmpty() || invalidPhones.isNotEmpty()) return@Button
                    onSave(Rule(initial?.id ?: 0, name.trim(), sender.trim(), keyword.trim(), phoneLines.mapNotNull(::normalizePhone).distinct(), isActive))
                },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = ControlShape,
                colors = ButtonDefaults.buttonColors(containerColor = DiscordColors.Blurple, contentColor = DiscordColors.Title),
            ) {
                Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Simpan")
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}
