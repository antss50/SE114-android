package vn.edu.uit.nearby.ui.moderation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import vn.edu.uit.nearby.core.common.TimeFormatter
import vn.edu.uit.nearby.core.designsystem.BannerTone
import vn.edu.uit.nearby.core.designsystem.NearbyBanner
import vn.edu.uit.nearby.core.designsystem.NearbyCard
import vn.edu.uit.nearby.core.designsystem.NearbyColors
import vn.edu.uit.nearby.core.designsystem.NearbyOutlinedButton
import vn.edu.uit.nearby.core.designsystem.NearbyPrimaryButton
import vn.edu.uit.nearby.core.designsystem.NearbyTheme
import vn.edu.uit.nearby.domain.model.ModerationLimits
import vn.edu.uit.nearby.domain.model.Sanction
import java.time.Instant

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SanctionListRoute(onBack: () -> Unit, viewModel: SanctionViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) { viewModel.loadMine() }
    SanctionListScreen(state = state, onBack = onBack, onRefresh = viewModel::loadMine, onAppeal = viewModel::appeal)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SanctionListScreen(
    state: SanctionUiState,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onAppeal: (sanctionId: String, statement: String) -> Unit
) {
    ModerationScaffold(title = "Cảnh cáo và xử phạt", onBack = onBack) { padding ->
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
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                state.message?.let { item(key = "message") { NearbyBanner(message = it, tone = BannerTone.SUCCESS) } }
                state.error?.let { item(key = "error") { NearbyBanner(message = it, tone = BannerTone.ERROR) } }
                if (state.items.isEmpty() && !state.loading && state.error == null) {
                    item(key = "empty") { Text("Bạn chưa bị cảnh cáo hay xử phạt.", color = NearbyColors.MutedSlate) }
                }
                items(state.items, key = Sanction::id) { sanction ->
                    NearbyCard {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(sanctionTypeLabel(sanction.type), style = MaterialTheme.typography.titleMedium)
                            Text(sanctionStatusLabel(sanction.status), color = NearbyColors.DeepPine)
                            Text("Lý do: ${sanction.reason}")
                            Text(
                                text = "Từ " + TimeFormatter.formatDateTime(sanction.startsAt) +
                                    sanction.endsAt?.let { " đến " + TimeFormatter.formatDateTime(it) }.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = NearbyColors.MutedSlate
                            )
                            AppealSection(sanction, sending = state.sending, onAppeal = { onAppeal(sanction.id, it) })
                        }
                    }
                }
            }
        }
    }
}

/** The appeal's status, or the button and form to send the only appeal allowed. */
@Composable
internal fun AppealSection(sanction: Sanction, sending: Boolean, onAppeal: (statement: String) -> Unit) {
    var writing by rememberSaveable(sanction.id) { mutableStateOf(false) }
    var statement by rememberSaveable(sanction.id) { mutableStateOf("") }
    sanction.appealStatus?.let {
        Text(appealStatusLabel(it), fontWeight = FontWeight.SemiBold)
        return
    }
    if (!sanction.canAppeal(Instant.now())) {
        if (sanction.status == "ACTIVE") Text("Đã quá hạn kháng nghị.", color = NearbyColors.MutedSlate)
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        sanction.appealDeadline?.let {
            Text("Hạn kháng nghị: " + TimeFormatter.formatDateTime(it), color = NearbyColors.MutedSlate)
        }
        if (writing) {
            LongTextField(
                value = statement,
                onValueChange = { statement = it },
                label = "Vì sao quyết định này chưa đúng?",
                max = ModerationLimits.APPEAL_STATEMENT
            )
            Text(
                "Mỗi quyết định chỉ được kháng nghị một lần.",
                style = MaterialTheme.typography.bodySmall,
                color = NearbyColors.MutedSlate
            )
            NearbyPrimaryButton(
                text = "Gửi kháng nghị",
                onClick = { onAppeal(statement) },
                enabled = statement.isNotBlank(),
                loading = sending
            )
        } else {
            NearbyOutlinedButton(text = "Kháng nghị", onClick = { writing = true })
        }
    }
}

@Preview
@Composable
private fun SanctionListPreview() {
    NearbyTheme {
        SanctionListScreen(
            state = SanctionUiState(
                items = listOf(
                    Sanction(
                        id = "s1",
                        type = "WARNING",
                        reason = "Đăng tin sai danh mục",
                        status = "ACTIVE",
                        startsAt = "2026-12-20T03:00:00Z",
                        endsAt = null,
                        appealDeadline = "2027-01-03T03:00:00Z",
                        appealStatus = "SUBMITTED"
                    )
                )
            ),
            onBack = {},
            onRefresh = {},
            onAppeal = { _, _ -> }
        )
    }
}
