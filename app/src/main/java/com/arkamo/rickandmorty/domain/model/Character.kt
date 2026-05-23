package com.arkamo.rickandmorty.domain.model

data class Character(
    val id: Int,
    val name: String,
    val status: CharacterStatus,
    val imageUrl: String,
)

enum class CharacterStatus { ALIVE, DEAD, UNKNOWN }
