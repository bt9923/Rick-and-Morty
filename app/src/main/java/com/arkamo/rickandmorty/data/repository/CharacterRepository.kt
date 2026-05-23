package com.arkamo.rickandmorty.data.repository

import com.arkamo.rickandmorty.data.api.RickAndMortyApi
import com.arkamo.rickandmorty.data.api.dto.CharacterDto
import com.arkamo.rickandmorty.domain.model.Character
import com.arkamo.rickandmorty.domain.model.CharacterStatus

interface CharacterRepository {
    suspend fun getCharacters(): List<Character>
}

class CharacterRepositoryImpl(
    private val api: RickAndMortyApi,
) : CharacterRepository {

    override suspend fun getCharacters(): List<Character> =
        api.getCharacters().results.map(::toDomain)

    private fun toDomain(dto: CharacterDto) = Character(
        id = dto.id,
        name = dto.name,
        status = when (dto.status.lowercase()) {
            "alive" -> CharacterStatus.ALIVE
            "dead" -> CharacterStatus.DEAD
            else -> CharacterStatus.UNKNOWN
        },
        imageUrl = dto.image,
    )
}
