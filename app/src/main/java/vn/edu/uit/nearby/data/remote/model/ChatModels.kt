package vn.edu.uit.nearby.data.remote.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

// Chat API (backend docs/api/chat-api.md and chat-stomp.md).

@Serializable
data class OpenConversationRequest(val listingId: String)

@Serializable
data class ConversationDto(
    val id: String,
    val listing: ConversationListingDto? = null,
    val counterpart: ConversationPartnerDto? = null,
    val lastMessagePreview: String? = null,
    val lastMessageAt: String? = null,
    val unreadCount: Int = 0,
    val sendOpen: Boolean = true,
    val closedNotice: String? = null
)

@Serializable
data class ConversationListingDto(
    val id: String,
    val title: String,
    val status: String,
    val priceVnd: Long = 0,
    val coverThumbnailUrl: String? = null
)

@Serializable
data class ConversationPartnerDto(
    val id: String,
    val displayName: String? = null,
    val avatarUrl: String? = null,
    val deleted: Boolean = false
)

@Serializable
data class ConversationPageDto(
    val items: List<ConversationDto> = emptyList(),
    val nextCursor: String? = null,
    val hasMore: Boolean = false
)

@Serializable
data class MessageDto(
    val id: Long,
    val conversationId: String,
    val senderId: String? = null,
    val type: String,
    val body: String? = null,
    val images: List<MessageImageDto> = emptyList(),
    val location: PointDto? = null,
    val system: SystemDto? = null,
    val clientMsgId: String? = null,
    val createdAt: String
)

@Serializable
data class MessageImageDto(val url: String, val thumbnailUrl: String? = null)

@Serializable
data class PointDto(val latitude: Double, val longitude: Double, val placeName: String)

@Serializable
data class SystemDto(val kind: String? = null, val facts: JsonObject? = null)

@Serializable
data class SendMessageRequest(
    val clientMsgId: String,
    val type: String,
    val body: String? = null,
    val imageIds: List<String>? = null,
    val point: PointDto? = null
)

@Serializable
data class MarkReadRequest(val lastReadMessageId: Long)

@Serializable
data class SyncDto(val messages: List<MessageDto> = emptyList(), val hasMore: Boolean = false)

@Serializable
data class ReadReceiptDto(val conversationId: String, val readerId: String, val lastReadMessageId: Long)

@Serializable
data class ChatImageUploadRequest(val conversationId: String, val contentType: String, val sizeBytes: Long)

@Serializable
data class ChatImageTicketDto(val imageId: String, val uploadUrl: String, val contentType: String)

@Serializable
data class ChatImageStatusDto(val imageId: String, val status: String, val rejectReason: String? = null)
