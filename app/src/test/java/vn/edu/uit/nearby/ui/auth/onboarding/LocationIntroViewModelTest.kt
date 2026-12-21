package vn.edu.uit.nearby.ui.auth.onboarding

import app.cash.turbine.test
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import vn.edu.uit.nearby.data.repository.FakeUserAccountRepository
import vn.edu.uit.nearby.domain.usecase.account.GetLocationConsentUseCase
import vn.edu.uit.nearby.domain.usecase.account.GrantLocationConsentUseCase

@OptIn(ExperimentalCoroutinesApi::class)
class LocationIntroViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var accountRepo: FakeUserAccountRepository

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        accountRepo = FakeUserAccountRepository()
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `accepting consent grants location consent and requests Android permission`() = runTest {
        val vm = LocationIntroViewModel(
            getLocationConsentUseCase = GetLocationConsentUseCase(accountRepo),
            grantLocationConsentUseCase = GrantLocationConsentUseCase(accountRepo)
        )
        advanceUntilIdle()

        vm.events.test {
            vm.acceptConsent()
            advanceUntilIdle()

            assertTrue(vm.uiState.value.granted)
            assertEquals(LocationIntroEvent.RequestLocationPermission, awaitItem())
        }
    }
}

