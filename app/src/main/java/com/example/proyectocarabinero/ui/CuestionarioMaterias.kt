package com.example.proyectocarabinero.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp

// ==========================
// VALIDACIONES
// ==========================

fun validarTituloCuestionario(titulo: String): String? {

    return when {

        titulo.trim().length < 3 ->
            "El título debe tener al menos 3 caracteres"

        titulo.trim().length > 100 ->
            "El título no puede superar 100 caracteres"

        else -> null
    }
}

fun validarPreguntaCuestionario(
    enunciado: String,
    opciones: List<String>,
    puntos: Int?,
    correctaIndex: Int
): String? {

    return when {

        enunciado.isBlank() ->
            "Ingresa el enunciado de la pregunta"

        enunciado.trim().length > 500 ->
            "La pregunta no puede superar 500 caracteres"

        opciones.size != 3 ->
            "Debes ingresar tres alternativas"

        opciones.any { it.isBlank() } ->
            "Completa todas las alternativas"

        opciones.any { it.trim().length > 300 } ->
            "Las alternativas no pueden superar 300 caracteres"

        opciones.map { it.trim().lowercase() }.distinct().size != 3 ->
            "Las alternativas deben ser diferentes"

        correctaIndex !in opciones.indices ->
            "Selecciona una respuesta correcta"

        puntos == null || puntos !in 1..100 ->
            "El puntaje debe estar entre 1 y 100"

        else -> null
    }
}

// ==========================
// FORMULARIO CREAR Y EDITAR
// ==========================

@Composable
fun CrearCuestionarioForm(
    cuestionarioInicial: CuestionarioItem? = null,
    habilitado: Boolean = true,
    onGuardar: (CuestionarioItem) -> Unit
) {

    var titulo by remember(cuestionarioInicial) {

        mutableStateOf(
            cuestionarioInicial?.titulo ?: ""
        )
    }

    var preguntasAgregadas by remember(cuestionarioInicial) {

        mutableStateOf(
            cuestionarioInicial?.preguntas ?: emptyList()
        )
    }

    var indiceEditando by remember(cuestionarioInicial) {
        mutableStateOf<Int?>(null)
    }

    var enunciado by remember(cuestionarioInicial) {
        mutableStateOf("")
    }

    var op1 by remember(cuestionarioInicial) {
        mutableStateOf("")
    }

    var op2 by remember(cuestionarioInicial) {
        mutableStateOf("")
    }

    var op3 by remember(cuestionarioInicial) {
        mutableStateOf("")
    }

    var correctaIdx by remember(cuestionarioInicial) {
        mutableStateOf(0)
    }

    var puntosTxt by remember(cuestionarioInicial) {
        mutableStateOf("10")
    }

    var errorPregunta by remember(cuestionarioInicial) {
        mutableStateOf<String?>(null)
    }

    var errorFormulario by remember(cuestionarioInicial) {
        mutableStateOf<String?>(null)
    }

    val esEdicion = cuestionarioInicial != null

    val puntajeTotal = preguntasAgregadas.sumOf {
        it.puntos
    }

    fun limpiarCamposPregunta() {

        enunciado = ""
        op1 = ""
        op2 = ""
        op3 = ""
        correctaIdx = 0
        puntosTxt = "10"
        indiceEditando = null
        errorPregunta = null
    }

    Card(

        modifier = Modifier.fillMaxWidth(),

        colors = CardDefaults.cardColors(

            containerColor =
                MaterialTheme.colorScheme.primaryContainer.copy(
                    alpha = 0.3f
                )
        )

    ) {

        Column(

            modifier = Modifier.padding(12.dp),

            verticalArrangement = Arrangement.spacedBy(10.dp)

        ) {

            Text(

                text = if (esEdicion)
                    "Editar cuestionario"
                else
                    "Nuevo cuestionario",

                style = MaterialTheme.typography.titleMedium,

                fontWeight = FontWeight.Bold
            )

            OutlinedTextField(

                value = titulo,

                onValueChange = {
                    titulo = it
                    errorFormulario = null
                },

                label = {
                    Text("Título del cuestionario")
                },

                leadingIcon = {
                    Icon(Icons.Default.Title, null)
                },

                enabled = habilitado,

                isError = titulo.isNotEmpty() &&
                        validarTituloCuestionario(titulo) != null,

                supportingText = {

                    Text(
                        validarTituloCuestionario(titulo)
                            ?.takeIf { titulo.isNotEmpty() }
                            ?: "${titulo.length}/100"
                    )
                },

                modifier = Modifier.fillMaxWidth(),

                singleLine = true
            )

            // ==========================
            // PREGUNTAS AGREGADAS
            // ==========================

            if (preguntasAgregadas.isNotEmpty()) {

                HorizontalDivider()

                Text(

                    "Preguntas: ${preguntasAgregadas.size}/50",

                    fontWeight = FontWeight.SemiBold
                )

                Text(

                    "Puntaje máximo: $puntajeTotal puntos",

                    color = MaterialTheme.colorScheme.primary
                )

                preguntasAgregadas.forEachIndexed { index, pregunta ->

                    Card(

                        modifier = Modifier.fillMaxWidth(),

                        colors = CardDefaults.cardColors(

                            containerColor =
                                if (indiceEditando == index)
                                    MaterialTheme.colorScheme.primaryContainer
                                else
                                    MaterialTheme.colorScheme.surface
                        )

                    ) {

                        Row(

                            modifier = Modifier.padding(10.dp),

                            verticalAlignment = Alignment.CenterVertically

                        ) {

                            Column(
                                modifier = Modifier.weight(1f)
                            ) {

                                Text(

                                    "${index + 1}. ${pregunta.enunciado}",

                                    fontWeight = FontWeight.Bold
                                )

                                Text(

                                    "Correcta: ${
                                        pregunta.opciones.getOrElse(
                                            pregunta.correctaIndex
                                        ) { "" }
                                    }",

                                    style = MaterialTheme.typography.bodySmall
                                )

                                Text(

                                    "${pregunta.puntos} puntos",

                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            IconButton(

                                enabled = habilitado,

                                onClick = {

                                    indiceEditando = index

                                    enunciado = pregunta.enunciado

                                    op1 = pregunta.opciones.getOrElse(0) { "" }

                                    op2 = pregunta.opciones.getOrElse(1) { "" }

                                    op3 = pregunta.opciones.getOrElse(2) { "" }

                                    correctaIdx = pregunta.correctaIndex

                                    puntosTxt = pregunta.puntos.toString()

                                    errorPregunta = null
                                }

                            ) {

                                Icon(
                                    Icons.Default.Edit,
                                    contentDescription = "Editar pregunta"
                                )
                            }

                            IconButton(

                                enabled = habilitado,

                                onClick = {

                                    val editando = indiceEditando

                                    if (editando == index) {

                                        limpiarCamposPregunta()

                                    } else if (
                                        editando != null &&
                                        index < editando
                                    ) {

                                        indiceEditando = editando - 1
                                    }

                                    preguntasAgregadas =
                                        preguntasAgregadas.filterIndexed {

                                                i, _ -> i != index
                                        }
                                }

                            ) {

                                Icon(

                                    Icons.Default.Delete,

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

                text = if (indiceEditando != null)

                    "Editando pregunta ${indiceEditando!! + 1}"

                else

                    "Agregar pregunta",

                fontWeight = FontWeight.Bold
            )

            OutlinedTextField(

                value = enunciado,

                onValueChange = {
                    enunciado = it
                    errorPregunta = null
                },

                label = {
                    Text("Enunciado")
                },

                enabled = habilitado,

                modifier = Modifier.fillMaxWidth()
            )

            val alternativas = listOf(op1, op2, op3)

            alternativas.forEachIndexed { index, opcion ->

                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    RadioButton(

                        selected = correctaIdx == index,

                        onClick = {
                            correctaIdx = index
                        },

                        enabled = habilitado
                    )

                    OutlinedTextField(

                        value = opcion,

                        onValueChange = {

                            when (index) {

                                0 -> op1 = it
                                1 -> op2 = it
                                2 -> op3 = it
                            }

                            errorPregunta = null
                        },

                        label = {

                            Text(

                                "Alternativa ${index + 1}" +

                                        if (correctaIdx == index)
                                            " (Correcta)"
                                        else
                                            ""
                            )
                        },

                        enabled = habilitado,

                        modifier = Modifier.weight(1f),

                        singleLine = true
                    )
                }
            }

            OutlinedTextField(

                value = puntosTxt,

                onValueChange = {

                    puntosTxt = it.filter { c ->
                        c.isDigit()
                    }

                    errorPregunta = null
                },

                label = {
                    Text("Puntaje de la pregunta")
                },

                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number
                ),

                enabled = habilitado,

                modifier = Modifier.fillMaxWidth(),

                singleLine = true
            )

            errorPregunta?.let {

                Text(

                    text = it,

                    color = MaterialTheme.colorScheme.error
                )
            }

            OutlinedButton(

                enabled = habilitado,

                modifier = Modifier.fillMaxWidth(),

                onClick = {

                    val puntos = puntosTxt.toIntOrNull()

                    val opciones = listOf(
                        op1.trim(),
                        op2.trim(),
                        op3.trim()
                    )

                    errorPregunta = validarPreguntaCuestionario(
                        enunciado,
                        opciones,
                        puntos,
                        correctaIdx
                    )

                    val indice = indiceEditando

                    if (
                        indice == null &&
                        preguntasAgregadas.size >= 50
                    ) {

                        errorPregunta = "Máximo 50 preguntas"
                    }

                    if (errorPregunta == null && puntos != null) {

                        val pregunta = PreguntaItem(

                            enunciado = enunciado.trim(),

                            opciones = opciones,

                            correctaIndex = correctaIdx,

                            puntos = puntos
                        )

                        preguntasAgregadas = if (indice == null) {

                            preguntasAgregadas + pregunta

                        } else {

                            preguntasAgregadas.mapIndexed {

                                    i, actual ->

                                if (i == indice)
                                    pregunta
                                else
                                    actual
                            }
                        }

                        limpiarCamposPregunta()
                    }
                }

            ) {

                Icon(

                    if (indiceEditando == null)
                        Icons.Default.Add
                    else
                        Icons.Default.Check,

                    contentDescription = null
                )

                Spacer(Modifier.width(8.dp))

                Text(

                    if (indiceEditando == null)
                        "Añadir pregunta"
                    else
                        "Actualizar pregunta"
                )
            }

            if (indiceEditando != null) {

                TextButton(

                    onClick = {
                        limpiarCamposPregunta()
                    },

                    enabled = habilitado

                ) {

                    Text("Cancelar edición de pregunta")
                }
            }

            HorizontalDivider()

            errorFormulario?.let {

                Text(

                    text = it,

                    color = MaterialTheme.colorScheme.error
                )
            }

            // ==========================
            // GUARDAR CUESTIONARIO
            // ==========================

            Button(

                enabled = habilitado,

                modifier = Modifier.fillMaxWidth(),

                onClick = {

                    errorFormulario = when {

                        validarTituloCuestionario(titulo) != null ->

                            validarTituloCuestionario(titulo)

                        preguntasAgregadas.isEmpty() ->

                            "Agrega al menos una pregunta"

                        indiceEditando != null ->

                            "Debes guardar la pregunta que estás editando"

                        enunciado.isNotBlank() ||
                                op1.isNotBlank() ||
                                op2.isNotBlank() ||
                                op3.isNotBlank() ->

                            "Añade la pregunta pendiente antes de guardar"

                        else -> null
                    }

                    if (errorFormulario == null) {

                        onGuardar(

                            CuestionarioItem(

                                id = cuestionarioInicial?.id ?: 0L,

                                titulo = titulo.trim(),

                                preguntas = preguntasAgregadas
                            )
                        )
                    }
                }

            ) {

                Icon(Icons.Default.Save, null)

                Spacer(Modifier.width(8.dp))

                Text(

                    if (!habilitado)

                        "Guardando..."

                    else if (esEdicion)

                        "Guardar cambios"

                    else

                        "Publicar cuestionario"
                )
            }
        }
    }
}