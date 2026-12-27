package vn.edu.uit.nearby.domain.model

data class Conversation(
    val id: String,
    val listing: ConversationListing?,
    val counterpart: ConversationPartner?,
    val lastMessagePreview: String?,
    val lastMessageAt: String?,
    val unreadCount: Int,
    val sendOpen: Boolean,
    val closedNotice: String?
)

data class ConversationListing(
    val id: String,
    val title: String,
    val status: String,
    val priceVnd: Long,
    val coverThumbnailUrl: String?
)

data class ConversationPartner(
    val id: String,
    val displayName: String,
    val avatarUrl: String?,
    val deleted: Boolean
)

data class ConversationPage(val items: List<Conversation>, val nextCursor: String?)

/** [id] grows with every message of every conversation, so it is both the order and the sync checkpoint. */
data class ChatMessage(
    val id: Long,
    val conversationId: String,
    /** Null for a system message. */
    val senderId: String?,
    val clientMsgId: String?,
    val content: MessageContent,
    val createdAt: String
)

sealed interface MessageContent {
    data class Text(val body: String) : MessageContent
    data class Images(val images: List<ChatImage>) : MessageContent
    data class Location(val latitude: Double, val longitude: Double, val placeName: String) : MessageContent

    /** A trade step written by the server. [transactionId] opens the trade when it is present. */
    data class System(val body: String, val transactionId: String?) : MessageContent
}

data class ChatImage(val url: String, val thumbnailUrl: String)

data class SyncPage(val messages: List<ChatMessage>, val hasMore: Boolean)

/** A message waiting to reach the server. The same [clientMsgId] is stored once, so it is safe to resend. */
data class OutgoingMessage(
    val clientMsgId: String,
    val conversationId: String,
    val content: OutgoingContent,
    /** The server refused it: it is not resent until the user asks. */
    val failed: Boolean = false,
    val failure: String? = null
)

sealed interface OutgoingContent {
    data class Text(val body: String) : OutgoingContent
    data class Images(val imageIds: List<String>) : OutgoingContent
    data class Location(val latitude: Double, val longitude: Double, val placeName: String) : OutgoingContent
}

/** Limits from docs/api/chat-api.md. */
object ChatLimits {
    const val MAX_TEXT = 1_000
    const val MAX_IMAGES = 5
    const val MAX_PLACE_NAME = 100
    private val VIETNAM_LATITUDES = 8.0..23.5
    private val VIETNAM_LONGITUDES = 102.0..117.5

    fun isInVietnam(latitude: Double, longitude: Double): Boolean =
        latitude in VIETNAM_LATITUDES && longitude in VIETNAM_LONGITUDES
}

data class UnreadBadges(val chat: Int = 0, val notifications: Int = 0)

sealed interface ChatEvent {
    data class MessageReceived(val message: ChatMessage) : ChatEvent
    data class ReadByCounterpart(val conversationId: String, val readerId: String, val lastReadMessageId: Long) : ChatEvent

    /** The socket is live again and missed messages were already sent as [MessageReceived]. */
    data object Reconnected : ChatEvent
}
