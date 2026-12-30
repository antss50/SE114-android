package vn.edu.uit.nearby.domain.usecase

import vn.edu.uit.nearby.domain.model.Coordinates
import vn.edu.uit.nearby.domain.repository.LocationRepository
import javax.inject.Inject

class GetCurrentLocationUseCase @Inject constructor(
    private val locationRepository: LocationRepository
) {
    suspend operator fun invoke(): Coordinates? = locationRepository.getCurrentLocation()
}

