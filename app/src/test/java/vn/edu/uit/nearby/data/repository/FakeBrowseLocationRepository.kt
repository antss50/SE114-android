package vn.edu.uit.nearby.data.repository

import kotlinx.coroutines.flow.MutableStateFlow
import vn.edu.uit.nearby.domain.model.Coordinates
import vn.edu.uit.nearby.domain.repository.BrowseLocationRepository

class FakeBrowseLocationRepository(initial: Coordinates? = null) : BrowseLocationRepository {
    override val chosenLocation = MutableStateFlow(initial)
    var failure: Exception? = null

    override suspend fun choose(location: Coordinates) {
        failure?.let { throw it }
        chosenLocation.value = location
    }

    override suspend fun clear() {
        failure?.let { throw it }
        chosenLocation.value = null
    }
}
