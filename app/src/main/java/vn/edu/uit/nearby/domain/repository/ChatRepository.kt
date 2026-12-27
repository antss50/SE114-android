package vn.edu.uit.nearby.domain.repository

import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.domain.model.ChatMessage
import vn.edu.uit.nearby.domain.model.Conversation
import vn.edu.uit.nearby.domain.model.ConversationPage
import vn.edu.uit.nearby.domain.model.OutgoingMessage
import vn.edu.uit.nearby.domain.model.SyncPage

interface ChatRepository {
    /** Returns the existing conversation about this listing, or opens one with its seller. */
    suspend fun openConversation(listingId: String): AppResult<Conversation>
    suspend fun getConversations(cursor: String? = null): AppResult<ConversationPage>
    suspend fun getConversation(id: String): AppResult<Conversation>

    /** Oldest first. Without [beforeId] this is the newest page. */
    suspend fun getMessages(conversationId: String, beforeId: Long? = null): AppResult<List<ChatMessage>>
    suspend fun sendMessage(message: OutgoingMessage): AppResult<ChatMessage>
    suspend fun markRead(conversationId: String, lastReadMessageId: Long): AppResult<Unit>
    suspend fun sync(afterMessageId: Long): AppResult<SyncPage>

    /** Uploads one image and waits until the server accepts it. Returns the id to send in a message. */
    suspend fun uploadImage(conversationId: String, contentType: String, bytes: ByteArray): AppResult<String>

    companion object {
        const val MESSAGES_PER_PAGE = 30
    }
}
