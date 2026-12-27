package vn.edu.uit.nearby.data.mapper

import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import vn.edu.uit.nearby.data.remote.model.ConversationDto
import vn.edu.uit.nearby.data.remote.model.MessageDto
import vn.edu.uit.nearby.data.remote.model.PointDto
import vn.edu.uit.nearby.data.remote.model.SendMessageRequest
import vn.edu.uit.nearby.domain.model.ChatImage
import vn.edu.uit.nearby.domain.model.ChatMessage
import vn.edu.uit.nearby.domain.model.Conversation
import vn.edu.uit.nearby.domain.model.ConversationListing
import vn.edu.uit.nearby.domain.model.ConversationPartner
import vn.edu.uit.nearby.domain.model.MessageContent
import vn.edu.uit.nearby.domain.model.OutgoingContent
import vn.edu.uit.nearby.domain.model.OutgoingMessage

private const val DELETED_USER = "Người dùng đã xoá"

internal fun ConversationDto.toDomain() = Conversation(
    id = id,
    listing = listing?.let {
        ConversationListing(it.id, it.title, it.status, it.priceVnd, it.coverThumbnailUrl)
    },
    counterpart = counterpart?.let {
        ConversationPartner(
            id = it.id,
            displayName = it.displayName?.takeIf { _ -> !it.deleted } ?: DELETED_USER,
            avatarUrl = it.avatarUrl,
            deleted = it.deleted
        )
    },
    lastMessagePreview = lastMessagePreview,
    lastMessageAt = lastMessageAt,
    unreadCount = unreadCount,
    sendOpen = sendOpen,
    closedNotice = closedNotice
)

internal fun MessageDto.toDomain() = ChatMessage(
    id = id,
    conversationId = conversationId,
    senderId = senderId,
    clientMsgId = clientMsgId,
    content = when {
        type == "SYSTEM" -> MessageContent.System(
            body = body.orEmpty(),
            transactionId = (system?.facts?.get("transactionId") as? JsonPrimitive)?.contentOrNull
        )
        location != null -> MessageContent.Location(location.latitude, location.longitude, location.placeName)
        images.isNotEmpty() -> MessageContent.Images(images.map { ChatImage(it.url, it.thumbnailUrl ?: it.url) })
        else -> MessageContent.Text(body.orEmpty())
    },
    createdAt = createdAt
)

internal fun OutgoingMessage.toRequest(): SendMessageRequest = when (content) {
    is OutgoingContent.Text -> SendMessageRequest(clientMsgId, type = "TEXT", body = content.body)
    is OutgoingContent.Images -> SendMessageRequest(clientMsgId, type = "IMAGE", imageIds = content.imageIds)
    is OutgoingContent.Location -> SendMessageRequest(
        clientMsgId,
        type = "LOCATION",
        point = PointDto(content.latitude, content.longitude, content.placeName)
    )
}
