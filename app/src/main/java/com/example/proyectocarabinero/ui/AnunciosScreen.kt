package com.example.proyectocarabinero.ui

import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.proyectocarabinero.data.remote.Anuncio
import com.example.proyectocarabinero.viewmodel.AnunciosViewModel

@Composable
fun AnunciosScreen(vm: AnunciosViewModel = viewModel()) {
    var editando by remember { mutableStateOf<Anuncio?>(null) }
    var mostrarForm by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> if (granted) vm.cargar() }

    LaunchedEffect(Unit) {
        val permiso = "android.permission.ACCESS_LOCAL_NETWORK"
        if (ContextCompat.checkSelfPermission(context, permiso) != PackageManager.PERMISSION_GRANTED) {
            launcher.launch(permiso)
        }
    }
    Scaffold(floatingActionButton = {
        FloatingActionButton(onClick = { editando = null; mostrarForm = true }) {
            Icon(Icons.Default.Add, "Nuevo anuncio")
        }
    }) { pad ->
        Box(Modifier.padding(pad).fillMaxSize()) {
            when {
                vm.cargando -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                vm.error != null -> Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(vm.error!!); Button(onClick = { vm.cargar() }) { Text("Reintentar") }
                }
                vm.anuncios.isEmpty() -> Text("No hay anuncios", Modifier.align(Alignment.Center))
                else -> LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(vm.anuncios, key = { it.id ?: 0L }) { a ->
                        Card(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(16.dp)) {
                                Text(a.titulo, style = MaterialTheme.typography.titleMedium)
                                Text(a.contenido)
                                Row {
                                    TextButton({ editando = a; mostrarForm = true }) { Text("Editar") }
                                    TextButton({ vm.eliminar(a.id!!) }) { Text("Eliminar") }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    if (mostrarForm) AnuncioDialog(editando, { mostrarForm = false }) { vm.guardar(it); mostrarForm = false }
}

@Composable
fun AnuncioDialog(anuncio: Anuncio?, onCancel: () -> Unit, onSave: (Anuncio) -> Unit) {
    var titulo by remember { mutableStateOf(anuncio?.titulo ?: "") }
    var contenido by remember { mutableStateOf(anuncio?.contenido ?: "") }
    var enviado by remember { mutableStateOf(false) }
    val tErr = if (titulo.trim().length < 3) "Mínimo 3 caracteres" else null
    val cErr = if (contenido.isBlank()) "Escribe el contenido" else null

    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(if (anuncio == null) "Nuevo anuncio" else "Editar anuncio") },
        text = {
            Column {
                OutlinedTextField(titulo, { titulo = it }, label = { Text("Título") },
                    isError = enviado && tErr != null, supportingText = { Text(if (enviado) tErr ?: "" else "") })
                OutlinedTextField(contenido, { contenido = it }, label = { Text("Contenido") },
                    isError = enviado && cErr != null, supportingText = { Text(if (enviado) cErr ?: "" else "") })
            }
        },
        confirmButton = {
            TextButton(onClick = {
                enviado = true
                if (tErr == null && cErr == null) onSave(Anuncio(anuncio?.id, titulo.trim(), contenido.trim()))
            }) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onCancel) { Text("Cancelar") } }
    )
}