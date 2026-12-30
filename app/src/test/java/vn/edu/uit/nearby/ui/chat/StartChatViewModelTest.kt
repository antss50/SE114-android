package vn.edu.uit.nearby.ui.chat

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.core.common.DomainError
import vn.edu.uit.nearby.data.repository.FakeChatRepository
import vn.edu.uit.nearby.data.repository.FakeTokenStorage

@OptIn(ExperimentalCoroutinesApi::class)
class StartChatViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @BeforeEach
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterEach
    fun tearDown() = Dispatchers.resetMain()

    private val chat = FakeChatRepository()

    private fun open(token: String? = "t"): StartChatViewModel {
        val viewModel = StartChatViewModel(chat, FakeTokenStorage(token))
        viewModel.open("l1")
        return viewModel
    }

    @Test
    fun `opens the conversation`() = runTest(dispatcher) {
        val viewModel = open()
        assertEquals(StartChatUiState.Opening, viewModel.uiState.value)
        advanceUntilIdle()
        assertEquals(StartChatUiState.Opened("c1"), viewModel.uiState.value)
    }

    @Test
    fun `a guest must sign in`() = runTest(dispatcher) {
        assertEquals(StartChatUiState.NeedsLogin, open(token = null).uiState.value)
    }

    @ParameterizedTest
    @MethodSource("failures")
    fun `explains each refusal`(error: DomainError, expected: StartChatUiState) = runTest(dispatcher) {
        chat.openResult = AppResult.Error(error)
        val viewModel = open()
        advanceUntilIdle()
        assertEquals(expected, viewModel.uiState.value)
    }

    companion object {
        @JvmStatic
        fun failures(): List<Array<Any>> = listOf(
            arrayOf(DomainError.TradingGateFailed(listOf("NO_VALID_AREA")), StartChatUiState.GateFailed(listOf("NO_VALID_AREA"))),
            arrayOf(DomainError.OutOfRange, StartChatUiState.Failed("Tin này ngoài khu vực của bạn.")),
            arrayOf(DomainError.ContactNotAllowed, StartChatUiState.Failed("Không thể liên hệ người dùng này.")),
            arrayOf(DomainError.NotFound("LISTING_NOT_FOUND", null), StartChatUiState.Failed("Tin này không còn nữa.")),
            arrayOf(DomainError.InvalidListingState(null, null), StartChatUiState.Failed("Tin không còn khả dụng."))
        )
    }
}
