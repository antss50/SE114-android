package vn.edu.uit.nearby.domain.usecase.account

import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.domain.model.AccountDeletionResult
import vn.edu.uit.nearby.domain.model.BlockedUsersPage
import vn.edu.uit.nearby.domain.model.LocationConsent
import vn.edu.uit.nearby.domain.model.TradingGateStatus
import vn.edu.uit.nearby.domain.model.UserConsentItem
import vn.edu.uit.nearby.domain.model.UserProfile
import vn.edu.uit.nearby.domain.repository.UserAccountRepository
import javax.inject.Inject

class UpdateDisplayNameUseCase @Inject constructor(
    private val repository: UserAccountRepository
) {
    suspend operator fun invoke(displayName: String): AppResult<UserProfile> =
        repository.updateDisplayName(displayName)
}

class ChangeAvatarUseCase @Inject constructor(
    private val repository: UserAccountRepository
) {
    suspend operator fun invoke(contentType: String, bytes: ByteArray): AppResult<UserProfile> =
        repository.changeAvatar(contentType, bytes)
}

class RemoveAvatarUseCase @Inject constructor(
    private val repository: UserAccountRepository
) {
    suspend operator fun invoke(): AppResult<Unit> = repository.removeAvatar()
}

class ChangePasswordUseCase @Inject constructor(
    private val repository: UserAccountRepository
) {
    suspend operator fun invoke(currentPassword: String, newPassword: String): AppResult<Unit> =
        repository.changePassword(currentPassword, newPassword)
}

class UpdateEmailUseCase @Inject constructor(
    private val repository: UserAccountRepository
) {
    suspend operator fun invoke(email: String): AppResult<Unit> = repository.updateEmail(email)
}

class ResendEmailVerificationUseCase @Inject constructor(
    private val repository: UserAccountRepository
) {
    suspend operator fun invoke(): AppResult<Unit> = repository.resendEmailVerification()
}

class VerifyEmailUseCase @Inject constructor(
    private val repository: UserAccountRepository
) {
    suspend operator fun invoke(token: String): AppResult<Unit> = repository.verifyEmail(token)
}

class GetLocationConsentUseCase @Inject constructor(
    private val repository: UserAccountRepository
) {
    suspend operator fun invoke(): AppResult<LocationConsent> = repository.getLocationConsent()
}

class GrantLocationConsentUseCase @Inject constructor(
    private val repository: UserAccountRepository
) {
    suspend operator fun invoke(termsVersion: String): AppResult<LocationConsent> =
        repository.grantLocationConsent(termsVersion)
}

class WithdrawLocationConsentUseCase @Inject constructor(
    private val repository: UserAccountRepository
) {
    suspend operator fun invoke(): AppResult<Unit> = repository.withdrawLocationConsent()
}

class GetConsentsUseCase @Inject constructor(
    private val repository: UserAccountRepository
) {
    suspend operator fun invoke(): AppResult<List<UserConsentItem>> = repository.getConsents()
}

class SetPushMarketingConsentUseCase @Inject constructor(
    private val repository: UserAccountRepository
) {
    suspend operator fun invoke(enabled: Boolean): AppResult<Unit> = if (enabled) {
        when (val result = repository.grantPushMarketingConsent()) {
            is AppResult.Success -> AppResult.Success(Unit)
            is AppResult.Error -> result
        }
    } else {
        repository.withdrawPushMarketingConsent()
    }
}

class DeleteAccountUseCase @Inject constructor(
    private val repository: UserAccountRepository
) {
    suspend operator fun invoke(password: String): AppResult<AccountDeletionResult> =
        repository.deleteAccount(password)
}

class GetBlockedUsersUseCase @Inject constructor(
    private val repository: UserAccountRepository
) {
    suspend operator fun invoke(cursor: String? = null, limit: Int = 20): AppResult<BlockedUsersPage> =
        repository.getBlockedUsers(cursor, limit)
}

class BlockUserUseCase @Inject constructor(
    private val repository: UserAccountRepository
) {
    suspend operator fun invoke(userId: String): AppResult<Unit> = repository.blockUser(userId)
}

class UnblockUserUseCase @Inject constructor(
    private val repository: UserAccountRepository
) {
    suspend operator fun invoke(userId: String): AppResult<Unit> = repository.unblockUser(userId)
}

class CheckTradingGateUseCase @Inject constructor(
    private val repository: UserAccountRepository
) {
    suspend operator fun invoke(): AppResult<TradingGateStatus> = repository.getTradingGate()
}

