package vn.edu.uit.nearby.core.storage

import vn.edu.uit.nearby.core.common.DomainError
import javax.inject.Inject
import javax.inject.Singleton

/** Not a data class, so the token never ends up in a log through toString. */
class AppealAccess(val sanctionId: String, val token: String)

/**
 * The 30-minute token a refused sign-in gives to a suspended or banned user (UC-SP-04). It stays in
 * memory only: after a restart the user signs in again to get a new one.
 */
@Singleton
class AppealAccessStore @Inject constructor() {

    @Volatile
    var access: AppealAccess? = null
        private set

    fun remember(error: DomainError) {
        val (sanctionId, token) = when (error) {
            is DomainError.AccountSuspended -> error.sanctionId to error.appealToken
            is DomainError.AccountBanned -> error.sanctionId to error.appealToken
            else -> return
        }
        access = if (sanctionId != null && token != null) AppealAccess(sanctionId, token) else null
    }

    fun clear() {
        access = null
    }
}
