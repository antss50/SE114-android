package vn.edu.uit.nearby.data.repository

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import retrofit2.Response
import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.core.common.DomainError
import vn.edu.uit.nearby.core.network.PresignedUploader
import vn.edu.uit.nearby.core.storage.TokenStorage
import vn.edu.uit.nearby.data.mapper.ErrorMapper
import vn.edu.uit.nearby.data.remote.api.AuthApiService
import vn.edu.uit.nearby.data.remote.api.UserApiService
import vn.edu.uit.nearby.data.remote.model.AvatarUploadUrlRequest
import vn.edu.uit.nearby.data.remote.model.BlockedUserResponse
import vn.edu.uit.nearby.data.remote.model.ChangePasswordRequest
import vn.edu.uit.nearby.data.remote.model.ConfirmAvatarRequest
import vn.edu.uit.nearby.data.remote.model.ConsentItemResponse
import vn.edu.uit.nearby.data.remote.model.DeleteAccountRequest
import vn.edu.uit.nearby.data.remote.model.GrantLocationConsentRequest
import vn.edu.uit.nearby.data.remote.model.LocationConsentResponse
import vn.edu.uit.nearby.data.remote.model.ProfileResponse
import vn.edu.uit.nearby.data.remote.model.UpdateEmailRequest
import vn.edu.uit.nearby.data.remote.model.UpdateProfileRequest
import vn.edu.uit.nearby.data.remote.model.VerifyEmailRequest
import vn.edu.uit.nearby.di.IoDispatcher
import vn.edu.uit.nearby.domain.model.AccountDeletionResult
import vn.edu.uit.nearby.domain.model.BlockedUser
import vn.edu.uit.nearby.domain.model.BlockedUsersPage
import vn.edu.uit.nearby.domain.model.LocationConsent
import vn.edu.uit.nearby.domain.model.TradingGateStatus
import vn.edu.uit.nearby.domain.model.UserArea
import vn.edu.uit.nearby.domain.model.UserConsentItem
import vn.edu.uit.nearby.domain.model.UserProfile
import vn.edu.uit.nearby.domain.model.UserReputation
import vn.edu.uit.nearby.domain.repository.AuthRepository
import vn.edu.uit.nearby.domain.repository.UserAccountRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserAccountRepositoryImpl @Inject constructor(
    private val userApiService: UserApiService,
    private val authApiService: AuthApiService,
    private val authRepository: AuthRepository,
    private val presignedUploader: PresignedUploader,
    private val tokenStorage: TokenStorage,
    private val errorMapper: ErrorMapper,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : UserAccountRepository {

    override suspend fun updateDisplayName(displayName: String): AppResult<UserProfile> = safeCall {
        val updated = userApiService.updateProfile(
            UpdateProfileRequest(displayName = displayName.trim())
        ).toDomainProfile()
        runCatching { authRepository.fetchCurrentProfile() }
        updated
    }

    override suspend fun changeAvatar(contentType: String, bytes: ByteArray): AppResult<UserProfile> =
        withContext(ioDispatcher) {
            val normalizedType = PresignedUploader.normalizeContentType(contentType)
            if (!PresignedUploader.isAllowedImage(normalizedType, bytes.size.toLong())) {
                return@withContext AppResult.Error(DomainError.InvalidImage)
            }

            try {
                val ticket = userApiService.createAvatarUploadUrl(
                    AvatarUploadUrlRequest(
                        contentType = normalizedType,
                        sizeBytes = bytes.size.toLong()
                    )
                )
                val headers = ticket.requiredHeaders.ifEmpty {
                    mapOf("Content-Type" to normalizedType)
                }
                when (val uploadResult = presignedUploader.uploadBytes(ticket.uploadUrl, bytes, headers)) {
                    is AppResult.Error -> return@withContext uploadResult
                    is AppResult.Success -> Unit
                }
                val updated = userApiService.confirmAvatar(
                    ConfirmAvatarRequest(objectKey = ticket.objectKey)
                ).toDomainProfile()
                runCatching { authRepository.fetchCurrentProfile() }
                AppResult.Success(updated)
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                AppResult.Error(errorMapper.map(t))
            }
        }

    override suspend fun removeAvatar(): AppResult<Unit> = safeUnitCall {
        val response = userApiService.deleteAvatar()
        if (response.isSuccessful) {
            runCatching { authRepository.fetchCurrentProfile() }
        }
        response
    }

    override suspend fun changePassword(
        currentPassword: String,
        newPassword: String
    ): AppResult<Unit> = safeUnitCall {
        userApiService.changePassword(
            ChangePasswordRequest(
                currentPassword = currentPassword,
                newPassword = newPassword
            )
        )
    }

    override suspend fun updateEmail(email: String): AppResult<Unit> = safeUnitCall {
        val response = userApiService.updateEmail(UpdateEmailRequest(email = email.trim()))
        if (response.isSuccessful) {
            runCatching { authRepository.fetchCurrentProfile() }
        }
        response
    }

    override suspend fun resendEmailVerification(): AppResult<Unit> = safeUnitCall {
        userApiService.resendEmailVerification()
    }

    override suspend fun verifyEmail(token: String): AppResult<Unit> = safeUnitCall {
        val response = authApiService.verifyEmail(VerifyEmailRequest(token = token.trim()))
        if (response.isSuccessful) {
            runCatching { authRepository.fetchCurrentProfile() }
        }
        response
    }

    override suspend fun getLocationConsent(): AppResult<LocationConsent> = safeCall {
        userApiService.getLocationConsent().toDomain()
    }

    override suspend fun grantLocationConsent(termsVersion: String): AppResult<LocationConsent> = safeCall {
        userApiService.grantLocationConsent(
            GrantLocationConsentRequest(termsVersion = termsVersion)
        ).toDomain()
    }

    override suspend fun withdrawLocationConsent(): AppResult<Unit> = safeUnitCall {
        userApiService.withdrawLocationConsent()
    }

    override suspend fun getConsents(): AppResult<List<UserConsentItem>> = safeCall {
        userApiService.getConsents().map(ConsentItemResponse::toDomain)
    }

    override suspend fun grantPushMarketingConsent(): AppResult<UserConsentItem> = safeCall {
        userApiService.grantPushMarketingConsent().toDomain()
    }

    override suspend fun withdrawPushMarketingConsent(): AppResult<Unit> = safeUnitCall {
        userApiService.withdrawPushMarketingConsent()
    }

    override suspend fun deleteAccount(password: String): AppResult<AccountDeletionResult> = safeCall {
        val result = userApiService.deleteAccount(DeleteAccountRequest(password = password))
        tokenStorage.clear()
        AccountDeletionResult(
            status = result.status,
            deleteAfter = result.deleteAfter
        )
    }

    override suspend fun getBlockedUsers(cursor: String?, limit: Int): AppResult<BlockedUsersPage> = safeCall {
        val page = userApiService.getBlockedUsers(cursor = cursor, limit = limit)
        BlockedUsersPage(
            items = page.items.map(BlockedUserResponse::toDomain),
            nextCursor = page.nextCursor,
            hasMore = page.hasMore
        )
    }

    override suspend fun blockUser(userId: String): AppResult<Unit> = safeUnitCall {
        userApiService.blockUser(userId)
    }

    override suspend fun unblockUser(userId: String): AppResult<Unit> = safeUnitCall {
        userApiService.unblockUser(userId)
    }

    override suspend fun getTradingGate(): AppResult<TradingGateStatus> = safeCall {
        val gate = userApiService.getTradingGate()
        TradingGateStatus(open = gate.open, failures = gate.failures)
    }

    private suspend inline fun <T> safeCall(crossinline block: suspend () -> T): AppResult<T> =
        withContext(ioDispatcher) {
            try {
                AppResult.Success(block())
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                AppResult.Error(errorMapper.map(t))
            }
        }

    private suspend inline fun safeUnitCall(
        crossinline block: suspend () -> Response<Unit>
    ): AppResult<Unit> = withContext(ioDispatcher) {
        try {
            val response = block()
            if (response.isSuccessful) {
                AppResult.Success(Unit)
            } else {
                AppResult.Error(
                    errorMapper.mapHttpError(
                        statusCode = response.code(),
                        rawBody = response.errorBody()?.string(),
                        retryAfterHeader = response.headers()["Retry-After"],
                        fallbackMessage = response.message()
                    )
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            AppResult.Error(errorMapper.map(t))
        }
    }
}

private fun ProfileResponse.toDomainProfile() = UserProfile(
    id = id,
    phone = phone,
    email = email,
    displayName = displayName,
    avatarUrl = avatarUrl,
    role = role,
    status = status,
    areas = areas.map { area ->
        UserArea(
            id = area.id,
            label = area.label,
            localityName = area.localityName,
            status = area.status,
            active = area.active,
            expiresAt = area.expiresAt
        )
    },
    phoneVerified = phoneVerified,
    emailVerified = emailVerified,
    createdAt = createdAt,
    displayNameChangeAllowedAt = displayNameChangeAllowedAt,
    reputation = reputation?.let {
        UserReputation(
            score = it.score,
            tier = it.tier,
            reviewCount = it.reviewCount,
            completedCount = it.completedCount,
            responseRate = it.responseRate
        )
    }
)

private fun LocationConsentResponse.toDomain() = LocationConsent(
    granted = granted,
    termsVersion = termsVersion,
    consentedAt = consentedAt,
    withdrawnAt = withdrawnAt,
    currentTermsVersion = currentTermsVersion
)

private fun ConsentItemResponse.toDomain() = UserConsentItem(
    purpose = purpose,
    granted = granted,
    policyVersion = policyVersion,
    grantedAt = grantedAt,
    withdrawnAt = withdrawnAt
)

private fun BlockedUserResponse.toDomain() = BlockedUser(
    userId = userId,
    displayName = displayName,
    avatarUrl = avatarUrl,
    blockedAt = blockedAt
)

