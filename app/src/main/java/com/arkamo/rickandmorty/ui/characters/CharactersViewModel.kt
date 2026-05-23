package com.arkamo.rickandmorty.ui.characters

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.arkamo.rickandmorty.data.repository.CharacterRepository
import com.arkamo.rickandmorty.di.ServiceLocator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class CharactersViewModel(
    private val repository: CharacterRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow<CharactersUiState>(CharactersUiState.Loading)
    val uiState: StateFlow<CharactersUiState> = _uiState.asStateFlow()

    init { load() }

    fun retry() = load()

    private fun load() {
        _uiState.value = CharactersUiState.Loading
        viewModelScope.launch {
            _uiState.value = runCatching { repository.getCharacters() }
                .fold(
                    onSuccess = { CharactersUiState.Success(it) },
                    onFailure = { CharactersUiState.Error(it.message ?: "Unknown error") },
                )
        }
    }

    companion object {
        fun factory(
            repository: CharacterRepository = ServiceLocator.characterRepository,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                CharactersViewModel(repository) as T
        }
    }
}
