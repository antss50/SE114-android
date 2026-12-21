package vn.edu.uit.nearby.ui.home

import app.cash.turbine.test
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import vn.edu.uit.nearby.data.repository.FakeAuthRepository
import vn.edu.uit.nearby.domain.usecase.auth.FetchProfileUseCase
import vn.edu.uit.nearby.domain.usecase.auth.ObserveCachedProfileUseCase

@OptIn(ExperimentalCoroutinesApi::class)
class HomeStubViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var repo: FakeAuthRepository

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        repo = FakeAuthRepository()
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `fetches profile when cache is empty and emits to uiState`() = runTest(testDispatcher) {
        val viewModel = HomeStubViewModel(
            observeCachedProfileUseCase = ObserveCachedProfileUseCase(repo),
            fetchProfileUseCase = FetchProfileUseCase(repo)
        )

        viewModel.uiState.test {
            awaitItem()
            testDispatcher.scheduler.advanceUntilIdle()
            val updated = awaitItem()
            assertEquals("An Nguyễn", updated.profile?.displayName)
        }
    }
}

