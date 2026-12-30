package vn.edu.uit.nearby.ui.moderation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import vn.edu.uit.nearby.core.common.TimeFormatter
import vn.edu.uit.nearby.core.designsystem.BannerTone
import vn.edu.uit.nearby.core.designsystem.NearbyBanner
import vn.edu.uit.nearby.core.designsystem.NearbyCard
import vn.edu.uit.nearby.core.designsystem.NearbyColors
import vn.edu.uit.nearby.core.designsystem.NearbyPrimaryButton
import vn.edu.uit.nearby.core.designsystem.NearbyTheme
import vn.edu.uit.nearby.domain.model.ModerationLimits
import vn.edu.uit.nearby.domain.model.MyReport
import vn.edu.uit.nearby.domain.model.ReportReason
import vn.edu.uit.nearby.domain.model.ReportTarget

@Composable
fun ReportRoute(
    target: ReportTarget,
    targetId: String,
    onBack: () -> Unit,
    viewModel: ReportViewModel = hiltViewModel()
) {
    LaunchedEffect(target, targetId) { viewModel.start(target, targetId) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ReportScreen(
        state = state,
        onBack = onBack,
        onRetryLoad = viewModel::loadReasons,
        onSelect = viewModel::select,
        onDescribe = viewModel::describe,
        onAddPhoto = viewModel.photos::add,
        onRetryPhoto = viewModel.photos::retry,
        onRemovePhoto = viewModel.photos::remove,
        onSend = viewModel::send
    )
}

@Composable
fun ReportScreen(
    state: ReportUiState,
    onBack: () -> Unit,
    onRetryLoad: () -> Unit,
    onSelect: (ReportReason) -> Unit,
    onDescribe: (String) -> Unit,
    onAddPhoto: (String, String?, ByteArray?) -> Unit,
    onRetryPhoto: (String) -> Unit,
    onRemovePhoto: (String) -> Unit,
    onSend: () -> Unit
) {
    ModerationScaffold(title = "Báo cáo " + reportTargetLabel(state.target.name).lowercase(), onBack = onBack) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (state.sent) {
                NearbyBanner(
                    title = "Đã gửi báo cáo",
                    message = "Nearby sẽ xem xét và báo kết quả cho bạn. Người bị báo cáo không biết ai đã gửi.",
                    tone = BannerTone.SUCCESS
                )
                NearbyPrimaryButton(text = "Xong", onClick = onBack)
                return@Column
            }
            state.error?.let { NearbyBanner(message = it, tone = BannerTone.ERROR) }
            when {
                state.loading -> CircularProgressIndicator(color = NearbyColors.LeafGreen)
                state.reasons.isEmpty() -> TextButton(onClick = onRetryLoad) { Text("Tải lại lý do") }
                else -> {
                    Text("Vì sao bạn báo cáo?", style = MaterialTheme.typography.titleMedium)
                    ReasonPicker(state.reasons, state.selected, label = { it.label }, onSelect = onSelect)
                    LongTextField(
                        value = state.description,
                        onValueChange = onDescribe,
                        label = "Mô tả thêm (không bắt buộc)",
                        max = ModerationLimits.REPORT_DESCRIPTION
                    )
                    EvidencePhotoPicker(
                        drafts = state.photos,
                        max = ModerationLimits.REPORT_PHOTOS,
                        onAdd = onAddPhoto,
                        onRetry = onRetryPhoto,
                        onRemove = onRemovePhoto
                    )
                    NearbyPrimaryButton(
                        text = "Gửi báo cáo",
                        onClick = onSend,
                        enabled = state.canSend,
                        loading = state.sending
                    )
                }
            }
        }
    }
}

@Composable
fun MyReportsRoute(onBack: () -> Unit, viewModel: MyReportsViewModel = hiltViewModel()) {
    val state by viewModel.pager.uiState.collectAsStateWithLifecycle()
    LifecycleResumeEffect(viewModel) {
        viewModel.pager.refresh()
        onPauseOrDispose {}
    }
    PagedListScreen(
        title = "Báo cáo của tôi",
        emptyText = "Bạn chưa gửi báo cáo nào.",
        state = state,
        itemKey = MyReport::id,
        onBack = onBack,
        onRefresh = viewModel.pager::refresh,
        onLoadMore = viewModel.pager::loadMore
    ) { report ->
        NearbyCard {
            Text(reportTargetLabel(report.target), fontWeight = FontWeight.SemiBold)
            Text(reportStatusLabel(report.status), color = NearbyColors.DeepPine)
            Text(
                text = "Gửi lúc " + TimeFormatter.formatDateTime(report.createdAt) +
                    report.handledAt?.let { ", xử lý lúc " + TimeFormatter.formatDateTime(it) }.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = NearbyColors.MutedSlate
            )
        }
    }
}

@Preview
@Composable
private fun ReportScreenPreview() {
    NearbyTheme {
        ReportScreen(
            state = ReportUiState(
                loading = false,
                reasons = listOf(ReportReason(1, "Lừa đảo"), ReportReason(2, "Hàng cấm"))
            ),
            onBack = {},
            onRetryLoad = {},
            onSelect = {},
            onDescribe = {},
            onAddPhoto = { _, _, _ -> },
            onRetryPhoto = {},
            onRemovePhoto = {},
            onSend = {}
        )
    }
}
