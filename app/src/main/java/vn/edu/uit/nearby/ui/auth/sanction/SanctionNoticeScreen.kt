package vn.edu.uit.nearby.ui.auth.sanction

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import vn.edu.uit.nearby.core.common.TimeFormatter
import vn.edu.uit.nearby.core.designsystem.BannerTone
import vn.edu.uit.nearby.core.designsystem.NearbyBanner
import vn.edu.uit.nearby.core.designsystem.NearbyCard
import vn.edu.uit.nearby.core.designsystem.NearbyColors
import vn.edu.uit.nearby.core.designsystem.NearbyPrimaryButton
import vn.edu.uit.nearby.core.designsystem.NearbyTheme
import vn.edu.uit.nearby.ui.moderation.AppealSection
import vn.edu.uit.nearby.ui.moderation.SanctionUiState
import vn.edu.uit.nearby.ui.moderation.SanctionViewModel

@Composable
fun SanctionNoticeRoute(
    reason: String?,
    suspendedUntil: String?,
    isBanned: Boolean,
    onBackToLogin: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SanctionViewModel = hiltViewModel()
) {
    val appeal by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) { viewModel.loadRefusedSignIn() }
    SanctionNoticeScreen(
        appeal = appeal,
        onAppeal = viewModel::appeal,
        reason = reason,
        suspendedUntil = suspendedUntil,
        isBanned = isBanned,
        onBackToLogin = onBackToLogin,
        modifier = modifier
    )
}

@Composable
fun SanctionNoticeScreen(
    reason: String?,
    suspendedUntil: String?,
    isBanned: Boolean,
    onBackToLogin: () -> Unit,
    modifier: Modifier = Modifier,
    appeal: SanctionUiState = SanctionUiState(),
    onAppeal: (sanctionId: String, statement: String) -> Unit = { _, _ -> }
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(NearbyColors.WarmCream)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Spacer(modifier = Modifier.height(8.dp))

        Surface(
            shape = CircleShape,
            color = NearbyColors.ErrorContainer,
            modifier = Modifier.size(88.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Outlined.Gavel,
                    contentDescription = "Thông báo xử phạt tài khoản",
                    tint = NearbyColors.BrickRed,
                    modifier = Modifier.size(44.dp)
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = if (isBanned) {
                    "Tài khoản đã bị khoá vĩnh viễn"
                } else {
                    "Tài khoản đang bị tạm khoá"
                },
                style = MaterialTheme.typography.headlineLarge,
                color = NearbyColors.CharcoalSlate,
                textAlign = TextAlign.Center
            )
            Text(
                text = if (isBanned) {
                    "Quyền truy cập vào tài khoản này đã bị thu hồi do vi phạm chính sách cộng đồng."
                } else {
                    "Tài khoản của bạn tạm thời không thể đăng nhập hoặc giao dịch."
                },
                style = MaterialTheme.typography.bodyLarge,
                color = NearbyColors.MutedSlate,
                textAlign = TextAlign.Center
            )
        }

        NearbyCard(borderColor = NearbyColors.BrickRed.copy(alpha = 0.3f)) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Chi tiết quyết định",
                    style = MaterialTheme.typography.titleMedium,
                    color = NearbyColors.CharcoalSlate
                )
                Text(
                    text = "Lý do: ${reason?.takeIf { it.isNotBlank() } ?: "Vi phạm tiêu chuẩn cộng đồng Nearby."}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = NearbyColors.CharcoalSlate
                )
                if (!isBanned && !suspendedUntil.isNullOrBlank()) {
                    Text(
                        text = "Hết hạn tạm khoá: ${TimeFormatter.formatDateTime(suspendedUntil)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = NearbyColors.DeepPine
                    )
                    Text(
                        text = "Đăng nhập lại sau thời điểm này.",
                        style = MaterialTheme.typography.bodySmall,
                        color = NearbyColors.MutedSlate
                    )
                }
            }
        }

        appeal.message?.let { NearbyBanner(message = it, tone = BannerTone.SUCCESS) }
        appeal.error?.let { NearbyBanner(message = it, tone = BannerTone.ERROR) }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val sanction = appeal.items.firstOrNull()
            when {
                sanction != null -> AppealSection(
                    sanction = sanction,
                    sending = appeal.sending,
                    onAppeal = { onAppeal(sanction.id, it) }
                )
                appeal.loading -> CircularProgressIndicator(color = NearbyColors.LeafGreen)
                appeal.error == null -> Text(
                    text = "Nếu còn trong hạn kháng nghị, hãy đăng nhập lại để mở quyết định và gửi kháng nghị.",
                    style = MaterialTheme.typography.bodySmall,
                    color = NearbyColors.MutedSlate
                )
            }
            NearbyPrimaryButton(
                text = "Quay lại đăng nhập",
                onClick = onBackToLogin
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun SanctionNoticeSuspendedPreview() {
    NearbyTheme {
        SanctionNoticeScreen(
            reason = "Đăng tin sai quy định cộng đồng",
            suspendedUntil = "2026-12-20T03:00:00Z",
            isBanned = false,
            onBackToLogin = {}
        )
    }
}

