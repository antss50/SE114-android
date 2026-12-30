package vn.edu.uit.nearby.ui.payment

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.core.common.DomainError
import vn.edu.uit.nearby.domain.model.Bank
import vn.edu.uit.nearby.domain.model.PayoutAccount
import vn.edu.uit.nearby.domain.model.PayoutAccountInput
import vn.edu.uit.nearby.domain.repository.PaymentRepository
import java.text.Normalizer
import javax.inject.Inject

enum class PayoutField { BANK, NUMBER, HOLDER, PASSWORD }

data class PayoutForm(
    val bank: Bank? = null,
    val number: String = "",
    val holder: String = "",
    val password: String = ""
) {
    override fun toString() = "PayoutForm(bank=${bank?.bin})"
}

data class PayoutAccountUiState(
    val loading: Boolean = true,
    val account: PayoutAccount? = null,
    val banks: List<Bank> = emptyList(),
    val editing: Boolean = false,
    val form: PayoutForm = PayoutForm(),
    val fieldErrors: Map<PayoutField, String> = emptyMap(),
    val saving: Boolean = false,
    val loadError: String? = null,
    val saveError: String? = null,
    val message: String? = null
)

/** A24: the bank account that receives VietQR transfers. */
@HiltViewModel
class PayoutAccountViewModel @Inject constructor(private val payments: PaymentRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(PayoutAccountUiState())
    val uiState: StateFlow<PayoutAccountUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        _uiState.update { it.copy(loading = true, loadError = null) }
        viewModelScope.launch {
            val account = payments.payoutAccount()
            val banks = payments.banks()
            val error = (account as? AppResult.Error)?.error ?: (banks as? AppResult.Error)?.error
            _uiState.update {
                if (account is AppResult.Success && banks is AppResult.Success) {
                    it.copy(loading = false, account = account.data, banks = banks.data, editing = account.data == null)
                } else {
                    it.copy(loading = false, loadError = error?.let(::formatPaymentError))
                }
            }
        }
    }

    fun startEditing() = _uiState.update { it.copy(editing = true) }

    fun stopEditing() = _uiState.update {
        it.copy(editing = false, form = PayoutForm(), fieldErrors = emptyMap(), saveError = null)
    }

    fun edit(field: PayoutField, change: (PayoutForm) -> PayoutForm) = _uiState.update {
        it.copy(form = change(it.form), fieldErrors = it.fieldErrors - field, saveError = null)
    }

    fun consumeMessage() = _uiState.update { it.copy(message = null) }

    fun save() {
        val state = _uiState.value
        if (state.saving) return
        val errors = payoutFormErrors(state.form)
        val bank = state.form.bank
        if (errors.isNotEmpty() || bank == null) {
            _uiState.update { it.copy(fieldErrors = errors) }
            return
        }
        val input = PayoutAccountInput(
            bankBin = bank.bin,
            accountNumber = accountDigits(state.form.number),
            accountHolderName = state.form.holder.trim(),
            password = state.form.password
        )
        _uiState.update { it.copy(saving = true, saveError = null) }
        viewModelScope.launch {
            when (val result = payments.savePayoutAccount(input)) {
                // The typed number and password are not kept once they are saved.
                is AppResult.Success -> _uiState.update {
                    it.copy(
                        saving = false,
                        account = result.data,
                        editing = false,
                        form = PayoutForm(),
                        fieldErrors = emptyMap(),
                        message = "Đã lưu tài khoản nhận tiền."
                    )
                }
                is AppResult.Error -> _uiState.update {
                    val field = serverFieldError(result.error)
                    it.copy(
                        saving = false,
                        fieldErrors = listOfNotNull(field).toMap(),
                        saveError = if (field == null) formatPaymentError(result.error) else null
                    )
                }
            }
        }
    }
}

private val ACCOUNT_NUMBER = Regex("[0-9]{6,19}")

internal fun accountDigits(typed: String): String = typed.filterNot { it.isWhitespace() || it == '-' }

/** The same rules as the server, checked before the password is sent. */
internal fun payoutFormErrors(form: PayoutForm): Map<PayoutField, String> = buildMap {
    if (form.bank == null) put(PayoutField.BANK, "Chọn ngân hàng.")
    if (!ACCOUNT_NUMBER.matches(accountDigits(form.number))) put(PayoutField.NUMBER, "Số tài khoản gồm 6 đến 19 chữ số.")
    if (form.holder.isBlank() || !form.holder.all { it.isLetter() || it.isWhitespace() }) put(PayoutField.HOLDER, HOLDER_RULE)
    if (form.password.isBlank()) put(PayoutField.PASSWORD, "Nhập mật khẩu Nearby của bạn.")
}

private const val HOLDER_RULE = "Nhập đúng tên chủ tài khoản, chỉ gồm chữ cái và khoảng trắng."

private fun serverFieldError(error: DomainError): Pair<PayoutField, String>? = when {
    error == DomainError.CurrentPasswordInvalid -> PayoutField.PASSWORD to "Mật khẩu không đúng."
    error is DomainError.Unknown && error.code == "INVALID_BANK" ->
        PayoutField.BANK to "Ngân hàng này không được hỗ trợ."
    error is DomainError.Unknown && error.code == "INVALID_ACCOUNT_NUMBER" ->
        PayoutField.NUMBER to "Số tài khoản không hợp lệ."
    error is DomainError.Validation && "accountHolderName" in error.fieldErrors -> PayoutField.HOLDER to HOLDER_RULE
    else -> null
}

/** Finds a bank by any of its names, with or without accents. */
internal fun filterBanks(banks: List<Bank>, query: String): List<Bank> {
    val wanted = plain(query)
    return banks.filter { bank -> listOf(bank.shortName, bank.code, bank.name).any { wanted in plain(it) } }
}

private val ACCENTS = Regex("\\p{M}+")

private fun plain(text: String): String =
    Normalizer.normalize(text.trim().lowercase().replace('đ', 'd'), Normalizer.Form.NFD).replace(ACCENTS, "")
