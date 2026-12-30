package vn.edu.uit.nearby.domain.repository

import kotlinx.coroutines.flow.Flow
import vn.edu.uit.nearby.domain.model.Coordinates

interface LocationRepository {
    suspend fun getCurrentLocation(): Coordinates?
    fun observeLocationUpdates(intervalMs: Long = 5_000L): Flow<Coordinates>
}

