# SubRadar (`io.appfactory.subradar`)

**Radar langganan, uji coba gratis, dan tagihan berulang offline tanpa login bank — lengkap dengan analitik pengeluaran.**

> **Bahasa:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | **Bahasa Indonesia** | [Türkçe](README.tr.md) | [العربية](README.ar.md)

SubRadar adalah pelacak langganan dan pengelola tagihan berulang Android sumber terbuka yang mengutamakan privasi, dibangun dengan Kotlin dan Jetpack Compose dengan antarmuka **Swiss Editorial Finance & Mint-Ink Ledger** yang tajam. Lacak langganan tanpa batas, cegah uji coba gratis berubah menjadi tagihan otomatis, konversi mata uang asing secara offline, dan hitung penghematan tahunan — tanpa menghubungkan rekening bank atau mengunggah catatan keuangan.

---

## Jaminan Privasi & Offline

- **Tanpa Login Bank**: Tidak pernah meminta kredensial perbankan, token Plaid, atau akses kotak masuk email.
- **Tanpa Izin Internet di FOSS**: Varian `foss` berjalan 100% offline tanpa analitik, pelacak error, atau Google Play Services.
- **Penyimpanan di Perangkat**: Langganan, riwayat kenaikan harga, log pembayaran, dan pembagian kursi tersimpan lokal di Room SQLite dan DataStore Preferences.

---

## Fitur Gratis vs Pro

SubRadar menyertakan **`Mode Pratinjau Gratis ↔ Pro`** bawaan langsung di **Pengaturan**, memungkinkan Anda mencoba seluruh fitur cerdas Pro secara instan.

| Kemampuan | Tingkat Gratis | Pro (melalui Mode Pratinjau) |
| :--- | :---: | :---: |
| Langganan, tagihan & uji coba gratis offline tanpa batas | Ya | Ya |
| KPI pengeluaran bulanan & tahunan + bilah alokasi kategori | Ya | Ya |
| Strip kalender perpanjangan 30 hari & geser untuk mencatat pembayaran | Ya | Ya |
| Dukungan multi-mata uang dengan kurs FX offline yang dapat diedit | Ya | Ya |
| Pengingat pra-perpanjangan & uji coba (`Tandai Lunas`, `Tunda 24j`, `Daftar Batal`) | Ya | Ya |
| Widget Layar Utama Jetpack Glance & Pintasan Aplikasi | Ya | Ya |
| Ekspor langganan CSV | Ya | Ya |
| **Simulator Penghematan Tahunan What-If** (kombinasi pembatalan + beralih tahunan) | Teaser pratinjau | **Penuh** |
| **Pelacak Riwayat Kenaikan Harga** dengan lencana inflasi kumulatif `%` | Ringkasan | **Penuh** |
| **Pembagi Kursi Paket Keluarga & Bersama** dengan pelacakan pelunasan siklus | — | **Penuh** |
| **Brankas Lokal Terenkripsi AES-256-GCM** + **Laporan Pengeluaran Tahunan PDF & CSV** | — | **Penuh** |

---

## Varian Distribusi (`foss` vs `play`)

| Varian | Kanal Target | Firebase / GMS / Cloud Sync | Build Reprodusibel |
| :--- | :--- | :--- | :--- |
| `foss` | F-Droid, IzzyOnDroid, GitHub Releases | Tidak ada (100% open source & offline) | `dependenciesInfo` dihapus |
| `play` | Google Play | Masuk Google/Email opsional, Cadangan & Sinkronisasi Cloud (proyek `maani-apps`, tenant `sub-radar-c4yr3`, Firestore `sub-radar`), dengan fallback pratinjau lokal | Rilis R8 diminifikasi |

---

## Bangun dari Kode Sumber

```bash
# Jalankan pengecekan format, analisis statis, dan tes unit/Robolectric
./gradlew spotlessCheck detekt testFossDebugUnitTest

# Bangun APK debug atau rilis 100% open-source
./gradlew assembleFossDebug
./gradlew assembleFossRelease

# Bangun APK/AAB rilis Google Play
./gradlew assemblePlayRelease
```

---

## Sorotan Arsitektur

- **Mesin Domain Kotlin Murni** (`domain/engine/`): `RecurrenceEngine` (menjaga tanggal jangkar bulanan tanpa pergeseran, interval N-hari kustom), `CurrencyNormalizer`, `BurnRateAnalyzer`, `SavingsSimulatorEngine`, `PriceHikeAnalyzer`, `SeatSplitterEngine`, `RenewalAlertPlanner`, `VaultCryptoEngine` (`PBKDF2WithHmacSHA256` + `AES/GCM/NoPadding`), dan `BackupReportFormatter`.
- **Keunggulan Native Android**:
  - `SubRadarWidget` (Jetpack Glance 7 hari & peringatan uji coba)
  - `RenewalNotificationHelper` + `RenewalActionReceiver` (`Tandai Lunas` / `Tunda 24j` / `Daftar Periksa Pembatalan`)
  - Pintasan launcher statis (`shortcuts.xml`: **Tambah Uji Coba Gratis** dan **Tambah Langganan**)

Dilisensikan di bawah [Lisensi Apache 2.0](../../LICENSE).
