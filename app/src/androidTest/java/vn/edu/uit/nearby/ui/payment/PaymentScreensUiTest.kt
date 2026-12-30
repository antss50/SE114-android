package vn.edu.uit.nearby.ui.payment

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import vn.edu.uit.nearby.core.designsystem.NearbyTheme
import vn.edu.uit.nearby.domain.model.Bank
import vn.edu.uit.nearby.domain.model.PaymentDetail
import vn.edu.uit.nearby.domain.model.PaymentMethod
import vn.edu.uit.nearby.domain.model.PaymentOption
import vn.edu.uit.nearby.domain.model.PaymentOptions
import vn.edu.uit.nearby.domain.model.PaymentRole
import vn.edu.uit.nearby.domain.model.PaymentStatus
import vn.edu.uit.nearby.domain.model.PaymentSummary
import vn.edu.uit.nearby.domain.model.TradeRole
import vn.edu.uit.nearby.domain.model.TransactionStatus
import vn.edu.uit.nearby.domain.model.TransactionSummary

class PaymentScreensUiTest {

    @get:Rule
    val compose = createComposeRule()

    private val calls = mutableListOf<String>()

    private val summary = PaymentSummary(
        "p", "t", PaymentRole.PAYER, PaymentMethod.BANK_TRANSFER_QR, PaymentStatus.QR_ISSUED, 500_000, 0, 500_000, "Lan", ""
    )
    private val openQr = PaymentDetail(
        summary, "ABCDEFGH23", "HL-ABCDEFGH23", "00020101021238540010A000000727", null, "Vietcombank", "•••• 6789"
    )

    private fun show(role: TradeRole, payment: PaymentDetail?, sellerHasAccount: Boolean = true) {
        val state = PaymentUiState(
            loading = false,
            trade = TransactionSummary("t", "l", "Xe đạp", null, role, "u", TransactionStatus.ACCEPTED, 500_000, null, ""),
            options = PaymentOptions(
                transactionVersion = 1,
                chosenMethod = if (payment == null) PaymentMethod.CASH else PaymentMethod.BANK_TRANSFER_QR,
                price = 500_000,
                methodLocked = false,
                livePaymentId = payment?.summary?.id,
                paymentStatus = payment?.summary?.status ?: PaymentStatus.NONE,
                options = listOf(
                    PaymentOption(PaymentMethod.CASH, true, null),
                    PaymentOption(
                        PaymentMethod.BANK_TRANSFER_QR, sellerHasAccount, NO_PAYOUT_ACCOUNT.takeUnless { sellerHasAccount }
                    )
                )
            ),
            payment = payment
        )
        compose.setContent {
            NearbyTheme {
                PaymentScreen(
                    state = state,
                    onBack = {},
                    onRetry = {},
                    onMessageShown = {},
                    onPayWithCash = { calls += "cash" },
                    onPayWithQr = { calls += "qr" },
                    onConfirmReceived = { calls += "received" },
                    onOpenPayoutAccount = { calls += "account" }
                )
            }
        }
    }

    @Test
    fun buyerSeesTheCodeAndIsAskedBeforeDroppingIt() {
        show(TradeRole.BUYER, openQr)
        compose.onNodeWithContentDescription("Mã VietQR", substring = true).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("HL-ABCDEFGH23").performScrollTo().assertIsDisplayed()

        compose.onNodeWithText("Tiền mặt khi gặp").performScrollTo().performClick()
        assertEquals(emptyList<String>(), calls)
        compose.onNodeWithText("Đổi sang tiền mặt").performClick()
        assertEquals(listOf("cash"), calls)
    }

    @Test
    fun vietQrIsOffWhenTheSellerHasNoAccount() {
        show(TradeRole.BUYER, null, sellerHasAccount = false)
        compose.onNodeWithText("Người bán chưa thêm tài khoản nhận tiền.").assertIsNotEnabled()
    }

    @Test
    fun sellerConfirmsOnlyAfterTheSecondQuestion() {
        show(TradeRole.SELLER, openQr)
        compose.onNodeWithText("Đã nhận tiền").performScrollTo().performClick()
        assertEquals(emptyList<String>(), calls)
        compose.onNodeWithText("Không").assertIsDisplayed()
        compose.onNodeWithText("Bạn xác nhận đã nhận", substring = true).assertIsDisplayed()
    }

    @Test
    fun sellerWithoutAnAccountIsSentToAddOne() {
        show(TradeRole.SELLER, null, sellerHasAccount = false)
        compose.onNodeWithText("Thêm tài khoản nhận tiền").performClick()
        assertEquals(listOf("account"), calls)
    }

    @Test
    fun picksABankFromTheSearchedList() {
        var form = PayoutForm()
        val banks = listOf(
            Bank("970436", "VCB", "Vietcombank", "Ngân hàng TMCP Ngoại Thương Việt Nam"),
            Bank("970407", "TCB", "Techcombank", "Ngân hàng TMCP Kỹ Thương Việt Nam")
        )
        compose.setContent {
            NearbyTheme {
                PayoutAccountScreen(
                    state = PayoutAccountUiState(loading = false, banks = banks, editing = true),
                    onBack = {},
                    onRetry = {},
                    onStartEditing = {},
                    onStopEditing = {},
                    onEdit = { _, change -> form = change(form) },
                    onSave = {},
                    onMessageShown = {}
                )
            }
        }
        compose.onNodeWithText("Chọn ngân hàng").performClick()
        compose.waitForIdle()
        compose.onNode(hasSetTextAction() and hasAnyAncestor(isDialog())).performTextInput("ky thuong")
        compose.onNodeWithText("Vietcombank").assertDoesNotExist()
        compose.onNodeWithText("Techcombank").performClick()
        assertEquals("970407", form.bank?.bin)
    }
}
