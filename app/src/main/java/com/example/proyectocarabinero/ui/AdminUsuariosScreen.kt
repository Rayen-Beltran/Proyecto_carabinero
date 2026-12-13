package com.example.proyectocarabinero.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.selection.SelectionContainer

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*

import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

import androidx.lifecycle.viewmodel.compose.viewModel

import com.example.proyectocarabinero.data.RolUsuario
import com.example.proyectocarabinero.data.remote.UsuarioAdmin
import com.example.proyectocarabinero.data.remote.UsuarioCreadoResponse
import com.example.proyectocarabinero.viewmodel.AdminUsuariosViewModel
import com.example.proyectocarabinero.viewmodel.MainViewModel

@Composable
fun AdminUsuariosScreen(
    sesion: MainViewModel,
    vm: AdminUsuariosViewModel = viewModel()
) {

    // PROTECCIÓN DE LA PANTALLA

    if (!sesion.puedeGestionarUsuarios()) {

        Box(
            Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text("No tienes autorización")
        }

        return
    }

    val token = sesion.tokenActual() ?: return

    var filtro by remember {
        mutableStateOf(RolUsuario.ALUMNO)
    }

    var busqueda by remember {
        mutableStateOf("")
    }

    var mostrarFormulario by remember {
        mutableStateOf(false)
    }

    var usuarioEditando by remember {
        mutableStateOf<UsuarioAdmin?>(null)
    }

    var confirmarEstado by remember {
        mutableStateOf<UsuarioAdmin?>(null)
    }

    var confirmarPassword by remember {
        mutableStateOf<UsuarioAdmin?>(null)
    }

    LaunchedEffect(token) {
        vm.cargar(token)
    }

    LaunchedEffect(vm.sesionVencida) {

        if (vm.sesionVencida) {
            sesion.logout()
        }
    }

    LaunchedEffect(vm.mensaje) {

        vm.mensaje?.let {

            sesion.showMessage(it)

            vm.limpiarMensaje()
        }
    }

    val usuariosFiltrados = vm.filtrar(
        filtro,
        busqueda
    )

    Column(

        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),

        verticalArrangement = Arrangement.spacedBy(12.dp)

    ) {

        // ENCABEZADO

        Text(
            text = "Panel administrativo",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = "Gestiona las cuentas institucionales",
            style = MaterialTheme.typography.bodyMedium
        )

        // FILTROS

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {

            FilterChip(

                selected = filtro == RolUsuario.ALUMNO,

                onClick = {
                    filtro = RolUsuario.ALUMNO
                },

                label = {
                    Text("Alumnos")
                },

                leadingIcon = {
                    Icon(Icons.Default.School, null)
                }
            )

            FilterChip(

                selected = filtro == RolUsuario.PROFESOR,

                onClick = {
                    filtro = RolUsuario.PROFESOR
                },

                label = {
                    Text("Profesores")
                },

                leadingIcon = {
                    Icon(Icons.Default.Person, null)
                }
            )
        }

        // BUSCADOR

        OutlinedTextField(

            value = busqueda,

            onValueChange = {
                busqueda = it
            },

            label = {
                Text("Buscar usuario")
            },

            leadingIcon = {
                Icon(Icons.Default.Search, null)
            },

            trailingIcon = {

                if (busqueda.isNotEmpty()) {

                    IconButton(
                        onClick = { busqueda = "" }
                    ) {
                        Icon(Icons.Default.Close, "Limpiar")
                    }
                }
            },

            singleLine = true,

            modifier = Modifier.fillMaxWidth()
        )

        // REGISTRAR USUARIO

        Button(

            onClick = {

                usuarioEditando = null

                mostrarFormulario = true
            },

            enabled = !vm.cargando,

            modifier = Modifier.fillMaxWidth()

        ) {

            Icon(Icons.Default.PersonAdd, null)

            Spacer(Modifier.width(8.dp))

            Text(

                if (filtro == RolUsuario.ALUMNO) {
                    "Registrar alumno"
                } else {
                    "Registrar profesor"
                }
            )
        }

        // CONTADOR

        Row(

            modifier = Modifier.fillMaxWidth(),

            verticalAlignment = Alignment.CenterVertically

        ) {

            Text(
                text = "Usuarios: ${usuariosFiltrados.size}",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleSmall
            )

            IconButton(

                onClick = {
                    vm.cargar(token)
                },

                enabled = !vm.cargando

            ) {

                Icon(
                    Icons.Default.Refresh,
                    "Actualizar usuarios"
                )
            }
        }

        if (vm.cargando) {

            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth()
            )
        }

        // ERRORES

        vm.error?.let {

            Text(
                text = it,
                color = MaterialTheme.colorScheme.error
            )
        }

        // LISTA DE USUARIOS

        if (usuariosFiltrados.isEmpty() && !vm.cargando) {

            Box(
                Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {

                Text("No se encontraron usuarios")
            }

        } else {

            LazyColumn(

                modifier = Modifier.weight(1f),

                verticalArrangement = Arrangement.spacedBy(12.dp)

            ) {

                items(
                    usuariosFiltrados,
                    key = { it.id }
                ) { usuario ->

                    TarjetaUsuarioAdmin(

                        usuario = usuario,

                        habilitado = !vm.cargando,

                        onEditar = {

                            usuarioEditando = usuario

                            mostrarFormulario = true
                        },

                        onEstado = {

                            confirmarEstado = usuario
                        },

                        onPassword = {

                            confirmarPassword = usuario
                        }
                    )
                }
            }
        }
    }

    // FORMULARIO CREAR O EDITAR

    if (mostrarFormulario) {

        FormularioUsuarioAdmin(

            usuario = usuarioEditando,

            rol = filtro,

            onCancelar = {
                mostrarFormulario = false
            },

            onGuardar = { nombre, apellido, rol ->

                val editando = usuarioEditando

                if (editando == null) {

                    vm.crear(
                        token,
                        nombre,
                        apellido,
                        rol
                    )

                } else {

                    vm.editar(
                        token,
                        editando.id,
                        nombre,
                        apellido
                    )
                }

                mostrarFormulario = false
            }
        )
    }

    // CONFIRMAR ACTIVACIÓN O DESACTIVACIÓN

    confirmarEstado?.let { usuario ->

        AlertDialog(

            onDismissRequest = {
                confirmarEstado = null
            },

            title = {

                Text(

                    if (usuario.activo) {
                        "Desactivar cuenta"
                    } else {
                        "Activar cuenta"
                    }
                )
            },

            text = {

                Text(

                    if (usuario.activo) {

                        "¿Desactivar la cuenta de ${usuario.nombre}? " +
                                "El usuario perderá el acceso."

                    } else {

                        "¿Reactivar la cuenta de ${usuario.nombre}?"
                    }
                )
            },

            confirmButton = {

                TextButton(

                    onClick = {

                        vm.cambiarEstado(
                            token,
                            usuario.id,
                            !usuario.activo
                        )

                        confirmarEstado = null
                    },

                    enabled = !vm.cargando

                ) {

                    Text("Confirmar")
                }
            },

            dismissButton = {

                TextButton(
                    onClick = {
                        confirmarEstado = null
                    }
                ) {

                    Text("Cancelar")
                }
            }
        )
    }

    // CONFIRMAR RESTABLECIMIENTO

    confirmarPassword?.let { usuario ->

        AlertDialog(

            onDismissRequest = {
                confirmarPassword = null
            },

            icon = {
                Icon(Icons.Default.Lock, null)
            },

            title = {
                Text("Restablecer contraseña")
            },

            text = {

                Text(
                    "Se generará una nueva contraseña temporal " +
                            "para ${usuario.nombre}. Su contraseña " +
                            "anterior dejará de funcionar."
                )
            },

            confirmButton = {

                TextButton(

                    onClick = {

                        vm.restablecerPassword(
                            token,
                            usuario.id
                        )

                        confirmarPassword = null
                    },

                    enabled = !vm.cargando

                ) {

                    Text("Restablecer")
                }
            },

            dismissButton = {

                TextButton(
                    onClick = {
                        confirmarPassword = null
                    }
                ) {

                    Text("Cancelar")
                }
            }
        )
    }

    // MOSTRAR CREDENCIALES TEMPORALES

    vm.credenciales?.let {

        CredencialesUsuarioDialog(

            resultado = it,

            onCerrar = {
                vm.limpiarCredenciales()
            }
        )
    }
}

// ==========================
// TARJETA DE USUARIO
// ==========================

@Composable
private fun TarjetaUsuarioAdmin(
    usuario: UsuarioAdmin,
    habilitado: Boolean,
    onEditar: () -> Unit,
    onEstado: () -> Unit,
    onPassword: () -> Unit
) {

    val colorEstado = if (usuario.activo) {
        Color(0xFF2E7D32)
    } else {
        MaterialTheme.colorScheme.error
    }

    Card(

        modifier = Modifier.fillMaxWidth(),

        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )

    ) {

        Column(

            modifier = Modifier.padding(16.dp),

            verticalArrangement = Arrangement.spacedBy(8.dp)

        ) {

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {

                Icon(
                    Icons.Default.AccountCircle,
                    contentDescription = null,
                    modifier = Modifier.size(44.dp),
                    tint = MaterialTheme.colorScheme.primary
                )

                Spacer(Modifier.width(12.dp))

                Column(Modifier.weight(1f)) {

                    Text(
                        "${usuario.nombre} ${usuario.apellido.orEmpty()}".trim(),
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium
                    )

                    Text(
                        usuario.correo,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            HorizontalDivider()

            Text(

                text = if (usuario.activo) {
                    "● Cuenta activa"
                } else {
                    "● Cuenta desactivada"
                },

                color = colorEstado,

                fontWeight = FontWeight.Bold
            )

            Text(

                text = if (usuario.cambiarPassword) {
                    "Contraseña inicial pendiente"
                } else {
                    "Contraseña personalizada"
                },

                style = MaterialTheme.typography.bodySmall
            )

            Row(

                horizontalArrangement = Arrangement.spacedBy(8.dp)

            ) {

                OutlinedButton(

                    onClick = onEditar,

                    enabled = habilitado,

                    modifier = Modifier.weight(1f)

                ) {

                    Text("Editar")
                }

                OutlinedButton(

                    onClick = onEstado,

                    enabled = habilitado,

                    modifier = Modifier.weight(1f)

                ) {

                    Text(

                        if (usuario.activo) {
                            "Desactivar"
                        } else {
                            "Activar"
                        }
                    )
                }
            }

            OutlinedButton(

                onClick = onPassword,

                enabled = habilitado && usuario.activo,

                modifier = Modifier.fillMaxWidth()

            ) {

                Icon(Icons.Default.LockReset, null)

                Spacer(Modifier.width(8.dp))

                Text("Restablecer contraseña")
            }
        }
    }
}

// ==========================
// FORMULARIO DE USUARIO
// ==========================

@Composable
private fun FormularioUsuarioAdmin(
    usuario: UsuarioAdmin?,
    rol: RolUsuario,
    onCancelar: () -> Unit,
    onGuardar: (String, String, RolUsuario) -> Unit
) {

    var nombre by remember {
        mutableStateOf(usuario?.nombre ?: "")
    }

    var apellido by remember {
        mutableStateOf(usuario?.apellido.orEmpty())
    }

    var enviado by remember {
        mutableStateOf(false)
    }

    val errorNombre = when {

        nombre.trim().length < 2 ->
            "Ingresa al menos dos caracteres"

        nombre.length > 60 ->
            "Máximo 60 caracteres"

        else -> null
    }

    val errorApellido = when {

        apellido.isBlank() ->
            "Ingresa el apellido"

        apellido.length > 60 ->
            "Máximo 60 caracteres"

        else -> null
    }

    AlertDialog(

        onDismissRequest = onCancelar,

        title = {

            Text(

                if (usuario == null) {
                    "Registrar ${rol.nombreVisible().lowercase()}"
                } else {
                    "Editar usuario"
                }
            )
        },

        text = {

            Column(

                modifier = Modifier.verticalScroll(
                    rememberScrollState()
                ),

                verticalArrangement = Arrangement.spacedBy(8.dp)

            ) {

                AppTextField(

                    value = nombre,

                    onChange = { nombre = it },

                    label = "Nombre",

                    icon = Icons.Default.Person,

                    error = if (enviado) errorNombre else null
                )

                AppTextField(

                    value = apellido,

                    onChange = { apellido = it },

                    label = "Apellido",

                    icon = Icons.Default.Person,

                    error = if (enviado) errorApellido else null
                )

                if (usuario == null) {

                    Text(
                        "Rol: ${rol.nombreVisible()}",
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        "El sistema generará automáticamente el correo " +
                                "institucional y la contraseña temporal."
                    )

                } else {

                    Text(
                        "Correo: ${usuario.correo}"
                    )
                }
            }
        },

        confirmButton = {

            TextButton(

                onClick = {

                    enviado = true

                    if (
                        errorNombre == null &&
                        errorApellido == null
                    ) {

                        onGuardar(
                            nombre.trim(),
                            apellido.trim(),
                            rol
                        )
                    }
                }

            ) {

                Text("Guardar")
            }
        },

        dismissButton = {

            TextButton(
                onClick = onCancelar
            ) {

                Text("Cancelar")
            }
        }
    )
}

// ==========================
// CREDENCIALES TEMPORALES
// ==========================

@Composable
private fun CredencialesUsuarioDialog(
    resultado: UsuarioCreadoResponse,
    onCerrar: () -> Unit
) {

    AlertDialog(

        onDismissRequest = {},

        icon = {

            Icon(
                Icons.Default.CheckCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },

        title = {
            Text("Credenciales generadas")
        },

        text = {

            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                SelectionContainer {

                    Column {

                        Text(
                            "Correo institucional",
                            fontWeight = FontWeight.Bold
                        )

                        Text(resultado.usuario.correo)

                        Spacer(Modifier.height(12.dp))

                        Text(
                            "Contraseña temporal",
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            resultado.passwordTemporal,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }

                HorizontalDivider()

                Text(
                    "Entrega estas credenciales de forma segura. " +
                            "El usuario deberá cambiar su contraseña " +
                            "al iniciar sesión."
                )

                Text(

                    "La contraseña temporal no volverá a mostrarse.",

                    color = MaterialTheme.colorScheme.error,

                    fontWeight = FontWeight.Bold
                )
            }
        },

        confirmButton = {

            Button(
                onClick = onCerrar
            ) {

                Text("Entendido")
            }
        }
    )
}