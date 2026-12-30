package vn.edu.uit.nearby.domain.model

data class LocationConsent(
    val granted: Boolean,
    val termsVersion: String?,
    val consentedAt: String?,
    val withdrawnAt: String?,
    val currentTermsVersion: String
)

data class UserConsentItem(
    val purpose: String,
    val granted: Boolean,
    val policyVersion: String?,
    val grantedAt: String?,
    val withdrawnAt: String?
)

data class BlockedUser(
    val userId: String,
    val displayName: String,
    val avatarUrl: String?,
    val blockedAt: String
)

data class BlockedUsersPage(
    val items: List<BlockedUser>,
    val nextCursor: String?,
    val hasMore: Boolean
)

data class AccountDeletionResult(
    val status: String,
    val deleteAfter: String
)

data class TradingGateStatus(
    val open: Boolean,
    val failures: List<String>
)

data class AvatarUploadTicket(
    val objectKey: String,
    val uploadUrl: String,
    val requiredHeaders: Map<String, String>
)

