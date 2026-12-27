package vn.edu.uit.nearby.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import vn.edu.uit.nearby.domain.model.Coordinates
import vn.edu.uit.nearby.domain.repository.BrowseLocationRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.round

@Singleton
class BrowseLocationRepositoryImpl @Inject constructor(
    private val dataStore: DataStore<Preferences>
) : BrowseLocationRepository {

    override val chosenLocation: Flow<Coordinates?> = dataStore.data
        .map { prefs ->
            val latitude = prefs[LATITUDE]
            val longitude = prefs[LONGITUDE]
            if (latitude != null && longitude != null) Coordinates(latitude, longitude) else null
        }
        .distinctUntilChanged()

    /** Rounded to about 100 m: enough to browse, and it does not keep an exact address. */
    override suspend fun choose(location: Coordinates) {
        dataStore.edit { prefs ->
            prefs[LATITUDE] = roundToThreeDecimals(location.latitude)
            prefs[LONGITUDE] = roundToThreeDecimals(location.longitude)
        }
    }

    override suspend fun clear() {
        dataStore.edit { prefs ->
            prefs.remove(LATITUDE)
            prefs.remove(LONGITUDE)
        }
    }

    private fun roundToThreeDecimals(value: Double): Double = round(value * 1_000) / 1_000

    private companion object {
        val LATITUDE = doublePreferencesKey("browse_latitude")
        val LONGITUDE = doublePreferencesKey("browse_longitude")
    }
}
