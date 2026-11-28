package com.example.proyectocarabinero.data

data class Evaluacion(
    val id: Int,
    val materia: String,
    val fecha: String,
    val hora: String,
    val tipo: String,
    val sala: String
)

val evaluacionesAcademicas = listOf(

    Evaluacion(
        1,
        "Derecho Policial",
        "2026-12-01",
        "09:00 - 10:30",
        "Prueba escrita",
        "Sala 101"
    ),

    Evaluacion(
        2,
        "Procedimientos Operativos",
        "2026-12-03",
        "11:00 - 12:30",
        "Evaluación práctica",
        "Patio de instrucción"
    ),

    Evaluacion(
        3,
        "Criminalística",
        "2026-12-10",
        "08:30 - 10:00",
        "Examen teórico",
        "Sala 203"
    ),

    Evaluacion(
        4,
        "Derechos Humanos",
        "2026-12-14",
        "10:00 - 11:30",
        "Exposición oral",
        "Sala 102"
    ),

    Evaluacion(
        5,
        "Ética Profesional",
        "2026-12-16",
        "09:00 - 10:30",
        "Prueba escrita",
        "Sala 101"
    ),

    Evaluacion(
        6,
        "Preparación Física",
        "2026-12-18",
        "08:00 - 10:00",
        "Evaluación física",
        "Gimnasio"
    )
)