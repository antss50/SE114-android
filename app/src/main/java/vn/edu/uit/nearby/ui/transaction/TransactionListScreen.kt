package vn.edu.uit.nearby.ui.transaction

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import vn.edu.uit.nearby.core.designsystem.BannerTone
import vn.edu.uit.nearby.core.designsystem.NearbyBanner
import vn.edu.uit.nearby.core.designsystem.NearbyColors
import vn.edu.uit.nearby.domain.model.TradeRole
import vn.edu.uit.nearby.domain.model.TransactionSummary
import vn.edu.uit.nearby.ui.listing.components.ListingImage
import vn.edu.uit.nearby.ui.listing.components.ListingPill

@Composable
fun TransactionListRoute(
    onBack: () -> Unit,
    onOpenTransaction: (String) -> Unit,
    viewModel: TransactionListViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    // Reload whenever the screen comes back, e.g. after answering an offer.
    LaunchedEffect(lifecycleOwner) {
        var first = true
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            if (!first) viewModel.load()
            first = false
        }
    }
    TransactionListScreen(
        state = state,
        onBack = onBack,
        onSelectRole = viewModel::selectRole,
        onRefresh = viewModel::load,
        onOpenTransaction = onOpenTransaction
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionListScreen(
    state: TransactionListUiState,
    onBack: () -> Unit,
    onSelectRole: (TradeRole) -> Unit,
    onRefresh: () -> Unit,
    onOpenTransaction: (String) -> Unit
) {
    Scaffold(
        containerColor = NearbyColors.CanvasMint,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = NearbyColors.CanvasMint),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Quay lại")
                    }
                },
                title = { Text("Giao dịch của tôi", fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Outlined.Refresh, contentDescription = "Tải lại")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            TabRow(
                selectedTabIndex = if (state.role == TradeRole.BUYER) 0 else 1,
                containerColor = NearbyColors.CanvasMint,
                contentColor = NearbyColors.DeepPine
            ) {
                Tab(
                    selected = state.role == TradeRole.BUYER,
                    onClick = { onSelectRole(TradeRole.BUYER) },
                    text = { Text("Đang mua") }
                )
                Tab(
                    selected = state.role == TradeRole.SELLER,
                    onClick = { onSelectRole(TradeRole.SELLER) },
                    text = { Text("Đang bán") }
                )
            }
            when {
                state.loading && state.items.isEmpty() -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) { CircularProgressIndicator(color = NearbyColors.DeepPine) }

                state.error != null -> NearbyBanner(
                    message = state.error,
                    tone = BannerTone.ERROR,
                    modifier = Modifier.padding(16.dp)
                )

                state.items.isEmpty() -> Text(
                    text = if (state.role == TradeRole.BUYER) {
                        "Bạn chưa gửi đề nghị mua nào. Mở một tin và bấm \"Đề nghị mua\"."
                    } else {
                        "Chưa có ai gửi đề nghị cho tin của bạn."
                    },
                    color = NearbyColors.MutedSlate,
                    modifier = Modifier.padding(24.dp)
                )

                else -> LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(state.items, key = { it.id }) { item ->
                        TransactionRow(
                            item = item,
                            counterpartName = state.counterpartNames[item.counterpartId],
                            onClick = { onOpenTransaction(item.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TransactionRow(item: TransactionSummary, counterpartName: String?, onClick: () -> Unit) {
    val status = transactionStatusLabel(item.status)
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
        ListingImage(
            url = item.coverThumbnailUrl,
            contentDescription = item.listingTitle,
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(12.dp))
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = item.listingTitle ?: "Tin đã xóa",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = formatVnd(item.price),
                color = NearbyColors.DeepPine,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = (if (item.role == TradeRole.BUYER) "Người bán: " else "Người mua: ") +
                    (counterpartName ?: "…"),
                style = MaterialTheme.typography.bodySmall,
                color = NearbyColors.MutedSlate
            )
        }
        ListingPill(label = status.text, background = status.background, contentColor = status.content)
    }
}
