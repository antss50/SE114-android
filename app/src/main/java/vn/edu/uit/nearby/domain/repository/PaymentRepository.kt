package vn.edu.uit.nearby.domain.repository

import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.domain.model.Bank
import vn.edu.uit.nearby.domain.model.Page
import vn.edu.uit.nearby.domain.model.PaymentDetail
import vn.edu.uit.nearby.domain.model.PaymentOptions
import vn.edu.uit.nearby.domain.model.PaymentRole
import vn.edu.uit.nearby.domain.model.PaymentSummary
import vn.edu.uit.nearby.domain.model.PayoutAccount
import vn.edu.uit.nearby.domain.model.PayoutAccountInput

interface PaymentRepository {
    suspend fun options(transactionId: String): AppResult<PaymentOptions>

    /** Buyer only. Choosing another method voids an issued QR. */
    suspend fun chooseMethod(transactionId: String, method: String, transactionVersion: Long): AppResult<PaymentOptions>

    /** Buyer only, after choosing BANK_TRANSFER_QR. Returns the id of the new payment. */
    suspend fun issueVietQr(transactionId: String): AppResult<String>

    suspend fun payment(id: String): AppResult<PaymentDetail>

    /** Seller only. */
    suspend fun confirmReceived(paymentId: String): AppResult<PaymentDetail>

    /** Both roles when [role] is null, newest first. */
    suspend fun history(role: PaymentRole?, cursor: String?): AppResult<Page<PaymentSummary>>

    /** Null when the user has not saved one. */
    suspend fun payoutAccount(): AppResult<PayoutAccount?>
    suspend fun banks(): AppResult<List<Bank>>
    suspend fun savePayoutAccount(input: PayoutAccountInput): AppResult<PayoutAccount>
}
