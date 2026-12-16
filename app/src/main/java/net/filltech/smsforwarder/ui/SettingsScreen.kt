package net.filltech.smsforwarder.ui

import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.SystemUpdate
import net.filltech.smsforwarder.core.isNewerVersion
import net.filltech.smsforwarder.send.UpdateCheck
import net.filltech.smsforwarder.send.UpdateClient
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.BatteryAlert
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Icon
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Phone
import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings as AndroidSettings
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import net.filltech.smsforwarder.core.SendOutcome
import net.filltech.smsforwarder.core.classifyStatus
import net.filltech.smsforwarder.core.normalizePhone
import net.filltech.smsforwarder.data.Settings
import net.filltech.smsforwarder.send.RelayClient
import net.filltech.smsforwarder.ui.theme.DiscordColors

@Composable
private fun Card(content: @Composable () -> Unit) =
    Column(Modifier.fillMaxWidth().padding(bottom = 24.dp).background(DiscordColors.Panel, RoundedCornerShape(8.dp)).padding(16.dp)) { content() }

@Composable
private fun PrimaryButton(label: String, icon: ImageVector, onClick: () -> Unit, isLoading: Boolean = false) =
    Button(
        onClick = onClick,
        enabled = !isLoading,
        modifier = Modifier.fillMaxWidth().height(44.dp),
        shape = ControlShape,
        colors = ButtonDefaults.buttonColors(containerColor = DiscordColors.Blurple, contentColor = DiscordColors.Title),
    ) {
        if (isLoading) CircularProgressIndicator(Modifier.size(20.dp), color = DiscordColors.Title, strokeWidth = 2.dp) else {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(label)
        }
    }

@SuppressLint("BatteryLife")
@Composable
fun SettingsScreen() {
    val ctx = LocalContext.current
    val settings = remember { Settings(ctx) }
    val scope = rememberCoroutineScope()
    var relayUrl by remember { mutableStateOf(settings.relayUrl) }
    var token by remember { mutableStateOf(settings.token) }
    var isSubmitted by remember { mutableStateOf(false) }
    var touched by remember { mutableStateOf(setOf<String>()) }
    var testPhone by remember { mutableStateOf("") }
    val currentVersion = remember { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName ?: "0" }
    var updateCheck by remember { mutableStateOf<UpdateCheck?>(null) }
    var isCheckingUpdate by remember { mutableStateOf(false) }
    var testResult by remember { mutableStateOf<String?>(null) }
    var isTesting by remember { mutableStateOf(false) }
    val power = ctx.getSystemService(PowerManager::class.java)
    var isBatteryExempt by remember { mutableStateOf(power.isIgnoringBatteryOptimizations(ctx.packageName)) }
    var hasSmsPermission by remember { mutableStateOf(false) }
    var lastSms by remember { mutableStateOf("") }

    // Both are changed in system screens, so re-read them each time the user comes back.
    LifecycleResumeEffect(Unit) {
        isBatteryExempt = power.isIgnoringBatteryOptimizations(ctx.packageName)
        hasSmsPermission = ctx.checkSelfPermission(Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED
        lastSms = Settings(ctx).lastSms
        onPauseOrDispose {}
    }

    fun shows(field: String) = isSubmitted || field in touched
    val urlProblem = when {
        relayUrl.isBlank() -> "URL wajib diisi"
        !relayUrl.trim().startsWith("https://") -> "URL harus diawali https://"
        relayUrl.trim().length <= "https://".length || relayUrl.trim().contains(' ') -> "URL tidak valid"
        else -> null
    }
    val tokenProblem = if (token.isBlank()) "Token wajib diisi" else null
    val urlError = urlProblem.takeIf { shows("url") }
    val tokenError = tokenProblem.takeIf { shows("token") }
    val testPhoneError = if ("phone" in touched && normalizePhone(testPhone) == null) "Nomor tidak valid, contoh 08123456789" else null

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        SectionLabel("Izin SMS")
        Card {
            Text(
                if (hasSmsPermission) "Aplikasi boleh membaca SMS masuk." else "Izin baca SMS belum diberikan, tidak ada SMS yang diteruskan. Buka info aplikasi, izinkan setelan terbatas jika diminta, lalu beri izin SMS.",
                color = if (hasSmsPermission) DiscordColors.Green else DiscordColors.Red,
            )
            Spacer(Modifier.height(8.dp))
            Text(if (lastSms.isBlank()) "Belum ada SMS masuk yang tertangkap sejak aplikasi dipasang." else "SMS terakhir tertangkap: $lastSms", color = DiscordColors.Muted, fontSize = 13.sp)
            if (!hasSmsPermission) {
                Spacer(Modifier.height(12.dp))
                PrimaryButton("Buka info aplikasi", Icons.Filled.Info, {
                    ctx.startActivity(Intent(AndroidSettings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}")))
                })
            }
        }

        SectionLabel("Relay")
        Card {
            LabeledField("URL relay", "Alamat server relay yang meneruskan pesan ke WhatsApp. Harus diawali https://.", Icons.Filled.Link, "https://sms-forwarder.vorreon.com", relayUrl, { relayUrl = it; touched = touched + "url" }, urlError)
            LabeledField("Token perangkat", "Kode rahasia dari admin untuk HP ini. Dipakai relay untuk mengenali perangkat.", Icons.Filled.Key, "Token dari admin", token, { token = it; touched = touched + "token" }, tokenError, visualTransformation = PasswordVisualTransformation())
            PrimaryButton("Simpan", Icons.Filled.Save, {
                isSubmitted = true
                if (urlProblem != null || tokenProblem != null) return@PrimaryButton
                settings.relayUrl = relayUrl.trim()
                settings.token = token.trim()
                Toast.makeText(ctx, "Pengaturan disimpan", Toast.LENGTH_SHORT).show()
            })
        }

        SectionLabel("Tes")
        Card {
            LabeledField("Nomor WA", "Nomor WhatsApp untuk menguji kiriman. Boleh diawali 08, 62, atau +62.", Icons.Filled.Phone, "08xxxxxxxxxx", testPhone, { testPhone = it; touched = touched + "phone"; testResult = null }, testPhoneError, isPhone = true)
            PrimaryButton("Kirim tes", Icons.AutoMirrored.Filled.Send, {
                val phone = normalizePhone(testPhone)
                if (phone == null) {
                    touched = touched + "phone"
                    return@PrimaryButton
                }
                isTesting = true
                scope.launch {
                    val code = withContext(Dispatchers.IO) { RelayClient.send(settings, phone, "Tes SMS Forwarder") }
                    testResult = when (classifyStatus(code)) {
                        SendOutcome.SENT -> "Terkirim"
                        SendOutcome.QUEUED -> "Diantrekan gateway"
                        SendOutcome.RETRY -> "Belum bisa terkirim (${code ?: "relay tidak terjangkau"}), akan dicoba ulang"
                        SendOutcome.FAILED -> "Gagal (HTTP $code)"
                    }
                    isTesting = false
                }
            }, isLoading = isTesting)
            testResult?.let { Text(it, color = DiscordColors.Text, modifier = Modifier.padding(top = 12.dp)) }
        }

        SectionLabel("Aplikasi")
        Card {
            Text("Versi $currentVersion", color = DiscordColors.Text, modifier = Modifier.padding(bottom = 12.dp))
            val found = updateCheck as? UpdateCheck.Found
            if (found != null && isNewerVersion(found.release.tag, currentVersion)) {
                Text("Versi ${found.release.tag} tersedia.", color = DiscordColors.Green, modifier = Modifier.padding(bottom = 12.dp))
                PrimaryButton("Unduh ${found.release.tag}", Icons.Filled.Download, {
                    ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(found.release.downloadUrl)))
                })
            } else {
                PrimaryButton("Cek update", Icons.Filled.SystemUpdate, {
                    isCheckingUpdate = true
                    scope.launch {
                        updateCheck = withContext(Dispatchers.IO) { UpdateClient.latest() }
                        isCheckingUpdate = false
                    }
                }, isLoading = isCheckingUpdate)
                when (updateCheck) {
                    is UpdateCheck.Found -> "Sudah versi terbaru."
                    UpdateCheck.NoRelease -> "Belum ada rilis."
                    UpdateCheck.Failed -> "Gagal mengecek update. Periksa koneksi internet."
                    null -> null
                }?.let { Text(it, color = DiscordColors.Text, modifier = Modifier.padding(top = 12.dp)) }
            }
        }

        SectionLabel("Baterai")
        Card {
            Text(
                if (isBatteryExempt) "Aplikasi dikecualikan dari optimasi baterai." else "Android bisa menunda pengiriman. Kecualikan aplikasi dari optimasi baterai.",
                color = if (isBatteryExempt) DiscordColors.Green else DiscordColors.Yellow,
            )
            if (!isBatteryExempt) {
                Spacer(Modifier.height(12.dp))
                PrimaryButton("Kecualikan", Icons.Filled.BatteryAlert, {
                    ctx.startActivity(Intent(AndroidSettings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${ctx.packageName}")))
                })
            }
        }
    }
}
