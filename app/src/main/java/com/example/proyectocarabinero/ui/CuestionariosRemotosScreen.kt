package com.example.proyectocarabinero.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel

import com.example.proyectocarabinero.data.RolUsuario
import com.example.proyectocarabinero.data.remote.*
import com.example.proyectocarabinero.viewmodel.CuestionariosViewModel
import com.example.proyectocarabinero.viewmodel.MainViewModel

@Composable
fun CuestionariosRemotosScreen(
    materia: MateriaItem,
    sesion: MainViewModel
) {

    val token = sesion.tokenActual() ?: return

    val usuarioId = sesion.user?.id ?: return

    if (sesion.requiereCambioPassword) return

    val vm: CuestionariosViewModel = viewModel(

        key = "cuestionarios_${usuarioId}_${materia.id}"
    )

    // ==========================
    // PERMISOS
    // ==========================

    val puedeCrear =
        sesion.rol == RolUsuario.PROFESOR

    val puedeResponder =
        sesion.rol == RolUsuario.ALUMNO

    val puedeVerResultados =
        sesion.rol == RolUsuario.PROFESOR ||
                sesion.rol == RolUsuario.ADMINISTRADOR

    var creando by remember(usuarioId, materia.id) {
        mutableStateOf(false)
    }

    var confirmarEliminar by remember(usuarioId, materia.id) {
        mutableStateOf<ResumenCuestionario?>(null)
    }

    fun convertirRequest(
        quiz: CuestionarioItem
    ): CrearCuestionarioRequest {

        return CrearCuestionarioRequest(

            materiaId = materia.id,

            titulo = quiz.titulo,

            preguntas = quiz.preguntas.map {

                CrearPreguntaRequest(

                    enunciado = it.enunciado,

                    opciones = it.opciones,

                    correctaIndex = it.correctaIndex,

                    puntos = it.puntos
                )
            }
        )
    }

    // ==========================
    // CARGAR DATOS
    // ==========================

    LaunchedEffect(token, materia.id) {

        vm.cargar(
            token,
            materia.id
        )
    }

    LaunchedEffect(vm.sesionVencida) {

        if (vm.sesionVencida) {
            sesion.logout()
        }
    }

    LaunchedEffect(vm.publicado) {

        if (vm.publicado) {

            creando = false
            vm.limpiarPublicado()
        }
    }

    LaunchedEffect(vm.mensaje) {

        vm.mensaje?.let {

            sesion.showMessage(it)
            vm.limpiarMensaje()
        }
    }

    Column(

        modifier = Modifier.fillMaxWidth(),

        verticalArrangement = Arrangement.spacedBy(10.dp)

    ) {

        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {

            Text(

                text = "Cuestionarios (${vm.cuestionarios.size})",

                style = MaterialTheme.typography.titleMedium,

                fontWeight = FontWeight.Bold,

                modifier = Modifier.weight(1f)
            )

            IconButton(

                onClick = {
                    vm.cargar(token, materia.id)
                },

                enabled = !vm.cargando

            ) {

                Icon(
                    Icons.Default.Refresh,
                    contentDescription = "Actualizar"
                )
            }
        }

        if (vm.cargando) {

            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth()
            )
        }

        // ==========================
        // MOSTRAR ERRORES
        // ==========================

        vm.error?.let { error ->

            Card(

                modifier = Modifier.fillMaxWidth(),

                colors = CardDefaults.cardColors(

                    containerColor =
                        MaterialTheme.colorScheme.errorContainer
                )

            ) {

                Column(
                    Modifier.padding(12.dp)
                ) {

                    Text(

                        error,

                        color = MaterialTheme.colorScheme.onErrorContainer
                    )

                    TextButton(

                        onClick = {
                            vm.limpiarError()
                        }

                    ) {

                        Text("Cerrar aviso")
                    }
                }
            }
        }

        // ==========================
        // CREAR: SOLO PROFESORES
        // ==========================

        if (puedeCrear) {

            OutlinedButton(

                modifier = Modifier.fillMaxWidth(),

                enabled = !vm.cargando && vm.edicion == null,

                onClick = {

                    creando = !creando

                    vm.limpiarError()
                }

            ) {

                Icon(Icons.Default.Add, null)

                Spacer(Modifier.width(8.dp))

                Text(

                    if (creando)
                        "Cancelar creación"
                    else
                        "Crear cuestionario"
                )
            }

            if (creando) {

                CrearCuestionarioForm(

                    habilitado = !vm.cargando,

                    onGuardar = { quiz ->

                        vm.crear(

                            token = token,

                            request = convertirRequest(quiz),

                            autorizado =
                                sesion.rol == RolUsuario.PROFESOR
                        )
                    }
                )
            }
        }

        // ==========================
        // RESULTADOS PERSONALES
        // SOLO ALUMNOS
        // ==========================

        if (puedeResponder) {

            OutlinedButton(

                onClick = {

                    vm.cargarMisResultados(

                        token = token,

                        materiaId = materia.id,

                        autorizado = puedeResponder
                    )
                },

                enabled = !vm.cargando,

                modifier = Modifier.fillMaxWidth()

            ) {

                Icon(Icons.Default.Assignment, null)

                Spacer(Modifier.width(8.dp))

                Text("Mis resultados")
            }
        }

        // ==========================
        // LISTAR CUESTIONARIOS
        // ==========================

        if (
            vm.cuestionarios.isEmpty() &&
            !vm.cargando &&
            vm.error == null
        ) {

            Text("No hay cuestionarios disponibles")
        }

        vm.cuestionarios.forEach { quiz ->

            val esPropietario = puedeCrear &&
                    quiz.profesorId == usuarioId

            Card(

                modifier = Modifier.fillMaxWidth(),

                colors = CardDefaults.cardColors(

                    containerColor =
                        MaterialTheme.colorScheme.surfaceVariant
                )

            ) {

                Column(

                    modifier = Modifier.padding(14.dp),

                    verticalArrangement = Arrangement.spacedBy(10.dp)

                ) {

                    Row(

                        verticalAlignment = Alignment.CenterVertically

                    ) {

                        Icon(

                            Icons.Default.Assignment,

                            contentDescription = null,

                            tint = MaterialTheme.colorScheme.primary
                        )

                        Spacer(Modifier.width(8.dp))

                        Text(

                            quiz.titulo,

                            fontWeight = FontWeight.Bold,

                            style = MaterialTheme.typography.titleMedium
                        )
                    }

                    Text(

                        "${quiz.cantidadPreguntas} preguntas • " +
                                "${quiz.puntajeMaximo} puntos"
                    )

                    if (esPropietario) {

                        Text(

                            "Creado por ti",

                            style = MaterialTheme.typography.bodySmall,

                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    // ==========================
                    // RESPONDER: SOLO ALUMNOS
                    // ==========================

                    if (puedeResponder) {

                        Button(

                            onClick = {

                                vm.abrir(

                                    token,

                                    quiz.id,

                                    puedeResponder
                                )
                            },

                            enabled = !vm.cargando,

                            modifier = Modifier.fillMaxWidth()

                        ) {

                            Text("Responder cuestionario")
                        }
                    }

                    // ==========================
                    // EDITAR Y ELIMINAR
                    // SOLO PROFESOR PROPIETARIO
                    // ==========================

                    if (esPropietario) {

                        Row(

                            modifier = Modifier.fillMaxWidth(),

                            horizontalArrangement =
                                Arrangement.spacedBy(8.dp)

                        ) {

                            OutlinedButton(

                                modifier = Modifier.weight(1f),

                                enabled = !vm.cargando &&
                                        !creando &&
                                        vm.edicion == null,

                                onClick = {

                                    vm.abrirEdicion(

                                        token,

                                        quiz.id,

                                        esPropietario
                                    )
                                }

                            ) {

                                Icon(Icons.Default.Edit, null)

                                Spacer(Modifier.width(4.dp))

                                Text("Editar")
                            }

                            OutlinedButton(

                                modifier = Modifier.weight(1f),

                                enabled = !vm.cargando &&
                                        !creando &&
                                        vm.edicion == null,

                                onClick = {

                                    confirmarEliminar = quiz
                                }

                            ) {

                                Icon(

                                    Icons.Default.Delete,

                                    contentDescription = null,

                                    tint = MaterialTheme.colorScheme.error
                                )

                                Spacer(Modifier.width(4.dp))

                                Text(

                                    "Eliminar",

                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }

                    // ==========================
                    // RESULTADOS DE ALUMNOS
                    // PROFESORES Y ADMINISTRADOR
                    // ==========================

                    if (puedeVerResultados) {

                        OutlinedButton(

                            modifier = Modifier.fillMaxWidth(),

                            enabled = !vm.cargando &&
                                    vm.edicion == null &&
                                    !creando,

                            onClick = {

                                vm.cargarResultadosAlumnos(

                                    token,

                                    quiz.id,

                                    puedeVerResultados
                                )
                            }

                        ) {

                            Icon(Icons.Default.Assessment, null)

                            Spacer(Modifier.width(8.dp))

                            Text("Resultados de alumnos")
                        }
                    }
                }
            }
        }
    }

    // ==========================
    // DIALOGO EDITAR
    // ==========================

    if (puedeCrear) {

        vm.edicion?.let { edicion ->

            val inicial = remember(edicion) {

                CuestionarioItem(

                    id = edicion.id,

                    titulo = edicion.datos.titulo,

                    preguntas = edicion.datos.preguntas.map {

                        PreguntaItem(

                            enunciado = it.enunciado,

                            opciones = it.opciones,

                            correctaIndex = it.correctaIndex,

                            puntos = it.puntos
                        )
                    }
                )
            }

            AlertDialog(

                onDismissRequest = {
                    vm.cerrarEdicion()
                },

                title = {

                    Text("Editar cuestionario")
                },

                text = {

                    Column(

                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 550.dp)
                            .verticalScroll(
                                rememberScrollState()
                            ),

                        verticalArrangement =
                            Arrangement.spacedBy(10.dp)

                    ) {

                        vm.error?.let {

                            Text(

                                it,

                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        CrearCuestionarioForm(

                            cuestionarioInicial = inicial,

                            habilitado = !vm.cargando,

                            onGuardar = { quiz ->

                                val esPropietario =
                                    sesion.rol == RolUsuario.PROFESOR &&
                                            vm.cuestionarios.any {

                                                it.id == edicion.id &&
                                                        it.profesorId == usuarioId
                                            }

                                vm.editar(

                                    token = token,

                                    id = edicion.id,

                                    request = convertirRequest(quiz),

                                    autorizado = esPropietario
                                )
                            }
                        )
                    }
                },

                confirmButton = {

                    TextButton(

                        onClick = {
                            vm.cerrarEdicion()
                        },

                        enabled = !vm.cargando

                    ) {

                        Text("Cancelar")
                    }
                }
            )
        }
    }

    // ==========================
    // CONFIRMAR ELIMINACION
    // ==========================

    if (puedeCrear) {

        confirmarEliminar?.let { quiz ->

            AlertDialog(

                onDismissRequest = {

                    confirmarEliminar = null
                },

                icon = {

                    Icon(

                        Icons.Default.Delete,

                        contentDescription = null,

                        tint = MaterialTheme.colorScheme.error
                    )
                },

                title = {

                    Text("Eliminar cuestionario")
                },

                text = {

                    Text(

                        "¿Seguro que quieres eliminar \"${quiz.titulo}\"?\n\n" +

                                "No podrás eliminarlo si ya tiene respuestas de alumnos."
                    )
                },

                confirmButton = {

                    TextButton(

                        enabled = !vm.cargando,

                        onClick = {

                            val esPropietario =
                                sesion.rol == RolUsuario.PROFESOR &&
                                        quiz.profesorId == usuarioId

                            vm.eliminar(

                                token,

                                quiz.id,

                                esPropietario
                            )

                            confirmarEliminar = null
                        }

                    ) {

                        Text(

                            "Eliminar",

                            color = MaterialTheme.colorScheme.error
                        )
                    }
                },

                dismissButton = {

                    TextButton(

                        onClick = {

                            confirmarEliminar = null
                        }

                    ) {

                        Text("Cancelar")
                    }
                }
            )
        }
    }

    // ==========================
    // RESOLVER CUESTIONARIO
    // ==========================

    if (puedeResponder) {

        vm.detalle?.let { quiz ->

            ResolverCuestionarioRemotoDialog(

                cuestionario = quiz,

                resultado = vm.resultado,

                cargando = vm.cargando,

                error = vm.error,

                onCerrar = {
                    vm.cerrarCuestionario()
                },

                onEnviar = { respuestas ->

                    vm.resolver(

                        token,

                        respuestas,

                        sesion.rol == RolUsuario.ALUMNO
                    )
                }
            )
        }
    }

    // ==========================
    // HISTORIAL DEL ALUMNO
    // ==========================

    if (puedeResponder) {

        vm.historial?.let { resultados ->

            ResultadosCuestionarioDialog(

                titulo = "Mis resultados",

                filas = resultados.map {

                    "${it.titulo}\n" +

                            "${it.puntajeObtenido} / " +

                            "${it.puntajeMaximo} puntos"
                },

                onCerrar = {

                    vm.cerrarHistorial()
                }
            )
        }
    }

    // ==========================
    // RESULTADOS DE ALUMNOS
    // ==========================

    if (puedeVerResultados) {

        vm.resultadosAlumnos?.let { resultados ->

            ResultadosCuestionarioDialog(

                titulo = "Resultados de alumnos",

                filas = resultados.map {

                    "${it.nombre} ${it.apellido.orEmpty()}\n" +

                            "${it.correo}\n" +

                            "${it.puntajeObtenido} / " +

                            "${it.puntajeMaximo} puntos"
                },

                onCerrar = {

                    vm.cerrarResultadosAlumnos()
                }
            )
        }
    }
}

// ==========================
// DIALOGO RESOLVER
// ==========================

@Composable
fun ResolverCuestionarioRemotoDialog(
    cuestionario: DetalleCuestionario,
    resultado: ResultadoCuestionario?,
    cargando: Boolean,
    error: String?,
    onCerrar: () -> Unit,
    onEnviar: (Map<Long, Int>) -> Unit
) {

    val respuestas = remember(cuestionario.id) {

        mutableStateMapOf<Long, Int>()
    }

    AlertDialog(

        onDismissRequest = {

            if (!cargando) onCerrar()
        },

        title = {

            Text(

                cuestionario.titulo,

                fontWeight = FontWeight.Bold
            )
        },

        text = {

            Column(

                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 450.dp)
                    .verticalScroll(
                        rememberScrollState()
                    ),

                verticalArrangement =
                    Arrangement.spacedBy(12.dp)

            ) {

                if (resultado != null) {

                    Icon(

                        Icons.Default.CheckCircle,

                        contentDescription = null,

                        modifier = Modifier
                            .size(64.dp)
                            .align(Alignment.CenterHorizontally),

                        tint = MaterialTheme.colorScheme.primary
                    )

                    Text(

                        "Evaluación completada",

                        fontWeight = FontWeight.Bold
                    )

                    Text(

                        "${resultado.puntajeObtenido} / " +

                                "${resultado.puntajeMaximo} puntos",

                        style = MaterialTheme.typography.headlineMedium
                    )

                    Text("Tu resultado se guardó correctamente.")

                } else {

                    cuestionario.preguntas.forEachIndexed { index, pregunta ->

                        Text(

                            "${index + 1}. ${pregunta.enunciado}",

                            fontWeight = FontWeight.Bold
                        )

                        Text("${pregunta.puntos} puntos")

                        pregunta.opciones.forEachIndexed { indice, opcion ->

                            Row(

                                verticalAlignment =
                                    Alignment.CenterVertically,

                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(
                                        enabled = !cargando
                                    ) {

                                        respuestas[pregunta.id] = indice
                                    }

                            ) {

                                RadioButton(

                                    selected =
                                        respuestas[pregunta.id] == indice,

                                    onClick = {

                                        respuestas[pregunta.id] = indice
                                    },

                                    enabled = !cargando
                                )

                                Text(opcion)
                            }
                        }

                        HorizontalDivider()
                    }
                }

                if (cargando) {

                    LinearProgressIndicator(

                        modifier = Modifier.fillMaxWidth()
                    )
                }

                error?.let {

                    Text(

                        it,

                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },

        confirmButton = {

            if (resultado != null) {

                Button(onClick = onCerrar) {

                    Text("Cerrar")
                }

            } else {

                Button(

                    enabled =
                        respuestas.size == cuestionario.preguntas.size &&
                                !cargando,

                    onClick = {

                        onEnviar(respuestas.toMap())
                    }

                ) {

                    Text(

                        if (cargando)
                            "Enviando..."
                        else
                            "Finalizar"
                    )
                }
            }
        },

        dismissButton = {

            if (resultado == null) {

                TextButton(

                    onClick = onCerrar,

                    enabled = !cargando

                ) {

                    Text("Cancelar")
                }
            }
        }
    )
}

// ==========================
// DIALOGO DE RESULTADOS
// ==========================

@Composable
private fun ResultadosCuestionarioDialog(
    titulo: String,
    filas: List<String>,
    onCerrar: () -> Unit
) {

    AlertDialog(

        onDismissRequest = onCerrar,

        title = {
            Text(titulo)
        },

        text = {

            Column(

                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 400.dp)
                    .verticalScroll(
                        rememberScrollState()
                    ),

                verticalArrangement =
                    Arrangement.spacedBy(10.dp)

            ) {

                if (filas.isEmpty()) {

                    Text("Todavía no hay resultados")

                } else {

                    filas.forEach { fila ->

                        Card(

                            modifier = Modifier.fillMaxWidth()

                        ) {

                            Text(

                                text = fila,

                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }
        },

        confirmButton = {

            TextButton(onClick = onCerrar) {

                Text("Cerrar")
            }
        }
    )
}