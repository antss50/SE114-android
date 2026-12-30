package vn.edu.uit.nearby.ui.notification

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import vn.edu.uit.nearby.core.common.TimeFormatter
import vn.edu.uit.nearby.core.designsystem.BannerTone
import vn.edu.uit.nearby.core.designsystem.NearbyBanner
import vn.edu.uit.nearby.core.designsystem.NearbyColors
import vn.edu.uit.nearby.core.designsystem.NearbyTheme
import vn.edu.uit.nearby.domain.model.AppNotification

/** [onOpenDeepLink] returns false when the app has no screen for the address. */
@Composable
fun NotificationListRoute(
    onOpenDeepLink: (String) -> Boolean,
    onOpenSettings: () -> Unit,
    bottomBar: @Composable () -> Unit,
    viewModel: NotificationListViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    LifecycleResumeEffect(viewModel) {
        viewModel.refresh()
        onPauseOrDispose {}
    }
    NotificationListScreen(
        state = state,
        snackbar = snackbar,
        onRefresh = viewModel::refresh,
        onLoadMore = viewModel::loadMore,
        onMarkAllRead = viewModel::markAllRead,
        onOpen = { notification ->
            viewModel.markRead(notification.id)
            val link = notification.deepLink
            if (link != null && !onOpenDeepLink(link)) {
                scope.launch { snackbar.showSnackbar("Ứng dụng chưa có màn hình cho nội dung này.") }
            }
        },
        onOpenSettings = onOpenSettings,
        bottomBar = bottomBar
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationListScreen(
    state: NotificationListUiState,
    snackbar: SnackbarHostState,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onMarkAllRead: () -> Unit,
    onOpen: (AppNotification) -> Unit,
    onOpenSettings: () -> Unit,
    bottomBar: @Composable () -> Unit = {}
) {
    Scaffold(
        containerColor = NearbyColors.CanvasMint,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = NearbyColors.CanvasMint),
                title = { Text("Thông báo", fontWeight = FontWeight.Bold) },
                actions = {
                    if (state.hasUnread) TextButton(onClick = onMarkAllRead) { Text("Đọc hết") }
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Outlined.Settings, contentDescription = "Cài đặt thông báo")
                    }
                }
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
                    item(key = "empty") { Text("Chưa có thông báo nào.", color = NearbyColors.MutedSlate) }
                }
                items(state.items, key = { it.id }) { notification ->
                    NotificationRow(notification, onClick = { onOpen(notification) })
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
private fun NotificationRow(notification: AppNotification, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (notification.read) NearbyColors.PureWhite else NearbyColors.SurfaceContainer)
            .clickable(onClick = onClick)
            .padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = notification.title,
                fontWeight = if (notification.read) FontWeight.Normal else FontWeight.Bold
            )
            Text(notification.body, style = MaterialTheme.typography.bodyMedium, color = NearbyColors.MutedSlate)
            Text(
                text = TimeFormatter.formatDateTime(notification.createdAt),
                style = MaterialTheme.typography.labelSmall,
                color = NearbyColors.MutedSlate
            )
        }
        if (!notification.read) {
            Box(
                Modifier
                    .padding(top = 6.dp)
                    .size(10.dp)
                    .background(NearbyColors.BrickRed, CircleShape)
                    .semantics { contentDescription = "Chưa đọc" }
            )
        }
    }
}

@Preview
@Composable
private fun NotificationListPreview() {
    NearbyTheme {
        NotificationListScreen(
            state = NotificationListUiState(
                loading = false,
                items = listOf(
                    AppNotification(
                        id = "n1",
                        type = "OFFER_RECEIVED",
                        category = "TRADE",
                        title = "Đề nghị mới",
                        body = "Minh Trần đề nghị mua Xe đạp đường trường.",
                        deepLink = null,
                        read = false,
                        createdAt = "2026-12-27T03:00:00Z"
                    )
                )
            ),
            snackbar = remember { SnackbarHostState() },
            onRefresh = {},
            onLoadMore = {},
            onMarkAllRead = {},
            onOpen = {},
            onOpenSettings = {}
        )
    }
}
