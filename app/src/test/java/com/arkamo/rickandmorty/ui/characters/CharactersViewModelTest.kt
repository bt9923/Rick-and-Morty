package com.arkamo.rickandmorty.ui.characters

import app.cash.turbine.test
import com.arkamo.rickandmorty.data.repository.CharacterRepository
import com.arkamo.rickandmorty.domain.model.Character
import com.arkamo.rickandmorty.domain.model.CharacterStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CharactersViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() { Dispatchers.setMain(dispatcher) }

    @After
    fun tearDown() { Dispatchers.resetMain() }

    @Test
    fun `emits Loading then Success when repository returns data`() = runTest(dispatcher) {
        val expected = listOf(
            Character(1, "Rick", CharacterStatus.ALIVE, "https://x/1.png"),
            Character(2, "Morty", CharacterStatus.ALIVE, "https://x/2.png"),
        )
        val vm = CharactersViewModel(FakeRepository(result = Result.success(expected)))

        vm.uiState.test {
            assertEquals(CharactersUiState.Loading, awaitItem())
            assertEquals(CharactersUiState.Success(expected), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `emits Loading then Error when repository throws`() = runTest(dispatcher) {
        val vm = CharactersViewModel(
            FakeRepository(result = Result.failure(RuntimeException("boom")))
        )

        vm.uiState.test {
            assertEquals(CharactersUiState.Loading, awaitItem())
            val errorState = awaitItem()
            assertTrue(errorState is CharactersUiState.Error)
            assertEquals("boom", (errorState as CharactersUiState.Error).message)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `retry re-fetches after failure and succeeds`() = runTest(dispatcher) {
        val data = listOf(Character(1, "Rick", CharacterStatus.ALIVE, "https://x/1.png"))
        val repo = FakeRepository(
            results = listOf(Result.failure(RuntimeException("boom")), Result.success(data))
        )
        val vm = CharactersViewModel(repo)

        vm.uiState.test {
            assertEquals(CharactersUiState.Loading, awaitItem())
            assertTrue(awaitItem() is CharactersUiState.Error)

            vm.retry()
            assertEquals(CharactersUiState.Loading, awaitItem())
            assertEquals(CharactersUiState.Success(data), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    private class FakeRepository(
        result: Result<List<Character>>? = null,
        private val results: List<Result<List<Character>>> = listOfNotNull(result),
    ) : CharacterRepository {
        private var index = 0
        override suspend fun getCharacters(): List<Character> {
            val r = results[index.coerceAtMost(results.lastIndex)]
            index++
            return r.getOrThrow()
        }
    }
}
