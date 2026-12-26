# Menjalankan Aiwidia di Windows 11

## Paket yang dibutuhkan

- Windows 11 x64, RAM 16 GB, SSD 512 GB.
- Node.js 20 atau lebih baru.
- Paket Windows x64 dari artifact GitHub Actions.
- Model GGUF kecil/terkuantisasi yang cocok dengan RAM 16 GB. Mulai dengan model 1B–3B Q4; kecepatan tetap bergantung pada CPU.
- Koneksi internet stabil untuk webhook WhatsApp. Inferensi model tetap berjalan lokal.

## Persiapan sekali saja

1. Unduh dan ekstrak artifact `rondapps-ai-agent-windows-x64` dari [GitHub Actions](https://github.com/roondapps/Aiwidia/actions).
2. Temukan executable Aiwidia di folder hasil ekstrak.
3. Simpan model GGUF di folder lokal, misalnya `C:\Aiwidia\models\assistant.gguf`.
4. Pasang Node.js 20+.
5. Dari PowerShell, jalankan:
   ```powershell
   Set-ExecutionPolicy -Scope CurrentUser RemoteSigned
   .\scripts\windows\New-AiwidiaToken.ps1
   ```
   Simpan token pada password manager. Token juga harus tersedia sebagai `AIWIDIA_AGENT_TOKEN` pada proses bridge. Jangan commit atau kirim token ke chat.
6. Atur Windows Environment Variables untuk proses yang menjalankan server:
   - `AIWIDIA_AGENT_TOKEN`: token acak minimal 32 karakter yang sama untuk agent dan bridge.
   - `AIWIDIA_GGUF_PATH`: path absolut model GGUF.
   - `WHATSAPP_VERIFY_TOKEN`: rahasia verifikasi webhook Meta.
   - `META_APP_SECRET`: App Secret dari Meta.
   - `WHATSAPP_ACCESS_TOKEN`: token akses Cloud API.
   - `WHATSAPP_PHONE_NUMBER_ID`: ID nomor WhatsApp Cloud API.
   - `WHATSAPP_GRAPH_VERSION`: versi Graph API yang saat itu didukung Meta.
7. Ekstrak source repo atau unduh folder `services/whatsapp-bridge` agar `server.mjs` tersedia. Pastikan bridge path dapat ditemukan.

## Jalankan

Buka PowerShell baru setelah mengatur Environment Variables, lalu:
```powershell
.\scripts\windows\Start-Aiwidia.ps1 -DesktopExe "C:\Aiwidia\app\RONDAPPS AI Agent.exe" -ModelPath "C:\Aiwidia\models\assistant.gguf" -BridgePath "C:\Aiwidia\services\whatsapp-bridge"
```

Skrip memulai adapter AI lokal pada `127.0.0.1:8765` dan bridge pada port `8080`. Log berada di `%LOCALAPPDATA%\Aiwidia\logs`.

Tes lokal:
```powershell
Invoke-RestMethod http://127.0.0.1:8765/health
Invoke-RestMethod http://127.0.0.1:8080/health
```

## Jaringan dan keamanan

- Hanya publikasikan port bridge 8080 melalui HTTPS tunnel/reverse proxy.
- Jangan pernah publikasikan port adapter 8765.
- Jangan membuat port forwarding router untuk 8765.
- Jangan simpan token, App Secret, atau Access Token di GitHub, source code, APK, atau dokumen publik.
- Untuk pemakaian nyata, daftarkan webhook resmi Meta dan gunakan nomor yang memang memenuhi syarat Cloud API/Coexistence. Jangan menghapus atau memindahkan nomor WhatsApp Business sebelum kelayakan Coexistence dipastikan di Meta.

## Status fitur saat ini

- Auto-reply hanya diizinkan untuk salam sederhana.
- Harga, stok, diskon, negosiasi, keluhan, pesanan, dan pertanyaan lain belum otomatis dijawab; semua ditahan untuk admin.
- Adapter sudah memiliki pemeriksaan Rust dan inferensi GGUF lokal, tetapi harus diuji di PC Windows pengguna.
- Bridge saat ini masih memakai deduplikasi dalam memori; pesan antrean permanen, retry, dan monitoring produksi belum selesai.
- CI berhasil tidak sama dengan pengujian pada PC pengguna atau pengujian end-to-end dengan Meta.
