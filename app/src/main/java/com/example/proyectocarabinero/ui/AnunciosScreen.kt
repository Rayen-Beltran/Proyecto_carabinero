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
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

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

data class MateriaItem(
    val id: Int,
    val titulo: String,
    val descripcion: String
)

data class PreguntaItem(
    val enunciado: String,
    val opciones: List<String>,
    val correctaIndex: Int,
    val puntos: Int
)

data class CuestionarioItem(
    val id: Long,
    val titulo: String,
    val preguntas: List<PreguntaItem>,
    val ultimoPuntaje: Int? = null,
    val puntajeMaximo: Int = preguntas.sumOf { it.puntos }
)

data class AnuncioMateriaItem(
    val id: Long,
    val titulo: String,
    val detalle: String
)

val listaMaterias = listOf(
    MateriaItem(1, "Materia 1", "Derecho Policial y Normativa General"),
    MateriaItem(2, "Materia 2", "Procedimientos Operativos Policiales"),
    MateriaItem(3, "Materia 3", "Criminalística y Manejo de Evidencia"),
    MateriaItem(4, "Materia 4", "Derechos Humanos Aplicados a la Función Policial"),
    MateriaItem(5, "Materia 5", "Primeros Auxilios y Gestión de Emergencias")
)

fun calcularPuntajeCuestionario(
    preguntas: List<PreguntaItem>,
    respuestas: Map<Int, Int>
): Int {
    var total = 0
    preguntas.forEachIndexed { idx, preg ->
        if (respuestas[idx] == preg.correctaIndex) {
            total += preg.puntos
        }
    }
    return total
}

fun guardarAnunciosMateria(carpeta: File, lista: List<AnuncioMateriaItem>) {
    val arr = JSONArray()
    lista.forEach {
        arr.put(JSONObject().apply {
            put("id", it.id)
            put("titulo", it.titulo)
            put("detalle", it.detalle)
        })
    }
    File(carpeta, "anuncios_materia.json").writeText(arr.toString())
}

fun cargarAnunciosMateria(carpeta: File): List<AnuncioMateriaItem> {
    val f = File(carpeta, "anuncios_materia.json")
    if (!f.exists()) return emptyList()
    return try {
        val arr = JSONArray(f.readText())
        (0 until arr.length()).map { i ->
            val obj = arr.getJSONObject(i)
            AnuncioMateriaItem(
                id = obj.getLong("id"),
                titulo = obj.getString("titulo"),
                detalle = obj.getString("detalle")
            )
        }
    } catch (_: Exception) {
        emptyList()
    }
}

fun guardarCuestionariosMateria(carpeta: File, lista: List<CuestionarioItem>) {
    val arr = JSONArray()
    lista.forEach { q ->
        val pregArr = JSONArray()
        q.preguntas.forEach { p ->
            pregArr.put(JSONObject().apply {
                put("enunciado", p.enunciado)
                put("opciones", JSONArray(p.opciones))
                put("correctaIndex", p.correctaIndex)
                put("puntos", p.puntos)
            })
        }
        arr.put(JSONObject().apply {
            put("id", q.id)
            put("titulo", q.titulo)
            put("preguntas", pregArr)
            if (q.ultimoPuntaje != null) put("ultimoPuntaje", q.ultimoPuntaje)
        })
    }
    File(carpeta, "cuestionarios_materia.json").writeText(arr.toString())
}

fun cargarCuestionariosMateria(carpeta: File): List<CuestionarioItem> {
    val f = File(carpeta, "cuestionarios_materia.json")
    if (!f.exists()) return emptyList()
    return try {
        val arr = JSONArray(f.readText())
        (0 until arr.length()).map { i ->
            val obj = arr.getJSONObject(i)
            val pregArr = obj.getJSONArray("preguntas")
            val preguntas = (0 until pregArr.length()).map { j ->
                val pObj = pregArr.getJSONObject(j)
                val opsArr = pObj.getJSONArray("opciones")
                val ops = (0 until opsArr.length()).map { k -> opsArr.getString(k) }
                PreguntaItem(
                    enunciado = pObj.getString("enunciado"),
                    opciones = ops,
                    correctaIndex = pObj.getInt("correctaIndex"),
                    puntos = pObj.getInt("puntos")
                )
            }
            CuestionarioItem(
                id = obj.getLong("id"),
                titulo = obj.getString("titulo"),
                preguntas = preguntas,
                ultimoPuntaje = if (obj.has("ultimoPuntaje")) obj.getInt("ultimoPuntaje") else null
            )
        }
    } catch (_: Exception) {
        emptyList()
    }
}