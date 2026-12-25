package com.roondapps.aiagent

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { AgentApp() }
    }
}

private data class DashboardItem(
    val title: String,
    val description: String,
    val icon: ImageVector
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AgentApp() {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Beranda", "Chat", "Pelanggan", "Bisnis", "Pengaturan")

    MaterialTheme {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text("RONDAPPS", fontWeight = FontWeight.Bold)
                            Text("AI Agent Konveksi", fontSize = 12.sp)
                        }
                    }
                )
            },
            bottomBar = {
                NavigationBar {
                    val icons = listOf(
                        Icons.Default.Business,
                        Icons.Default.Chat,
                        Icons.Default.Business,
                        Icons.Default.Inventory2,
                        Icons.Default.Settings
                    )
                    tabs.forEachIndexed { index, label ->
                        NavigationBarItem(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            icon = { Icon(icons[index], contentDescription = label) },
                            label = { Text(label) }
                        )
                    }
                }
            }
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(padding)) {
                when (selectedTab) {
                    0 -> DashboardScreen()
                    1 -> LocalModelScreen()
                    2 -> CustomersScreen()
                    3 -> CatalogScreen()
                    else -> PlaceholderScreen("Pengaturan", "Pengaturan AI lokal, koneksi, dan perangkat akan dibangun bertahap.")
                }
            }
        }
    }
}

@Composable
private fun AgentTestScreen() {
    var message by remember { androidx.compose.runtime.mutableStateOf("") }
    var result by remember { androidx.compose.runtime.mutableStateOf("Masukkan pesan contoh untuk menguji aturan keamanan Rust Agent Core.") }
    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Uji Agent Core", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text("Pesan diproses oleh Rust secara lokal. Modul ini menguji klasifikasi dan aturan eskalasi, bukan menghasilkan jawaban AI.")
        OutlinedTextField(value = message, onValueChange = { message = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Pesan pelanggan") }, placeholder = { Text("Contoh: Halo, selamat pagi") }, minLines = 2)
        Button(onClick = {
            result = if (message.isBlank()) "Masukkan pesan terlebih dahulu." else runCatching { AgentCoreNative.evaluateJson(message, false) }.getOrElse { "Rust Agent Core belum dapat dimuat: " + it.message }
        }, enabled = message.isNotBlank()) { Text("Analisis pesan") }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Hasil keputusan", fontWeight = FontWeight.Bold)
                Text(result)
            }
        }
        Text("Catatan: harga belum dapat dijawab otomatis karena daftar harga manual belum dihubungkan. Negosiasi, keluhan, dan pesanan tetap memerlukan persetujuan pemilik.")
    }
}
@Composable
private fun DashboardScreen(modifier: Modifier = Modifier) {
    val items = listOf(
        DashboardItem("Percakapan", "Belum ada pesan terhubung", Icons.Default.Chat),
        DashboardItem("Pelanggan", "Data pelanggan belum tersedia", Icons.Default.Business),
        DashboardItem("Produk", "Katalog konveksi custom", Icons.Default.Inventory2),
        DashboardItem("Pengaturan", "Konfigurasi agen", Icons.Default.Settings)
    )

    Column(
        modifier = modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Dashboard", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text("Asisten admin digital untuk bisnis konveksi perusahaan.")
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Status sistem", fontWeight = FontWeight.Bold)
                Text("Aplikasi dasar aktif")
                Text("AI lokal: belum dipasang")
                Text("WhatsApp: belum dihubungkan")
            }
        }
        Text("Menu utama", fontWeight = FontWeight.SemiBold)
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(items) { item ->
                Card {
                    Column(
                        Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(item.icon, contentDescription = null)
                        Text(item.title, fontWeight = FontWeight.Bold)
                        Text(item.description, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        DeviceInfo()
    }
}

@Composable
private fun DeviceInfo() {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Informasi perangkat", fontWeight = FontWeight.Bold)
            Text("Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
            Text("Perangkat: ${Build.MANUFACTURER} ${Build.MODEL}")
            Text("ABI: ${Build.SUPPORTED_ABIS.firstOrNull() ?: "Tidak diketahui"}")
        }
    }
}

@Composable
private fun PlaceholderScreen(title: String, description: String) {
    Surface(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text(description)
        }
    }
}
