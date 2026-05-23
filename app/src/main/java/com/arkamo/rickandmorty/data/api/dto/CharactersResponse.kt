package com.arkamo.rickandmorty.data.api.dto

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class CharactersResponse(
    val info: PageInfoDto,
    val results: List<CharacterDto>,
)

@JsonClass(generateAdapter = true)
data class PageInfoDto(
    val count: Int,
    val pages: Int,
    val next: String?,
    val prev: String?,
)

@JsonClass(generateAdapter = true)
data class CharacterDto(
    val id: Int,
    val name: String,
    val status: String,
    val image: String,
)
