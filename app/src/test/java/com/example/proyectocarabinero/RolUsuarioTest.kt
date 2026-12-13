package com.example.proyectocarabinero

import com.example.proyectocarabinero.data.RolUsuario

import org.junit.Test
import org.junit.Assert.*

class RolUsuarioTest {

    @Test
    fun permisosAlumno() {
        val rol = RolUsuario.ALUMNO

        assertFalse(rol.puedeGestionarAnuncios())
        assertFalse(rol.puedeGestionarMaterias())
        assertFalse(rol.puedeGestionarCuestionarios())
        assertTrue(rol.puedeResolverCuestionarios())
        assertFalse(rol.puedeVerResultadosAlumnos())
        assertFalse(rol.puedeGestionarUsuarios())

        assertEquals("Alumno", rol.nombreVisible())
    }

    @Test
    fun permisosProfesor() {
        val rol = RolUsuario.PROFESOR

        assertTrue(rol.puedeGestionarAnuncios())
        assertTrue(rol.puedeGestionarMaterias())
        assertTrue(rol.puedeGestionarCuestionarios())
        assertFalse(rol.puedeResolverCuestionarios())
        assertTrue(rol.puedeVerResultadosAlumnos())
        assertFalse(rol.puedeGestionarUsuarios())

        assertEquals("Profesor", rol.nombreVisible())
    }

    @Test
    fun permisosAdministrador() {
        val rol = RolUsuario.ADMINISTRADOR

        assertTrue(rol.puedeGestionarAnuncios())
        assertTrue(rol.puedeGestionarMaterias())
        assertFalse(rol.puedeGestionarCuestionarios())
        assertFalse(rol.puedeResolverCuestionarios())
        assertTrue(rol.puedeVerResultadosAlumnos())
        assertTrue(rol.puedeGestionarUsuarios())

        assertEquals("Administrador", rol.nombreVisible())
    }
}