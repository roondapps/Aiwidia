package com.roondapps.aiagent

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
internal fun LocalModelScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var prompt by remember { mutableStateOf("") }
    var output by remember { mutableStateOf("Pilih model GGUF untuk memulai inferensi lokal.") }
    var status by remember { mutableStateOf("Model belum dimuat") }
    var loaded by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            busy = true
            status = "Menyalin model ke penyimpanan privat aplikasi..."
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val folder = File(context.filesDir, "models").apply { mkdirs() }
                    val model = File(folder, "active-model.gguf")
                    val input = requireNotNull(context.contentResolver.openInputStream(uri))
                    input.use { source -> model.outputStream().buffered().use { target -> source.copyTo(target) } }
                    Pair(model.absolutePath, model.length())
                }
            }
            result.onSuccess { (path, size) ->
                val code = withContext(Dispatchers.IO) { AgentCoreNative.initializeLocalModel(path) }
                loaded = code == 0
                status = if (loaded) "Model aktif • " + (size / (1024 * 1024)) + " MB" else "Gagal memuat model (kode " + code + ")"
                output = status
            }.onFailure {
                loaded = false
                status = "Gagal menyiapkan file: " + (it.message ?: "kesalahan tidak diketahui")
            }
            busy = false
        }
    }

    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("AI Lokal (llama.cpp)", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text("Pilih model berformat GGUF dari penyimpanan. File akan disalin ke folder privat aplikasi.")
        Button(onClick = { picker.launch(arrayOf("application/octet-stream", "*/*")) }, enabled = !busy) {
            Text("Pilih file model GGUF")
        }
        Text(status, style = MaterialTheme.typography.bodySmall)
        OutlinedTextField(
            value = prompt,
            onValueChange = { prompt = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Instruksi Bahasa Indonesia") },
            minLines = 3
        )
        Button(
            onClick = {
                scope.launch {
                    busy = true
                    output = withContext(Dispatchers.IO) {
                        runCatching { AgentCoreNative.generateLocal(prompt) }
                            .getOrElse { "Inferensi gagal: " + (it.message ?: "kesalahan tidak diketahui") }
                    }
                    busy = false
                }
            },
            enabled = loaded && prompt.isNotBlank() && !busy
        ) { Text(if (busy) "Memproses..." else "Jalankan AI lokal") }

        Button(
            onClick = {
                output = if (prompt.isBlank()) "Masukkan pesan terlebih dahulu." else
                    runCatching { AgentCoreNative.evaluateJson(prompt, false) }
                        .getOrElse { "Rust Agent Core gagal: " + (it.message ?: "kesalahan") }
            },
            enabled = prompt.isNotBlank() && !busy
        ) { Text("Uji aturan bisnis Rust") }

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Hasil", fontWeight = FontWeight.Bold)
                Text(output)
            }
        }
        Text("Jawaban model adalah draf. Jangan gunakan untuk menetapkan harga, diskon, stok, tanggal pengiriman, atau menyetujui pesanan tanpa data dan persetujuan pemilik.")
    }
}
