package vn.edu.uit.nearby.ui.chat.list

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Badge
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import vn.edu.uit.nearby.core.designsystem.BannerTone
import vn.edu.uit.nearby.core.designsystem.NearbyBanner
import vn.edu.uit.nearby.core.designsystem.NearbyColors
import vn.edu.uit.nearby.core.designsystem.NearbyTheme
import vn.edu.uit.nearby.domain.model.Conversation
import vn.edu.uit.nearby.domain.model.ConversationListing
import vn.edu.uit.nearby.domain.model.ConversationPartner
import vn.edu.uit.nearby.ui.chat.formatConversationTime

@Composable
fun ConversationListRoute(
    onOpenConversation: (String) -> Unit,
    bottomBar: @Composable () -> Unit,
    viewModel: ConversationListViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LifecycleResumeEffect(viewModel) {
        viewModel.refresh()
        onPauseOrDispose {}
    }
    ConversationListScreen(
        state = state,
        onRefresh = viewModel::refresh,
        onLoadMore = viewModel::loadMore,
        onOpenConversation = onOpenConversation,
        bottomBar = bottomBar
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConversationListScreen(
    state: ConversationListUiState,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onOpenConversation: (String) -> Unit,
    bottomBar: @Composable () -> Unit = {}
) {
    Scaffold(
        containerColor = NearbyColors.CanvasMint,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = NearbyColors.CanvasMint),
                title = { Text("Trò chuyện", fontWeight = FontWeight.Bold) }
            )
        },
        bottomBar = bottomBar
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = state.loading,
            onRefresh = onRefresh,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                state.error?.let { message ->
                    item(key = "error") {
                        NearbyBanner(message = message, tone = BannerTone.ERROR)
                        TextButton(onClick = onRefresh) { Text("Thử lại") }
                    }
                }
                if (state.items.isEmpty() && !state.loading && state.error == null) {
                    item(key = "empty") {
                        Text(
                            text = "Chưa có cuộc trò chuyện nào. Mở một tin đăng và bấm \"Nhắn tin\" để hỏi người bán.",
                            color = NearbyColors.MutedSlate
                        )
                    }
                }
                items(state.items, key = { it.id }) { conversation ->
                    ConversationRow(conversation, onClick = { onOpenConversation(conversation.id) })
                }
                if (state.nextCursor != null) {
                    item(key = "more") {
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            if (state.loadingMore) {
                                CircularProgressIndicator(Modifier.size(24.dp), color = NearbyColors.LeafGreen)
                            } else {
                                TextButton(onClick = onLoadMore) { Text("Xem thêm") }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ConversationRow(conversation: Conversation, onClick: () -> Unit) {
    val unread = conversation.unreadCount > 0
    val weight = if (unread) FontWeight.Bold else FontWeight.Normal
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(NearbyColors.PureWhite)
            .clickable(onClick = onClick)
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AsyncImage(
            model = conversation.listing?.coverThumbnailUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(NearbyColors.SurfaceHigh)
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = conversation.counterpart?.displayName ?: "Người dùng Nearby",
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = conversation.listing?.title ?: "Tin không còn khả dụng",
                style = MaterialTheme.typography.bodySmall,
                color = NearbyColors.DeepPine,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = conversation.lastMessagePreview ?: "Chưa có tin nhắn",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = weight,
                color = NearbyColors.MutedSlate,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            conversation.lastMessageAt?.let {
                Text(formatConversationTime(it), style = MaterialTheme.typography.labelSmall, color = NearbyColors.MutedSlate)
            }
            if (unread) {
                Badge(
                    containerColor = NearbyColors.BrickRed,
                    modifier = Modifier.semantics { contentDescription = "${conversation.unreadCount} tin chưa đọc" }
                ) { Text(conversation.unreadCount.toString()) }
            }
        }
    }
}

@Preview
@Composable
private fun ConversationListPreview() {
    NearbyTheme {
        ConversationListScreen(
            state = ConversationListUiState(
                loading = false,
                items = listOf(
                    Conversation(
                        id = "c1",
                        listing = ConversationListing("l1", "Xe đạp đường trường", "ACTIVE", 850_000, null),
                        counterpart = ConversationPartner("u1", "Minh Trần", null, deleted = false),
                        lastMessagePreview = "Còn hàng không bạn?",
                        lastMessageAt = "2026-12-27T03:00:00Z",
                        unreadCount = 2,
                        sendOpen = true,
                        closedNotice = null
                    )
                )
            ),
            onRefresh = {},
            onLoadMore = {},
            onOpenConversation = {}
        )
    }
}
