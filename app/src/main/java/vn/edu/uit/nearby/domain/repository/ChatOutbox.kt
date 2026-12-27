package vn.edu.uit.nearby.domain.repository

import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import vn.edu.uit.nearby.domain.model.ChatMessage
import vn.edu.uit.nearby.domain.model.OutgoingContent
import vn.edu.uit.nearby.domain.model.OutgoingMessage

/** Messages not yet stored by the server. They survive leaving the screen, losing the network and a restart. */
interface ChatOutbox {
    val messages: StateFlow<List<OutgoingMessage>>
    val sent: SharedFlow<ChatMessage>
    fun enqueue(conversationId: String, content: OutgoingContent)
    fun retry(clientMsgId: String)
    fun discard(clientMsgId: String)
}
