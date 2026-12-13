package com.example.proyectocarabinero

import com.example.proyectocarabinero.ui.validarTituloCuestionario
import com.example.proyectocarabinero.ui.validarPreguntaCuestionario
import com.example.proyectocarabinero.ui.validateName
import com.example.proyectocarabinero.ui.validatePassword

import com.example.proyectocarabinero.viewmodel.validarNombreDocumento
import com.example.proyectocarabinero.viewmodel.validarAnuncioMateria
import com.example.proyectocarabinero.viewmodel.mimeDocumento

import org.junit.Test
import org.junit.Assert.*

class ValidacionesTest {

    @Test
    fun tituloCuestionarioValido() {
        assertNull(validarTituloCuestionario("Evaluación"))
    }

    @Test
    fun tituloCuestionarioInvalido() {
        assertNotNull(validarTituloCuestionario(""))
        assertNotNull(validarTituloCuestionario("AB"))
        assertNotNull(validarTituloCuestionario("A".repeat(101)))
    }

    @Test
    fun preguntaValida() {
        assertNull(
            validarPreguntaCuestionario(
                "Cuanto es 2 + 2?",
                listOf("3", "4", "5"),
                10,
                1
            )
        )
    }

    @Test
    fun preguntaVacia() {
        assertNotNull(
            validarPreguntaCuestionario(
                "",
                listOf("A", "B", "C"),
                10,
                0
            )
        )
    }

    @Test
    fun preguntaDemasiadoLarga() {
        assertNotNull(
            validarPreguntaCuestionario(
                "A".repeat(501),
                listOf("A", "B", "C"),
                10,
                0
            )
        )
    }

    @Test
    fun alternativasInvalidas() {
        val casos = listOf(
            listOf("A", "B"),
            listOf("A", "", "C"),
            listOf("A", "A", "C"),
            listOf("A".repeat(301), "B", "C")
        )

        casos.forEach {
            assertNotNull(
                validarPreguntaCuestionario(
                    "Pregunta",
                    it,
                    10,
                    0
                )
            )
        }
    }

    @Test
    fun puntajesInvalidos() {
        listOf(null, -1, 0, 101).forEach {
            assertNotNull(
                validarPreguntaCuestionario(
                    "Pregunta",
                    listOf("A", "B", "C"),
                    it,
                    0
                )
            )
        }
    }

    @Test
    fun respuestaCorrectaInvalida() {
        assertNotNull(
            validarPreguntaCuestionario(
                "Pregunta",
                listOf("A", "B", "C"),
                10,
                5
            )
        )
    }

    @Test
    fun documentosPermitidos() {
        listOf(
            "archivo.pdf",
            "archivo.docx",
            "archivo.pptx",
            "archivo.xlsx",
            "archivo.txt",
            "archivo.jpg",
            "archivo.jpeg",
            "archivo.png",
            "archivo.PDF"
        ).forEach {
            assertNull(validarNombreDocumento(it))
        }
    }

    @Test
    fun documentosInvalidos() {
        listOf(
            "",
            "archivo.exe",
            "archivo.apk",
            "archivo",
            "../archivo.pdf",
            "carpeta\\archivo.pdf",
            ".pdf",
            "A".repeat(181) + ".pdf"
        ).forEach {
            assertNotNull(validarNombreDocumento(it))
        }
    }

    @Test
    fun tiposMime() {
        assertEquals("application/pdf", mimeDocumento("a.pdf"))
        assertEquals("text/plain", mimeDocumento("a.txt"))
        assertEquals("image/jpeg", mimeDocumento("a.jpg"))
        assertEquals("image/jpeg", mimeDocumento("a.jpeg"))
        assertEquals("image/png", mimeDocumento("a.png"))

        assertEquals(
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            mimeDocumento("a.docx")
        )

        assertEquals(
            "application/vnd.openxmlformats-officedocument.presentationml.presentation",
            mimeDocumento("a.pptx")
        )

        assertEquals(
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
            mimeDocumento("a.xlsx")
        )

        assertEquals(
            "application/octet-stream",
            mimeDocumento("a.exe")
        )
    }

    @Test
    fun anuncioValido() {
        assertNull(
            validarAnuncioMateria("Evaluación", "Estudiar unidad 1")
        )
    }

    @Test
    fun anuncioInvalido() {
        assertNotNull(validarAnuncioMateria("", "Contenido"))
        assertNotNull(validarAnuncioMateria("AB", "Contenido"))
        assertNotNull(validarAnuncioMateria("Titulo", ""))
        assertNotNull(validarAnuncioMateria("Titulo", "A".repeat(2001)))
    }

    @Test
    fun nombreValido() {
        assertNull(validateName("Alonso"))
    }

    @Test
    fun nombreInvalido() {
        assertNotNull(validateName(""))
        assertNotNull(validateName("AB"))
    }

    @Test
    fun passwordValida() {
        assertNull(validatePassword("PasswordSegura123"))
    }

    @Test
    fun passwordInvalida() {
        assertNotNull(validatePassword("123456"))
        assertNotNull(validatePassword("A".repeat(73)))
        assertNotNull(validatePassword("á".repeat(40)))
    }
}