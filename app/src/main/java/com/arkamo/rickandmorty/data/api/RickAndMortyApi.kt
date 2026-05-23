package com.arkamo.rickandmorty.data.api

import com.arkamo.rickandmorty.data.api.dto.CharactersResponse
import retrofit2.http.GET

interface RickAndMortyApi {
    @GET("character")
    suspend fun getCharacters(): CharactersResponse
}
