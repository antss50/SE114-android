package vn.edu.uit.nearby.domain.repository

import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import vn.edu.uit.nearby.domain.model.ChatEvent

/** What the server pushes while the app is open. REST stays the source of truth. */
interface ChatRealtime {
    val events: SharedFlow<ChatEvent>
    val connected: StateFlow<Boolean>

    /** Tells where the history on screen ends, so the first reconnect knows what may be missing. */
    fun onHistoryLoaded(newestMessageId: Long)
}
