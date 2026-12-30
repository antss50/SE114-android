package vn.edu.uit.nearby.core.location

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.os.Build
import android.os.Looper
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import vn.edu.uit.nearby.domain.model.Coordinates
import vn.edu.uit.nearby.domain.model.GpsFixSnapshot
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Wraps FusedLocationProviderClient to fetch GNSS/GPS coordinates.
 * Callers must ensure ACCESS_FINE_LOCATION or ACCESS_COARSE_LOCATION is granted.
 */
@Singleton
class LocationTracker @Inject constructor(
    @ApplicationContext context: Context
) {

    private val fusedClient: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(context)

    @SuppressLint("MissingPermission")
    suspend fun getCurrentLocation(): Coordinates? {
        val cancellationTokenSource = CancellationTokenSource()
        val location: Location? = fusedClient
            .getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cancellationTokenSource.token)
            .await()
        return location?.toCoordinates()
    }

    @SuppressLint("MissingPermission")
    suspend fun getFreshGpsFix(): GpsFixSnapshot? {
        val cancellationTokenSource = CancellationTokenSource()
        val location: Location? = fusedClient
            .getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cancellationTokenSource.token)
            .await()
        return location?.toGpsFixSnapshot()
    }

    @SuppressLint("MissingPermission")
    fun observeLocationUpdates(intervalMs: Long = 5_000L): Flow<Coordinates> = callbackFlow {
        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, intervalMs)
            .setMinUpdateIntervalMillis(intervalMs / 2)
            .build()

        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                result.lastLocation?.let { location ->
                    trySend(location.toCoordinates())
                }
            }
        }

        fusedClient.requestLocationUpdates(request, callback, Looper.getMainLooper())
        awaitClose { fusedClient.removeLocationUpdates(callback) }
    }

    private fun Location.toCoordinates(): Coordinates = Coordinates(
        latitude = latitude,
        longitude = longitude,
        accuracyMeters = if (hasAccuracy()) accuracy else null
    )

    /**
     * Converts Android Location into a backend-ready GPS fix snapshot:
     * - API 31+ uses Location.isMock; older APIs fall back to isFromMockProvider.
     * - fixTimeIso is encoded as UTC ISO-8601 so backend can enforce max fix age (120s).
     */
    @Suppress("DEPRECATION")
    private fun Location.toGpsFixSnapshot(): GpsFixSnapshot {
        val epochMs = if (time > 0L) time else System.currentTimeMillis()
        val isMocked = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            isMock
        } else {
            isFromMockProvider
        }
        return GpsFixSnapshot(
            latitude = latitude,
            longitude = longitude,
            accuracyMeters = if (hasAccuracy()) accuracy.toDouble() else 999.0,
            fixTimeIso = Instant.ofEpochMilli(epochMs).toString(),
            fixEpochMillis = epochMs,
            mockLocation = isMocked
        )
    }
}

