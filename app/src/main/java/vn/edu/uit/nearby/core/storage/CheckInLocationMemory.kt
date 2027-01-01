package vn.edu.uit.nearby.core.storage

import vn.edu.uit.nearby.domain.model.Coordinates
import vn.edu.uit.nearby.domain.model.TradeRole
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Where the user last checked in, for the map on the trade screen. The server does not return it and
 * coordinates are not written to the phone, so it is gone once the app is closed.
 */
@Singleton
class CheckInLocationMemory @Inject constructor() {
    private val locations = ConcurrentHashMap<Pair<String, TradeRole>, Coordinates>()

    fun find(appointmentId: String, role: TradeRole): Coordinates? = locations[appointmentId to role]

    fun save(appointmentId: String, role: TradeRole, location: Coordinates) {
        locations[appointmentId to role] = location
    }
}
