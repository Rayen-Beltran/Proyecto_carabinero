package com.example.proyectocarabinero.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun CrearCuestionarioForm(
    onGuardar: (CuestionarioItem) -> Unit
) {
    var titulo by remember { mutableStateOf("") }
    var preguntasAgregadas by remember { mutableStateOf<List<PreguntaItem>>(emptyList()) }
    var indiceEditando by remember { mutableStateOf<Int?>(null) }

    var enunciado by remember { mutableStateOf("") }
    var op1 by remember { mutableStateOf("") }
    var op2 by remember { mutableStateOf("") }
    var op3 by remember { mutableStateOf("") }
    var correctaIdx by remember { mutableStateOf(0) }
    var puntosTxt by remember { mutableStateOf("10") }

    fun limpiarCamposPregunta() {
        enunciado = ""
        op1 = ""
        op2 = ""
        op3 = ""
        correctaIdx = 0
        indiceEditando = null
    }

    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Nuevo Cuestionario", fontWeight = FontWeight.Bold)
            OutlinedTextField(
                value = titulo,
                onValueChange = { titulo = it },
                label = { Text("Título del cuestionario") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            // LISTA DE PREGUNTAS YA AGREGADAS (PARA EDITAR O ELIMINAR)
            if (preguntasAgregadas.isNotEmpty()) {
                HorizontalDivider()
                Text(
                    text = "Preguntas agregadas (${preguntasAgregadas.size}):",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                preguntasAgregadas.forEachIndexed { idx, preg ->
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (indiceEditando == idx)
                                MaterialTheme.colorScheme.primaryContainer
                            else
                                MaterialTheme.colorScheme.surface
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${idx + 1}. ${preg.enunciado}",
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 13.sp
                                )
                                Text(
                                    text = "Correcta: ${preg.opciones[preg.correctaIndex]} • ${preg.puntos} pts",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(onClick = {
                                indiceEditando = idx
                                enunciado = preg.enunciado
                                op1 = preg.opciones.getOrElse(0) { "" }
                                op2 = preg.opciones.getOrElse(1) { "" }
                                op3 = preg.opciones.getOrElse(2) { "" }
                                correctaIdx = preg.correctaIndex
                                puntosTxt = preg.puntos.toString()
                            }) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Editar pregunta",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(onClick = {
                                if (indiceEditando == idx) limpiarCamposPregunta()
                                preguntasAgregadas = preguntasAgregadas.filterIndexed { i, _ -> i != idx }
                            }) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Eliminar pregunta",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider()
            Text(
                text = if (indiceEditando != null) "Editando pregunta #${indiceEditando!! + 1}:" else "Nueva pregunta:",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (indiceEditando != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )

            OutlinedTextField(
                value = enunciado,
                onValueChange = { enunciado = it },
                label = { Text("Pregunta") },
                modifier = Modifier.fillMaxWidth()
            )

            listOf(
                Triple(0, op1) { v: String -> op1 = v },
                Triple(1, op2) { v: String -> op2 = v },
                Triple(2, op3) { v: String -> op3 = v }
            ).forEach { (idx, valor, setter) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(
                        selected = correctaIdx == idx,
                        onClick = { correctaIdx = idx }
                    )
                    OutlinedTextField(
                        value = valor,
                        onValueChange = setter,
                        label = {
                            Text("Alternativa ${idx + 1} ${if (correctaIdx == idx) "(Correcta)" else ""}")
                        },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = puntosTxt,
                    onValueChange = { puntosTxt = it.filter { c -> c.isDigit() } },
                    label = { Text("Puntos") },
                    modifier = Modifier.width(100.dp),
                    singleLine = true
                )
                OutlinedButton(
                    onClick = {
                        if (enunciado.isNotBlank() && op1.isNotBlank() && op2.isNotBlank() && op3.isNotBlank()) {
                            val nuevaPregunta = PreguntaItem(
                                enunciado = enunciado.trim(),
                                opciones = listOf(op1.trim(), op2.trim(), op3.trim()),
                                correctaIndex = correctaIdx,
                                puntos = puntosTxt.toIntOrNull() ?: 10
                            )
                            val editIdx = indiceEditando
                            preguntasAgregadas = if (editIdx != null) {
                                preguntasAgregadas.mapIndexed { i, item -> if (i == editIdx) nuevaPregunta else item }
                            } else {
                                preguntasAgregadas + nuevaPregunta
                            }
                            limpiarCamposPregunta()
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (indiceEditando != null) "Actualizar pregunta" else "+ Añadir pregunta")
                }
            }

            if (indiceEditando != null) {
                TextButton(
                    onClick = { limpiarCamposPregunta() },
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text("Cancelar edición")
                }
            }

            if (preguntasAgregadas.isNotEmpty() && titulo.isNotBlank() && indiceEditando == null) {
                Button(
                    onClick = {
                        onGuardar(
                            CuestionarioItem(
                                id = System.currentTimeMillis(),
                                titulo = titulo.trim(),
                                preguntas = preguntasAgregadas
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Guardar Cuestionario (${preguntasAgregadas.size} preg.)")
                }
            }
        }
    }
}

@Composable
fun ResolverCuestionarioDialog(
    cuestionario: CuestionarioItem,
    onDismiss: () -> Unit,
    onFinalizar: (Int) -> Unit
) {
    val respuestas = remember { mutableStateMapOf<Int, Int>() }
    var puntajeResultado by remember { mutableStateOf<Int?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(cuestionario.titulo, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (puntajeResultado != null) {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("Evaluación Completada", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Obtuviste $puntajeResultado de ${cuestionario.puntajeMaximo} puntos",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                } else {
                    cuestionario.preguntas.forEachIndexed { pIndex, pregunta ->
                        Column {
                            Text(
                                text = "${pIndex + 1}. ${pregunta.enunciado} (${pregunta.puntos} pts)",
                                fontWeight = FontWeight.SemiBold
                            )
                            pregunta.opciones.forEachIndexed { oIndex, opcion ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { respuestas[pIndex] = oIndex }
                                ) {
                                    RadioButton(
                                        selected = respuestas[pIndex] == oIndex,
                                        onClick = { respuestas[pIndex] = oIndex }
                                    )
                                    Text(opcion)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (puntajeResultado != null) {
                Button(onClick = onDismiss) {
                    Text("Cerrar")
                }
            } else {
                Button(
                    enabled = respuestas.size == cuestionario.preguntas.size,
                    onClick = {
                        val total = calcularPuntajeCuestionario(cuestionario.preguntas, respuestas)
                        puntajeResultado = total
                        onFinalizar(total)
                    }
                ) {
                    Text("Finalizar y Ver Puntaje")
                }
            }
        },
        dismissButton = {
            if (puntajeResultado == null) {
                TextButton(onClick = onDismiss) {
                    Text("Cancelar")
                }
            }
        }
    )
}