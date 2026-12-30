package vn.edu.uit.nearby.data.realtime

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.core.common.DomainError
import vn.edu.uit.nearby.core.network.TokenRefresher
import vn.edu.uit.nearby.core.realtime.StompRefusedException
import vn.edu.uit.nearby.core.realtime.StompSocket
import vn.edu.uit.nearby.core.realtime.StompSubscriber
import vn.edu.uit.nearby.data.repository.CountingKeys
import vn.edu.uit.nearby.data.repository.FakeChatRepository
import vn.edu.uit.nearby.data.repository.FakeNotificationRepository
import vn.edu.uit.nearby.data.repository.FakeOutboxStorage
import vn.edu.uit.nearby.data.repository.FakeTokenStorage
import vn.edu.uit.nearby.data.repository.textMessage
import vn.edu.uit.nearby.domain.model.AuthTokens
import vn.edu.uit.nearby.domain.model.ChatEvent
import vn.edu.uit.nearby.domain.model.SyncPage
import vn.edu.uit.nearby.domain.model.UnreadBadges
import vn.edu.uit.nearby.fcm.PushRegistration
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class ChatConnectionTest {

    private class FakeSocket : StompSocket {
        val tokens = mutableListOf<String>()
        val queues = mutableMapOf<String, Channel<String>>()
        var failure: ((String) -> Exception?) = { null }

        override suspend fun use(accessToken: String, block: suspend (StompSubscriber) -> Unit) {
            tokens += accessToken
            failure(accessToken)?.let { throw it }
            queues.clear()
            block { destination ->
                Channel<String>(Channel.UNLIMITED).also { queues[destination] = it }.receiveAsFlow()
            }
        }

        fun push(queue: String, body: String) = queues.getValue("/user/queue/$queue").trySend(body)
        fun drop() = queues.values.forEach { it.close(IOException("lost")) }
    }

    private val socket = FakeSocket()
    private val tokens = FakeTokenStorage()
    private val refresher = mockk<TokenRefresher>()
    private val chat = FakeChatRepository()
    private val notifications = FakeNotificationRepository()
    private val push = mockk<PushRegistration>(relaxed = true)
    private val json = Json { ignoreUnknownKeys = true; explicitNulls = false }
    private val events = mutableListOf<ChatEvent>()

    private fun TestScope.connection(): ChatConnection {
        val outbox = ChatOutboxImpl(chat, FakeOutboxStorage(), tokens, CountingKeys(), json, backgroundScope)
        val connection =
            ChatConnection(socket, tokens, refresher, chat, notifications, outbox, push, json, backgroundScope)
        backgroundScope.launch { connection.events.collect { events += it } }
        connection.start()
        connection.onForeground()
        runCurrent()
        return connection
    }

    private fun message(id: Long) =
        """{"id":$id,"conversationId":"c1","senderId":"partner","type":"TEXT","body":"m$id","createdAt":"2026-12-27T03:00:00Z"}"""

    private fun receivedIds() = events.filterIsInstance<ChatEvent.MessageReceived>().map { it.message.id }

    @Test
    fun `delivers messages, receipts and badges`() = runTest {
        val connection = connection()
        assertTrue(connection.connected.value)

        socket.push("messages", message(5))
        socket.push("read-receipts", """{"conversationId":"c1","readerId":"partner","lastReadMessageId":4}""")
        socket.push("badges", """{"chatUnread":2,"notificationUnread":1}""")
        runCurrent()

        assertEquals(listOf(5L), receivedIds())
        assertTrue(ChatEvent.ReadByCounterpart("c1", "partner", 4) in events)
        assertEquals(UnreadBadges(2, 1), notifications.badges.value)
    }

    @Test
    fun `a frame it cannot read does not close the connection`() = runTest {
        connection()
        socket.push("messages", "{broken")
        socket.push("messages", message(5))
        runCurrent()

        assertEquals(listOf(5L), receivedIds())
        assertEquals(1, socket.tokens.size)
    }

    @Test
    fun `after a drop it fetches every missed page from the last received id`() = runTest {
        connection()
        socket.push("messages", message(5))
        runCurrent()
        chat.syncPages = { after ->
            AppResult.Success(if (after == 5L) SyncPage(listOf(textMessage(6)), true) else SyncPage(listOf(textMessage(7)), false))
        }

        socket.drop()
        runCurrent()
        advanceTimeBy(1_001)

        assertEquals(listOf(5L, 6L), chat.syncedAfter)
        assertEquals(listOf(5L, 6L, 7L), receivedIds())
        assertEquals(2, events.count { it == ChatEvent.Reconnected })
    }

    @Test
    fun `waits longer after each failure`() = runTest {
        socket.failure = { IOException("down") }
        connection()

        assertEquals(1, socket.tokens.size)
        advanceTimeBy(1_001)
        assertEquals(2, socket.tokens.size)
        advanceTimeBy(1_500)
        assertEquals(2, socket.tokens.size)
        advanceTimeBy(501)
        assertEquals(3, socket.tokens.size)
    }

    @Test
    fun `a refused token is refreshed before the next try`() = runTest {
        socket.failure = { if (it == "access-1") StompRefusedException(IOException()) else null }
        coEvery { refresher.refresh("access-1", false) } coAnswers {
            tokens.saveTokens("access-2", "", "r2")
            AppResult.Success(AuthTokens("Bearer", "access-2", "", "r2", ""))
        }
        val connection = connection()
        assertFalse(connection.connected.value)

        advanceTimeBy(1_001)

        assertEquals(listOf("access-1", "access-2"), socket.tokens)
        assertTrue(connection.connected.value)
    }

    @Test
    fun `an invalid checkpoint is forgotten and the connection stays`() = runTest {
        chat.syncPages = { AppResult.Error(DomainError.Unknown("INVALID_CURSOR")) }
        val connection = connection()
        socket.push("messages", message(5))
        runCurrent()
        socket.drop()
        runCurrent()
        advanceTimeBy(1_001)

        assertTrue(connection.connected.value)
        assertEquals(ChatEvent.Reconnected, events.last())
    }

    @Test
    fun `closes in the background and after sign-out`() = runTest {
        val connection = connection()
        connection.onBackground()
        runCurrent()
        assertFalse(connection.connected.value)

        connection.onForeground()
        runCurrent()
        assertTrue(connection.connected.value)

        notifications.setBadges(UnreadBadges(3, 3))
        tokens.clear()
        runCurrent()
        assertFalse(connection.connected.value)
        assertEquals(UnreadBadges(), notifications.badges.value)
    }

    @Test
    fun `registers the push token on sign-in and never connects a guest`() = runTest {
        tokens.clear()
        connection()
        assertTrue(socket.tokens.isEmpty())
        coVerify(exactly = 0) { push.register(any()) }

        tokens.saveTokens("access-9", "", "r")
        runCurrent()

        assertEquals(listOf("access-9"), socket.tokens)
        coVerify(exactly = 1) { push.register(any()) }
    }
}
