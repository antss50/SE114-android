package vn.edu.uit.nearby.ui.payment

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import vn.edu.uit.nearby.core.designsystem.BannerTone
import vn.edu.uit.nearby.core.designsystem.NearbyBanner
import vn.edu.uit.nearby.core.designsystem.NearbyCard
import vn.edu.uit.nearby.core.designsystem.NearbyColors
import vn.edu.uit.nearby.core.designsystem.NearbyOutlinedButton
import vn.edu.uit.nearby.core.designsystem.NearbyPrimaryButton
import vn.edu.uit.nearby.core.designsystem.NearbyTextField
import vn.edu.uit.nearby.core.designsystem.NearbyTheme
import vn.edu.uit.nearby.domain.model.Bank
import vn.edu.uit.nearby.domain.model.PayoutAccount
import vn.edu.uit.nearby.ui.moderation.ModerationScaffold

@Composable
fun PayoutAccountRoute(onBack: () -> Unit, viewModel: PayoutAccountViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    PayoutAccountScreen(
        state = state,
        onBack = onBack,
        onRetry = viewModel::load,
        onStartEditing = viewModel::startEditing,
        onStopEditing = viewModel::stopEditing,
        onEdit = viewModel::edit,
        onSave = viewModel::save,
        onMessageShown = viewModel::consumeMessage
    )
}

@Composable
internal fun PayoutAccountScreen(
    state: PayoutAccountUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onStartEditing: () -> Unit,
    onStopEditing: () -> Unit,
    onEdit: (PayoutField, (PayoutForm) -> PayoutForm) -> Unit,
    onSave: () -> Unit,
    onMessageShown: () -> Unit
) {
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            onMessageShown()
        }
    }
    ModerationScaffold(title = "Tài khoản nhận tiền", onBack = onBack, snackbar = snackbar) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            when {
                state.loading -> CircularProgressIndicator(
                    color = NearbyColors.DeepPine,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
                state.loadError != null -> {
                    NearbyBanner(message = state.loadError, tone = BannerTone.ERROR)
                    TextButton(onClick = onRetry) { Text("Thử lại") }
                }
                else -> {
                    state.account?.let { AccountCard(it) }
                    if (state.editing) {
                        AccountForm(state, onEdit, onSave)
                        if (state.account != null) {
                            TextButton(onClick = onStopEditing, enabled = !state.saving) { Text("Giữ tài khoản cũ") }
                        }
                    } else {
                        NearbyOutlinedButton(text = "Đổi tài khoản", onClick = onStartEditing)
                    }
                }
            }
        }
    }
}

@Composable
private fun AccountCard(account: PayoutAccount) {
    NearbyCard {
        Text(account.bankName, fontWeight = FontWeight.SemiBold)
        Text(account.maskedAccountNumber, style = MaterialTheme.typography.titleLarge, color = NearbyColors.DeepPine)
        Text(account.accountHolderName, color = NearbyColors.MutedSlate)
    }
}

@Composable
private fun AccountForm(
    state: PayoutAccountUiState,
    onEdit: (PayoutField, (PayoutForm) -> PayoutForm) -> Unit,
    onSave: () -> Unit
) {
    var pickingBank by rememberSaveable { mutableStateOf(false) }
    val form = state.form
    if (state.account == null) {
        Text("Người mua chuyển khoản vào tài khoản này khi trả bằng VietQR.", color = NearbyColors.MutedSlate)
    } else {
        NearbyBanner(
            message = "Mã QR đã tạo trước khi đổi vẫn chuyển tiền về tài khoản cũ.",
            tone = BannerTone.WARNING
        )
    }
    state.saveError?.let { NearbyBanner(message = it, tone = BannerTone.ERROR) }
    NearbyOutlinedButton(
        text = form.bank?.shortName ?: "Chọn ngân hàng",
        onClick = { pickingBank = true },
        enabled = !state.saving
    )
    state.fieldErrors[PayoutField.BANK]?.let {
        Text(it, style = MaterialTheme.typography.bodySmall, color = NearbyColors.BrickRed)
    }
    NearbyTextField(
        value = form.number,
        onValueChange = { typed -> onEdit(PayoutField.NUMBER) { it.copy(number = typed) } },
        label = "Số tài khoản",
        errorText = state.fieldErrors[PayoutField.NUMBER],
        enabled = !state.saving,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next)
    )
    NearbyTextField(
        value = form.holder,
        onValueChange = { typed -> onEdit(PayoutField.HOLDER) { it.copy(holder = typed) } },
        label = "Tên chủ tài khoản",
        placeholder = "NGUYEN VAN A",
        errorText = state.fieldErrors[PayoutField.HOLDER],
        supportingText = "Nearby không kiểm tra được với ngân hàng. Hãy nhập đúng số và tên.",
        enabled = !state.saving,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Characters,
            imeAction = ImeAction.Next
        )
    )
    NearbyTextField(
        value = form.password,
        onValueChange = { typed -> onEdit(PayoutField.PASSWORD) { it.copy(password = typed) } },
        label = "Mật khẩu Nearby",
        errorText = state.fieldErrors[PayoutField.PASSWORD],
        supportingText = "Để chắc chắn là bạn đang đổi. Không phải mật khẩu ngân hàng.",
        enabled = !state.saving,
        isPassword = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done)
    )
    NearbyPrimaryButton(text = "Lưu tài khoản", onClick = onSave, loading = state.saving)
    if (pickingBank) {
        BankSheet(
            banks = state.banks,
            onDismiss = { pickingBank = false },
            onPick = { bank ->
                pickingBank = false
                onEdit(PayoutField.BANK) { it.copy(bank = bank) }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BankSheet(banks: List<Bank>, onDismiss: () -> Unit, onPick: (Bank) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val matches = remember(banks, query) { filterBanks(banks, query) }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = NearbyColors.PureWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            NearbyTextField(value = query, onValueChange = { query = it }, label = "Tìm ngân hàng")
            if (matches.isEmpty()) Text("Không có ngân hàng phù hợp.", color = NearbyColors.MutedSlate)
            LazyColumn(Modifier.fillMaxWidth()) {
                items(matches, key = Bank::bin) { bank ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPick(bank) }
                            .padding(vertical = 12.dp)
                    ) {
                        Text(bank.shortName, fontWeight = FontWeight.SemiBold)
                        Text(bank.name, style = MaterialTheme.typography.bodySmall, color = NearbyColors.MutedSlate)
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun PayoutAccountScreenPreview() {
    NearbyTheme {
        PayoutAccountScreen(
            state = PayoutAccountUiState(
                loading = false,
                account = PayoutAccount("970436", "Vietcombank", "•••• 6789", "NGUYEN VAN A"),
                editing = true
            ),
            onBack = {},
            onRetry = {},
            onStartEditing = {},
            onStopEditing = {},
            onEdit = { _, _ -> },
            onSave = {},
            onMessageShown = {}
        )
    }
}
