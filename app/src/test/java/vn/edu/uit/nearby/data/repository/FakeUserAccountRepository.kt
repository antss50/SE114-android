package vn.edu.uit.nearby.data.repository

import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.domain.model.AccountDeletionResult
import vn.edu.uit.nearby.domain.model.BlockedUser
import vn.edu.uit.nearby.domain.model.BlockedUsersPage
import vn.edu.uit.nearby.domain.model.LocationConsent
import vn.edu.uit.nearby.domain.model.TradingGateStatus
import vn.edu.uit.nearby.domain.model.UserConsentItem
import vn.edu.uit.nearby.domain.model.UserProfile
import vn.edu.uit.nearby.domain.repository.UserAccountRepository

class FakeUserAccountRepository : UserAccountRepository {

    var updateDisplayNameResult: AppResult<UserProfile> = AppResult.Success(FakeAuthRepository.defaultProfile())
    var changeAvatarResult: AppResult<UserProfile> = AppResult.Success(
        FakeAuthRepository.defaultProfile().copy(avatarUrl = "https://cdn.nearby/avatar.jpg")
    )
    var removeAvatarResult: AppResult<Unit> = AppResult.Success(Unit)
    var changePasswordResult: AppResult<Unit> = AppResult.Success(Unit)
    var updateEmailResult: AppResult<Unit> = AppResult.Success(Unit)
    var resendEmailVerificationResult: AppResult<Unit> = AppResult.Success(Unit)
    var verifyEmailResult: AppResult<Unit> = AppResult.Success(Unit)
    var locationConsentResult: AppResult<LocationConsent> = AppResult.Success(
        LocationConsent(
            granted = false,
            termsVersion = null,
            consentedAt = null,
            withdrawnAt = null,
            currentTermsVersion = "1.0"
        )
    )
    var grantLocationConsentResult: AppResult<LocationConsent> = AppResult.Success(
        LocationConsent(
            granted = true,
            termsVersion = "1.0",
            consentedAt = "2026-12-21T10:00:00Z",
            withdrawnAt = null,
            currentTermsVersion = "1.0"
        )
    )
    var withdrawLocationConsentResult: AppResult<Unit> = AppResult.Success(Unit)
    var consentsResult: AppResult<List<UserConsentItem>> = AppResult.Success(
        listOf(
            UserConsentItem("TERMS", true, "1.0", "2026-10-01T00:00:00Z", null),
            UserConsentItem("PRIVACY", true, "1.0", "2026-10-01T00:00:00Z", null),
            UserConsentItem("PRECISE_LOCATION", false, null, null, null),
            UserConsentItem("PUSH_MARKETING", false, null, null, null)
        )
    )
    var grantPushMarketingResult: AppResult<UserConsentItem> = AppResult.Success(
        UserConsentItem("PUSH_MARKETING", true, "1.0", "2026-12-21T10:00:00Z", null)
    )
    var withdrawPushMarketingResult: AppResult<Unit> = AppResult.Success(Unit)
    var deleteAccountResult: AppResult<AccountDeletionResult> = AppResult.Success(
        AccountDeletionResult(status = "PENDING_DELETION", deleteAfter = "2026-12-28T10:00:00Z")
    )
    var blockedUsersResult: AppResult<BlockedUsersPage> = AppResult.Success(
        BlockedUsersPage(
            items = listOf(BlockedUser("u2", "Người dùng B", null, "2026-12-20T00:00:00Z")),
            nextCursor = null,
            hasMore = false
        )
    )
    var blockUserResult: AppResult<Unit> = AppResult.Success(Unit)
    var unblockUserResult: AppResult<Unit> = AppResult.Success(Unit)
    var tradingGateResult: AppResult<TradingGateStatus> = AppResult.Success(
        TradingGateStatus(open = true, failures = emptyList())
    )

    val blockedIds = mutableListOf<String>()
    val unblockedIds = mutableListOf<String>()

    override suspend fun updateDisplayName(displayName: String): AppResult<UserProfile> =
        updateDisplayNameResult

    override suspend fun changeAvatar(contentType: String, bytes: ByteArray): AppResult<UserProfile> =
        changeAvatarResult

    override suspend fun removeAvatar(): AppResult<Unit> = removeAvatarResult

    override suspend fun changePassword(currentPassword: String, newPassword: String): AppResult<Unit> =
        changePasswordResult

    override suspend fun updateEmail(email: String): AppResult<Unit> = updateEmailResult

    override suspend fun resendEmailVerification(): AppResult<Unit> = resendEmailVerificationResult

    override suspend fun verifyEmail(token: String): AppResult<Unit> = verifyEmailResult

    override suspend fun getLocationConsent(): AppResult<LocationConsent> = locationConsentResult

    override suspend fun grantLocationConsent(termsVersion: String): AppResult<LocationConsent> =
        grantLocationConsentResult

    override suspend fun withdrawLocationConsent(): AppResult<Unit> = withdrawLocationConsentResult

    override suspend fun getConsents(): AppResult<List<UserConsentItem>> = consentsResult

    override suspend fun grantPushMarketingConsent(): AppResult<UserConsentItem> =
        grantPushMarketingResult

    override suspend fun withdrawPushMarketingConsent(): AppResult<Unit> =
        withdrawPushMarketingResult

    override suspend fun deleteAccount(password: String): AppResult<AccountDeletionResult> =
        deleteAccountResult

    override suspend fun getBlockedUsers(cursor: String?, limit: Int): AppResult<BlockedUsersPage> =
        blockedUsersResult

    override suspend fun blockUser(userId: String): AppResult<Unit> {
        blockedIds += userId
        return blockUserResult
    }

    override suspend fun unblockUser(userId: String): AppResult<Unit> {
        unblockedIds += userId
        return unblockUserResult
    }

    override suspend fun getTradingGate(): AppResult<TradingGateStatus> = tradingGateResult
}

