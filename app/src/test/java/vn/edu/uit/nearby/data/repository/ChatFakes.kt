package vn.edu.uit.nearby.data.repository

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.core.common.IdempotencyKeyGenerator
import vn.edu.uit.nearby.core.storage.OutboxStorage
import vn.edu.uit.nearby.core.storage.TokenStorage
import vn.edu.uit.nearby.domain.model.AppNotification
import vn.edu.uit.nearby.domain.model.ChatEvent
import vn.edu.uit.nearby.domain.model.ChatMessage
import vn.edu.uit.nearby.domain.model.Conversation
import vn.edu.uit.nearby.domain.model.ConversationListing
import vn.edu.uit.nearby.domain.model.ConversationPage
import vn.edu.uit.nearby.domain.model.ConversationPartner
import vn.edu.uit.nearby.domain.model.MessageContent
import vn.edu.uit.nearby.domain.model.NotificationPage
import vn.edu.uit.nearby.domain.model.NotificationPreferences
import vn.edu.uit.nearby.domain.model.OutgoingContent
import vn.edu.uit.nearby.domain.model.OutgoingMessage
import vn.edu.uit.nearby.domain.model.SyncPage
import vn.edu.uit.nearby.domain.model.UnreadBadges
import vn.edu.uit.nearby.domain.repository.ChatOutbox
import vn.edu.uit.nearby.domain.repository.ChatRealtime
import vn.edu.uit.nearby.domain.repository.ChatRepository
import vn.edu.uit.nearby.domain.repository.NotificationRepository

fun textMessage(id: Long, sender: String? = "partner", conversationId: String = "c1", clientMsgId: String? = null) =
    ChatMessage(id, conversationId, sender, clientMsgId, MessageContent.Text("m$id"), "2026-12-27T03:00:00Z")

fun conversation(id: String = "c1", sendOpen: Boolean = true) = Conversation(
    id = id,
    listing = ConversationListing("l1", "Xe đạp", "ACTIVE", 500_000, null),
    counterpart = ConversationPartner("partner", "Minh Trần", null, deleted = false),
    lastMessagePreview = null,
    lastMessageAt = null,
    unreadCount = 0,
    sendOpen = sendOpen,
    closedNotice = null
)

class FakeChatRepository : ChatRepository {
    var openResult: AppResult<Conversation> = AppResult.Success(conversation())
    var conversationResult: AppResult<Conversation> = AppResult.Success(conversation())
    var conversationPages: (String?) -> AppResult<ConversationPage> =
        { AppResult.Success(ConversationPage(listOf(conversation()), null)) }
    var messagePages: (Long?) -> AppResult<List<ChatMessage>> = { AppResult.Success(emptyList()) }
    var send: (OutgoingMessage) -> AppResult<ChatMessage> =
        { AppResult.Success(textMessage(100, "me", it.conversationId, it.clientMsgId)) }
    var syncPages: (Long) -> AppResult<SyncPage> = { AppResult.Success(SyncPage(emptyList(), false)) }
    var uploadResult: AppResult<String> = AppResult.Success("img-1")
    var readResult: AppResult<Unit> = AppResult.Success(Unit)

    val sent = mutableListOf<OutgoingMessage>()
    val read = mutableListOf<Long>()
    val syncedAfter = mutableListOf<Long>()

    override suspend fun openConversation(listingId: String) = openResult
    override suspend fun getConversations(cursor: String?) = conversationPages(cursor)
    override suspend fun getConversation(id: String) = conversationResult
    override suspend fun getMessages(conversationId: String, beforeId: Long?) = messagePages(beforeId)
    override suspend fun sendMessage(message: OutgoingMessage): AppResult<ChatMessage> {
        sent += message
        return send(message)
    }
    override suspend fun markRead(conversationId: String, lastReadMessageId: Long): AppResult<Unit> {
        read += lastReadMessageId
        return readResult
    }
    override suspend fun sync(afterMessageId: Long): AppResult<SyncPage> {
        syncedAfter += afterMessageId
        return syncPages(afterMessageId)
    }
    override suspend fun uploadImage(conversationId: String, contentType: String, bytes: ByteArray) = uploadResult
}

class FakeChatRealtime : ChatRealtime {
    override val events = MutableSharedFlow<ChatEvent>(extraBufferCapacity = 16)
    override val connected = MutableStateFlow(true)
    override fun onHistoryLoaded(newestMessageId: Long) = Unit
}

class FakeChatOutbox : ChatOutbox {
    override val messages = MutableStateFlow<List<OutgoingMessage>>(emptyList())
    override val sent = MutableSharedFlow<ChatMessage>(extraBufferCapacity = 16)
    val queued = mutableListOf<OutgoingContent>()
    override fun enqueue(conversationId: String, content: OutgoingContent) {
        queued += content
    }
    override fun retry(clientMsgId: String) = Unit
    override fun discard(clientMsgId: String) = Unit
}

class FakeNotificationRepository : NotificationRepository {
    override val badges = MutableStateFlow(UnreadBadges())
    var pages: (String?) -> AppResult<NotificationPage> = { AppResult.Success(NotificationPage(emptyList(), null)) }
    var commandResult: AppResult<Unit> = AppResult.Success(Unit)
    var preferencesResult: AppResult<NotificationPreferences> = AppResult.Success(preferences())
    var updateResult: ((NotificationPreferences) -> AppResult<NotificationPreferences>) =
        { AppResult.Success(it.copy(version = it.version + 1)) }
    val updates = mutableListOf<NotificationPreferences>()
    var badgeRefreshes = 0

    override suspend fun refreshBadges() {
        badgeRefreshes++
    }
    override fun setBadges(badges: UnreadBadges) {
        this.badges.value = badges
    }
    override suspend fun getNotifications(cursor: String?) = pages(cursor)
    override suspend fun markRead(id: String) = commandResult
    override suspend fun markAllRead() = commandResult
    override suspend fun getPreferences() = preferencesResult
    override suspend fun updatePreferences(preferences: NotificationPreferences): AppResult<NotificationPreferences> {
        updates += preferences
        return updateResult(preferences)
    }
    override suspend fun registerDevice(fcmToken: String) = commandResult
}

fun preferences(version: Int = 1) = NotificationPreferences(
    chatPush = true,
    tradePush = true,
    keywordAlertPush = true,
    marketingPush = false,
    systemPush = true,
    quietHoursEnabled = true,
    quietHoursStart = "22:00",
    quietHoursEnd = "07:00",
    timeZone = "Asia/Ho_Chi_Minh",
    marketingConsentGranted = false,
    version = version
)

fun notification(id: String, read: Boolean = false) =
    AppNotification(id, "OFFER_RECEIVED", "TRADE", "Đề nghị mới", "…", "app://transactions/t1", read, "2026-12-27T03:00:00Z")

class FakeTokenStorage(token: String? = "access-1") : TokenStorage {
    override val accessToken = MutableStateFlow(token)
    var refreshToken: String? = token?.let { "refresh" }
    var expiringSoon = false
    override fun currentAccessToken() = accessToken.value
    override fun currentAccessTokenExpiresAt(): String? = null
    override fun isAccessTokenExpiringSoon(thresholdSeconds: Long, nowEpochMs: Long) = expiringSoon
    override suspend fun saveTokens(accessToken: String, accessTokenExpiresAt: String, refreshToken: String) {
        this.refreshToken = refreshToken
        this.accessToken.value = accessToken
    }
    override suspend fun getRefreshToken() = refreshToken
    override suspend fun clear() {
        refreshToken = null
        accessToken.value = null
    }
}

class FakeOutboxStorage(var content: String? = null) : OutboxStorage {
    override suspend fun load() = content
    override suspend fun save(content: String?) {
        this.content = content
    }
}

class CountingKeys : IdempotencyKeyGenerator {
    private var next = 1
    override fun generate() = "key-${next++}"
}
