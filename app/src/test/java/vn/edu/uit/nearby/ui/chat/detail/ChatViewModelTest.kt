package vn.edu.uit.nearby.ui.chat.detail

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.core.common.DomainError
import vn.edu.uit.nearby.data.repository.FakeAuthRepository
import vn.edu.uit.nearby.data.repository.FakeChatOutbox
import vn.edu.uit.nearby.data.repository.FakeChatRealtime
import vn.edu.uit.nearby.data.repository.FakeChatRepository
import vn.edu.uit.nearby.data.repository.FakeListingRepository
import vn.edu.uit.nearby.data.repository.FakeTransactionRepository
import vn.edu.uit.nearby.data.repository.conversation
import vn.edu.uit.nearby.data.repository.textMessage
import vn.edu.uit.nearby.domain.model.ChatEvent
import vn.edu.uit.nearby.domain.model.ChatImage
import vn.edu.uit.nearby.domain.model.ListingActions
import vn.edu.uit.nearby.domain.model.MessageContent
import vn.edu.uit.nearby.domain.model.OutgoingContent
import vn.edu.uit.nearby.domain.model.OutgoingMessage
import vn.edu.uit.nearby.domain.usecase.auth.ObserveCachedProfileUseCase

@OptIn(ExperimentalCoroutinesApi::class)
class ChatViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @BeforeEach
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterEach
    fun tearDown() = Dispatchers.resetMain()

    private val chat = FakeChatRepository()
    private val outbox = FakeChatOutbox()
    private val realtime = FakeChatRealtime()
    private val listings = FakeListingRepository()
    private val transactions = FakeTransactionRepository()
    private var started: ChatViewModel? = null

    /** The screen polls and listens for ever, so stop it before runTest waits for idle. */
    private fun chatTest(body: suspend TestScope.() -> Unit) = runTest(dispatcher) {
        try {
            body()
        } finally {
            started?.viewModelScope?.cancel()
        }
    }

    private fun TestScope.start(): ChatViewModel {
        val viewModel = ChatViewModel(
            chat, outbox, realtime, listings, transactions, ObserveCachedProfileUseCase(FakeAuthRepository())
        )
        started = viewModel
        viewModel.start("c1")
        runCurrent()
        return viewModel
    }

    private val ChatViewModel.state get() = uiState.value
    private fun ChatViewModel.ids() = state.messages.map { it.id }

    @Test
    fun `loads the header and the newest page`() = chatTest {
        chat.messagePages = { AppResult.Success(listOf(textMessage(1), textMessage(2, "me"))) }

        val viewModel = start()

        assertFalse(viewModel.state.loading)
        assertEquals("Minh Trần", viewModel.state.conversation?.counterpart?.displayName)
        assertEquals(listOf(1L, 2L), viewModel.ids())
        assertFalse(viewModel.state.hasOlder)
        assertEquals(listOf(false, true), viewModel.state.messages.map(viewModel.state::isMine))
    }

    @Test
    fun `a missing conversation shows the error`() = chatTest {
        chat.conversationResult = AppResult.Error(DomainError.NotFound("CONVERSATION_NOT_FOUND", null))

        assertEquals("Không tìm thấy cuộc trò chuyện.", start().state.loadError)
    }

    @Test
    fun `older pages go in front`() = chatTest {
        chat.messagePages = { before ->
            AppResult.Success(if (before == null) (31L..60L).map { textMessage(it) } else (1L..30L).map { textMessage(it) })
        }
        val viewModel = start()
        assertTrue(viewModel.state.hasOlder)

        viewModel.loadOlder()
        runCurrent()

        assertEquals((1L..60L).toList(), viewModel.ids())
    }

    @Test
    fun `live messages are ordered by id and shown once`() = chatTest {
        chat.messagePages = { AppResult.Success(listOf(textMessage(1))) }
        val viewModel = start()

        listOf(3L, 2L, 3L).forEach { realtime.events.emit(ChatEvent.MessageReceived(textMessage(it))) }
        realtime.events.emit(ChatEvent.MessageReceived(textMessage(9, conversationId = "other")))
        runCurrent()

        assertEquals(listOf(1L, 2L, 3L), viewModel.ids())
    }

    @Test
    fun `marks messages read only while visible`() = chatTest {
        chat.messagePages = { AppResult.Success(listOf(textMessage(1))) }
        val viewModel = start()
        assertTrue(chat.read.isEmpty())

        val screen = launch { viewModel.whileVisible() }
        runCurrent()
        realtime.events.emit(ChatEvent.MessageReceived(textMessage(2)))
        runCurrent()
        screen.cancel()
        runCurrent()
        realtime.events.emit(ChatEvent.MessageReceived(textMessage(3)))
        runCurrent()

        assertEquals(listOf(1L, 2L), chat.read)
    }

    @Test
    fun `polls while the socket is down`() = chatTest {
        realtime.connected.value = false
        val viewModel = start()
        val screen = launch { viewModel.whileVisible() }
        chat.messagePages = { AppResult.Success(listOf(textMessage(1))) }

        advanceTimeBy(10_001)

        assertEquals(listOf(1L), viewModel.ids())
        screen.cancel()
    }

    @Test
    fun `sends images then text and clears the composer`() = chatTest {
        val viewModel = start()
        viewModel.addImage("content://1", "image/jpeg", ByteArray(3))
        assertFalse(viewModel.state.canSend)
        runCurrent()
        viewModel.onDraftChange("  Còn hàng không?  ")

        viewModel.send()

        assertEquals(listOf(OutgoingContent.Images(listOf("img-1")), OutgoingContent.Text("Còn hàng không?")), outbox.queued)
        assertEquals("", viewModel.state.draft)
        assertTrue(viewModel.state.images.isEmpty())
    }

    @Test
    fun `text over the limit cannot be sent`() = chatTest {
        val viewModel = start()
        viewModel.onDraftChange("a".repeat(1_001))
        viewModel.send()
        assertTrue(outbox.queued.isEmpty())
    }

    @Test
    fun `a failed upload can be retried`() = chatTest {
        chat.uploadResult = AppResult.Error(DomainError.ImageInvalid)
        val viewModel = start()
        viewModel.addImage("content://1", "image/jpeg", ByteArray(3))
        runCurrent()
        assertEquals("Ảnh không hợp lệ. Hãy chọn ảnh khác.", viewModel.state.images.single().error)

        chat.uploadResult = AppResult.Success("img-2")
        viewModel.retryImage(viewModel.state.images.single().localId)
        runCurrent()
        assertEquals("img-2", viewModel.state.images.single().imageId)
    }

    @Test
    fun `a meeting point must be in Vietnam`() = chatTest {
        val viewModel = start()
        viewModel.openPlacePicker()
        viewModel.sendPlace(48.85, 2.35, "Paris")
        assertTrue(outbox.queued.isEmpty())
        assertTrue(viewModel.state.pickingPlace)

        viewModel.sendPlace(10.87, 106.8, " Cổng UIT ")
        assertEquals(listOf<OutgoingContent>(OutgoingContent.Location(10.87, 106.8, "Cổng UIT")), outbox.queued)
        assertFalse(viewModel.state.pickingPlace)
    }

    @Test
    fun `a refusal reloads whether the conversation is open`() = chatTest {
        val viewModel = start()
        chat.conversationResult = AppResult.Success(conversation(sendOpen = false))

        outbox.messages.value = listOf(OutgoingMessage("k", "c1", OutgoingContent.Text("a"), failed = true))
        runCurrent()

        assertEquals(false, viewModel.state.conversation?.sendOpen)
        assertEquals(1, viewModel.state.pending.size)
    }

    @Test
    fun `an expired image link is fetched again once`() = chatTest {
        val old = textMessage(5).copy(content = MessageContent.Images(listOf(ChatImage("old", "old"))))
        val fresh = old.copy(content = MessageContent.Images(listOf(ChatImage("new", "new"))))
        val requests = mutableListOf<Long?>()
        chat.messagePages = { before ->
            requests += before
            AppResult.Success(listOf(if (before == null) old else fresh))
        }
        val viewModel = start()

        repeat(2) {
            viewModel.onImageFailed(5, "old")
            runCurrent()
        }

        assertEquals(listOf(null, 6L), requests)
        assertEquals(fresh, viewModel.state.messages.single())
    }

    @Test
    fun `keeps the furthest read receipt`() = chatTest {
        val viewModel = start()
        realtime.events.emit(ChatEvent.ReadByCounterpart("c1", "partner", 8))
        realtime.events.emit(ChatEvent.ReadByCounterpart("c1", "partner", 5))
        runCurrent()
        assertEquals(8L, viewModel.state.readByCounterpart)
    }

    @Test
    fun `only the owner may sell, and a reservation opens the trade`() = chatTest {
        assertFalse(start().state.isSeller)
        started?.viewModelScope?.cancel()
        val detail = (listings.detailResult as AppResult.Success).data
        listings.detailResult = AppResult.Success(detail.copy(actions = ListingActions(ownListing = true)))

        val viewModel = start()
        assertTrue(viewModel.state.isSeller)
        viewModel.reserve()
        runCurrent()

        assertEquals(listOf("reserve l1 partner"), transactions.calls)
        assertEquals("tx-1", viewModel.state.openTransactionId)
    }

    @Test
    fun `a refused sale shows why`() = chatTest {
        transactions.commandResult = AppResult.Error(DomainError.Unknown("NOT_A_CHAT_PARTNER"))
        val viewModel = start()
        viewModel.markSold()
        runCurrent()
        assertEquals("Người này chưa nhắn tin về tin đăng của bạn.", viewModel.state.message)
    }
}
