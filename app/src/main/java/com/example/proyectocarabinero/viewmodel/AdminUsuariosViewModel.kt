package com.example.proyectocarabinero.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.example.proyectocarabinero.data.AdminUsuariosRepository
import com.example.proyectocarabinero.data.RolUsuario
import com.example.proyectocarabinero.data.remote.UsuarioAdmin
import com.example.proyectocarabinero.data.remote.UsuarioCreadoResponse

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException

class AdminUsuariosViewModel(
    private val repository: AdminUsuariosRepository =
        AdminUsuariosRepository()
) : ViewModel() {

    var usuarios by mutableStateOf<List<UsuarioAdmin>>(
        emptyList()
    )
        private set

    var cargando by mutableStateOf(false)
        private set

    var error by mutableStateOf<String?>(null)
        private set

    var mensaje by mutableStateOf<String?>(null)
        private set

    var credenciales by mutableStateOf<UsuarioCreadoResponse?>(null)
        private set

    var sesionVencida by mutableStateOf(false)
        private set

    // LISTAR USUARIOS

    fun cargar(token: String) {

        ejecutar {

            usuarios = repository.listar(token)
        }
    }

    // FILTRAR USUARIOS

    fun filtrar(
        rol: RolUsuario,
        busqueda: String
    ): List<UsuarioAdmin> {

        val texto = busqueda.trim()

        return usuarios.filter { usuario ->

            usuario.rol == rol.name && (

                    texto.isEmpty() ||

                            usuario.nombre.contains(
                                texto,
                                ignoreCase = true
                            ) ||

                            usuario.apellido.orEmpty().contains(
                                texto,
                                ignoreCase = true
                            ) ||

                            usuario.correo.contains(
                                texto,
                                ignoreCase = true
                            )
                    )

        }.sortedBy { it.nombre.lowercase() }
    }

    // CREAR USUARIO

    fun crear(
        token: String,
        nombre: String,
        apellido: String,
        rol: RolUsuario
    ) {

        ejecutar {

            val resultado = repository.crear(
                token,
                nombre,
                apellido,
                rol
            )

            actualizarUsuario(resultado.usuario)

            credenciales = resultado

            mensaje = "Usuario registrado correctamente"
        }
    }

    // EDITAR USUARIO

    fun editar(
        token: String,
        id: Long,
        nombre: String,
        apellido: String
    ) {

        ejecutar {

            val resultado = repository.editar(
                token,
                id,
                nombre,
                apellido
            )

            actualizarUsuario(resultado)

            mensaje = "Usuario actualizado"
        }
    }

    // ACTIVAR O DESACTIVAR

    fun cambiarEstado(
        token: String,
        id: Long,
        activo: Boolean
    ) {

        ejecutar {

            val resultado = repository.cambiarEstado(
                token,
                id,
                activo
            )

            actualizarUsuario(resultado)

            mensaje = if (activo) {
                "Cuenta activada"
            } else {
                "Cuenta desactivada"
            }
        }
    }

    // RESTABLECER CONTRASEÑA

    fun restablecerPassword(
        token: String,
        id: Long
    ) {

        ejecutar {

            val resultado = repository.restablecerPassword(
                token,
                id
            )

            actualizarUsuario(resultado.usuario)

            credenciales = resultado

            mensaje = "Contraseña restablecida"
        }
    }

    // ACTUALIZAR LISTA LOCAL

    private fun actualizarUsuario(usuario: UsuarioAdmin) {

        usuarios = if (usuarios.any { it.id == usuario.id }) {

            usuarios.map {

                if (it.id == usuario.id) {
                    usuario
                } else {
                    it
                }
            }

        } else {

            usuarios + usuario
        }
    }

    // CONTROL DE SOLICITUDES

    private fun ejecutar(
        accion: suspend () -> Unit
    ) {

        if (cargando || sesionVencida) return

        cargando = true
        error = null
        mensaje = null

        viewModelScope.launch {

            try {

                accion()

            } catch (e: CancellationException) {

                throw e

            } catch (e: Exception) {

                error = when (e) {

                    is HttpException -> when (e.code()) {

                        400 -> "Revisa los datos ingresados"

                        401 -> {
                            sesionVencida = true
                            "Tu sesión ha vencido"
                        }

                        403 -> "No tienes permisos"

                        404 -> "Usuario no encontrado"

                        409 -> "No se pudo realizar la operación"

                        429 -> "Demasiadas solicitudes"

                        else -> "Error del servidor: ${e.code()}"
                    }

                    is IOException ->
                        "No se pudo conectar con el servidor"

                    else ->
                        "No se pudo completar la operación"
                }

            } finally {

                cargando = false
            }
        }
    }

    fun limpiarCredenciales() {
        credenciales = null
    }

    fun limpiarMensaje() {
        mensaje = null
    }

    fun limpiarError() {
        error = null
    }
}