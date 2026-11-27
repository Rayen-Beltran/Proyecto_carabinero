package com.example.proyectocarabinero.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.proyectocarabinero.data.remote.Anuncio
import com.example.proyectocarabinero.data.remote.Net
import kotlinx.coroutines.launch

class AnunciosViewModel : ViewModel() {
    var anuncios by mutableStateOf<List<Anuncio>>(emptyList()); private set
    var cargando by mutableStateOf(false); private set
    var error by mutableStateOf<String?>(null); private set

    init { cargar() }

    fun cargar() = viewModelScope.launch {
        cargando = true; error = null
        try { anuncios = Net.anuncios.listar() }
        catch (e: Exception) {
            android.util.Log.e("ANUNCIOS", "fallo al cargar", e)
            error = "No se pudo conectar con el servidor"
        }
        finally { cargando = false }
    }

    fun guardar(a: Anuncio) = viewModelScope.launch {
        try { if (a.id == null) Net.anuncios.crear(a) else Net.anuncios.editar(a.id, a); cargar() }
        catch (e: Exception) { error = "No se pudo guardar" }
    }

    fun eliminar(id: Long) = viewModelScope.launch {
        try { Net.anuncios.eliminar(id); cargar() }
        catch (e: Exception) { error = "No se pudo eliminar" }
    }
}