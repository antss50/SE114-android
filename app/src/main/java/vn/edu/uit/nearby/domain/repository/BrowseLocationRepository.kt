package vn.edu.uit.nearby.domain.repository

import kotlinx.coroutines.flow.Flow
import vn.edu.uit.nearby.domain.model.Coordinates

/** The area a guest, or a user without a verified area, picked on the map. Kept on this device only. */
interface BrowseLocationRepository {
    /** Null until the user picks an area. */
    val chosenLocation: Flow<Coordinates?>
    suspend fun choose(location: Coordinates)
    suspend fun clear()
}
