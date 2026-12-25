# RONDAPPS AI Agent

Aplikasi asisten administrasi untuk bisnis konveksi custom yang melayani perusahaan dan instansi.

## Spesifikasi bisnis
- Produksi: konveksi custom.
- Pelanggan utama: perusahaan/instansi.
- Harga: manual dari daftar harga yang dimasukkan pemilik.
- Bahasa komunikasi: Bahasa Indonesia.
- AI: inferensi lokal; target tanpa API AI berbayar.
- Android: Kotlin + Jetpack Compose, minimum Android 10 (API 29).
- Windows: aplikasi desktop native untuk Windows 10/11 x64.

## Arsitektur native (Rust + C++)
- Rust menjadi agent core: intent routing, aturan bisnis, eskalasi pemilik, dan orkestrasi.
- C++ menjadi native inference backend melalui C ABI; target implementasi model adalah llama.cpp + GGUF.
- Kotlin/Compose tetap menangani UI Android dan Windows.
- Status saat ini: Rust safety core memiliki C ABI stabil (`rondapps_agent_evaluate_json`) dan tes buffer/JSON. CI membangun Rust `.so` untuk Android ARM64 dan `.dll` untuk Windows x64. C++ bridge masih stub eksplisit dan mengembalikan status backend belum tersedia. llama.cpp belum ditautkan dan AI belum bisa dijalankan.
- Modul Kotlin :core dipertahankan sementara sampai adapter Rust aktif di kedua platform dan tes kesetaraan lulus.

## Arsitektur target
- Android: APK.
- Windows: aplikasi desktop native berbasis Compose Desktop dan JRE runtime terbundel.
- Database: SQLite lokal per perangkat pada tahap awal; sinkronisasi aman dirancang pada fase berikutnya.
- AI runtime: llama.cpp / GGUF melalui integrasi native yang disesuaikan untuk Android dan Windows.
- WhatsApp: WhatsApp Business Platform / Cloud API melalui webhook resmi.
- Build: GitHub Actions untuk APK Android dan paket aplikasi Windows.

## Prinsip keamanan bisnis
- AI hanya boleh menyebut harga yang tersedia di daftar harga manual.
- AI tidak boleh mengarang diskon, stok, atau tanggal penyelesaian.
- Negosiasi harga, permintaan diskon, keluhan, dan hal yang tidak pasti harus diteruskan kepada pemilik.
- Pesanan final tidak boleh dikonfirmasi tanpa data dan otorisasi yang diperlukan.

## Shared core
- Modul `:core` dipakai bersama oleh Android dan Windows.
- Model bersama: pelanggan, produk dengan harga manual opsional, dan pesan percakapan.
- Aturan awal: salam boleh dibalas otomatis; pertanyaan harga hanya boleh dijawab jika harga manual tersedia; negosiasi, keluhan, permintaan pesanan, dan pertanyaan yang belum terverifikasi diteruskan ke pemilik.
- Pengujian aturan: `gradle :core:test`.

## Status implementasi
- Android: fondasi dashboard, database lokal awal, dan pipeline APK.
- Windows: kerangka desktop dengan navigasi dan dashboard awal.
- AI lokal dan WhatsApp belum aktif. Antarmuka awal bukan layanan produksi dan belum menyinkronkan data antarperangkat.

## Native libraries
- Header Rust C ABI: `native/rust_agent/include/rondapps_agent.h`.
- Android ARM64 library artifact: `rondapps-agent-rust-android-arm64`.
- Windows x64 library artifact: `rondapps-agent-rust-windows-x64`.
- Rust library artifacts are build outputs; the application UI has not yet loaded or called them.

## Build
- Android: workflow artifact `rondapps-ai-agent-debug`.
- Windows: workflow artifact `rondapps-ai-agent-windows-x64` berisi folder aplikasi native untuk Windows 10/11.
- Kedua artifact dibuat melalui GitHub Actions pada tab Actions.
