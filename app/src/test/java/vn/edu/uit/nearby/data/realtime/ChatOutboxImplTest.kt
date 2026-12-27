package vn.edu.uit.nearby.data.realtime

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.core.common.DomainError
import vn.edu.uit.nearby.data.repository.CountingKeys
import vn.edu.uit.nearby.data.repository.FakeChatRepository
import vn.edu.uit.nearby.data.repository.FakeOutboxStorage
import vn.edu.uit.nearby.data.repository.FakeTokenStorage
import vn.edu.uit.nearby.domain.model.OutgoingContent

@OptIn(ExperimentalCoroutinesApi::class)
class ChatOutboxImplTest {

    private val chat = FakeChatRepository()
    private val storage = FakeOutboxStorage()
    private val tokens = FakeTokenStorage()
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true; explicitNulls = false }

    private fun TestScope.outbox() =
        ChatOutboxImpl(chat, storage, tokens, CountingKeys(), json, backgroundScope).also { runCurrent() }

    private fun text(body: String) = OutgoingContent.Text(body)

    @Test
    fun `sends in the order written and empties the store`() = runTest {
        val outbox = outbox()

        outbox.enqueue("c1", text("a"))
        outbox.enqueue("c1", text("b"))
        runCurrent()

        assertEquals(listOf(text("a"), text("b")), chat.sent.map { it.content })
        assertTrue(outbox.messages.value.isEmpty())
        assertNull(storage.content)
    }

    @Test
    fun `a lost network resends the same message with the same id`() = runTest {
        val answer = chat.send
        chat.send = { AppResult.Error(DomainError.Network) }
        val outbox = outbox()
        outbox.enqueue("c1", text("a"))
        runCurrent()
        assertEquals(1, outbox.messages.value.size)

        chat.send = answer
        advanceTimeBy(2_001)

        assertEquals(listOf("key-1", "key-1"), chat.sent.map { it.clientMsgId })
        assertTrue(outbox.messages.value.isEmpty())
    }

    @Test
    fun `resume does not wait for the backoff`() = runTest {
        val answer = chat.send
        chat.send = { AppResult.Error(DomainError.Network) }
        val outbox = outbox()
        outbox.enqueue("c1", text("a"))
        runCurrent()
        val attempts = chat.sent.size

        chat.send = answer
        outbox.resume()
        runCurrent()

        assertEquals(attempts + 1, chat.sent.size)
        assertTrue(outbox.messages.value.isEmpty())
    }

    @Test
    fun `a rate limit waits as long as the server says`() = runTest {
        val answer = chat.send
        chat.send = { AppResult.Error(DomainError.RateLimited(20)) }
        val outbox = outbox()
        outbox.enqueue("c1", text("a"))
        runCurrent()
        chat.send = answer

        advanceTimeBy(19_000)
        assertEquals(1, chat.sent.size)
        advanceTimeBy(2_000)
        assertEquals(2, chat.sent.size)
    }

    @Test
    fun `a refused message fails, lets the next one through and can be retried`() = runTest {
        val answer = chat.send
        chat.send = { if (it.clientMsgId == "key-1") AppResult.Error(DomainError.ConversationClosed) else answer(it) }
        val outbox = outbox()
        outbox.enqueue("c1", text("a"))
        outbox.enqueue("c2", text("b"))
        runCurrent()

        val failed = outbox.messages.value.single()
        assertTrue(failed.failed)
        assertEquals("Cuộc trò chuyện này không nhận tin nhắn nữa.", failed.failure)

        chat.send = answer
        outbox.retry("key-1")
        runCurrent()
        assertTrue(outbox.messages.value.isEmpty())
    }

    @Test
    fun `unsent messages survive a restart`() = runTest {
        chat.send = { AppResult.Error(DomainError.Network) }
        outbox().enqueue("c1", OutgoingContent.Location(10.87, 106.8, "Cổng UIT"))
        runCurrent()

        val restarted = FakeChatRepository()
        ChatOutboxImpl(restarted, storage, tokens, CountingKeys(), json, backgroundScope)
        runCurrent()

        assertEquals("key-1", restarted.sent.single().clientMsgId)
        assertEquals(OutgoingContent.Location(10.87, 106.8, "Cổng UIT"), restarted.sent.single().content)
    }

    @Test
    fun `messages of an ended session are dropped, not sent`() = runTest {
        chat.send = { AppResult.Error(DomainError.Network) }
        outbox().enqueue("c1", text("a"))
        runCurrent()
        tokens.clear()

        val restarted = FakeChatRepository()
        val outbox = ChatOutboxImpl(restarted, storage, tokens, CountingKeys(), json, backgroundScope)
        runCurrent()

        assertTrue(restarted.sent.isEmpty())
        assertTrue(outbox.messages.value.isEmpty())
    }
}
