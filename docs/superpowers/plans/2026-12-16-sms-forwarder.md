# SMS Forwarder Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Aplikasi Android internal yang meneruskan SMS masuk (OTP dll) ke nomor WhatsApp sesuai aturan, lewat service relay kecil ke gateway WhatsappBaileys-Filltech, dengan UI gaya Discord.

**Architecture:** Satu modul `app`. Logika murni (pencocokan aturan, normalisasi nomor, format pesan, klasifikasi status HTTP, serialisasi JSON) di package `core`/`data` dan dites di JVM. `SmsReceiver` (manifest-registered) mencatat riwayat dan menjadwalkan satu `ForwardWorker` per nomor tujuan lewat WorkManager (syarat ada internet, retry backoff). UI Jetpack Compose, 3 tab. Relay ASP.NET Core net8.0 di folder `relay/` meneruskan `{phone, message}` ke gateway di `127.0.0.1:6969`.

**Tech Stack:** Kotlin, Gradle wrapper 9.3.1, AGP 9.1.0 (Kotlin bawaan AGP 9), Compose (plugin `org.jetbrains.kotlin.plugin.compose` 2.3.20, Compose BOM terbaru), WorkManager `work-runtime-ktx`, `org.json` bawaan Android (test: `org.json:json:20250517`), JUnit 4. JDK: Android Studio jbr (Java 25). Semua versi di atas sudah ada di cache Gradle lokal; kalau satu kombinasi gagal resolve, turunkan ke versi cache terdekat yang kompatibel dan catat di commit.

**Spec:** `docs/superpowers/specs/2026-12-16-sms-forwarder-design.md`

## Global Constraints

- Root project: `C:\Users\MSI\source\repos\SmsForwarder-Filltech`, applicationId/namespace `net.filltech.smsforwarder`, minSdk 26, targetSdk/compileSdk 36.
- HP -> relay: `POST {relayUrl}/api/forward`, header `Authorization: Bearer <token>`, body JSON `{"phone": "<digits>", "message": "<text>"}`.
- Relay -> gateway: `POST {Gateway:BaseUrl}/api/sessions/{Gateway:SessionId}/send`, header `x-api-key`, body sama. Gateway TIDAK menormalisasi nomor (`toJid` = `${phone}@s.whatsapp.net`), jadi aplikasi wajib mengirim format `62...`; relay menolak (400) nomor yang bukan 10..15 digit diawali `62`.
- Relay meneruskan status gateway apa adanya; gateway tidak terjangkau = 503; token salah/kosong = 401.
- Status gateway: 200 terkirim, 202 diantrekan gateway (dianggap sukses), 400 session tidak ready / input salah, 401 key salah, 404 session tidak ada, 502 ditolak WhatsApp, 504 tidak terkonfirmasi.
- Tidak ada em dash di kode, komentar, string UI, commit.
- Warna (persis dari spec): latar `#313338`, panel `#2B2D31`, bar `#1E1F22`, input `#383A40`, terpilih `#404249`, teks `#DBDEE1`, redup `#949BA4`, judul `#F2F3F5`, blurple `#5865F2`, hijau `#23A55A`, merah `#DA373C`, kuning `#F0B232`, link `#00A8FC`, pemisah `#3F4147`. Sudut 8dp, tanpa bayangan, font sistem. Tanpa logo/nama/aset Discord.
- Teks UI bahasa Indonesia. Tanggal di UI `DD/MM/YYYY`.
- Riwayat dibatasi 200 entri terakhir.
- Relay: net8.0, folder `Controllers/`, `Services/Interfaces/`, `Services/Implementations/`, `Models/Settings/`, `Models/DTOs/` (suffix `DTO`); controller hanya validasi + panggil service; Serilog ke `%ProgramData%\AppLogs\SmsRelay-Filltech\worker-.log`, harian, simpan 7; secret hanya di `appsettings.Production.json` (tidak di git). Satu class per file, `var` di mana-mana, `Async` suffix.
- Commit langsung di branch `main`, format pesan `minor change` / `major change` + baris `- ...`, tanpa trailer co-author.
- Verifikasi hanya lewat `gradlew testDebugUnitTest` dan `gradlew assembleDebug`. Jangan jalankan emulator atau browser.

## Review Focus

1. SMS panjang terpecah jadi beberapa PDU (OTP dengan teks panjang): harus jadi SATU pesan WA utuh, bukan beberapa potongan. Pin: `SmsReceiver` menggabungkan PDU per pengirim (Task 4, fungsi murni `mergeParts` dites).
2. Nomor tujuan diketik `+62 812-3456-7890`, `0812...`, `62812...`: semua jadi `6281234567890`; nomor terlalu pendek/panjang ditolak di form. Pin: test `normalizePhone` (Task 1).
3. Token relay salah (401) atau ditolak WhatsApp (502/504): gagal langsung tanpa retry (504/502 bisa sudah terkirim, retry bisa dobel), tampil merah di Riwayat. Pin: test `classifyStatus` (Task 1).
4. HP offline saat SMS masuk: pesan menunggu dan terkirim saat online, bukan hilang. Pin: `classifyStatus(null) == RETRY` (Task 1) + constraint `NetworkType.CONNECTED` di Task 4.
5. Dua aturan menunjuk nomor yang sama: nomor itu hanya menerima satu pesan. Pin: test `matchDestinations` dedup (Task 1).

---

### Task 1: Scaffold proyek + logika inti

**Files:**
- Create: `settings.gradle.kts`, `build.gradle.kts`, `gradle.properties`, `gradle/wrapper/*`, `gradlew`, `gradlew.bat`, `.gitignore`, `app/build.gradle.kts`, `app/src/main/AndroidManifest.xml` (sementara hanya `<application>` kosong)
- Create: `app/src/main/java/net/filltech/smsforwarder/core/Rule.kt`, `RuleMatcher.kt`, `PhoneNumber.kt`, `MessageFormatter.kt`, `SendOutcome.kt`
- Test: `app/src/test/java/net/filltech/smsforwarder/core/CoreTest.kt`

**Interfaces:**
- Produces:
  - `data class Rule(val id: Long, val name: String, val senderPattern: String, val bodyKeyword: String, val destinations: List<String>, val isActive: Boolean)`
  - `fun matchDestinations(rules: List<Rule>, sender: String, body: String): List<String>`: aturan aktif saja; `sender.contains(senderPattern, ignoreCase = true)`; `bodyKeyword` kosong = cocok semua, selain itu `body.contains(bodyKeyword, ignoreCase = true)`; hasil distinct, urutan kemunculan pertama.
  - `fun normalizePhone(input: String): String?`: buang non-digit; awalan `0` diganti `62`; harus diawali `62`; panjang 10..15 digit, selain itu `null`.
  - `fun formatForward(sender: String, body: String, receivedAt: Long, zone: java.time.ZoneId): String` = `"SMS dari $sender (HH:mm):\n$body"`.
  - `enum class SendOutcome { SENT, QUEUED, RETRY, FAILED }` dan `fun classifyStatus(code: Int?): SendOutcome`: `200` SENT, `202` QUEUED, `null`/400/404/429/500/503 RETRY, lainnya (401, 502, 504, ...) FAILED.

- [ ] **Step 1: Generate wrapper.** Run `& (Get-ChildItem "$env:USERPROFILE\.gradle\wrapper\dists\gradle-9.3.1-bin\*\gradle-9.3.1\bin\gradle.bat").FullName wrapper --gradle-version 9.3.1` di root (setelah `settings.gradle.kts` kosong dibuat). Lalu `git init -b main`.
- [ ] **Step 2: Tulis test gagal** di `CoreTest.kt`:

```kotlin
@Test fun normalizePhone_formats() {
    assertEquals("6281234567890", normalizePhone("+62 812-3456-7890"))
    assertEquals("6281234567890", normalizePhone("081234567890"))
    assertEquals("6281234567890", normalizePhone("6281234567890"))
    assertNull(normalizePhone("0812"))
    assertNull(normalizePhone("12345678901"))
}
@Test fun matchDestinations_dedupAndFilters() {
    val a = Rule(1, "BCA", "bca", "", listOf("6281111111111", "6282222222222"), true)
    val b = Rule(2, "OTP", "", "otp", listOf("6281111111111"), true)
    val off = Rule(3, "Off", "bca", "", listOf("6283333333333"), false)
    assertEquals(listOf("6281111111111", "6282222222222"), matchDestinations(listOf(a, b, off), "BCA", "Kode OTP 123"))
    assertEquals(emptyList<String>(), matchDestinations(listOf(a), "XENDIT", "Kode 1"))
}
@Test fun classifyStatus_mapping() {
    assertEquals(SendOutcome.SENT, classifyStatus(200))
    assertEquals(SendOutcome.QUEUED, classifyStatus(202))
    assertEquals(SendOutcome.RETRY, classifyStatus(null))
    assertEquals(SendOutcome.RETRY, classifyStatus(400))
    assertEquals(SendOutcome.FAILED, classifyStatus(401))
    assertEquals(SendOutcome.FAILED, classifyStatus(502))
    assertEquals(SendOutcome.FAILED, classifyStatus(504))
}
@Test fun formatForward_layout() {
    val at = java.time.ZonedDateTime.of(2026, 12, 16, 0, 12, 0, 0, java.time.ZoneId.of("Asia/Jakarta")).toInstant().toEpochMilli()
    assertEquals("SMS dari BCA (00:12):\nOTP 1", formatForward("BCA", "OTP 1", at, java.time.ZoneId.of("Asia/Jakarta")))
}
```

- [ ] **Step 3:** Run `.\gradlew.bat testDebugUnitTest`. Expected: FAIL (unresolved references).
- [ ] **Step 4:** Implement file-file `core/` sesuai Interfaces.
- [ ] **Step 5:** Run `.\gradlew.bat testDebugUnitTest`. Expected: BUILD SUCCESSFUL, 4 test lulus.
- [ ] **Step 6: Commit** `minor change` / `- Add project scaffold and core forwarding logic`.

### Task 2: Penyimpanan aturan, riwayat, dan pengaturan

**Files:**
- Create: `data/HistoryEntry.kt`, `data/JsonCodec.kt`, `data/Store.kt`, `data/Settings.kt`
- Test: `app/src/test/java/net/filltech/smsforwarder/data/JsonCodecTest.kt`
- Modify: `app/build.gradle.kts` (testImplementation `org.json:json:20250517`)

**Interfaces:**
- Consumes: `Rule`, `SendOutcome` (Task 1).
- Produces:
  - `enum class DestinationStatus { PENDING, SENT, QUEUED, FAILED }`
  - `data class HistoryEntry(val id: Long, val sender: String, val body: String, val receivedAt: Long, val statuses: Map<String, DestinationStatus>)`
  - `JsonCodec`: `rulesToJson(List<Rule>): String`, `rulesFromJson(String): List<Rule>`, `historyToJson(List<HistoryEntry>): String`, `historyFromJson(String): List<HistoryEntry>`.
  - `object Store` (file `rules.json`, `history.json` di `context.filesDir`, semua method `@Synchronized`): `rules(ctx): List<Rule>`, `addRule(ctx, Rule)` (id diisi `System.currentTimeMillis()`), `deleteRule(ctx, id: Long)`, `history(ctx): List<HistoryEntry>` (terbaru dulu), `addHistory(ctx, HistoryEntry)` (potong ke 200), `setStatus(ctx, historyId: Long, phone: String, status: DestinationStatus)`, plus `val changes: kotlinx.coroutines.flow.StateFlow<Long>` yang naik tiap tulis supaya UI refresh.
  - `class Settings(ctx)`: `relayUrl: String`, `token: String`; di SharedPreferences privat `settings`.

- [ ] **Step 1: Tulis test gagal** `JsonCodecTest`: `rulesFromJson(rulesToJson(listOf(rule))) == listOf(rule)` dan sama untuk `HistoryEntry` dengan dua status berbeda.
- [ ] **Step 2:** Run `.\gradlew.bat testDebugUnitTest`. Expected: FAIL.
- [ ] **Step 3:** Implement `HistoryEntry`, `JsonCodec`, `Store`, `Settings`. `Store`/`Settings` tidak dites (butuh Android).
- [ ] **Step 4:** Run `.\gradlew.bat testDebugUnitTest`. Expected: PASS semua.
- [ ] **Step 5: Commit** `minor change` / `- Add JSON storage for rules, history and settings`.

### Task 3: Klien relay + worker pengiriman

**Files:**
- Create: `send/RelayClient.kt`, `send/ForwardWorker.kt`
- Modify: `app/build.gradle.kts` (implementation `androidx.work:work-runtime-ktx`), manifest (`INTERNET`)

**Interfaces:**
- Consumes: `classifyStatus`, `Settings`, `Store.setStatus`, `DestinationStatus`.
- Produces:
  - `object RelayClient { fun send(settings: Settings, phone: String, message: String): Int? }`: `HttpURLConnection`, POST JSON lewat `org.json.JSONObject`, header `Authorization: Bearer $token` dan `Content-Type: application/json`, connect timeout 15 s, read timeout 20 s; `IOException` -> `null`. URL = `relayUrl.trimEnd('/')` + `/api/forward`.
  - `class ForwardWorker : CoroutineWorker` dengan input keys `KEY_HISTORY_ID` (Long), `KEY_PHONE`, `KEY_MESSAGE`. SENT/QUEUED -> `setStatus` lalu `Result.success()`; RETRY -> `Result.retry()` kecuali `runAttemptCount >= 9`, maka FAILED; FAILED -> `setStatus(FAILED)` + `Result.success()`.
  - `fun enqueueForward(ctx: Context, historyId: Long, phone: String, message: String)`: `OneTimeWorkRequest` dengan constraint `NetworkType.CONNECTED`, backoff `EXPONENTIAL` 10 detik, `setExpedited(RUN_AS_NON_EXPEDITED_WORK_REQUEST)` supaya OTP jalan secepatnya.

- [ ] **Step 1:** Implement kedua file sesuai Interfaces (logika keputusan sudah dites lewat `classifyStatus`).
- [ ] **Step 2:** Run `.\gradlew.bat assembleDebug`. Expected: BUILD SUCCESSFUL.
- [ ] **Step 3: Commit** `minor change` / `- Add relay client and forward worker with retry`.

### Task 4: Penerima SMS

**Files:**
- Create: `sms/SmsReceiver.kt`, `sms/SmsParts.kt`
- Modify: manifest (`RECEIVE_SMS`, receiver `exported="true"`, `android:permission="android.permission.BROADCAST_SMS"`, intent-filter `android.provider.Telephony.SMS_RECEIVED`)
- Test: `app/src/test/java/net/filltech/smsforwarder/sms/SmsPartsTest.kt`

**Interfaces:**
- Consumes: `Store.rules`, `Store.addHistory`, `matchDestinations`, `formatForward`, `enqueueForward`.
- Produces: `data class SmsPart(val sender: String, val body: String, val timestamp: Long)` dan `fun mergeParts(parts: List<SmsPart>): List<SmsPart>`: gabung body per `sender` sesuai urutan, timestamp = yang paling awal.

- [ ] **Step 1: Tulis test gagal:** `mergeParts(listOf(SmsPart("BCA","OTP 12",5), SmsPart("BCA","3456",6), SmsPart("XL","Hai",7)))` == `listOf(SmsPart("BCA","OTP 123456",5), SmsPart("XL","Hai",7))`.
- [ ] **Step 2:** Run `.\gradlew.bat testDebugUnitTest`. Expected: FAIL.
- [ ] **Step 3:** Implement `mergeParts`, lalu `SmsReceiver.onReceive`: `Telephony.Sms.Intents.getMessagesFromIntent` -> `SmsPart` -> `mergeParts`; per SMS: `matchDestinations`, kalau kosong abaikan; kalau ada, `addHistory` dengan semua status `PENDING`, lalu `enqueueForward` per nomor. Pakai `goAsync()` untuk tulis file. Tidak perlu `RECEIVE_BOOT_COMPLETED`: receiver dari manifest dan WorkManager sudah bertahan setelah restart.
- [ ] **Step 4:** Run `.\gradlew.bat testDebugUnitTest assembleDebug`. Expected: PASS + BUILD SUCCESSFUL.
- [ ] **Step 5: Commit** `minor change` / `- Add SMS receiver that forwards matching messages`.

### Task 5: Tema Discord + navigasi + Riwayat

**Files:**
- Create: `ui/theme/DiscordColors.kt`, `ui/theme/Theme.kt`, `ui/MainActivity.kt`, `ui/HistoryScreen.kt`, `ui/Avatar.kt`
- Modify: manifest (activity launcher, tema `android:Theme.Material.NoActionBar` dengan `windowBackground` `#313338`), `app/build.gradle.kts` (Compose BOM, material3, activity-compose)

**Interfaces:**
- Consumes: `Store.history`, `Store.changes`, `DestinationStatus`.
- Produces: `object DiscordColors` (semua warna Global Constraints sebagai `Color`), `@Composable fun SmsForwarderTheme(content)` (Material3 `darkColorScheme` dipetakan ke palet, `shapes` 8dp), `@Composable fun Avatar(label: String, size: Dp = 40.dp, statusColor: Color? = null)` (lingkaran, inisial, warna dari `label.hashCode()` atas 6 warna tetap, titik status kanan bawah dengan ring `#2B2D31`).

- [ ] **Step 1:** Implement tema dan `MainActivity`: `Scaffold` dengan bottom bar `#1E1F22` berisi 3 tab (Aturan, Riwayat, Pengaturan; ikon Material `Rule`, `History`, `Settings`; aktif `#F2F3F5`, lainnya `#949BA4`, tanpa indikator pill). Saat pertama dibuka, minta izin `RECEIVE_SMS`.
- [ ] **Step 2:** `HistoryScreen`: `LazyColumn`, pemisah tanggal di tengah (`DD/MM/YYYY`, garis `#3F4147`), item: `Avatar(sender)`, nama tebal `#F2F3F5` + jam `HH:mm` 12sp `#949BA4`, body `#DBDEE1`, lalu kartu `#2B2D31` dengan garis kiri 4dp berwarna status terburuk (FAILED merah > PENDING/QUEUED kuning > SENT hijau) berisi tiap nomor + label status. Kosong: teks redup "Belum ada SMS yang diteruskan".
- [ ] **Step 3:** Run `.\gradlew.bat assembleDebug`. Expected: BUILD SUCCESSFUL.
- [ ] **Step 4: Commit** `minor change` / `- Add Discord-style theme, navigation and history screen`.

### Task 6: Layar Aturan

**Files:**
- Create: `ui/RulesScreen.kt`, `ui/RuleSheet.kt`, `ui/ConfirmDialog.kt`

**Interfaces:**
- Consumes: `Store.rules/addRule/deleteRule`, `normalizePhone`, `Avatar`, `DiscordColors`.
- Produces: `@Composable fun ConfirmDialog(title: String, message: String, confirmLabel: String, onConfirm: () -> Unit, onDismiss: () -> Unit)` (latar `#313338`, tombol konfirmasi merah `#DA373C`, batal teks).

- [ ] **Step 1:** `RulesScreen`: daftar mirip DM, `Avatar(senderPattern, statusColor = hijau/abu sesuai isActive)`, nama tebal, baris kedua redup = nomor tujuan dipisah koma. Kolom aksi di kanan: tombol ikon hapus yang membuka `ConfirmDialog`. Tidak ada ubah: hapus lalu tambah lagi (keputusan user). FAB bulat blurple "+".
- [ ] **Step 2:** `RuleSheet` (`ModalBottomSheet` `#2B2D31`): label di atas input `#383A40`, field Nama, Pengirim mengandung, Kata kunci isi (opsional), Nomor tujuan (satu per baris), switch Aktif. Validasi saat simpan: nama dan pengirim wajib, minimal satu nomor, setiap nomor lolos `normalizePhone`; nomor invalid ditandai merah di bawah field. Simpan nomor yang sudah dinormalisasi.
- [ ] **Step 3:** Run `.\gradlew.bat assembleDebug`. Expected: BUILD SUCCESSFUL.
- [ ] **Step 4: Commit** `minor change` / `- Add rules screen with add and delete`.

### Task 7: Layar Pengaturan

**Files:**
- Create: `ui/SettingsScreen.kt`
- Modify: manifest (`REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`)

- [ ] **Step 1:** Grup berjudul huruf kapital kecil redup ("RELAY", "TES", "BATERAI") di kartu `#2B2D31`: input URL relay dan token (tersamar), tombol blurple Simpan (URL wajib `https://`, token wajib). Tes: input nomor + tombol "Kirim tes" yang memanggil `RelayClient.send` di `Dispatchers.IO` dengan pesan `"Tes SMS Forwarder"` dan menampilkan hasil `classifyStatus` (spinner saat menunggu). Baterai: status `PowerManager.isIgnoringBatteryOptimizations` + tombol yang membuka `ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`.
- [ ] **Step 2:** Run `.\gradlew.bat testDebugUnitTest assembleDebug`. Expected: semua PASS, APK di `app/build/outputs/apk/debug/app-debug.apk`.
- [ ] **Step 3: Commit** `minor change` / `- Add settings screen with relay test and battery exemption`.

### Task 8: Relay ASP.NET Core

**Files:**
- Create: `relay/SmsRelay.sln`, `relay/SmsRelay/SmsRelay.csproj` (net8.0, Serilog.AspNetCore), `Program.cs`, `appsettings.json` (tanpa secret, `Relay:Token` dan `Gateway:ApiKey` kosong, `Gateway:BaseUrl` `http://127.0.0.1:6969`, `Gateway:SessionId` `sms-forwarder`), `Models/Settings/RelaySettings.cs` (`Token`), `Models/Settings/GatewaySettings.cs` (`BaseUrl`, `SessionId`, `ApiKey`), `Models/DTOs/ForwardRequestDTO.cs` (`Phone`, `Message`), `Services/Interfaces/IGatewayService.cs`, `Services/Implementations/GatewayService.cs`, `Services/Utilities/TokenValidator.cs`, `Controllers/ForwardController.cs`
- Create: `relay/SmsRelay.Tests/SmsRelay.Tests.csproj` (xUnit), `TokenValidatorTests.cs`, `ForwardControllerTests.cs`
- Modify: `.gitignore` (`bin/`, `obj/`, `appsettings.Production.json`)

**Interfaces:**
- `static class TokenValidator { static bool IsValid(string? authorizationHeader, string? expectedToken) }`: `false` jika `expectedToken` kosong/whitespace atau header bukan `Bearer <x>`; bandingkan UTF-8 bytes dengan `CryptographicOperations.FixedTimeEquals`.
- `interface IGatewayService { Task<int> SendAsync(string phone, string message, CancellationToken ct); }`: typed `HttpClient` (timeout 20 s); kembalikan status code gateway; `HttpRequestException`/timeout -> log Warning + `503`.
- `ForwardController`: `[HttpPost("api/forward")]`, `[EnableRateLimiting("forward")]`. Urutan: token salah -> `401`; `Phone` tidak cocok `^62\d{8,13}$` atau `Message` kosong / lebih dari 4000 char -> `400`; selain itu `StatusCode(await SendAsync(...))` tanpa body. Log Information per forward (nomor disamarkan 4 digit terakhir, tanpa isi pesan karena OTP).
- `Program.cs`: Serilog sesuai Global Constraints, fixed-window rate limiter `forward` 60/menit (rejection 429), `GET /health` -> `Results.Ok("Healthy")`, controllers.

- [ ] **Step 1: Tulis test gagal.** `TokenValidatorTests`: valid `("Bearer abc","abc")` true; `("Bearer abc","")` false; `(null,"abc")` false; `("abc","abc")` false; `("Bearer abd","abc")` false. `ForwardControllerTests` dengan `IGatewayService` palsu yang mengembalikan 202 dan mencatat panggilan: token salah -> 401 dan gateway tidak dipanggil; nomor `0812345678` -> 400; pesan kosong -> 400; valid -> 202 dan gateway menerima phone/message persis.
- [ ] **Step 2:** Run `dotnet test relay/SmsRelay.sln`. Expected: FAIL (compile).
- [ ] **Step 3:** Implement sesuai Interfaces.
- [ ] **Step 4:** Run `dotnet test relay/SmsRelay.sln`. Expected: semua PASS. Lalu `dotnet build relay/SmsRelay.sln -c Release` tanpa warning baru.
- [ ] **Step 5: Commit** `minor change` / `- Add SMS relay service`.

### Task 9: Langkah server (tiap langkah minta persetujuan user dulu)

- [ ] **Step 1:** Push repo ke GitHub `OcatZ0/SmsForwarder-Filltech` (private) setelah user setuju.
- [ ] **Step 2:** User menjalankan Create di `ci-cd.filltech.network` (AspNet, nama `SmsRelay-Filltech`, domain `sms-relay.filltech.network`, health `https://sms-relay.filltech.network/health`) dengan `appsettings.Production.json` berisi `Relay:Token` (acak 48 byte base64url, dibuat lokal, diberikan ke user lewat file di scratchpad, tidak ditulis di dokumen) dan `Gateway:ApiKey` dari `shared\.env` gateway. Verifikasi `wacs.exe --list` memuat hostname-nya.
- [ ] **Step 3:** Tambah `sms-forwarder` ke `RELAXED_ANTIBAN_SESSIONS` di `C:\Services\WhatsappBaileys-Filltech\shared\.env` (edit di tempat, hardlink), `Restart-Service WhatsappBaileys-Filltech` di jam sepi, `POST /api/sessions/sms-forwarder/init`, user scan QR.
- [ ] **Step 4:** Verifikasi `curl https://sms-relay.filltech.network/health` = 200 dan request tanpa token = 401.
