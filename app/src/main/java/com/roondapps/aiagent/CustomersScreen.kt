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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import com.roondapps.aiagent.data.AgentDatabase
import com.roondapps.aiagent.data.CustomerEntity
import kotlinx.coroutines.launch

@Composable
internal fun CustomersScreen() {
    val context = LocalContext.current
    val dao = remember { AgentDatabase.getInstance(context).agentDao() }
    val customers by dao.observeCustomers().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var company by remember { mutableStateOf("") }
    var contact by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("Data pelanggan tersimpan hanya di perangkat ini.") }
    var pendingDelete by remember { mutableStateOf<CustomerEntity?>(null) }
    var editingId by remember { mutableStateOf<Long?>(null) }
    var search by remember { mutableStateOf("") }
    val visibleCustomers = customers.filter { customer ->
        listOf(customer.companyName, customer.contactName, customer.phoneNumber).any { it.contains(search, ignoreCase = true) }
    }

    Column(
        Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Data Pelanggan", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text("Catat pelanggan konveksi secara manual. Belum ada sinkronisasi antarperangkat.")
        OutlinedTextField(search, { search = it }, Modifier.fillMaxWidth(), label = { Text("Cari nama, kontak, atau nomor") }, singleLine = true)
        OutlinedTextField(company, { company = it }, Modifier.fillMaxWidth(), label = { Text("Nama perusahaan / pelanggan") }, singleLine = true)
        OutlinedTextField(contact, { contact = it }, Modifier.fillMaxWidth(), label = { Text("Nama kontak (opsional)") }, singleLine = true)
        OutlinedTextField(phone, { phone = it.filter { ch -> ch.isDigit() || ch == '+' || ch == '-' || ch == ' ' } }, Modifier.fillMaxWidth(), label = { Text("Nomor telepon / WhatsApp") }, singleLine = true)
        OutlinedTextField(notes, { notes = it }, Modifier.fillMaxWidth(), label = { Text("Catatan (opsional)") }, minLines = 2)
        Button(
            onClick = {
                scope.launch {
                    dao.saveCustomer(
                        CustomerEntity(
                            id = editingId ?: 0,
                            companyName = company.trim(),
                            contactName = contact.trim(),
                            phoneNumber = phone.trim(),
                            notes = notes.trim()
                        )
                    )
                    company = ""
                    editingId = null
                    contact = ""
                    phone = ""
                    notes = ""
                    message = "Pelanggan berhasil disimpan."
                }
            },
            enabled = company.isNotBlank() && phone.isNotBlank()
        ) { Text(if (editingId == null) "Simpan pelanggan" else "Perbarui pelanggan") }
        Text(message, style = MaterialTheme.typography.bodySmall)
        Text("Pelanggan tersimpan: ${customers.size}", fontWeight = FontWeight.Bold)
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(visibleCustomers, key = { it.id }) { customer ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(customer.companyName, fontWeight = FontWeight.Bold)
                        if (customer.contactName.isNotBlank()) Text("Kontak: ${customer.contactName}")
                        Text("Telepon: ${customer.phoneNumber}")
                        if (customer.notes.isNotBlank()) Text(customer.notes, style = MaterialTheme.typography.bodySmall)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = {
                                editingId = customer.id
                                company = customer.companyName
                                contact = customer.contactName
                                phone = customer.phoneNumber
                                notes = customer.notes
                                message = "Mengubah data ${customer.companyName}."
                            }) { Text("Edit") }
                            OutlinedButton(onClick = { pendingDelete = customer }) { Text("Hapus") }
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { customer ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Hapus data pelanggan?") },
            text = { Text("Data ${customer.companyName} akan dihapus dari perangkat ini.") },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch { dao.deleteCustomer(customer.id) }
                    pendingDelete = null
                    message = "Data pelanggan dihapus."
                }) { Text("Hapus") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Batal") }
            }
        )
    }
}
