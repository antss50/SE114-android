package vn.edu.uit.nearby.ui.chat.detail

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.launch
import vn.edu.uit.nearby.core.designsystem.BannerTone
import vn.edu.uit.nearby.core.designsystem.NearbyBanner
import vn.edu.uit.nearby.core.designsystem.NearbyColors
import vn.edu.uit.nearby.domain.model.ChatLimits
import vn.edu.uit.nearby.ui.chat.formatMessageDay
import vn.edu.uit.nearby.ui.photo.readPickedImage
import vn.edu.uit.nearby.ui.transaction.ConfirmActionDialog

@Composable
fun ChatRoute(
    conversationId: String,
    onBack: () -> Unit,
    onOpenListing: (String) -> Unit,
    onOpenProfile: (String) -> Unit,
    onOpenTransaction: (String) -> Unit,
    onReportMessage: (messageId: Long) -> Unit,
    viewModel: ChatViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    val imagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(ChatLimits.MAX_IMAGES)
    ) { uris ->
        scope.launch {
            uris.forEach { uri ->
                val image = readPickedImage(context, uri)
                viewModel.addImage(uri.toString(), image.contentType, image.bytes)
            }
        }
    }

    LaunchedEffect(conversationId) { viewModel.start(conversationId) }
    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) { viewModel.whileVisible() }
    }
    LaunchedEffect(state.openTransactionId) {
        state.openTransactionId?.let {
            viewModel.consumeTransaction()
            onOpenTransaction(it)
        }
    }
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            viewModel.consumeMessage()
        }
    }

    if (state.pickingPlace) {
        MeetingPlacePicker(snackbar = snackbar, onBack = viewModel::closePlacePicker, onSend = viewModel::sendPlace)
        return
    }
    ChatScreen(
        state = state,
        snackbar = snackbar,
        onBack = onBack,
        onRetryLoad = viewModel::load,
        onLoadOlder = viewModel::loadOlder,
        onDraftChange = viewModel::onDraftChange,
        onSend = viewModel::send,
        onRetryMessage = viewModel::retry,
        onDiscardMessage = viewModel::discard,
        onPickImages = {
            imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        },
        onRetryImage = viewModel::retryImage,
        onRemoveImage = viewModel::removeImage,
        onPickPlace = viewModel::openPlacePicker,
        onImageFailed = viewModel::onImageFailed,
        onReserve = viewModel::reserve,
        onMarkSold = viewModel::markSold,
        onOpenListing = onOpenListing,
        onOpenProfile = onOpenProfile,
        onOpenTransaction = onOpenTransaction,
        onReportMessage = onReportMessage
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    state: ChatUiState,
    snackbar: SnackbarHostState,
    onBack: () -> Unit,
    onRetryLoad: () -> Unit,
    onLoadOlder: () -> Unit,
    onDraftChange: (String) -> Unit,
    onSend: () -> Unit,
    onRetryMessage: (String) -> Unit,
    onDiscardMessage: (String) -> Unit,
    onPickImages: () -> Unit,
    onRetryImage: (String) -> Unit,
    onRemoveImage: (String) -> Unit,
    onPickPlace: () -> Unit,
    onImageFailed: (messageId: Long, url: String) -> Unit,
    onReserve: () -> Unit,
    onMarkSold: () -> Unit,
    onOpenListing: (String) -> Unit,
    onOpenProfile: (String) -> Unit,
    onOpenTransaction: (String) -> Unit,
    onReportMessage: (messageId: Long) -> Unit
) {
    val partner = state.conversation?.counterpart
    Scaffold(
        containerColor = NearbyColors.CanvasMint,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = NearbyColors.CanvasMint),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Quay lại")
                    }
                },
                title = {
                    Column(
                        modifier = Modifier.clickable(enabled = partner != null && !partner.deleted) {
                            partner?.let { onOpenProfile(it.id) }
                        }
                    ) {
                        Text(
                            text = partner?.displayName ?: "Trò chuyện",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!state.online && !state.loading) {
                            Text(
                                text = "Đang kết nối lại…",
                                style = MaterialTheme.typography.labelSmall,
                                color = NearbyColors.MutedSlate
                            )
                        }
                    }
                },
                actions = { if (state.isSeller) SellerMenu(state, onReserve, onMarkSold) }
            )
        },
        bottomBar = {
            if (state.conversation != null) {
                if (state.conversation.sendOpen) {
                    ChatComposer(
                        state = state,
                        onDraftChange = onDraftChange,
                        onSend = onSend,
                        onPickImages = onPickImages,
                        onRetryImage = onRetryImage,
                        onRemoveImage = onRemoveImage,
                        onPickPlace = onPickPlace
                    )
                } else {
                    ClosedNotice(state.conversation.closedNotice)
                }
            }
        }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            state.conversation?.listing?.let { listing ->
                ChatListingCard(listing, state.listingStatus, onClick = { onOpenListing(listing.id) })
            }
            when {
                state.loading && state.messages.isEmpty() ->
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = NearbyColors.LeafGreen)
                    }
                state.loadError != null && state.messages.isEmpty() -> Column(Modifier.padding(16.dp)) {
                    NearbyBanner(message = state.loadError, tone = BannerTone.ERROR)
                    TextButton(onClick = onRetryLoad) { Text("Thử lại") }
                }
                else -> MessageList(
                    state = state,
                    onLoadOlder = onLoadOlder,
                    onRetryMessage = onRetryMessage,
                    onDiscardMessage = onDiscardMessage,
                    onImageFailed = onImageFailed,
                    onOpenTransaction = onOpenTransaction,
                    onReportMessage = onReportMessage
                )
            }
        }
    }
}

@Composable
private fun MessageList(
    state: ChatUiState,
    onLoadOlder: () -> Unit,
    onRetryMessage: (String) -> Unit,
    onDiscardMessage: (String) -> Unit,
    onImageFailed: (messageId: Long, url: String) -> Unit,
    onOpenTransaction: (String) -> Unit,
    onReportMessage: (messageId: Long) -> Unit
) {
    val newestFirst = remember(state.messages) { state.messages.asReversed() }
    // Both lists hold a message for a moment after it was stored; show it once.
    val stored = remember(state.messages) { state.messages.mapNotNull { it.clientMsgId }.toSet() }
    val waiting = state.pending.filterNot { it.clientMsgId in stored }.asReversed()
    val lastReadMine = newestFirst.firstOrNull { state.isMine(it) && it.id <= state.readByCounterpart }?.id
    val listState = rememberLazyListState()

    LaunchedEffect(waiting.firstOrNull()?.clientMsgId) {
        if (waiting.isNotEmpty()) listState.scrollToItem(0)
    }
    LaunchedEffect(newestFirst.firstOrNull()?.id) {
        if (listState.firstVisibleItemIndex <= 1) listState.scrollToItem(0)
    }

    LazyColumn(
        state = listState,
        reverseLayout = true,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        items(waiting, key = { "pending-${it.clientMsgId}" }) { message ->
            PendingBubble(
                message = message,
                onRetry = { onRetryMessage(message.clientMsgId) },
                onDiscard = { onDiscardMessage(message.clientMsgId) }
            )
        }
        itemsIndexed(newestFirst, key = { _, message -> message.id }) { index, message ->
            val day = formatMessageDay(message.createdAt)
            val startsDay = index == newestFirst.lastIndex ||
                formatMessageDay(newestFirst[index + 1].createdAt) != day
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (startsDay) DayLabel(day)
                MessageBubble(
                    message = message,
                    mine = state.isMine(message),
                    seen = message.id == lastReadMine,
                    onImageFailed = { url -> onImageFailed(message.id, url) },
                    onReport = { onReportMessage(message.id) },
                    onOpenTransaction = onOpenTransaction
                )
            }
        }
        if (state.hasOlder) {
            item(key = "older") {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    if (state.loadingOlder) {
                        CircularProgressIndicator(Modifier.size(24.dp), color = NearbyColors.LeafGreen)
                    } else {
                        TextButton(onClick = onLoadOlder) { Text("Xem tin nhắn cũ hơn") }
                    }
                }
            }
        }
        if (newestFirst.isEmpty() && waiting.isEmpty()) {
            item(key = "empty") {
                Text(
                    text = "Hãy gửi lời chào để bắt đầu.",
                    color = NearbyColors.MutedSlate,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun SellerMenu(state: ChatUiState, onReserve: () -> Unit, onMarkSold: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    var confirmReserve by rememberSaveable { mutableStateOf(false) }
    var confirmSold by rememberSaveable { mutableStateOf(false) }
    val canReserve = state.listingStatus == "ACTIVE"
    val canMarkSold = canReserve || state.listingStatus == "RESERVED"
    if (!canMarkSold) return
    val buyer = state.conversation?.counterpart?.displayName ?: "người này"

    IconButton(onClick = { open = true }, enabled = !state.trading) {
        Icon(Icons.Outlined.MoreVert, contentDescription = "Bán cho người này")
    }
    DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
        if (canReserve) {
            DropdownMenuItem(
                text = { Text("Giữ chỗ cho người này") },
                onClick = {
                    open = false
                    confirmReserve = true
                }
            )
        }
        DropdownMenuItem(
            text = { Text("Đánh dấu đã bán cho người này") },
            onClick = {
                open = false
                confirmSold = true
            }
        )
    }
    if (confirmReserve) {
        ConfirmActionDialog(
            title = "Giữ chỗ cho $buyer?",
            text = "Tin chuyển sang đã giữ chỗ với giá niêm yết. Các đề nghị khác đang chờ sẽ bị từ chối.",
            confirmLabel = "Giữ chỗ",
            onDismiss = { confirmReserve = false },
            onConfirm = onReserve
        )
    }
    if (confirmSold) {
        ConfirmActionDialog(
            title = "Đã bán cho $buyer?",
            text = "Tin chuyển sang đã bán. $buyer có 72 giờ để từ chối nếu không đúng.",
            confirmLabel = "Đã bán",
            onDismiss = { confirmSold = false },
            onConfirm = onMarkSold
        )
    }
}
