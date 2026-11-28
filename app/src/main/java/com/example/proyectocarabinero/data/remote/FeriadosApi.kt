package com.example.proyectocarabinero.data.remote

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path

data class Feriado(
    val date: String,
    val localName: String,
    val name: String,
    val countryCode: String
)

interface FeriadosApi {

    @GET("api/v3/PublicHolidays/{year}/CL")
    suspend fun obtenerFeriados(
        @Path("year") year: Int
    ): List<Feriado>
}

object FeriadosNet {

    val api: FeriadosApi = Retrofit.Builder()
        .baseUrl("https://date.nager.at/")
        .addConverterFactory(
            GsonConverterFactory.create()
        )
        .build()
        .create(FeriadosApi::class.java)
}