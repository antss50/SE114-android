package vn.edu.uit.nearby.data.repository

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.delay
import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.core.common.DomainError
import vn.edu.uit.nearby.core.common.map
import vn.edu.uit.nearby.core.network.PresignedUploader
import vn.edu.uit.nearby.data.mapper.ErrorMapper
import vn.edu.uit.nearby.data.mapper.toDomain
import vn.edu.uit.nearby.data.mapper.toRequest
import vn.edu.uit.nearby.data.remote.api.ChatApiService
import vn.edu.uit.nearby.data.remote.model.ChatImageUploadRequest
import vn.edu.uit.nearby.data.remote.model.MarkReadRequest
import vn.edu.uit.nearby.data.remote.model.OpenConversationRequest
import vn.edu.uit.nearby.di.IoDispatcher
import vn.edu.uit.nearby.domain.model.ConversationPage
import vn.edu.uit.nearby.domain.model.OutgoingMessage
import vn.edu.uit.nearby.domain.model.SyncPage
import vn.edu.uit.nearby.domain.repository.ChatRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ChatRepositoryImpl @Inject constructor(
    private val api: ChatApiService,
    private val uploader: PresignedUploader,
    private val errorMapper: ErrorMapper,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : ChatRepository {

    override suspend fun openConversation(listingId: String) = call {
        api.openConversation(OpenConversationRequest(listingId)).toDomain()
    }

    override suspend fun getConversations(cursor: String?) = call {
        val page = api.getConversations(cursor)
        ConversationPage(page.items.map { it.toDomain() }, page.nextCursor.takeIf { page.hasMore })
    }

    override suspend fun getConversation(id: String) = call { api.getConversation(id).toDomain() }

    override suspend fun getMessages(conversationId: String, beforeId: Long?) = call {
        api.getMessages(conversationId, beforeId, ChatRepository.MESSAGES_PER_PAGE).map { it.toDomain() }
    }

    override suspend fun sendMessage(message: OutgoingMessage) = call {
        api.sendMessage(message.conversationId, message.toRequest()).toDomain()
    }

    override suspend fun markRead(conversationId: String, lastReadMessageId: Long) = call {
        api.markRead(conversationId, MarkReadRequest(lastReadMessageId)).requireSuccess()
    }

    override suspend fun sync(afterMessageId: Long) = call {
        val page = api.sync(afterMessageId)
        SyncPage(page.messages.map { it.toDomain() }, page.hasMore)
    }

    override suspend fun uploadImage(
        conversationId: String,
        contentType: String,
        bytes: ByteArray
    ): AppResult<String> {
        val type = PresignedUploader.normalizeContentType(contentType)
        if (!PresignedUploader.isAllowedImage(type, bytes.size.toLong())) {
            return AppResult.Error(DomainError.InvalidImage)
        }
        val ticket = when (
            val result = call { api.createImageUploadUrl(ChatImageUploadRequest(conversationId, type, bytes.size.toLong())) }
        ) {
            is AppResult.Success -> result.data
            is AppResult.Error -> return result
        }
        val upload = uploader.uploadBytes(ticket.uploadUrl, bytes, mapOf("Content-Type" to ticket.contentType))
        if (upload is AppResult.Error) return upload
        return when (val status = call { awaitProcessed(ticket.imageId) }) {
            is AppResult.Success ->
                if (status.data == "READY") status.map { ticket.imageId } else AppResult.Error(DomainError.ImageInvalid)
            is AppResult.Error -> status
        }
    }

    private suspend fun awaitProcessed(imageId: String): String {
        var status = api.completeImageUpload(imageId).status
        repeat(MAX_STATUS_CHECKS) {
            if (status != "UPLOADING") return status
            delay(STATUS_INTERVAL_MS)
            status = api.getImageStatus(imageId).status
        }
        return status
    }

    private suspend fun <T> call(block: suspend () -> T): AppResult<T> = apiCall(ioDispatcher, errorMapper, block)

    private companion object {
        const val MAX_STATUS_CHECKS = 20
        const val STATUS_INTERVAL_MS = 1_000L
    }
}
