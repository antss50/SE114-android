package vn.edu.uit.nearby.ui.payment

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.core.common.DomainError
import vn.edu.uit.nearby.data.repository.FakePaymentRepository
import vn.edu.uit.nearby.data.repository.FakePaymentRepository.Companion.VIETCOMBANK
import vn.edu.uit.nearby.data.repository.FakePaymentRepository.Companion.options
import vn.edu.uit.nearby.data.repository.FakePaymentRepository.Companion.payment
import vn.edu.uit.nearby.data.repository.FakeTransactionRepository
import vn.edu.uit.nearby.data.repository.FakeTransactionRepository.Companion.detail
import vn.edu.uit.nearby.domain.model.Page
import vn.edu.uit.nearby.domain.model.PaymentMethod
import vn.edu.uit.nearby.domain.model.PaymentRole
import vn.edu.uit.nearby.domain.model.PaymentStatus
import vn.edu.uit.nearby.domain.model.PayoutAccount
import vn.edu.uit.nearby.domain.model.PayoutAccountInput
import vn.edu.uit.nearby.domain.model.TradeRole
import vn.edu.uit.nearby.domain.model.TransactionStatus

@OptIn(ExperimentalCoroutinesApi::class)
class PaymentViewModelsTest {

    private val dispatcher = StandardTestDispatcher()
    private val repo = FakePaymentRepository()
    private val trades = FakeTransactionRepository()
    private val polling = mutableListOf<PaymentViewModel>()

    @BeforeEach
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterEach
    fun tearDown() = Dispatchers.resetMain()

    /** The payment view model polls until it is cleared, and runTest waits for it otherwise. */
    private fun viewModelTest(body: suspend TestScope.() -> Unit) = runTest(dispatcher) {
        try {
            body()
        } finally {
            polling.forEach { it.viewModelScope.cancel() }
        }
    }

    private fun started(role: TradeRole = TradeRole.BUYER): PaymentViewModel {
        trades.detailResult = AppResult.Success(detail(role = role))
        val viewModel = PaymentViewModel(repo, trades)
        polling += viewModel
        viewModel.start("tx-1")
        dispatcher.scheduler.runCurrent()
        return viewModel
    }

    private val PaymentViewModel.state get() = uiState.value

    // --- Paying

    @Test
    fun `choosing VietQR creates the code`() = viewModelTest {
        val viewModel = started()

        viewModel.payWithQr()
        viewModel.payWithQr()
        runCurrent()

        assertEquals(listOf("choose BANK_TRANSFER_QR v3", "issue tx-1"), repo.calls)
        assertEquals("HL-ABCDEFGH23", viewModel.state.openQr?.transferMemo)
        assertFalse(viewModel.state.busy)
    }

    @Test
    fun `a code that could not be created can be tried again without choosing again`() = viewModelTest {
        repo.issueError = AppResult.Error(DomainError.Network)
        val viewModel = started()
        viewModel.payWithQr()
        runCurrent()
        assertNull(viewModel.state.openQr)
        assertNotNull(viewModel.state.message)

        repo.issueError = null
        viewModel.payWithQr()
        runCurrent()

        assertEquals(listOf("choose BANK_TRANSFER_QR v3", "issue tx-1", "issue tx-1"), repo.calls)
        assertNotNull(viewModel.state.openQr)
    }

    @Test
    fun `a refused method creates no code`() = viewModelTest {
        repo.chooseError = AppResult.Error(DomainError.PaymentMethodUnavailable(NO_PAYOUT_ACCOUNT))
        val viewModel = started()

        viewModel.payWithQr()
        runCurrent()

        assertEquals(listOf("choose BANK_TRANSFER_QR v3"), repo.calls)
        assertEquals("Người bán chưa thêm tài khoản nhận tiền.", viewModel.state.message)
    }

    @Test
    fun `going back to cash drops the code`() = viewModelTest {
        repo.current = options(PaymentMethod.BANK_TRANSFER_QR, "p1", PaymentStatus.QR_ISSUED)
        val viewModel = started()
        assertNotNull(viewModel.state.openQr)

        viewModel.payWithCash()
        runCurrent()

        assertNull(viewModel.state.openQr)
        assertEquals(PaymentMethod.CASH, viewModel.state.options?.chosenMethod)
    }

    @Test
    fun `the seller confirms the money`() = viewModelTest {
        repo.current = options(PaymentMethod.BANK_TRANSFER_QR, "p1", PaymentStatus.QR_ISSUED)
        val viewModel = started(TradeRole.SELLER)
        assertFalse(viewModel.state.canChoose)

        viewModel.confirmReceived()
        runCurrent()

        assertEquals(listOf("confirm p1"), repo.calls)
        assertTrue(viewModel.state.settled)
    }

    @Test
    fun `the buyer sees the confirmation by itself and cannot pay twice`() = viewModelTest {
        repo.current = options(PaymentMethod.BANK_TRANSFER_QR, "p1", PaymentStatus.QR_ISSUED)
        val viewModel = started()
        assertTrue(viewModel.state.canChoose)

        repo.current = options(PaymentMethod.BANK_TRANSFER_QR, null, PaymentStatus.CONFIRMED_BY_SELLER)
        advanceTimeBy(8_001)
        runCurrent()

        assertTrue(viewModel.state.settled)
        assertFalse(viewModel.state.canChoose)
        assertNull(viewModel.state.openQr)
    }

    @Test
    fun `a failed first load is shown and a later failure keeps the screen`() = viewModelTest {
        repo.optionsError = AppResult.Error(DomainError.Network)
        val viewModel = started()
        assertNotNull(viewModel.state.loadError)

        repo.optionsError = null
        viewModel.reload()
        runCurrent()
        assertNull(viewModel.state.loadError)

        repo.optionsError = AppResult.Error(DomainError.Network)
        viewModel.reload()
        runCurrent()
        assertNull(viewModel.state.loadError)
        assertNotNull(viewModel.state.options)
    }

    @Test
    fun `the transaction screen shows payment only when there is something to pay or see`() {
        val open = detail().summary
        val done = detail(status = TransactionStatus.COMPLETED).summary
        assertTrue(showsPayment(open))
        assertFalse(showsPayment(open.copy(price = 0)))
        assertFalse(showsPayment(done))
        assertTrue(showsPayment(done.copy(paymentMethod = PaymentMethod.BANK_TRANSFER_QR)))
        assertFalse(showsPayment(open.copy(status = TransactionStatus.OFFERED)))
    }

    // --- Payout account

    private fun accountForm(): PayoutAccountViewModel {
        val viewModel = PayoutAccountViewModel(repo)
        dispatcher.scheduler.runCurrent()
        viewModel.edit(PayoutField.BANK) { it.copy(bank = VIETCOMBANK) }
        viewModel.edit(PayoutField.NUMBER) { it.copy(number = "0123 456-789") }
        viewModel.edit(PayoutField.HOLDER) { it.copy(holder = " Nguyễn Văn A ") }
        viewModel.edit(PayoutField.PASSWORD) { it.copy(password = "secret123") }
        return viewModel
    }

    @Test
    fun `saves the account and forgets what was typed`() = runTest(dispatcher) {
        val viewModel = accountForm()
        assertTrue(viewModel.uiState.value.editing)

        viewModel.save()
        viewModel.save()
        runCurrent()

        assertEquals(listOf(PayoutAccountInput("970436", "0123456789", "Nguyễn Văn A", "secret123")), repo.saved)
        assertEquals(PayoutForm(), viewModel.uiState.value.form)
        assertEquals("•••• 6789", viewModel.uiState.value.account?.maskedAccountNumber)
        assertFalse(viewModel.uiState.value.editing)
    }

    @Test
    fun `an incomplete form is not sent`() = runTest(dispatcher) {
        val viewModel = PayoutAccountViewModel(repo)
        runCurrent()
        viewModel.edit(PayoutField.NUMBER) { it.copy(number = "12345") }
        viewModel.edit(PayoutField.HOLDER) { it.copy(holder = "Lan 2") }

        viewModel.save()
        runCurrent()

        assertEquals(PayoutField.entries.toSet(), viewModel.uiState.value.fieldErrors.keys)
        assertTrue(repo.saved.isEmpty())
    }

    @Test
    fun `a wrong password is shown on its field and keeps the rest`() = runTest(dispatcher) {
        repo.saveError = AppResult.Error(DomainError.CurrentPasswordInvalid)
        val viewModel = accountForm()

        viewModel.save()
        runCurrent()

        val state = viewModel.uiState.value
        assertEquals(setOf(PayoutField.PASSWORD), state.fieldErrors.keys)
        assertNull(state.saveError)
        assertEquals("0123 456-789", state.form.number)
        assertFalse(state.saving)
    }

    @Test
    fun `an existing account is shown without the form`() = runTest(dispatcher) {
        repo.account = AppResult.Success(PayoutAccount("970436", "Vietcombank", "•••• 1111", "LAN"))
        val viewModel = PayoutAccountViewModel(repo)
        runCurrent()

        assertFalse(viewModel.uiState.value.editing)
        assertEquals("•••• 1111", viewModel.uiState.value.account?.maskedAccountNumber)
    }

    @Test
    fun `finds a bank without accents`() {
        val banks = listOf(VIETCOMBANK, VIETCOMBANK.copy(bin = "2", code = "DAB", shortName = "DongA", name = "Đông Á"))
        assertEquals(listOf(VIETCOMBANK), filterBanks(banks, "ngoai thuong"))
        assertEquals("2", filterBanks(banks, "dong a").single().bin)
        assertEquals(banks, filterBanks(banks, " "))
    }

    // --- History

    @Test
    fun `each filter keeps its own list`() = runTest(dispatcher) {
        repo.historyPages = { role, _ -> AppResult.Success(Page(listOf(payment(role?.name ?: "ALL").summary), null)) }
        val viewModel = PaymentHistoryViewModel(repo)
        viewModel.refresh()
        viewModel.select(PaymentRole.PAYEE)
        runCurrent()

        assertEquals("ALL", viewModel.pager(null).uiState.value.items.single().id)
        assertEquals("PAYEE", viewModel.pager(PaymentRole.PAYEE).uiState.value.items.single().id)
    }

    @Test
    fun `the fee counts for the payer only`() {
        val paid = payment("p1").summary.copy(fee = 17_000, total = 867_000)
        assertEquals(867_000, paidOrReceived(paid))
        assertEquals(850_000, paidOrReceived(paid.copy(role = PaymentRole.PAYEE)))
    }

    // --- QR code

    @Test
    fun `the drawn code reads back as the same text`() {
        val payload = "00020101021238540010A00000072701240006970436011001234567890208QRIBFTTA" +
            "530370454068500005802VN62170813HL-ABCDEFGH236304ABCD"
        val matrix = qrMatrix(payload)
        val pixels = IntArray(matrix.width * matrix.height) { index ->
            if (matrix[index % matrix.width, index / matrix.width]) 0xFF000000.toInt() else 0xFFFFFFFF.toInt()
        }
        val source = com.google.zxing.RGBLuminanceSource(matrix.width, matrix.height, pixels)
        val bitmap = com.google.zxing.BinaryBitmap(com.google.zxing.common.HybridBinarizer(source))

        assertEquals(payload, com.google.zxing.qrcode.QRCodeReader().decode(bitmap).text)
    }
}
