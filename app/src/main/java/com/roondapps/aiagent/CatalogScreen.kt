package com.roondapps.aiagent

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.roondapps.aiagent.data.AgentDatabase
import com.roondapps.aiagent.data.ProductEntity
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

@Composable
internal fun CatalogScreen() {
    val context = LocalContext.current
    val dao = remember { AgentDatabase.getInstance(context).agentDao() }
    val products by dao.observeProducts().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var search by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("Harga hanya disimpan jika dimasukkan manual oleh pemilik.") }
    var editingId by remember { mutableStateOf<Long?>(null) }
    var pendingDelete by remember { mutableStateOf<ProductEntity?>(null) }
    val visibleProducts = products.filter { product ->
        product.productName.contains(search, ignoreCase = true) ||
            product.description.contains(search, ignoreCase = true)
    }

    Column(
        Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Katalog & Harga Manual", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text("Harga wajib berasal dari pemilik. AI belum diizinkan menjawab harga otomatis.")
        OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("Nama produk / jenis pekerjaan") }, singleLine = true)
        OutlinedTextField(description, { description = it }, Modifier.fillMaxWidth(), label = { Text("Keterangan (opsional)") }, minLines = 2)
        OutlinedTextField(
            price,
            { value -> price = value.filter { it.isDigit() } },
            Modifier.fillMaxWidth(),
            label = { Text("Harga manual dalam rupiah (opsional)") },
            singleLine = true
        )
        Button(
            onClick = {
                val parsedPrice = if (price.isBlank()) null else price.toLongOrNull()
                scope.launch {
                    if (dao.countProductNameConflicts(name.trim(), editingId ?: 0L) > 0) {
                        message = "Nama produk sudah ada. Gunakan nama yang berbeda agar harga tidak tertukar."
                        return@launch
                    }
                    runCatching {
                        dao.saveProduct(
                            ProductEntity(
                                id = editingId ?: 0,
                                productName = name.trim(),
                                description = description.trim(),
                                manualPrice = parsedPrice
                            )
                        )
                    }.onSuccess {
                        name = ""
                        description = ""
                        price = ""
                        editingId = null
                        message = "Produk berhasil disimpan."
                    }.onFailure {
                        message = "Gagal menyimpan produk: ${it.message ?: "kesalahan database"}"
                    }
                }
            },
            enabled = name.isNotBlank() && (price.isBlank() || ((price.toLongOrNull() ?: 0L) > 0L))
        ) { Text(if (editingId == null) "Simpan produk" else "Perbarui produk") }
        if (editingId != null) {
            TextButton(onClick = {
                editingId = null
                name = ""
                description = ""
                price = ""
                message = "Edit dibatalkan."
            }) { Text("Batal edit") }
        }
        Text(message, style = MaterialTheme.typography.bodySmall)
        OutlinedTextField(search, { search = it }, Modifier.fillMaxWidth(), label = { Text("Cari produk atau keterangan") }, singleLine = true)
        Text("Produk tersimpan: ${products.size}", fontWeight = FontWeight.Bold)
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(visibleProducts, key = { it.id }) { product ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(product.productName, fontWeight = FontWeight.Bold)
                        if (product.description.isNotBlank()) Text(product.description)
                        Text(
                            product.manualPrice?.let {
                                "Harga manual: " + NumberFormat.getCurrencyInstance(Locale("id", "ID")).format(it)
                            } ?: "Harga belum diisi — AI tidak boleh memperkirakan harga.",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = {
                                editingId = product.id
                                name = product.productName
                                description = product.description
                                price = product.manualPrice?.toString() ?: ""
                                message = "Mengubah produk ${product.productName}."
                            }) { Text("Edit") }
                            OutlinedButton(onClick = { pendingDelete = product }) { Text("Hapus") }
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { product ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Hapus produk?") },
            text = { Text("Data ${product.productName} akan dihapus dari katalog lokal.") },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        runCatching { dao.deleteProduct(product.id) }
                            .onSuccess { message = "Produk dihapus." }
                            .onFailure { message = "Gagal menghapus produk: ${it.message ?: "kesalahan database"}" }
                    }
                    if (editingId == product.id) {
                        editingId = null
                        name = ""
                        description = ""
                        price = ""
                    }
                    pendingDelete = null
                }) { Text("Hapus") }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Batal") } }
        )
    }
}
