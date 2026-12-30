package vn.edu.uit.nearby.core.storage

import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.google.crypto.tink.Aead
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Keeps the short-lived access token in memory and persists the rotating refresh token
 * in Jetpack DataStore encrypted via Google Tink AEAD.
 */
@Singleton
class TokenStore @Inject constructor(
    private val dataStore: DataStore<Preferences>,
    private val aead: Aead
) : TokenStorage {
    private val refreshTokenKey = stringPreferencesKey("encrypted_refresh_token")

    private val _accessToken = MutableStateFlow<String?>(null)
    override val accessToken: StateFlow<String?> = _accessToken.asStateFlow()

    @Volatile
    private var accessTokenExpiresAtRaw: String? = null

    @Volatile
    private var accessTokenExpiresAtEpochMs: Long? = null

    override fun currentAccessToken(): String? = _accessToken.value

    override fun currentAccessTokenExpiresAt(): String? = accessTokenExpiresAtRaw

    override fun isAccessTokenExpiringSoon(
        thresholdSeconds: Long,
        nowEpochMs: Long
    ): Boolean {
        val expiresAtMs = accessTokenExpiresAtEpochMs ?: return false
        return expiresAtMs - nowEpochMs <= thresholdSeconds * 1_000L
    }

    override suspend fun saveTokens(
        accessToken: String,
        accessTokenExpiresAt: String,
        refreshToken: String
    ) {
        _accessToken.value = accessToken
        accessTokenExpiresAtRaw = accessTokenExpiresAt
        accessTokenExpiresAtEpochMs = runCatching {
            Instant.parse(accessTokenExpiresAt).toEpochMilli()
        }.getOrNull()
        saveRefreshToken(refreshToken)
    }

    suspend fun saveRefreshToken(token: String) {
        val ciphertext = aead.encrypt(token.toByteArray(Charsets.UTF_8), ASSOCIATED_DATA)
        val encoded = Base64.encodeToString(ciphertext, Base64.NO_WRAP)
        dataStore.edit { prefs ->
            prefs[refreshTokenKey] = encoded
        }
    }

    fun observeRefreshToken(): Flow<String?> = dataStore.data.map { prefs ->
        val encoded = prefs[refreshTokenKey] ?: return@map null
        runCatching {
            val ciphertext = Base64.decode(encoded, Base64.NO_WRAP)
            val plaintext = aead.decrypt(ciphertext, ASSOCIATED_DATA)
            String(plaintext, Charsets.UTF_8)
        }.getOrNull()
    }

    override suspend fun getRefreshToken(): String? {
        val prefs = dataStore.data.firstOrNull() ?: return null
        val encoded = prefs[refreshTokenKey] ?: return null
        val decoded = runCatching {
            val ciphertext = Base64.decode(encoded, Base64.NO_WRAP)
            val plaintext = aead.decrypt(ciphertext, ASSOCIATED_DATA)
            String(plaintext, Charsets.UTF_8)
        }.getOrNull()
        if (decoded == null) {
            clear()
        }
        return decoded
    }

    override suspend fun clear() {
        _accessToken.value = null
        accessTokenExpiresAtRaw = null
        accessTokenExpiresAtEpochMs = null
        dataStore.edit { prefs ->
            prefs.remove(refreshTokenKey)
        }
    }

    companion object {
        private val ASSOCIATED_DATA = "nearby_refresh_token".toByteArray(Charsets.UTF_8)
    }
}
