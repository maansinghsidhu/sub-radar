# SubRadar — Kebijakan Privasi

**Terakhir Diperbarui:** 2026-12-03 · **ID Paket:** `io.appfactory.subradar`

> **Bahasa:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | **Bahasa Indonesia** | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. Tanpa Login Bank & Buku Lokal Utama
SubRadar menyimpan langganan, pengingat uji coba, log pembayaran, kurs mata uang, dan pembagian kursi Anda **100% secara lokal di perangkat Anda** menggunakan Room SQLite dan DataStore Preferences. SubRadar tidak pernah meminta kredensial bank, token Plaid, atau akses membaca kotak masuk email.

## 2. Nol Iklan & Nol Pelacak
SubRadar **tidak mengandung SDK periklanan**, **tidak ada analitik perilaku**, dan **tidak ada pustaka pelacakan pihak ketiga**.

## 3. Mode Offline Sumber Terbuka (Varian `foss`)
Build sumber terbuka `foss` (didistribusikan di F-Droid, IzzyOnDroid, dan GitHub Releases) menyatakan **nol izin `INTERNET`** dan bebas dari Google Play Services atau Firebase SDK. Catatan dan file ekspor Anda tetap berada sepenuhnya di perangkat Anda.

## 4. Sinkronisasi Cloud Opsional (Varian `play`)
Login akun bersifat sepenuhnya opsional. Jika Anda memilih masuk dengan Google atau Email/Kata Sandi di build Google Play, cadangan buku dan preferensi Anda disinkronkan di bawah ID pengguna pribadi Anda di dalam tenant Firebase SubRadar yang terisolasi (`sub-radar-c4yr3`) dan database Firestore (`sub-radar`). Anda dapat keluar dalam satu ketukan atau menghapus permanen akun cloud dan cadangan tersinkronisasi kapan saja dari **Pengaturan**.

## 5. Kontrol Penyimpanan Lokal & Portabilitas Data
Anda memiliki kendali penuh atas data Anda setiap saat:
- Ekspor langganan atau ringkasan pengeluaran tahunan sebagai CSV, PDF siap cetak, atau file **brankas terenkripsi AES-256-GCM** langsung dari aplikasi.
- Bersihkan file ekspor cache atau hapus semua langganan lokal dengan satu ketukan.
- Hapus permanen akun cloud Anda langsung di dalam **Pengaturan**.

## 6. Estimasi Keuangan Informatif
Total pengeluaran, konversi mata uang offline, dan simulasi penghematan tahunan What-If adalah estimasi informatif berdasarkan jumlah langganan dan kurs yang Anda atur. Anda bertanggung jawab menyimpan kata sandi dan cadangan untuk file brankas terenkripsi.
