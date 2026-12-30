package vn.edu.uit.nearby.data.repository

import kotlinx.coroutines.flow.Flow
import vn.edu.uit.nearby.core.location.LocationTracker
import vn.edu.uit.nearby.domain.model.Coordinates
import vn.edu.uit.nearby.domain.repository.LocationRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LocationRepositoryImpl @Inject constructor(
    private val locationTracker: LocationTracker
) : LocationRepository {

    override suspend fun getCurrentLocation(): Coordinates? =
        locationTracker.getCurrentLocation()

    override fun observeLocationUpdates(intervalMs: Long): Flow<Coordinates> =
        locationTracker.observeLocationUpdates(intervalMs)
}

