package com.example.proyectocarabinero.ui

import android.content.ContentUris
import android.content.Intent
import android.content.ActivityNotFoundException
import android.provider.CalendarContract
import android.widget.Toast

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Refresh

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import androidx.lifecycle.viewmodel.compose.viewModel

import com.example.proyectocarabinero.viewmodel.CalendarioViewModel
import com.example.proyectocarabinero.viewmodel.EventoCalendario

private val VerdeInstitucional = Color(0xFF1B5E20)
private val RojoFeriado = Color(0xFFB3261E)

@Composable
fun CalendarioScreen(
    vm: CalendarioViewModel = viewModel()
) {

    val context = LocalContext.current

    fun abrirCalendario() {

        val builder = CalendarContract.CONTENT_URI
            .buildUpon()
            .appendPath("time")

        ContentUris.appendId(
            builder,
            System.currentTimeMillis()
        )

        val intent = Intent(
            Intent.ACTION_VIEW,
            builder.build()
        )

        try {
            context.startActivity(intent)

        } catch (e: ActivityNotFoundException) {

            Toast.makeText(
                context,
                "No hay un calendario instalado",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {

        // Encabezado

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {

            Column(
                modifier = Modifier.weight(1f)
            ) {

                Text(
                    text = "Calendario académico",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = VerdeInstitucional
                )

                Text(
                    text = "Diciembre 2026",
                    fontSize = 18.sp
                )

                Text(
                    text = "Organiza tus evaluaciones y fechas importantes",
                    style = MaterialTheme.typography.bodySmall
                )

                Text(
                    text = "Horario académico de demostración",
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Icon(
                imageVector = Icons.Default.CalendarMonth,
                contentDescription = "Calendario",
                tint = VerdeInstitucional,
                modifier = Modifier.size(48.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Filtros

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {

            listOf(
                "Todos",
                "Evaluaciones",
                "Feriados"
            ).forEach { opcion ->

                FilterChip(
                    selected = vm.filtro == opcion,
                    onClick = {
                        vm.cambiarFiltro(opcion)
                    },
                    label = {
                        Text(opcion)
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Estado de carga y actualización

        if (vm.filtro != "Evaluaciones") {

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {

                Text(
                    text = "Agenda académica",
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )

                IconButton(
                    onClick = {
                        vm.cargarFeriados()
                    },
                    enabled = !vm.cargando
                ) {

                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Actualizar feriados",
                        tint = VerdeInstitucional
                    )
                }
            }

            if (vm.cargando) {

                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth()
                )
            }

            vm.error?.let { mensaje ->

                Text(
                    text = mensaje,
                    color = MaterialTheme.colorScheme.error
                )

                TextButton(
                    onClick = {
                        vm.cargarFeriados()
                    }
                ) {
                    Text("Reintentar")
                }
            }
        }

        // Lista de evaluaciones y feriados

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {

            if (
                vm.eventos.isEmpty() &&
                !vm.cargando &&
                vm.error == null
            ) {

                item {
                    Text("No hay eventos disponibles")
                }
            }

            items(vm.eventos) { evento ->

                TarjetaEvento(evento)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Calendario del dispositivo

        Button(
            onClick = {
                abrirCalendario()
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = VerdeInstitucional
            )
        ) {

            Icon(
                imageVector = Icons.Default.CalendarMonth,
                contentDescription = null
            )

            Spacer(modifier = Modifier.width(8.dp))

            Text("Abrir calendario del dispositivo")
        }

        Text(
            text = "Feriados proporcionados por Nager.Date",
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.align(
                Alignment.CenterHorizontally
            )
        )
    }
}

@Composable
private fun TarjetaEvento(
    evento: EventoCalendario
) {

    val color = if (evento.esFeriado) {
        RojoFeriado
    } else {
        VerdeInstitucional
    }

    val fondo = if (evento.esFeriado) {
        Color(0xFFF8E6E6)
    } else {
        Color(0xFFE4EDE3)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = fondo,
            contentColor = Color(0xFF202020)
        )
    ) {

        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {

            // Fecha

            Column(
                modifier = Modifier.width(48.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {

                Text(
                    text = evento.fecha.takeLast(2),
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = color
                )

                Text(
                    text = "DIC",
                    fontSize = 12.sp,
                    color = color
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(55.dp)
                    .background(
                        color,
                        RoundedCornerShape(5.dp)
                    )
            )

            Spacer(modifier = Modifier.width(12.dp))

            // Información

            Column(
                modifier = Modifier.weight(1f)
            ) {

                Text(
                    text = evento.titulo,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )

                Text(
                    text = evento.descripcion,
                    fontSize = 13.sp
                )

                Text(
                    text = evento.detalle,
                    fontSize = 12.sp,
                    color = Color.DarkGray
                )
            }

            Icon(
                imageVector = if (evento.esFeriado) {
                    Icons.Default.CalendarMonth
                } else {
                    Icons.Default.Assignment
                },
                contentDescription = null,
                tint = color
            )
        }
    }
}