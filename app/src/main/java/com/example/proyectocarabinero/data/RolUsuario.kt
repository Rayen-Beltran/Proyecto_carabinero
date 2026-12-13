package com.example.proyectocarabinero.data

enum class RolUsuario {

    ALUMNO,
    PROFESOR,
    ADMINISTRADOR;

    fun puedeGestionarAnuncios(): Boolean {
        return this == PROFESOR || this == ADMINISTRADOR
    }

    fun puedeGestionarMaterias(): Boolean {
        return this == PROFESOR || this == ADMINISTRADOR
    }

    fun puedeGestionarCuestionarios(): Boolean {
        return this == PROFESOR
    }

    fun puedeResolverCuestionarios(): Boolean {
        return this == ALUMNO
    }

    fun puedeVerResultadosAlumnos(): Boolean {
        return this == PROFESOR || this == ADMINISTRADOR
    }

    fun puedeGestionarUsuarios(): Boolean {
        return this == ADMINISTRADOR
    }

    fun nombreVisible(): String {
        return when (this) {
            ALUMNO -> "Alumno"
            PROFESOR -> "Profesor"
            ADMINISTRADOR -> "Administrador"
        }
    }
}