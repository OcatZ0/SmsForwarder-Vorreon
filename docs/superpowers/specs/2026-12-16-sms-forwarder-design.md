# SMS Forwarder - Design (2026-12-16)

## Intent
Aplikasi internal Android: SMS masuk (misalnya OTP) diteruskan otomatis ke satu atau lebih nomor WhatsApp, lewat gateway WhatsappBaileys-Filltech. Banyak pengirim ke banyak tujuan, diatur dengan aturan.

## Goals
- SMS masuk dicocokkan ke aturan, lalu dikirim ke semua nomor WA tujuan aturan itu.
- Tetap jalan saat aplikasi ditutup atau HP baru restart.
- OTP sampai dalam hitungan detik.
- Riwayat lokal: SMS apa diteruskan ke siapa, berhasil atau gagal.

## Non-goals
- Halaman web admin atau riwayat terpusat di server; relay tidak menyimpan apa pun.
- iOS, Play Store, SMS keluar (meneruskan via SMS).
- Membalas dari WA ke SMS.

## Anti-goals
- OTP terlambat sampai kedaluwarsa karena antrean atau antiban.
- SMS hilang diam-diam saat internet putus.

## Approaches
- **A + relay (dipilih).** Aturan dan riwayat tetap di HP (opsi A), tapi HP tidak bisa menjangkau gateway: gateway hanya mendengar di `127.0.0.1:6969` di server (dicek 2026-12-16, port tertutup dari 202.47.65.5 dan 192.168.200.2). Jadi ditambah service relay kecil baru di server. Endpoint di JobOrder ditolak user (beda kepentingan); membuka gateway ke publik ditolak (satu key menguasai semua nomor tenant).
- A murni (HP panggil gateway langsung). Gugur: gateway tidak terjangkau dari luar.
- B. Android sebagai penerus, aturan di server dengan web admin. Lebih aman dan terpusat, tapi dua bagian. Tidak dipilih.
- C. Aplikasi forwarder open-source + server. Tidak dipilih: pihak ketiga membaca OTP.

## Update 2026-12-16: Vorreon, VM 122, nginx

Menggantikan bagian relay di bawah. Aplikasi milik Vorreon, bukan Filltech, jadi tidak boleh memakai gateway atau CI/CD Filltech.

- Gateway WhatsApp Baileys milik Vorreon sendiri di VM 122 (`127.0.0.1:6969`), session `sms-forwarder`.
- Relay .NET dihapus (keputusan user). Penggantinya site nginx `deploy/nginx/sms-forwarder.conf` di VM 122: cek `Authorization: Bearer <token>` lewat map (satu baris per HP), sisipkan `x-api-key`, teruskan ke `/api/sessions/sms-forwarder/send`, batas 60/menit per IP, body maks 16 KB, 502 dari nginx sendiri (gateway mati) dijawab 503 supaya HP mencoba ulang.
- Domain `sms-forwarder.vorreon.com`: A record ke `202.47.65.14`, NPM di FW (TLS), lalu VM 122 port 80.
- Aplikasi: `applicationId` `com.vorreon.smsforwarder`, update lewat GitHub Release repo public `OcatZ0/SmsForwarder-Vorreon`, APK rilis ditandatangani kunci Vorreon (di luar repo).

## Decided
- Platform Android saja, dipasang manual sebagai APK.
- Tujuan selalu WhatsApp. HP -> relay `POST {relayUrl}/api/forward` -> gateway `POST http://127.0.0.1:6969/api/sessions/{SessionId}/send` (header `x-api-key`).
- Relay: service terpisah, tidak digabung ke aplikasi lain. Session WA sendiri (`sms-forwarder`), bukan `joborder`.
- Aturan: banyak pengirim ke banyak tujuan.

## Calls I made (bisa dikoreksi)
- **Kotlin native, bukan Flutter.** Inti aplikasinya adalah penerima SMS di background; di Kotlin itu satu BroadcastReceiver, di Flutter butuh plugin + background isolate yang rewel.
- **Aturan** = pola pengirim (nama/nomor pengirim, cocok jika mengandung teks, tidak peka huruf besar) + kata kunci isi opsional + daftar nomor WA tujuan. Satu SMS bisa cocok ke beberapa aturan; nomor tujuan digabung tanpa duplikat. Aturan bisa dinonaktifkan tanpa dihapus.
- **Format pesan WA:** `SMS dari <pengirim> (<jam>):` lalu isi SMS apa adanya.
- **Pengiriman** lewat WorkManager dengan syarat ada internet: kalau offline atau gateway gagal, dicoba ulang otomatis (backoff), jadi tidak hilang. Kirim per nomor tujuan supaya satu gagal tidak menahan yang lain.
- **Config di layar Pengaturan:** URL relay dan token perangkat (SharedPreferences privat). API key gateway hanya ada di server relay.
- **Relay** = ASP.NET Core net8.0, satu controller `POST /api/forward` (`{phone, message}`), header `Authorization: Bearer <token>`. Token statis panjang acak di `appsettings.Production.json`, dibandingkan constant-time; token kosong di config = semua ditolak. Bukan JWT: satu HP internal tanpa login, JWT hanya menambah alur penerbitan token tanpa menambah keamanan. Status gateway diteruskan apa adanya (200/202/4xx/5xx) supaya HP memakai klasifikasi yang sama; gateway mati = 503. Rate limit 60/menit. `GET /health`. Serilog sesuai aturan proyek. Deploy lewat CI/CD dashboard (Create project baru, IIS + DNS + sertifikat), domain usulan `sms-relay.filltech.network`. Kode relay di folder `relay/` di repo yang sama dengan aplikasi Android.
- **Session WA:** session baru `sms-forwarder`, dimasukkan ke `RELAXED_ANTIBAN_SESSIONS` di `shared\.env` gateway, restart gateway sekali (memutus semua session sebentar, lakukan di jam sepi), scan QR sekali. Setiap langkah server minta persetujuan dulu.
- **Layar:** daftar aturan (tambah/hapus dengan modal konfirmasi; ubah = hapus lalu tambah), riwayat 200 SMS terakhir, pengaturan, tombol "Kirim tes".
- Penyimpanan lokal file JSON (aturan + riwayat maks 200); data sekecil ini tidak butuh Room.

## UI: gaya Discord (permintaan user)
Meniru gaya, warna, dan tata letak Discord (dark mode). Tanpa logo, nama, atau aset Discord.
- **Warna:** latar utama `#313338`, panel/list `#2B2D31`, bar paling gelap `#1E1F22`, input `#383A40`, item terpilih `#404249`; teks `#DBDEE1`, teks redup `#949BA4`, judul putih `#F2F3F5`; aksen blurple `#5865F2`, hijau sukses `#23A55A`, merah gagal/hapus `#DA373C`, kuning antre `#F0B232`, link `#00A8FC`.
- **Bentuk:** sudut membulat 8dp untuk kartu/input/tombol, avatar lingkaran, tanpa bayangan, pemisah tipis `#3F4147`. Font sistem (gg sans tidak tersedia).
- **Navigasi:** bottom nav 3 tab (Aturan, Riwayat, Pengaturan) di bar `#1E1F22`, tab aktif putih, lainnya redup.
- **Aturan** seperti daftar DM: avatar bulat berisi inisial pengirim (warna dari nama), nama aturan tebal, baris kedua redup berisi nomor tujuan; titik status kanan bawah avatar (hijau aktif, abu nonaktif). Tombol bulat blurple "+" untuk tambah. Form tambah/ubah di bottom sheet gelap, label di atas input.
- **Riwayat** seperti chat: avatar, nama pengirim tebal + jam redup kecil, isi SMS di bawahnya, lalu "embed" dengan garis kiri berwarna status (hijau terkirim, kuning antre, merah gagal) yang mendaftar nomor tujuan. Pemisah tanggal di tengah seperti "December 16, 2026".
- **Pengaturan** seperti halaman User Settings: grup berjudul huruf kecil kapital redup, baris-baris di kartu `#2B2D31`, tombol utama blurple, tombol hapus merah.

```
+--------------------------------+
| Riwayat                        |  #313338
|---------- 16 Desember 2026 ----|
| (B) BCA          12:12         |
|     OTP 482913 jgn diberikan.. |
|     | -> 0812.. 0813..  OK     |  garis kiri hijau
| (X) XENDIT       12:09         |
|     Kode verifikasi 7731..     |
|     | -> 0812..       ANTRE    |  garis kiri kuning
|--------------------------------|
|  Aturan   [Riwayat]  Pengaturan|  #1E1F22
+--------------------------------+
```

## Constraints
- Butuh izin `RECEIVE_SMS`, `INTERNET` (receiver dari manifest dan WorkManager sudah jalan lagi setelah restart, jadi tidak perlu `RECEIVE_BOOT_COMPLETED`); user harus mengecualikan aplikasi dari optimasi baterai (aplikasi menampilkan tombol ke setelan itu).
- Relay harus bisa dijangkau dari internet seluler HP lewat HTTPS (IIS + sertifikat dari dashboard).

## Left to the builder
- Struktur package, versi SDK minimal, tampilan detail.
