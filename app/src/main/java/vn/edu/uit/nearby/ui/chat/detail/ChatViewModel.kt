package vn.edu.uit.nearby.ui.chat.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.domain.model.ChatEvent
import vn.edu.uit.nearby.domain.model.ChatLimits
import vn.edu.uit.nearby.domain.model.ChatMessage
import vn.edu.uit.nearby.domain.model.Conversation
import vn.edu.uit.nearby.domain.model.OutgoingContent
import vn.edu.uit.nearby.domain.model.OutgoingMessage
import vn.edu.uit.nearby.domain.model.TransactionDetail
import vn.edu.uit.nearby.domain.repository.ChatOutbox
import vn.edu.uit.nearby.domain.repository.ChatRealtime
import vn.edu.uit.nearby.domain.repository.ChatRepository
import vn.edu.uit.nearby.domain.repository.ListingRepository
import vn.edu.uit.nearby.domain.repository.TransactionRepository
import vn.edu.uit.nearby.domain.usecase.auth.ObserveCachedProfileUseCase
import vn.edu.uit.nearby.ui.chat.formatChatError
import vn.edu.uit.nearby.ui.transaction.formatTransactionError
import java.util.UUID
import javax.inject.Inject

/** An image picked for the next message. It can be sent once [imageId] is known. */
data class ImageDraft(
    val localId: String,
    val previewUri: String,
    val imageId: String? = null,
    val error: String? = null
) {
    val uploading: Boolean get() = imageId == null && error == null
}

data class ChatUiState(
    val loading: Boolean = true,
    val loadError: String? = null,
    val conversation: Conversation? = null,
    /** Oldest first. */
    val messages: List<ChatMessage> = emptyList(),
    val pending: List<OutgoingMessage> = emptyList(),
    val hasOlder: Boolean = false,
    val loadingOlder: Boolean = false,
    val myUserId: String? = null,
    /** The counterpart has read my messages up to this id. */
    val readByCounterpart: Long = 0,
    val online: Boolean = false,
    val draft: String = "",
    val images: List<ImageDraft> = emptyList(),
    val pickingPlace: Boolean = false,
    /** The caller owns the listing, so they may reserve it or mark it sold here. */
    val isSeller: Boolean = false,
    val listingStatus: String? = null,
    val trading: Boolean = false,
    val openTransactionId: String? = null,
    val message: String? = null
) {
    val canSend: Boolean
        get() = conversation?.sendOpen == true && images.none { it.uploading } &&
            draft.length <= ChatLimits.MAX_TEXT && (draft.isNotBlank() || images.any { it.imageId != null })

    fun isMine(message: ChatMessage): Boolean {
        val sender = message.senderId ?: return false
        return if (myUserId != null) sender == myUserId else sender != conversation?.counterpart?.id
    }
}

/** A18: one conversation. Text, images and a meeting point go out through the outbox. */
@HiltViewModel
class ChatViewModel @Inject constructor(
    private val chat: ChatRepository,
    private val outbox: ChatOutbox,
    private val realtime: ChatRealtime,
    private val listings: ListingRepository,
    private val transactions: TransactionRepository,
    observeProfile: ObserveCachedProfileUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(ChatUiState())
    val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

    private var conversationId: String? = null
    private val draftBytes = mutableMapOf<String, Pair<String, ByteArray>>()
    private var visible = false
    private var lastMarkedRead = 0L
    private val failedImageUrls = mutableSetOf<String>()
    private var refreshingImages = false

    init {
        viewModelScope.launch { observeProfile().collect { user -> _uiState.update { it.copy(myUserId = user?.id) } } }
        viewModelScope.launch { realtime.connected.collect { live -> _uiState.update { it.copy(online = live) } } }
        viewModelScope.launch { realtime.events.collect(::onEvent) }
        viewModelScope.launch { outbox.sent.collect { if (it.conversationId == conversationId) show(listOf(it)) } }
        viewModelScope.launch {
            outbox.messages.collect { all ->
                _uiState.update { state -> state.copy(pending = all.filter { it.conversationId == conversationId }) }
                if (all.any { it.conversationId == conversationId && it.failed }) refreshHeader()
            }
        }
    }

    fun start(id: String) {
        if (conversationId == id) return
        conversationId = id
        _uiState.update { state -> state.copy(pending = outbox.messages.value.filter { it.conversationId == id }) }
        load()
    }

    fun load() {
        val id = conversationId ?: return
        _uiState.update { it.copy(loading = true, loadError = null) }
        viewModelScope.launch {
            when (val header = chat.getConversation(id)) {
                is AppResult.Error -> {
                    _uiState.update { it.copy(loading = false, loadError = formatChatError(header.error)) }
                    return@launch
                }
                is AppResult.Success -> _uiState.update {
                    it.copy(conversation = header.data, listingStatus = header.data.listing?.status)
                }
            }
            when (val page = chat.getMessages(id)) {
                is AppResult.Error -> _uiState.update {
                    it.copy(loading = false, loadError = formatChatError(page.error))
                }
                is AppResult.Success -> {
                    page.data.lastOrNull()?.let { realtime.onHistoryLoaded(it.id) }
                    _uiState.update {
                        it.copy(loading = false, hasOlder = page.data.size == ChatRepository.MESSAGES_PER_PAGE)
                    }
                    show(page.data)
                    loadSellerRights()
                }
            }
        }
    }

    /** Runs while the screen is visible: marks messages read, and polls when there is no socket. */
    suspend fun whileVisible() {
        visible = true
        try {
            markNewestRead()
            while (true) {
                delay(OFFLINE_POLL_MS)
                if (!realtime.connected.value) loadNewest()
            }
        } finally {
            visible = false
        }
    }

    fun loadOlder() {
        val id = conversationId ?: return
        val oldest = _uiState.value.messages.firstOrNull()?.id ?: return
        if (_uiState.value.loadingOlder || !_uiState.value.hasOlder) return
        _uiState.update { it.copy(loadingOlder = true) }
        viewModelScope.launch {
            when (val result = chat.getMessages(id, beforeId = oldest)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(loadingOlder = false, hasOlder = result.data.size == ChatRepository.MESSAGES_PER_PAGE)
                    }
                    show(result.data)
                }
                is AppResult.Error -> _uiState.update {
                    it.copy(loadingOlder = false, message = formatChatError(result.error))
                }
            }
        }
    }

    /** Image links live ten minutes. Loads the page of this message again, once for each link that failed. */
    fun onImageFailed(messageId: Long, url: String) {
        val id = conversationId ?: return
        if (!failedImageUrls.add(url) || refreshingImages) return
        refreshingImages = true
        viewModelScope.launch {
            val page = chat.getMessages(id, beforeId = messageId + 1)
            if (page is AppResult.Success) show(page.data)
            refreshingImages = false
        }
    }

    // --- Writing

    fun onDraftChange(text: String) = _uiState.update { it.copy(draft = text) }

    fun send() {
        val id = conversationId ?: return
        val state = _uiState.value
        if (!state.canSend) return
        val imageIds = state.images.mapNotNull { it.imageId }
        if (imageIds.isNotEmpty()) outbox.enqueue(id, OutgoingContent.Images(imageIds))
        if (state.draft.isNotBlank()) outbox.enqueue(id, OutgoingContent.Text(state.draft.trim()))
        draftBytes.clear()
        _uiState.update { it.copy(draft = "", images = emptyList()) }
    }

    fun retry(clientMsgId: String) = outbox.retry(clientMsgId)

    fun discard(clientMsgId: String) = outbox.discard(clientMsgId)

    /** [bytes] is null when the file could not be read. */
    fun addImage(previewUri: String, contentType: String?, bytes: ByteArray?) {
        if (bytes == null) {
            _uiState.update { it.copy(message = "Không đọc được ảnh này.") }
            return
        }
        if (_uiState.value.images.size >= ChatLimits.MAX_IMAGES) {
            _uiState.update { it.copy(message = "Mỗi tin nhắn gửi tối đa ${ChatLimits.MAX_IMAGES} ảnh.") }
            return
        }
        val draft = ImageDraft(UUID.randomUUID().toString(), previewUri)
        draftBytes[draft.localId] = contentType.orEmpty() to bytes
        _uiState.update { it.copy(images = it.images + draft) }
        upload(draft.localId)
    }

    fun retryImage(localId: String) {
        updateImage(localId) { it.copy(error = null) }
        upload(localId)
    }

    fun removeImage(localId: String) {
        draftBytes.remove(localId)
        _uiState.update { state -> state.copy(images = state.images.filterNot { it.localId == localId }) }
    }

    private fun upload(localId: String) {
        val id = conversationId ?: return
        val (contentType, bytes) = draftBytes[localId] ?: return
        viewModelScope.launch {
            when (val result = chat.uploadImage(id, contentType, bytes)) {
                is AppResult.Success -> updateImage(localId) { it.copy(imageId = result.data) }
                is AppResult.Error -> updateImage(localId) { it.copy(error = formatChatError(result.error)) }
            }
        }
    }

    private fun updateImage(localId: String, change: (ImageDraft) -> ImageDraft) = _uiState.update { state ->
        state.copy(images = state.images.map { if (it.localId == localId) change(it) else it })
    }

    fun openPlacePicker() = _uiState.update { it.copy(pickingPlace = true) }

    fun closePlacePicker() = _uiState.update { it.copy(pickingPlace = false) }

    fun sendPlace(latitude: Double, longitude: Double, placeName: String) {
        val id = conversationId ?: return
        val name = placeName.trim().take(ChatLimits.MAX_PLACE_NAME)
        val problem = when {
            name.isEmpty() -> "Nhập tên điểm hẹn."
            !ChatLimits.isInVietnam(latitude, longitude) -> "Điểm hẹn phải nằm trong Việt Nam."
            else -> null
        }
        if (problem != null) {
            _uiState.update { it.copy(message = problem) }
            return
        }
        outbox.enqueue(id, OutgoingContent.Location(latitude, longitude, name))
        _uiState.update { it.copy(pickingPlace = false) }
    }

    // --- Selling to this person (UC-TX-05, UC-LS-05)

    fun reserve() = trade { listingId, buyerId -> transactions.reserve(listingId, buyerId) }

    fun markSold() = trade { listingId, buyerId -> transactions.markSold(listingId, buyerId) }

    private fun trade(command: suspend (String, String) -> AppResult<TransactionDetail>) {
        val listingId = _uiState.value.conversation?.listing?.id ?: return
        val buyerId = _uiState.value.conversation?.counterpart?.id ?: return
        if (_uiState.value.trading) return
        _uiState.update { it.copy(trading = true) }
        viewModelScope.launch {
            when (val result = command(listingId, buyerId)) {
                is AppResult.Success -> _uiState.update {
                    it.copy(trading = false, openTransactionId = result.data.summary.id)
                }
                is AppResult.Error -> _uiState.update {
                    it.copy(trading = false, message = formatTransactionError(result.error))
                }
            }
            loadSellerRights()
        }
    }

    private suspend fun loadSellerRights() {
        val listingId = _uiState.value.conversation?.listing?.id ?: return
        val result = listings.getListingDetail(listingId)
        if (result is AppResult.Success) {
            _uiState.update {
                it.copy(
                    isSeller = result.data.actions?.ownListing == true,
                    listingStatus = result.data.status
                )
            }
        }
    }

    fun consumeTransaction() = _uiState.update { it.copy(openTransactionId = null) }

    fun consumeMessage() = _uiState.update { it.copy(message = null) }

    // --- Receiving

    private suspend fun onEvent(event: ChatEvent) {
        when (event) {
            is ChatEvent.MessageReceived -> if (event.message.conversationId == conversationId) {
                show(listOf(event.message))
                // A trade step or a lock may have changed what this screen allows.
                if (event.message.senderId == null) refreshHeader()
            }
            is ChatEvent.ReadByCounterpart ->
                if (event.conversationId == conversationId && event.readerId != _uiState.value.myUserId) {
                    _uiState.update { it.copy(readByCounterpart = maxOf(it.readByCounterpart, event.lastReadMessageId)) }
                }
            ChatEvent.Reconnected -> loadNewest()
        }
    }

    private suspend fun loadNewest() {
        val id = conversationId ?: return
        if (_uiState.value.loading) return
        val page = chat.getMessages(id)
        if (page is AppResult.Success) show(page.data)
    }

    private suspend fun refreshHeader() {
        val id = conversationId ?: return
        val header = chat.getConversation(id)
        if (header is AppResult.Success) {
            _uiState.update { it.copy(conversation = header.data, listingStatus = header.data.listing?.status) }
        }
    }

    /** The same message can come from REST, the sync and the socket: the id decides order and uniqueness. */
    private fun show(new: List<ChatMessage>) {
        _uiState.update { state ->
            state.copy(messages = (new + state.messages).distinctBy { it.id }.sortedBy { it.id })
        }
        if (visible) viewModelScope.launch { markNewestRead() }
    }

    private suspend fun markNewestRead() {
        val id = conversationId ?: return
        val newest = _uiState.value.messages.lastOrNull { !_uiState.value.isMine(it) }?.id ?: return
        if (newest <= lastMarkedRead) return
        val previous = lastMarkedRead
        lastMarkedRead = newest
        if (chat.markRead(id, newest) is AppResult.Error) lastMarkedRead = previous
    }

    private companion object {
        const val OFFLINE_POLL_MS = 10_000L
    }
}
