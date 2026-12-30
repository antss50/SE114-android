package vn.edu.uit.nearby.core.storage

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/** A random id of this installation, used only to register the push token. */
@Singleton
class DeviceIdStore @Inject constructor(private val dataStore: DataStore<Preferences>) {

    suspend fun get(): String = dataStore.edit { prefs ->
        if (prefs[DEVICE_ID] == null) prefs[DEVICE_ID] = UUID.randomUUID().toString()
    }[DEVICE_ID].orEmpty()

    private companion object {
        val DEVICE_ID = stringPreferencesKey("device_id")
    }
}
