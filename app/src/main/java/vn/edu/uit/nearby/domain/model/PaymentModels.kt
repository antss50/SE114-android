package vn.edu.uit.nearby.domain.model

object PaymentMethod {
    const val CASH = "CASH"
    const val BANK_TRANSFER_QR = "BANK_TRANSFER_QR"
    const val SAFE_PAYMENT = "SAFE_PAYMENT"
}

/** Payment state machine (backend payment-api.md); NONE is a transaction without a payment. */
object PaymentStatus {
    const val NONE = "NONE"
    const val QR_ISSUED = "QR_ISSUED"
    const val CONFIRMED_BY_SELLER = "CONFIRMED_BY_SELLER"
    const val VOIDED = "VOIDED"
    const val PENDING = "PENDING"
    const val SUCCEEDED_HELD = "SUCCEEDED_HELD"
    const val FAILED = "FAILED"
    const val EXPIRED = "EXPIRED"
    const val RELEASED = "RELEASED"
    const val REFUND_PENDING = "REFUND_PENDING"
    const val REFUNDED = "REFUNDED"
    const val REFUND_FAILED = "REFUND_FAILED"
}

enum class PaymentRole { PAYER, PAYEE }

data class PaymentOption(val method: String, val enabled: Boolean, val disabledReason: String?)

data class PaymentOptions(
    /** Sent back when the buyer changes the method. */
    val transactionVersion: Long,
    val chosenMethod: String,
    val price: Long,
    /** A Safe Payment is in progress, so the method cannot change. */
    val methodLocked: Boolean,
    val livePaymentId: String?,
    val paymentStatus: String,
    val options: List<PaymentOption>
) {
    fun option(method: String): PaymentOption? = options.firstOrNull { it.method == method }
}

data class PaymentSummary(
    val id: String,
    val transactionId: String,
    val role: PaymentRole,
    val method: String,
    val status: String,
    val amount: Long,
    val fee: Long,
    val total: Long,
    val counterpartName: String,
    val createdAt: String,
    val sellerRefundedAt: String? = null
)

data class PaymentDetail(
    val summary: PaymentSummary,
    val code: String?,
    val transferMemo: String?,
    val qrPayload: String?,
    val confirmedAt: String?,
    val sellerBankName: String?,
    val sellerMaskedAccount: String?
)

data class Bank(val bin: String, val code: String, val shortName: String, val name: String)

/** The server only ever returns the masked number. */
data class PayoutAccount(
    val bankBin: String,
    val bankName: String,
    val maskedAccountNumber: String,
    val accountHolderName: String
)

data class PayoutAccountInput(
    val bankBin: String,
    val accountNumber: String,
    val accountHolderName: String,
    val password: String
) {
    override fun toString() = "PayoutAccountInput(bankBin=$bankBin)"
}
