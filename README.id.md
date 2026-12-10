# Netra

[English](README.md) | Bahasa Indonesia

Pemindai jaringan lokal untuk Android. Tanpa iklan, tanpa akun, tanpa pelacakan.

> **Source-available, bukan open source.** Gratis dipakai, dipelajari, diubah, dan
> dibagikan untuk tujuan nonkomersial di bawah
> [PolyForm Noncommercial License 1.0.0](LICENSE). Menambahkan iklan, fitur
> berbayar atau premium, maupun penggunaan komersial lainnya tidak diizinkan.

## Fitur

- Memindai subnet /24 lokal dan menampilkan semua perangkat yang menjawab
- Peta subnet: satu titik per alamat, jadi seluruh jaringan terlihat sekilas
- Tap untuk menyalin IP; IP kamu, gateway, dan IP publik ada di bagian atas
- Nama perangkat dari reverse DNS, SSDP/UPnP, dan mDNS (TV, printer, router, Chromecast)
- Produsen dan model untuk perangkat yang mengumumkan dirinya lewat UPnP
- Lembar detail per perangkat dengan port scan ringan dan pintasan buka di browser
- Label manual, disimpan hanya di HP kamu
- Peta jaringan langsung (gateway di tengah, diperbarui tiap 15 detik, bisa dijeda)
- Nama NetBIOS untuk PC Windows dan Samba
- Mengikuti tema terang/gelap sistem

Direncanakan: ping, ekspor CSV dan bagikan, pengaturan, ikon aplikasi, dan font bawaan.

## Batasan (karena Android, bukan bug)

- Android 10+ tidak mengizinkan aplikasi membaca MAC address perangkat lain tanpa
  root, jadi deteksi produsen lewat MAC tidak mungkin.
- Perangkat yang memblokir semua probe (banyak HP modern) bisa tidak muncul.
- Hanya /24 di sekitar IP kamu yang dipindai.
- Label terikat ke hostname atau nama layanan. Perangkat yang tidak punya keduanya
  bisa kehilangan label saat IP-nya berganti.

## Penggunaan yang bertanggung jawab

Hanya pindai jaringan milik sendiri atau yang kamu punya izin untuk memindainya.

## Build

Push ke `main`, buka pull request, atau jalankan workflow **Build APK** secara
manual dari tab Actions. APK tersedia sebagai artifact dan dipublikasikan ke Releases.

Build lokal: JDK 17, Android SDK 35, Gradle 8.9, lalu `gradle assembleDebug`.

### Kunci tanda tangan tetap (opsional)

Tanpa kunci tetap, setiap build CI ditandatangani dengan debug key baru sehingga
tidak bisa dipasang di atas versi sebelumnya. Buat keystore sekali saja:

```
keytool -genkeypair -v -keystore netra.jks -alias netra -keyalg RSA -keysize 2048 -validity 10000
base64 -w0 netra.jks
```

Tambahkan secret repositori berikut: `NETRA_KEYSTORE_B64` (hasil base64),
`NETRA_KS_PASS`, `NETRA_KEY_ALIAS`, `NETRA_KEY_PASS`. Jangan pernah commit keystore.

## Lisensi

PolyForm Noncommercial License 1.0.0. Lihat [LICENSE](LICENSE) (berbahasa Inggris).
Kalau mau memakai Netra secara komersial, minta izin terpisah ke penulis.

## Penulis

Dev by dhan - [github.com/dhans62](https://github.com/dhans62)
