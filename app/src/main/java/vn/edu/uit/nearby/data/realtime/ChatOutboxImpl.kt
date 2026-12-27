package vn.edu.uit.nearby.data.realtime

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.core.common.DomainError
import vn.edu.uit.nearby.core.common.IdempotencyKeyGenerator
import vn.edu.uit.nearby.core.storage.OutboxStorage
import vn.edu.uit.nearby.core.storage.TokenStorage
import vn.edu.uit.nearby.data.mapper.toRequest
import vn.edu.uit.nearby.data.remote.model.SendMessageRequest
import vn.edu.uit.nearby.di.ApplicationScope
import vn.edu.uit.nearby.domain.model.ChatMessage
import vn.edu.uit.nearby.domain.model.OutgoingContent
import vn.edu.uit.nearby.domain.model.OutgoingMessage
import vn.edu.uit.nearby.domain.repository.ChatOutbox
import vn.edu.uit.nearby.domain.repository.ChatRepository
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Sends one message at a time, oldest first, so they arrive in the order they were written. A lost
 * connection or a rate limit keeps the message waiting; any other refusal marks it as failed.
 */
@Singleton
class ChatOutboxImpl @Inject constructor(
    private val repository: ChatRepository,
    private val storage: OutboxStorage,
    private val tokenStorage: TokenStorage,
    private val ids: IdempotencyKeyGenerator,
    private val json: Json,
    @ApplicationScope private val scope: CoroutineScope
) : ChatOutbox {

    private val _messages = MutableStateFlow<List<OutgoingMessage>>(emptyList())
    override val messages: StateFlow<List<OutgoingMessage>> = _messages.asStateFlow()

    private val _sent = MutableSharedFlow<ChatMessage>(extraBufferCapacity = 16)
    override val sent: SharedFlow<ChatMessage> = _sent.asSharedFlow()

    private val wake = Channel<Unit>(Channel.CONFLATED)

    init {
        scope.launch {
            val saved = restore()
            _messages.update { current -> saved + current }
            launch { _messages.drop(1).collect { persist(it) } }
            if (_messages.value.isNotEmpty()) persist(_messages.value)
            wake.trySend(Unit)
            for (signal in wake) drain()
        }
    }

    override fun enqueue(conversationId: String, content: OutgoingContent) {
        _messages.update { it + OutgoingMessage(ids.generate(), conversationId, content) }
        resume()
    }

    override fun retry(clientMsgId: String) {
        _messages.update { list ->
            list.map { if (it.clientMsgId == clientMsgId) it.copy(failed = false, failure = null) else it }
        }
        resume()
    }

    override fun discard(clientMsgId: String) = _messages.update { list ->
        list.filterNot { it.clientMsgId == clientMsgId }
    }

    /** Tries again at once, for example when the connection is back. */
    fun resume() {
        wake.trySend(Unit)
    }

    /** On sign-out: the next account must not see or send these. */
    fun clear() {
        _messages.value = emptyList()
    }

    private suspend fun drain() {
        var backoff = FIRST_BACKOFF_MS
        while (true) {
            val next = _messages.value.firstOrNull { !it.failed } ?: return
            // The session ended without a sign-out: the next account must not send these.
            if (tokenStorage.getRefreshToken().isNullOrBlank()) return clear()
            when (val result = repository.sendMessage(next)) {
                is AppResult.Success -> {
                    _sent.emit(result.data)
                    discard(next.clientMsgId)
                    backoff = FIRST_BACKOFF_MS
                }
                is AppResult.Error -> when (val error = result.error) {
                    DomainError.Network -> {
                        withTimeoutOrNull(backoff) { wake.receive() }
                        backoff = (backoff * 2).coerceAtMost(MAX_BACKOFF_MS)
                    }
                    is DomainError.RateLimited -> delay((error.retryAfterSeconds ?: DEFAULT_RATE_LIMIT_SECONDS) * 1_000)
                    DomainError.Unauthenticated -> return
                    else -> _messages.update { list ->
                        list.map {
                            if (it.clientMsgId == next.clientMsgId) {
                                it.copy(failed = true, failure = formatSendFailure(error))
                            } else {
                                it
                            }
                        }
                    }
                }
            }
        }
    }

    private suspend fun restore(): List<OutgoingMessage> {
        val saved = storage.load() ?: return emptyList()
        return runCatching { json.decodeFromString<List<StoredMessage>>(saved) }
            .getOrDefault(emptyList())
            .mapNotNull { it.toDomain() }
    }

    private suspend fun persist(messages: List<OutgoingMessage>) = storage.save(
        messages.takeIf { it.isNotEmpty() }?.let { list ->
            json.encodeToString(list.map { StoredMessage(it.conversationId, it.toRequest(), it.failed) })
        }
    )

    private companion object {
        const val FIRST_BACKOFF_MS = 2_000L
        const val MAX_BACKOFF_MS = 30_000L
        const val DEFAULT_RATE_LIMIT_SECONDS = 30L
    }
}

private fun formatSendFailure(error: DomainError): String = when (error) {
    DomainError.ConversationClosed -> "Cuộc trò chuyện này không nhận tin nhắn nữa."
    DomainError.MessageTooLong -> "Tin nhắn dài quá 1.000 ký tự."
    DomainError.ImageInvalid -> "Ảnh không còn dùng được. Hãy chọn lại ảnh."
    else -> "Chưa gửi được."
}

@Serializable
private data class StoredMessage(
    val conversationId: String,
    val request: SendMessageRequest,
    val failed: Boolean
) {
    fun toDomain(): OutgoingMessage? {
        val content = when (request.type) {
            "TEXT" -> request.body?.let(OutgoingContent::Text)
            "IMAGE" -> request.imageIds?.let(OutgoingContent::Images)
            else -> request.point?.let { OutgoingContent.Location(it.latitude, it.longitude, it.placeName) }
        } ?: return null
        return OutgoingMessage(request.clientMsgId, conversationId, content, failed)
    }
}
