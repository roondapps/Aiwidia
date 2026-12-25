# RONDAPPS AI Agent

Aplikasi Android untuk membantu administrasi bisnis konveksi custom yang melayani pelanggan perusahaan.

## Spesifikasi bisnis
- Produksi: konveksi custom.
- Pelanggan utama: perusahaan/instansi.
- Harga: manual dari daftar harga yang dimasukkan pemilik.
- Bahasa komunikasi: Bahasa Indonesia.
- Target perangkat awal: Android ARM64, Samsung Note 20 (12 GB RAM).
- AI: inferensi lokal; tidak menggunakan API AI berbayar.

## Arsitektur target
- Android: Kotlin + Jetpack Compose.
- Database lokal: Room / SQLite.
- AI runtime: llama.cpp melalui JNI/NDK (fase berikutnya).
- WhatsApp: WhatsApp Business Platform / Cloud API melalui webhook resmi (fase berikutnya).
- Build: GitHub Actions.

## Phase 1
Fondasi aplikasi Android, dashboard, informasi perangkat, database lokal awal, dan pipeline build APK debug.

> WhatsApp belum terhubung dan AI lokal belum diaktifkan pada Phase 1. Keduanya akan dibangun dan diuji pada fase berikutnya.

## Build
Workflow GitHub Actions akan membangun APK debug dan mengunggahnya sebagai artifact.
