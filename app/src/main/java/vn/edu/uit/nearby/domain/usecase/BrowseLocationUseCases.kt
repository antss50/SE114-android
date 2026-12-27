package vn.edu.uit.nearby.domain.usecase

import kotlinx.coroutines.flow.Flow
import vn.edu.uit.nearby.domain.model.Coordinates
import vn.edu.uit.nearby.domain.repository.BrowseLocationRepository
import javax.inject.Inject

class ObserveBrowseLocationUseCase @Inject constructor(
    private val repository: BrowseLocationRepository
) {
    operator fun invoke(): Flow<Coordinates?> = repository.chosenLocation
}

class ChooseBrowseLocationUseCase @Inject constructor(
    private val repository: BrowseLocationRepository
) {
    suspend operator fun invoke(location: Coordinates) = repository.choose(location)
}

class ClearBrowseLocationUseCase @Inject constructor(
    private val repository: BrowseLocationRepository
) {
    suspend operator fun invoke() = repository.clear()
}
