package com.roondapps.aiagent

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.roondapps.aiagent.data.BusinessKnowledgeEntity

@Composable
internal fun BusinessKnowledgePanel(
    documents: List<BusinessKnowledgeEntity>,
    onSave: suspend (BusinessKnowledgeEntity) -> Unit,
    onDelete: suspend (Long) -> Unit
) {
    val scope = rememberCoroutineScope()
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("SOP") }
    var content by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("Catatan ini disimpan lokal dan digunakan sebagai referensi AI.") }

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Basis Pengetahuan Bisnis", fontWeight = FontWeight.Bold)
            Text("Masukkan SOP, spesifikasi produk, ketentuan layanan, FAQ, atau informasi perusahaan. AI hanya mengambil catatan yang relevan.")
            OutlinedTextField(
                value = title, onValueChange = { title = it }, modifier = Modifier.fillMaxWidth(),
                label = { Text("Judul pengetahuan") }, singleLine = true
            )
            OutlinedTextField(
                value = category, onValueChange = { category = it }, modifier = Modifier.fillMaxWidth(),
                label = { Text("Kategori (contoh: SOP, Produk, Layanan)") }, singleLine = true
            )
            OutlinedTextField(
                value = content, onValueChange = { content = it }, modifier = Modifier.fillMaxWidth(),
                label = { Text("Isi pengetahuan") }, minLines = 4
            )
            Button(
                onClick = {
                    scope.launch {
                        runCatching {
                            onSave(BusinessKnowledgeEntity(title = title.trim(), category = category.trim(), content = content.trim()))
                        }.onSuccess {
                            title = ""
                            content = ""
                            status = "Pengetahuan berhasil disimpan."
                        }.onFailure {
                            status = "Gagal menyimpan: " + (it.message ?: "kesalahan")
                        }
                    }
                },
                enabled = title.isNotBlank() && category.isNotBlank() && content.isNotBlank()
            ) { Text("Simpan pengetahuan") }
            Text(status)
            Text("Catatan aktif: ${documents.size}", fontWeight = FontWeight.SemiBold)
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(documents, key = { it.id }) { item ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(item.title, fontWeight = FontWeight.Bold)
                            Text(item.category)
                            Text(item.content, maxLines = 4)
                            Row {
                                OutlinedButton(onClick = {
                                    scope.launch {
                                        runCatching { onDelete(item.id) }
                                            .onSuccess { status = "Catatan dihapus." }
                                            .onFailure { status = "Gagal menghapus catatan." }
                                    }
                                }) { Text("Hapus") }
                            }
                        }
                    }
                }
            }
        }
    }
}
