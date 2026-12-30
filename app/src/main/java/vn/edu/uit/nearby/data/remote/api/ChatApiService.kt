package vn.edu.uit.nearby.data.remote.api

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query
import vn.edu.uit.nearby.data.remote.model.ChatImageStatusDto
import vn.edu.uit.nearby.data.remote.model.ChatImageTicketDto
import vn.edu.uit.nearby.data.remote.model.ChatImageUploadRequest
import vn.edu.uit.nearby.data.remote.model.ConversationDto
import vn.edu.uit.nearby.data.remote.model.ConversationPageDto
import vn.edu.uit.nearby.data.remote.model.MarkReadRequest
import vn.edu.uit.nearby.data.remote.model.MessageDto
import vn.edu.uit.nearby.data.remote.model.OpenConversationRequest
import vn.edu.uit.nearby.data.remote.model.SendMessageRequest
import vn.edu.uit.nearby.data.remote.model.SyncDto

interface ChatApiService {

    @POST("api/v1/conversations")
    suspend fun openConversation(@Body request: OpenConversationRequest): ConversationDto

    @GET("api/v1/conversations")
    suspend fun getConversations(@Query("cursor") cursor: String? = null): ConversationPageDto

    @GET("api/v1/conversations/{id}")
    suspend fun getConversation(@Path("id") id: String): ConversationDto

    @GET("api/v1/conversations/{id}/messages")
    suspend fun getMessages(
        @Path("id") conversationId: String,
        @Query("before") before: Long? = null,
        @Query("limit") limit: Int
    ): List<MessageDto>

    @POST("api/v1/conversations/{id}/messages")
    suspend fun sendMessage(
        @Path("id") conversationId: String,
        @Body request: SendMessageRequest
    ): MessageDto

    @PUT("api/v1/conversations/{id}/read")
    suspend fun markRead(@Path("id") conversationId: String, @Body request: MarkReadRequest): Response<Unit>

    @GET("api/v1/conversations/sync")
    suspend fun sync(@Query("afterMessageId") afterMessageId: Long): SyncDto

    @POST("api/v1/chat-images/upload-url")
    suspend fun createImageUploadUrl(@Body request: ChatImageUploadRequest): ChatImageTicketDto

    @POST("api/v1/chat-images/{id}/complete")
    suspend fun completeImageUpload(@Path("id") imageId: String): ChatImageStatusDto

    @GET("api/v1/chat-images/{id}")
    suspend fun getImageStatus(@Path("id") imageId: String): ChatImageStatusDto
}
