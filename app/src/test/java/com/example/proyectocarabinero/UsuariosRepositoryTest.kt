package com.example.proyectocarabinero

import com.example.proyectocarabinero.data.UsuariosRepository
import com.example.proyectocarabinero.data.remote.*

import io.mockk.*
import kotlinx.coroutines.test.runTest

import org.junit.Test
import org.junit.Assert.*

class UsuariosRepositoryTest {

    private val api = mockk<UsuariosApi>()
    private val repository = UsuariosRepository(api)

    private val respuesta = LoginResponse(
        "token-prueba",
        11L,
        "Juan",
        "Perez",
        "juan@alumno.cl",
        "ALUMNO",
        false
    )

    @Test
    fun iniciarSesion() = runTest {

        coEvery {
            api.login(
                LoginRequest(
                    "juan@alumno.cl",
                    "password-prueba"
                )
            )
        } returns respuesta

        val resultado = repository.login(
            "  juan@alumno.cl  ",
            "password-prueba"
        )

        assertEquals(respuesta, resultado)

        coVerify(exactly = 1) {
            api.login(
                LoginRequest(
                    "juan@alumno.cl",
                    "password-prueba"
                )
            )
        }
    }

    @Test
    fun obtenerPerfil() = runTest {

        val perfil = PerfilResponse(
            11L,
            "Juan",
            "Perez",
            "juan@alumno.cl",
            "ALUMNO",
            false
        )

        coEvery {
            api.perfil("Bearer token-prueba")
        } returns perfil

        assertEquals(
            perfil,
            repository.obtenerPerfil("token-prueba")
        )
    }

    @Test
    fun cambiarPassword() = runTest {

        val nuevaSesion = respuesta.copy(
            token = "nuevo-token"
        )

        coEvery {
            api.cambiarPassword(
                "Bearer token-prueba",
                CambioPasswordRequest(
                    "password-anterior",
                    "password-nueva"
                )
            )
        } returns nuevaSesion

        val resultado = repository.cambiarPassword(
            "token-prueba",
            "password-anterior",
            "password-nueva"
        )

        assertEquals("nuevo-token", resultado.token)
        assertFalse(resultado.cambiarPassword)
    }
}