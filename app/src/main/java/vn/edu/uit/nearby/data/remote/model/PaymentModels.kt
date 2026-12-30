package vn.edu.uit.nearby.data.remote.model

import kotlinx.serialization.Serializable

// Payment API (backend docs/api/payment-api.md), without Safe Payment.

@Serializable
data class PaymentOptionDto(val method: String, val enabled: Boolean, val disabledReason: String? = null)

@Serializable
data class PaymentOptionsDto(
    val transactionVersion: Long,
    val chosenMethod: String,
    val price: Long,
    val methodLocked: Boolean = false,
    val livePaymentId: String? = null,
    val paymentStatus: String = "NONE",
    val options: List<PaymentOptionDto> = emptyList()
)

@Serializable
data class ChoosePaymentMethodRequest(val method: String, val version: Long)

@Serializable
data class VietQrIssuedDto(val paymentId: String)

@Serializable
data class PaymentSummaryDto(
    val paymentId: String,
    val transactionId: String,
    val role: String,
    val method: String,
    val status: String,
    val amount: Long,
    val fee: Long = 0,
    val total: Long,
    val counterpartName: String,
    val createdAt: String,
    val sellerRefundedAt: String? = null
)

@Serializable
data class PaymentDetailDto(
    val summary: PaymentSummaryDto,
    val paymentCode: String? = null,
    val transferMemo: String? = null,
    val qrPayload: String? = null,
    val confirmedAt: String? = null,
    val sellerBankName: String? = null,
    val sellerMaskedAccount: String? = null
)

@Serializable
data class BankDto(val bin: String, val code: String, val shortName: String, val name: String)

@Serializable
data class PayoutAccountDto(
    val bankBin: String,
    val bankName: String,
    val maskedAccountNumber: String,
    val accountHolderName: String
)

@Serializable
data class SavePayoutAccountRequest(
    val bankBin: String,
    val accountNumber: String,
    val accountHolderName: String,
    val password: String
) {
    override fun toString() = "SavePayoutAccountRequest(bankBin=$bankBin)"
}
