package vn.edu.uit.nearby.ui.chat.list

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.core.common.DomainError
import vn.edu.uit.nearby.data.repository.FakeChatRealtime
import vn.edu.uit.nearby.data.repository.FakeChatRepository
import vn.edu.uit.nearby.data.repository.conversation
import vn.edu.uit.nearby.data.repository.textMessage
import vn.edu.uit.nearby.domain.model.ChatEvent
import vn.edu.uit.nearby.domain.model.ConversationPage

@OptIn(ExperimentalCoroutinesApi::class)
class ConversationListViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @BeforeEach
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterEach
    fun tearDown() = Dispatchers.resetMain()

    private val chat = FakeChatRepository()
    private val realtime = FakeChatRealtime()

    private fun page(vararg ids: String, next: String? = null) =
        AppResult.Success(ConversationPage(ids.map { conversation(it) }, next))

    @Test
    fun `loads pages, then keeps the older ones when a message moves a conversation up`() = runTest(dispatcher) {
        chat.conversationPages = { cursor -> if (cursor == null) page("a", "b", next = "p2") else page("c") }
        val viewModel = ConversationListViewModel(chat, realtime)
        viewModel.refresh()
        runCurrent()
        viewModel.loadMore()
        runCurrent()
        assertEquals(listOf("a", "b", "c"), viewModel.uiState.value.items.map { it.id })

        chat.conversationPages = { page("c", "a", next = "p2") }
        realtime.events.emit(ChatEvent.MessageReceived(textMessage(1)))
        advanceTimeBy(500)

        assertEquals(listOf("c", "a", "b"), viewModel.uiState.value.items.map { it.id })
        viewModel.viewModelScope.cancel()
    }

    @Test
    fun `shows the error`() = runTest(dispatcher) {
        chat.conversationPages = { AppResult.Error(DomainError.NotFound("CONVERSATION_NOT_FOUND", null)) }
        val viewModel = ConversationListViewModel(chat, realtime)
        viewModel.refresh()
        runCurrent()
        assertEquals("Không tìm thấy cuộc trò chuyện.", viewModel.uiState.value.error)
        viewModel.viewModelScope.cancel()
    }
}
