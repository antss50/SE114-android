package vn.edu.uit.nearby.core.storage

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.first
import vn.edu.uit.nearby.domain.model.TradeRole
import java.io.IOException
import java.time.Duration
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Remembers when the user checked in, because the status endpoint only returns the combined result.
 * A meeting has one buyer and one seller, so the role keeps two accounts on one phone apart.
 */
interface CheckInReceiptStorage {
    suspend fun find(appointmentId: String, role: TradeRole): String?
    suspend fun save(appointmentId: String, role: TradeRole, recordedAt: String)
}

/** Holds server times only, no coordinates. A lost receipt must not break the trade screen. */
@Singleton
class DataStoreCheckInReceiptStorage @Inject constructor(
    private val dataStore: DataStore<Preferences>
) : CheckInReceiptStorage {

    override suspend fun find(appointmentId: String, role: TradeRole): String? = try {
        dataStore.data.first()[key(appointmentId, role)]
    } catch (_: IOException) {
        null
    }

    override suspend fun save(appointmentId: String, role: TradeRole, recordedAt: String) {
        try {
            dataStore.edit { prefs ->
                val cutoff = Instant.now().minus(RETENTION)
                prefs.asMap().keys.filter { it.name.startsWith(PREFIX) }.forEach { old ->
                    val savedAt = runCatching { Instant.parse(prefs[old] as String) }.getOrNull()
                    if (savedAt == null || savedAt.isBefore(cutoff)) prefs.remove(old)
                }
                prefs[key(appointmentId, role)] = recordedAt
            }
        } catch (_: IOException) {
            // The server has the check-in; only its time will be missing after a restart.
        }
    }

    private fun key(appointmentId: String, role: TradeRole) =
        stringPreferencesKey("$PREFIX${appointmentId}_${role.name}")

    private companion object {
        const val PREFIX = "check_in_"

        /** The server also deletes check-ins after 90 days. */
        val RETENTION: Duration = Duration.ofDays(90)
    }
}
