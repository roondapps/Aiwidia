package com.roondapps.aiagent.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val navigationItems = listOf("Ringkasan", "Percakapan", "Pelanggan", "Katalog & Harga", "Pesanan", "Pengaturan")

fun main(args: Array<String>) {
    if (args.contains("--whatsapp-server")) {
        WhatsAppAgentServer.run()
        return
    }
    application {
    Window(onCloseRequest = { LocalModelDesktop.shutdown(); exitApplication() }, title = "RONDAPPS AI Agent") {
        DesktopAgentApp()
    }
    }
}

@Composable
private fun DesktopAgentApp() {
    var selectedPage by remember { mutableStateOf("Ringkasan") }
    MaterialTheme(colorScheme = darkColorScheme(
        primary = Color(0xFF8AB4F8),
        secondary = Color(0xFF80CBC4),
        background = Color(0xFF101318),
        surface = Color(0xFF191E26)
    )) {
        Row(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            Column(
                Modifier.width(238.dp).fillMaxHeight().background(Color(0xFF171C23)).padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("RONDAPPS", fontSize = 23.sp, fontWeight = FontWeight.Bold)
                Text("AI AGENT KONVEKSI", fontSize = 11.sp, color = Color.LightGray)
                Spacer(Modifier.height(18.dp))
                navigationItems.forEach { item ->
                    Button(onClick = { selectedPage = item }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (selectedPage == item) "●  $item" else item)
                    }
                }
                Spacer(Modifier.weight(1f))
                Text("Versi desktop 0.1.0", fontSize = 11.sp, color = Color.Gray)
                Text("Windows 10 / 11", fontSize = 11.sp, color = Color.Gray)
            }
            Column(
                Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()).padding(30.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Text(selectedPage, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                Text("Asisten administrasi digital untuk bisnis konveksi custom dan pelanggan perusahaan.")
                if (selectedPage == "Ringkasan") {
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        StatusCard("AI lokal", "Runtime tersedia", "Muat model GGUF pada perangkat.")
                        StatusCard("WhatsApp", "Belum terhubung", "Menunggu integrasi resmi WhatsApp Cloud API.")
                        StatusCard("Database", "Fondasi tersedia", "Data lokal desktop akan dikembangkan.")
                    }
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Prinsip operasional", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                            Text("• Harga hanya menggunakan daftar harga yang dimasukkan pemilik.")
                            Text("• AI tidak boleh mengarang harga, diskon, stok, atau tanggal selesai.")
                            Text("• Negosiasi, keluhan, dan hal yang tidak pasti diteruskan kepada pemilik.")
                            Text("• Bahasa komunikasi utama: Bahasa Indonesia.")
                        }
                    }
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Status pengembangan", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                            Text("AI lokal berbasis GGUF tersedia sebagai fondasi inferensi.")
                            Text("Koneksi WhatsApp, database operasional, dan sinkronisasi belum aktif. Jangan gunakan sebagai layanan pelanggan produksi sebelum integrasi dan pengujian selesai.")
                        }
                    }
                } else if (selectedPage == "Percakapan") {
                    AgentCoreTestScreen()
                } else {
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(selectedPage, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                            Text("Modul ini disiapkan dalam kerangka desktop. Fungsi penyimpanan, AI, dan sinkronisasi akan diaktifkan bertahap setelah fondasi lintas platform stabil.")
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text("RONDAPPS AI Agent • Windows Desktop", color = Color.Gray, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun StatusCard(title: String, status: String, detail: String) {
    Card(
        Modifier.width(220.dp).height(150.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, color = MaterialTheme.colorScheme.secondary, fontSize = 13.sp)
            Text(status, fontWeight = FontWeight.Bold, fontSize = 17.sp)
            Text(detail, fontSize = 12.sp, color = Color.LightGray)
        }
    }
}

@Composable
private fun AgentCoreTestScreen() {
    var message by remember { mutableStateOf("") }
    var result by remember { mutableStateOf("Masukkan pesan untuk menguji Rust Agent Core.") }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Uji aturan bisnis lokal", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Text("Mesin Rust mengklasifikasikan pesan dan menentukan apakah perlu ditangani pemilik. Ini bukan AI generatif.")
            OutlinedTextField(value = message, onValueChange = { message = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Pesan pelanggan") }, minLines = 2)
            Button(onClick = { result = if (message.isBlank()) "Masukkan pesan terlebih dahulu." else AgentCoreDesktop.evaluate(message) }, enabled = message.isNotBlank()) {
                Text("Analisis pesan")
            }
            Text("Hasil", fontWeight = FontWeight.Bold)
            Text(result)
        }
    }
    LocalModelDesktopScreen()
}

@Composable
private fun LocalModelDesktopScreen() {
    var modelPath by remember { mutableStateOf("") }
    var prompt by remember { mutableStateOf("") }
    var result by remember { mutableStateOf("Pilih file GGUF untuk menguji inferensi lokal.") }
    var loaded by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var customerMode by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("AI Lokal • llama.cpp", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Text("Model berjalan di komputer. Pilih file GGUF yang sudah tersimpan di perangkat.")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Button(onClick = {
                    val chooser = javax.swing.JFileChooser()
                    chooser.dialogTitle = "Pilih model GGUF"
                    chooser.fileFilter = javax.swing.filechooser.FileNameExtensionFilter("Model GGUF (*.gguf)", "gguf")
                    if (chooser.showOpenDialog(null) == javax.swing.JFileChooser.APPROVE_OPTION) {
                        modelPath = chooser.selectedFile.absolutePath
                        loaded = false
                    }
                }, enabled = !busy) { Text("Pilih file") }
                Text(modelPath.ifBlank { "Belum ada file dipilih" }, fontSize = 11.sp)
            }
            Button(onClick = {
                scope.launch {
                    busy = true
                    result = withContext(kotlinx.coroutines.Dispatchers.IO) { LocalModelDesktop.initialize(modelPath) }
                    loaded = result == "Model GGUF berhasil dimuat."
                    busy = false
                }
            }, enabled = modelPath.isNotBlank() && !busy) { Text("Muat model") }

            Text("Mode penggunaan", fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { customerMode = false }, enabled = customerMode && !busy) { Text("Asisten internal") }
                Button(onClick = { customerMode = true }, enabled = !customerMode && !busy) { Text("Pesan pelanggan") }
            }
            Text(if (customerMode) "Mode pelanggan: Rust memeriksa pesan sebelum inferensi. Jika perlu persetujuan pemilik, model tidak dijalankan."
                else "Mode internal: hasil AI hanya draf internal, bukan pesan yang dikirim ke pelanggan.")

            OutlinedTextField(value = prompt, onValueChange = { prompt = it }, modifier = Modifier.fillMaxWidth(),
                label = { Text(if (customerMode) "Pesan dari pelanggan" else "Instruksi internal") }, minLines = 2)
            Button(onClick = {
                scope.launch {
                    busy = true
                    result = withContext(kotlinx.coroutines.Dispatchers.IO) {
                        runCatching {
                            if (customerMode) {
                                val decision = AgentCoreDesktop.evaluate(prompt)
                                if (!decision.contains("\"handling\":\"auto_reply_allowed\"")) {
                                    "DITAHAN — tidak dibuat draf balasan otomatis.\nHasil pemeriksaan Rust: $decision\n\nTeruskan pesan kepada pemilik."
                                } else {
                                    "DRAF (belum dikirim)\n" + LocalModelDesktop.generate(if (customerMode) "Anda adalah asisten layanan pelanggan RONDAPPS. Balas singkat, sopan, dan selalu dalam Bahasa Indonesia. Jangan mengarang harga, diskon, stok, jumlah, atau tanggal. Buat hanya draf untuk ditinjau pemilik. Pesan pelanggan: $prompt" else "Anda adalah asisten internal RONDAPPS. Jawab selalu dalam Bahasa Indonesia, jelas dan praktis. Jangan mengarang fakta bisnis, harga, stok, atau tenggat. Tandai hal yang belum diketahui. Permintaan: $prompt")
                                }
                            } else {
                                "DRAF INTERNAL\n" + LocalModelDesktop.generate("Anda adalah asisten internal RONDAPPS untuk bisnis konveksi custom. Jawab selalu dalam Bahasa Indonesia yang jelas, sopan, dan praktis. Jangan mengarang harga, diskon, stok, jumlah, status pesanan, atau tanggal. Jika data tidak tersedia, katakan bahwa data belum tersedia dan minta verifikasi pemilik. Berikan langkah kerja yang terstruktur bila diminta. Semua keluaran adalah draf internal, bukan keputusan atau persetujuan bisnis.\n\nPermintaan: $prompt")
                            }
                        }.getOrElse { "Proses gagal dengan aman: " + (it.message ?: "kesalahan tidak diketahui") }
                    }
                    busy = false
                }
            }, enabled = loaded && prompt.isNotBlank() && !busy) {
                Text(if (busy) "Memproses..." else if (customerMode) "Periksa & buat draf balasan" else "Jalankan AI lokal")
            }
            Text(result)
            Text("Katalog harga manual belum terhubung; pertanyaan harga selalu ditahan. AI tidak menetapkan diskon, stok, tanggal pengiriman, negosiasi, keluhan, atau persetujuan pesanan.", fontSize = 12.sp)
        }
    }
}
