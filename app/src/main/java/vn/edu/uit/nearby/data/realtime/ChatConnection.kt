package vn.edu.uit.nearby.data.realtime

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.core.common.DomainError
import vn.edu.uit.nearby.core.network.TokenRefresher
import vn.edu.uit.nearby.core.realtime.StompRefusedException
import vn.edu.uit.nearby.core.realtime.StompSocket
import vn.edu.uit.nearby.core.storage.TokenStorage
import vn.edu.uit.nearby.data.mapper.toDomain
import vn.edu.uit.nearby.data.remote.model.BadgesDto
import vn.edu.uit.nearby.data.remote.model.MessageDto
import vn.edu.uit.nearby.data.remote.model.ReadReceiptDto
import vn.edu.uit.nearby.di.ApplicationScope
import vn.edu.uit.nearby.domain.model.ChatEvent
import vn.edu.uit.nearby.domain.model.UnreadBadges
import vn.edu.uit.nearby.domain.repository.ChatRealtime
import vn.edu.uit.nearby.domain.repository.ChatRepository
import vn.edu.uit.nearby.domain.repository.NotificationRepository
import vn.edu.uit.nearby.fcm.PushRegistration
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.max

/**
 * Keeps one STOMP connection while a user is signed in and the app is on screen. It closes in the
 * background because the server sends no push to a user who is connected.
 *
 * Messages are sent over REST by the outbox, so only the queues the server pushes are subscribed.
 */
@Singleton
class ChatConnection @Inject constructor(
    private val socket: StompSocket,
    private val tokenStorage: TokenStorage,
    private val tokenRefresher: TokenRefresher,
    private val chat: ChatRepository,
    private val notifications: NotificationRepository,
    private val outbox: ChatOutboxImpl,
    private val pushRegistration: PushRegistration,
    private val json: Json,
    @ApplicationScope private val scope: CoroutineScope
) : ChatRealtime {

    private val _events = MutableSharedFlow<ChatEvent>(extraBufferCapacity = 64)
    override val events: SharedFlow<ChatEvent> = _events.asSharedFlow()

    private val _connected = MutableStateFlow(false)
    override val connected: StateFlow<Boolean> = _connected.asStateFlow()

    private val inForeground = MutableStateFlow(false)
    private val signedIn = tokenStorage.accessToken.map { it != null }.distinctUntilChanged()

    /**
     * Every message up to this id was received. It moves only while the connection is live and synced:
     * a message sent or loaded while offline may be newer than one that was missed.
     */
    private val checkpoint = MutableStateFlow(0L)

    fun start() {
        scope.launch {
            var wasSignedIn = false
            signedIn.collect { now ->
                if (now) {
                    pushRegistration.register()
                    outbox.resume()
                } else if (wasSignedIn) {
                    forgetAccount()
                }
                wasSignedIn = now
            }
        }
        scope.launch {
            combine(signedIn, inForeground) { user, visible -> user && visible }
                .distinctUntilChanged()
                .collectLatest { if (it) stayConnected() }
        }
    }

    fun onForeground() {
        inForeground.value = true
    }

    fun onBackground() {
        inForeground.value = false
    }

    override fun onHistoryLoaded(newestMessageId: Long) {
        checkpoint.compareAndSet(0L, newestMessageId)
    }

    private fun forgetAccount() {
        checkpoint.value = 0L
        outbox.clear()
        notifications.setBadges(UnreadBadges())
    }

    private suspend fun stayConnected() {
        var backoff = FIRST_BACKOFF_MS
        var refusedToken: String? = null
        while (true) {
            val token = usableToken(refusedToken)
            refusedToken = null
            if (token != null) {
                try {
                    socket.use(token) { subscriber ->
                        receive(subscriber::subscribe) { backoff = FIRST_BACKOFF_MS }
                    }
                } catch (e: CancellationException) {
                    // The library may cancel its own flows when the socket dies; only stop if we were cancelled.
                    if (!currentCoroutineContext().isActive) throw e
                } catch (_: StompRefusedException) {
                    refusedToken = token
                } catch (_: Exception) {
                    // Lost or unreachable: try again after the backoff.
                } finally {
                    _connected.value = false
                }
            }
            delay(backoff)
            backoff = (backoff * 2).coerceAtMost(MAX_BACKOFF_MS)
        }
    }

    /** The server refuses an expired token at CONNECT, so refresh it before, or after a refusal. */
    private suspend fun usableToken(refused: String?): String? {
        val current = tokenStorage.currentAccessToken() ?: return null
        if (current != refused && !tokenStorage.isAccessTokenExpiringSoon()) return current
        return when (val result = tokenRefresher.refresh(current, emitSessionExpiredOnMissingToken = false)) {
            is AppResult.Success -> result.data.accessToken
            is AppResult.Error -> null
        }
    }

    private suspend fun receive(
        subscribe: suspend (String) -> Flow<String>,
        onLive: () -> Unit
    ) = coroutineScope {
        val messages = subscribe("/user/queue/messages")
        val receipts = subscribe("/user/queue/read-receipts")
        val badges = subscribe("/user/queue/badges")

        val synced = MutableStateFlow(false)
        val newestLive = MutableStateFlow(0L)
        launch {
            messages.collectJson<MessageDto> { dto ->
                newestLive.value = max(newestLive.value, dto.id)
                if (synced.value) advance(dto.id)
                _events.emit(ChatEvent.MessageReceived(dto.toDomain()))
            }
            throw IOException("Connection closed")
        }
        launch {
            receipts.collectJson<ReadReceiptDto> {
                _events.emit(ChatEvent.ReadByCounterpart(it.conversationId, it.readerId, it.lastReadMessageId))
            }
        }
        launch {
            badges.collectJson<BadgesDto> {
                notifications.setBadges(UnreadBadges(it.chatUnread, it.notificationUnread))
            }
        }

        fetchMissedMessages()
        synced.value = true
        advance(newestLive.value)
        onLive()
        _connected.value = true
        _events.emit(ChatEvent.Reconnected)
        outbox.resume()
        notifications.refreshBadges()
    }

    /** Emits what was sent while the socket was down. Fails when the server cannot be reached. */
    private suspend fun fetchMissedMessages() {
        if (checkpoint.value == 0L) return
        do {
            val page = when (val result = chat.sync(checkpoint.value)) {
                is AppResult.Success -> result.data
                is AppResult.Error -> {
                    if (result.error is DomainError.Network) throw IOException("Sync failed")
                    // INVALID_CURSOR: open screens reload their newest page when they see Reconnected.
                    checkpoint.value = 0L
                    return
                }
            }
            page.messages.forEach { _events.emit(ChatEvent.MessageReceived(it)) }
            page.messages.lastOrNull()?.let { advance(it.id) }
        } while (page.hasMore && page.messages.isNotEmpty())
    }

    private fun advance(id: Long) {
        checkpoint.value = max(checkpoint.value, id)
    }

    private suspend inline fun <reified T> Flow<String>.collectJson(crossinline action: suspend (T) -> Unit) =
        collect { body ->
            // A frame this version cannot read must not close the connection.
            runCatching { json.decodeFromString<T>(body) }.getOrNull()?.let { action(it) }
        }

    private companion object {
        const val FIRST_BACKOFF_MS = 1_000L
        const val MAX_BACKOFF_MS = 30_000L
    }
}
