package vn.edu.uit.nearby.core.storage

import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.google.crypto.tink.Aead
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

interface OutboxStorage {
    suspend fun load(): String?
    suspend fun save(content: String?)
}

/** Unsent messages are private text, so they are encrypted like the refresh token. */
@Singleton
class EncryptedOutboxStorage @Inject constructor(
    private val dataStore: DataStore<Preferences>,
    private val aead: Aead
) : OutboxStorage {

    override suspend fun load(): String? {
        val encoded = dataStore.data.first()[OUTBOX] ?: return null
        return runCatching {
            String(aead.decrypt(Base64.decode(encoded, Base64.NO_WRAP), ASSOCIATED_DATA), Charsets.UTF_8)
        }.getOrNull()
    }

    override suspend fun save(content: String?) {
        val encoded = content?.let {
            Base64.encodeToString(aead.encrypt(it.toByteArray(Charsets.UTF_8), ASSOCIATED_DATA), Base64.NO_WRAP)
        }
        dataStore.edit { prefs -> if (encoded == null) prefs.remove(OUTBOX) else prefs[OUTBOX] = encoded }
    }

    private companion object {
        val OUTBOX = stringPreferencesKey("encrypted_chat_outbox")
        val ASSOCIATED_DATA = "nearby_chat_outbox".toByteArray(Charsets.UTF_8)
    }
}
