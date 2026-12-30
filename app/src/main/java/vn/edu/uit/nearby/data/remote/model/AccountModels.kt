package vn.edu.uit.nearby.data.remote.model

import kotlinx.serialization.Serializable

@Serializable
data class VerifyEmailRequest(
    val token: String
)

@Serializable
data class UpdateProfileRequest(
    val displayName: String
)

@Serializable
data class AvatarUploadUrlRequest(
    val contentType: String,
    val sizeBytes: Long
)

@Serializable
data class AvatarUploadUrlResponse(
    val objectKey: String,
    val uploadUrl: String,
    val method: String = "PUT",
    val expiresAt: String? = null,
    val requiredHeaders: Map<String, String> = emptyMap()
)

@Serializable
data class ConfirmAvatarRequest(
    val objectKey: String
)

@Serializable
data class ChangePasswordRequest(
    val currentPassword: String,
    val newPassword: String
)

@Serializable
data class UpdateEmailRequest(
    val email: String
)

@Serializable
data class GrantLocationConsentRequest(
    val termsVersion: String
)

@Serializable
data class LocationConsentResponse(
    val granted: Boolean,
    val termsVersion: String? = null,
    val consentedAt: String? = null,
    val withdrawnAt: String? = null,
    val currentTermsVersion: String
)

@Serializable
data class ConsentItemResponse(
    val purpose: String,
    val granted: Boolean,
    val policyVersion: String? = null,
    val grantedAt: String? = null,
    val withdrawnAt: String? = null
)

@Serializable
data class DeleteAccountRequest(
    val password: String
)

@Serializable
data class AccountDeletionResponse(
    val status: String,
    val deleteAfter: String
)

@Serializable
data class BlockedUserResponse(
    val userId: String,
    val displayName: String,
    val avatarUrl: String? = null,
    val blockedAt: String
)

@Serializable
data class BlockedUsersPageResponse(
    val items: List<BlockedUserResponse> = emptyList(),
    val nextCursor: String? = null,
    val hasMore: Boolean = false
)

@Serializable
data class TradingGateResponse(
    val open: Boolean,
    val failures: List<String> = emptyList()
)

