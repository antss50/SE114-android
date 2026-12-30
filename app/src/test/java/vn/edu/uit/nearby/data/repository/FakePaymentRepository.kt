package vn.edu.uit.nearby.data.repository

import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.domain.model.Bank
import vn.edu.uit.nearby.domain.model.Page
import vn.edu.uit.nearby.domain.model.PaymentDetail
import vn.edu.uit.nearby.domain.model.PaymentMethod
import vn.edu.uit.nearby.domain.model.PaymentOption
import vn.edu.uit.nearby.domain.model.PaymentOptions
import vn.edu.uit.nearby.domain.model.PaymentRole
import vn.edu.uit.nearby.domain.model.PaymentStatus
import vn.edu.uit.nearby.domain.model.PaymentSummary
import vn.edu.uit.nearby.domain.model.PayoutAccount
import vn.edu.uit.nearby.domain.model.PayoutAccountInput
import vn.edu.uit.nearby.domain.repository.PaymentRepository

/** Behaves like the server for one transaction; commands are recorded as text in [calls]. */
class FakePaymentRepository : PaymentRepository {
    val calls = mutableListOf<String>()
    val saved = mutableListOf<PayoutAccountInput>()

    var current = options()
    var optionsError: AppResult.Error? = null
    var chooseError: AppResult.Error? = null
    var issueError: AppResult.Error? = null
    var saveError: AppResult.Error? = null
    var account: AppResult<PayoutAccount?> = AppResult.Success(null)
    var historyPages: (PaymentRole?, String?) -> AppResult<Page<PaymentSummary>> =
        { _, _ -> AppResult.Success(Page(emptyList(), null)) }

    override suspend fun options(transactionId: String) = optionsError ?: AppResult.Success(current)

    override suspend fun chooseMethod(
        transactionId: String,
        method: String,
        transactionVersion: Long
    ): AppResult<PaymentOptions> {
        calls += "choose $method v$transactionVersion"
        chooseError?.let { return it }
        val dropped = method != PaymentMethod.BANK_TRANSFER_QR && current.livePaymentId != null
        current = current.copy(
            chosenMethod = method,
            transactionVersion = transactionVersion + 1,
            livePaymentId = current.livePaymentId.takeUnless { dropped },
            paymentStatus = if (dropped) PaymentStatus.VOIDED else current.paymentStatus
        )
        return AppResult.Success(current)
    }

    override suspend fun issueVietQr(transactionId: String): AppResult<String> {
        calls += "issue $transactionId"
        issueError?.let { return it }
        current = current.copy(livePaymentId = "p1", paymentStatus = PaymentStatus.QR_ISSUED)
        return AppResult.Success("p1")
    }

    override suspend fun payment(id: String): AppResult<PaymentDetail> =
        AppResult.Success(payment(id, current.paymentStatus))

    override suspend fun confirmReceived(paymentId: String): AppResult<PaymentDetail> {
        calls += "confirm $paymentId"
        current = current.copy(livePaymentId = null, paymentStatus = PaymentStatus.CONFIRMED_BY_SELLER)
        return payment(paymentId)
    }

    override suspend fun history(role: PaymentRole?, cursor: String?) = historyPages(role, cursor)
    override suspend fun payoutAccount() = account
    override suspend fun banks() = AppResult.Success(listOf(VIETCOMBANK))

    override suspend fun savePayoutAccount(input: PayoutAccountInput): AppResult<PayoutAccount> {
        saved += input
        return saveError ?: AppResult.Success(PayoutAccount(input.bankBin, "Vietcombank", "•••• 6789", "NGUYEN VAN A"))
    }

    companion object {
        val VIETCOMBANK = Bank("970436", "VCB", "Vietcombank", "Ngân hàng TMCP Ngoại Thương Việt Nam")

        fun options(chosen: String = PaymentMethod.CASH, livePaymentId: String? = null, status: String = PaymentStatus.NONE) =
            PaymentOptions(
                transactionVersion = 3,
                chosenMethod = chosen,
                price = 850_000,
                methodLocked = false,
                livePaymentId = livePaymentId,
                paymentStatus = status,
                options = listOf(
                    PaymentOption(PaymentMethod.CASH, true, null),
                    PaymentOption(PaymentMethod.BANK_TRANSFER_QR, true, null)
                )
            )

        fun payment(id: String, status: String = PaymentStatus.QR_ISSUED) = PaymentDetail(
            summary = PaymentSummary(
                id, "tx-1", PaymentRole.PAYER, PaymentMethod.BANK_TRANSFER_QR, status, 850_000, 0, 850_000, "Lan",
                "2026-12-27T03:00:00Z"
            ),
            code = "ABCDEFGH23",
            transferMemo = "HL-ABCDEFGH23",
            qrPayload = "0002010102123854",
            confirmedAt = null,
            sellerBankName = "Vietcombank",
            sellerMaskedAccount = "•••• 6789"
        )
    }
}
