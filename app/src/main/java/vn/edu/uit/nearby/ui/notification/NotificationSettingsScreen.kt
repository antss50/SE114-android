package vn.edu.uit.nearby.ui.notification

import android.app.TimePickerDialog
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import vn.edu.uit.nearby.core.designsystem.BannerTone
import vn.edu.uit.nearby.core.designsystem.NearbyBanner
import vn.edu.uit.nearby.core.designsystem.NearbyCard
import vn.edu.uit.nearby.core.designsystem.NearbyColors
import vn.edu.uit.nearby.core.designsystem.NearbyTheme
import vn.edu.uit.nearby.domain.model.NotificationPreferences

@Composable
fun NotificationSettingsRoute(
    onBack: () -> Unit,
    viewModel: NotificationSettingsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    NotificationSettingsScreen(state = state, onBack = onBack, onRetry = viewModel::load, onChange = viewModel::change)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationSettingsScreen(
    state: NotificationSettingsUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onChange: ((NotificationPreferences) -> NotificationPreferences) -> Unit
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
                title = { Text("Cài đặt thông báo", fontWeight = FontWeight.Bold) }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            state.error?.let { NearbyBanner(message = it, tone = BannerTone.ERROR) }
            val preferences = state.preferences
            when {
                preferences != null -> PreferenceCards(preferences, enabled = !state.saving, onChange = onChange)
                state.loading -> CircularProgressIndicator(color = NearbyColors.LeafGreen)
                else -> TextButton(onClick = onRetry) { Text("Thử lại") }
            }
        }
    }
}

@Composable
private fun PreferenceCards(
    preferences: NotificationPreferences,
    enabled: Boolean,
    onChange: ((NotificationPreferences) -> NotificationPreferences) -> Unit
) {
    NearbyCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Thông báo đẩy. Tắt loại nào thì bạn vẫn xem được loại đó trong mục Thông báo.",
                style = MaterialTheme.typography.bodySmall,
                color = NearbyColors.MutedSlate
            )
            SwitchRow("Tin nhắn", null, preferences.chatPush, enabled) { on -> onChange { it.copy(chatPush = on) } }
            SwitchRow("Giao dịch và lịch hẹn", null, preferences.tradePush, enabled) { on ->
                onChange { it.copy(tradePush = on) }
            }
            SwitchRow("Tin đăng theo từ khóa", null, preferences.keywordAlertPush, enabled) { on ->
                onChange { it.copy(keywordAlertPush = on) }
            }
            SwitchRow(
                title = "Ưu đãi và tin tức",
                note = if (preferences.marketingConsentGranted) {
                    null
                } else {
                    "Cần đồng ý nhận ưu đãi trong Cài đặt tài khoản trước."
                },
                checked = preferences.marketingPush,
                enabled = enabled && (preferences.marketingConsentGranted || preferences.marketingPush)
            ) { on -> onChange { it.copy(marketingPush = on) } }
            SwitchRow("Hệ thống và bảo mật", "Luôn bật.", preferences.systemPush, enabled = false) {}
        }
    }
    NearbyCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SwitchRow(
                title = "Giờ yên tĩnh",
                note = "Không gửi thông báo đẩy trong khoảng giờ này.",
                checked = preferences.quietHoursEnabled,
                enabled = enabled
            ) { on -> onChange { it.copy(quietHoursEnabled = on) } }
            if (preferences.quietHoursEnabled) {
                TimeRow("Từ", preferences.quietHoursStart, enabled) { time ->
                    onChange { it.copy(quietHoursStart = time) }
                }
                TimeRow("Đến", preferences.quietHoursEnd, enabled) { time ->
                    onChange { it.copy(quietHoursEnd = time) }
                }
            }
        }
    }
}

@Composable
private fun SwitchRow(
    title: String,
    note: String?,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            note?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = NearbyColors.MutedSlate) }
        }
        Switch(
            checked = checked,
            onCheckedChange = null,
            enabled = enabled,
            colors = SwitchDefaults.colors(checkedTrackColor = NearbyColors.LeafGreen)
        )
    }
}

@Composable
private fun TimeRow(label: String, time: String, enabled: Boolean, onPick: (String) -> Unit) {
    val context = LocalContext.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(enabled = enabled, onClickLabel = "Chọn giờ") {
                val parts = time.split(":").mapNotNull(String::toIntOrNull)
                TimePickerDialog(
                    context,
                    { _, hour, minute -> onPick("%02d:%02d".format(java.util.Locale.ROOT, hour, minute)) },
                    parts.getOrElse(0) { 0 },
                    parts.getOrElse(1) { 0 },
                    true
                ).show()
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label)
        Text(time, fontWeight = FontWeight.Bold, color = NearbyColors.DeepPine)
    }
}

@Preview
@Composable
private fun NotificationSettingsPreview() {
    NearbyTheme {
        NotificationSettingsScreen(
            state = NotificationSettingsUiState(
                loading = false,
                preferences = NotificationPreferences(
                    chatPush = true,
                    tradePush = true,
                    keywordAlertPush = false,
                    marketingPush = false,
                    systemPush = true,
                    quietHoursEnabled = true,
                    quietHoursStart = "22:00",
                    quietHoursEnd = "07:00",
                    timeZone = "Asia/Ho_Chi_Minh",
                    marketingConsentGranted = false,
                    version = 1
                )
            ),
            onBack = {},
            onRetry = {},
            onChange = {}
        )
    }
}
