package vn.edu.uit.nearby.domain.repository

import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.domain.model.AccountDeletionResult
import vn.edu.uit.nearby.domain.model.BlockedUsersPage
import vn.edu.uit.nearby.domain.model.LocationConsent
import vn.edu.uit.nearby.domain.model.TradingGateStatus
import vn.edu.uit.nearby.domain.model.UserConsentItem
import vn.edu.uit.nearby.domain.model.UserProfile

interface UserAccountRepository {
    suspend fun updateDisplayName(displayName: String): AppResult<UserProfile>

    suspend fun changeAvatar(contentType: String, bytes: ByteArray): AppResult<UserProfile>

    suspend fun removeAvatar(): AppResult<Unit>

    suspend fun changePassword(currentPassword: String, newPassword: String): AppResult<Unit>

    suspend fun updateEmail(email: String): AppResult<Unit>

    suspend fun resendEmailVerification(): AppResult<Unit>

    suspend fun verifyEmail(token: String): AppResult<Unit>

    suspend fun getLocationConsent(): AppResult<LocationConsent>

    suspend fun grantLocationConsent(termsVersion: String): AppResult<LocationConsent>

    suspend fun withdrawLocationConsent(): AppResult<Unit>

    suspend fun getConsents(): AppResult<List<UserConsentItem>>

    suspend fun grantPushMarketingConsent(): AppResult<UserConsentItem>

    suspend fun withdrawPushMarketingConsent(): AppResult<Unit>

    suspend fun deleteAccount(password: String): AppResult<AccountDeletionResult>

    suspend fun getBlockedUsers(cursor: String? = null, limit: Int = 20): AppResult<BlockedUsersPage>

    suspend fun blockUser(userId: String): AppResult<Unit>

    suspend fun unblockUser(userId: String): AppResult<Unit>

    suspend fun getTradingGate(): AppResult<TradingGateStatus>
}

