package com.roondapps.aiagent

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
    var message by remember { mutableStateOf("Harga hanya disimpan jika dimasukkan manual oleh pemilik.") }

    Column(
        Modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Katalog & Harga Manual", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text("Masukkan nama produk dan harga yang sudah ditetapkan pemilik. AI tidak boleh menebak harga.")
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Nama produk / jenis pekerjaan") },
            singleLine = true
        )
        OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Keterangan (opsional)") },
            minLines = 2
        )
        OutlinedTextField(
            value = price,
            onValueChange = { value -> price = value.filter { it.isDigit() } },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Harga manual dalam rupiah (opsional)") },
            singleLine = true
        )
        Button(
            onClick = {
                val parsedPrice = price.toLongOrNull()
                scope.launch {
                    dao.saveProduct(
                        ProductEntity(
                            productName = name.trim(),
                            description = description.trim(),
                            manualPrice = parsedPrice
                        )
                    )
                    name = ""
                    description = ""
                    price = ""
                    message = "Produk berhasil disimpan di database lokal."
                }
            },
            enabled = name.isNotBlank() && (price.isBlank() || (price.toLongOrNull() ?: 0L) > 0L)
        ) { Text("Simpan produk") }
        Text(message, style = MaterialTheme.typography.bodySmall)
        Text("Daftar produk tersimpan (${products.size})", fontWeight = FontWeight.Bold)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(products, key = { it.id }) { product ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(product.productName, fontWeight = FontWeight.Bold)
                        if (product.description.isNotBlank()) Text(product.description)
                        Text(
                            product.manualPrice?.let {
                                "Harga manual: " + NumberFormat.getCurrencyInstance(Locale("id", "ID")).format(it)
                            } ?: "Harga belum diisi — AI tidak boleh memperkirakan harga.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
    }
}
