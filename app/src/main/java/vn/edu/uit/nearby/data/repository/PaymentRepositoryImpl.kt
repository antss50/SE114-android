package vn.edu.uit.nearby.data.repository

import kotlinx.coroutines.CoroutineDispatcher
import retrofit2.HttpException
import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.core.common.IdempotencyKeyGenerator
import vn.edu.uit.nearby.data.mapper.ErrorMapper
import vn.edu.uit.nearby.data.remote.api.PaymentApiService
import vn.edu.uit.nearby.data.remote.model.ChoosePaymentMethodRequest
import vn.edu.uit.nearby.data.remote.model.PaymentDetailDto
import vn.edu.uit.nearby.data.remote.model.PaymentOptionsDto
import vn.edu.uit.nearby.data.remote.model.PaymentSummaryDto
import vn.edu.uit.nearby.data.remote.model.PayoutAccountDto
import vn.edu.uit.nearby.data.remote.model.SavePayoutAccountRequest
import vn.edu.uit.nearby.di.IoDispatcher
import vn.edu.uit.nearby.domain.model.Bank
import vn.edu.uit.nearby.domain.model.Page
import vn.edu.uit.nearby.domain.model.PaymentDetail
import vn.edu.uit.nearby.domain.model.PaymentOption
import vn.edu.uit.nearby.domain.model.PaymentOptions
import vn.edu.uit.nearby.domain.model.PaymentRole
import vn.edu.uit.nearby.domain.model.PaymentSummary
import vn.edu.uit.nearby.domain.model.PayoutAccount
import vn.edu.uit.nearby.domain.model.PayoutAccountInput
import vn.edu.uit.nearby.domain.repository.PaymentRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PaymentRepositoryImpl @Inject constructor(
    private val api: PaymentApiService,
    private val keys: IdempotencyKeyGenerator,
    private val errorMapper: ErrorMapper,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : PaymentRepository {

    override suspend fun options(transactionId: String) = call { api.options(transactionId).toDomain() }

    override suspend fun chooseMethod(transactionId: String, method: String, transactionVersion: Long) = call {
        api.chooseMethod(transactionId, ChoosePaymentMethodRequest(method, transactionVersion)).toDomain()
    }

    override suspend fun issueVietQr(transactionId: String) = call {
        api.issueVietQr(transactionId, keys.generate()).paymentId
    }

    override suspend fun payment(id: String) = call { api.payment(id).toDomain() }

    override suspend fun confirmReceived(paymentId: String) = call { api.confirmReceived(paymentId).toDomain() }

    override suspend fun history(role: PaymentRole?, cursor: String?) = call {
        val page = api.history(role?.name, cursor)
        Page(page.items.map { it.toDomain() }, page.nextCursor.takeIf { page.hasMore })
    }

    override suspend fun payoutAccount() = call {
        val response = api.payoutAccount()
        if (!response.isSuccessful) throw HttpException(response)
        response.body()?.toDomain()
    }

    override suspend fun banks() = call { api.banks().map { Bank(it.bin, it.code, it.shortName, it.name) } }

    override suspend fun savePayoutAccount(input: PayoutAccountInput) = call {
        api.savePayoutAccount(
            SavePayoutAccountRequest(input.bankBin, input.accountNumber, input.accountHolderName, input.password)
        ).toDomain()
    }

    private suspend fun <T> call(block: suspend () -> T): AppResult<T> = apiCall(ioDispatcher, errorMapper, block)
}

private fun PaymentOptionsDto.toDomain() = PaymentOptions(
    transactionVersion = transactionVersion,
    chosenMethod = chosenMethod,
    price = price,
    methodLocked = methodLocked,
    livePaymentId = livePaymentId,
    paymentStatus = paymentStatus,
    options = options.map { PaymentOption(it.method, it.enabled, it.disabledReason) }
)

private fun PaymentSummaryDto.toDomain() = PaymentSummary(
    id = paymentId,
    transactionId = transactionId,
    role = if (role == PaymentRole.PAYEE.name) PaymentRole.PAYEE else PaymentRole.PAYER,
    method = method,
    status = status,
    amount = amount,
    fee = fee,
    total = total,
    counterpartName = counterpartName,
    createdAt = createdAt,
    sellerRefundedAt = sellerRefundedAt
)

private fun PaymentDetailDto.toDomain() = PaymentDetail(
    summary = summary.toDomain(),
    code = paymentCode,
    transferMemo = transferMemo,
    qrPayload = qrPayload,
    confirmedAt = confirmedAt,
    sellerBankName = sellerBankName,
    sellerMaskedAccount = sellerMaskedAccount
)

private fun PayoutAccountDto.toDomain() = PayoutAccount(bankBin, bankName, maskedAccountNumber, accountHolderName)
