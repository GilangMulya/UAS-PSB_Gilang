package com.example.uas_gilang

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.database.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppMahasiswa()
                }
            }
        }
    }
}

@Composable
fun AppMahasiswa() {
    val context = LocalContext.current

    // --- PERBAIKAN DI SINI ---
    // URL Database kamu yang benar saya taruh di variabel ini:
    val databaseUrl = "https://uas-gilang-2aaa4-default-rtdb.asia-southeast1.firebasedatabase.app"

    val database = try {
        // getInstance() pakai URL lengkap
        // getReference() pakai nama folder saja ("DataMahasiswa")
        FirebaseDatabase.getInstance(databaseUrl).getReference("DataMahasiswa")
    } catch (e: Exception) {
        FirebaseDatabase.getInstance().getReference("DataMahasiswa")
    }

    // State
    var nim by remember { mutableStateOf("") }
    var nama by remember { mutableStateOf("") }
    val listMahasiswa = remember { mutableStateListOf<Mahasiswa>() }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // Ambil Data Realtime
    LaunchedEffect(Unit) {
        try {
            database.addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    listMahasiswa.clear()
                    for (child in snapshot.children) {
                        val mhs = child.getValue(Mahasiswa::class.java)
                        if (mhs != null) listMahasiswa.add(mhs)
                    }
                    errorMessage = null
                }
                override fun onCancelled(error: DatabaseError) {
                    errorMessage = "Gagal Load: ${error.message}"
                    Toast.makeText(context, error.message, Toast.LENGTH_LONG).show()
                }
            })
        } catch (e: Exception) {
            errorMessage = "Error Koneksi: ${e.message}"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "Database Mahasiswa",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        if (errorMessage != null) {
            Text(
                text = errorMessage!!,
                color = Color.Red,
                fontSize = 12.sp,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }

        // --- FORM INPUT ---
        Card(
            modifier = Modifier.fillMaxWidth(),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                OutlinedTextField(
                    value = nim,
                    onValueChange = { nim = it },
                    label = { Text("Masukkan NIM") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = nama,
                    onValueChange = { nama = it },
                    label = { Text("Nama Lengkap") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) }
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = {
                        if (nim.isNotEmpty() && nama.isNotEmpty()) {

                            val id = database.push().key ?: return@Button
                            val mhs = Mahasiswa(id, nim, nama)

                            database.child(id).setValue(mhs)
                                .addOnSuccessListener {
                                    Toast.makeText(context, "Data Tersimpan!", Toast.LENGTH_SHORT).show()
                                    nim = ""
                                    nama = ""
                                }
                                .addOnFailureListener { e ->
                                    Toast.makeText(context, "Gagal Simpan: ${e.message}", Toast.LENGTH_LONG).show()
                                    errorMessage = e.message
                                }
                        } else {
                            Toast.makeText(context, "Isi data dulu!", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("SIMPAN DATA")
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        Text("Daftar Mahasiswa (${listMahasiswa.size})", fontWeight = FontWeight.Bold)

        LazyColumn(
            contentPadding = PaddingValues(top = 8.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(listMahasiswa) { mhs ->
                ItemMahasiswa(mhs, onDelete = {
                    mhs.id?.let { id ->
                        database.child(id).removeValue()
                        Toast.makeText(context, "Data dihapus", Toast.LENGTH_SHORT).show()
                    }
                })
            }
        }
    }
}

@Composable
fun ItemMahasiswa(mhs: Mahasiswa, onDelete: () -> Unit) {
    Card(
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = mhs.nama ?: "-", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text(text = "NIM: ${mhs.nim}", fontSize = 14.sp, color = Color.Gray)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "Hapus", tint = Color.Red)
            }
        }
    }
}233