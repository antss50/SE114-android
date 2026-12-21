package vn.edu.uit.nearby.core.location

import android.content.Context
import android.os.Build
import android.provider.Settings
import dagger.hilt.android.qualifiers.ApplicationContext
import vn.edu.uit.nearby.domain.model.DeviceSignals
import vn.edu.uit.nearby.domain.model.GpsFixSnapshot
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

interface GpsVerificationProvider {
    suspend fun captureFix(): GpsFixSnapshot?
    fun collectDeviceSignals(): DeviceSignals
}

/**
 * Collects soft device integrity signals (FR-AR-05) sent alongside GPS verification.
 * Signals are stored for moderation review and never reject verification on their own;
 * unreadable checks safely return null.
 */
@Singleton
class AndroidGpsVerificationProvider @Inject constructor(
    @ApplicationContext private val context: Context,
    private val locationTracker: LocationTracker
) : GpsVerificationProvider {

    override suspend fun captureFix(): GpsFixSnapshot? =
        runCatching { locationTracker.getFreshGpsFix() }.getOrNull()

    override fun collectDeviceSignals(): DeviceSignals = DeviceSignals(
        emulator = isLikelyEmulator(),
        rooted = isLikelyRooted(),
        developerOptions = isDeveloperOptionsEnabled(),
        mockLocationApp = null
    )

    private fun isLikelyEmulator(): Boolean {
        val fingerprint = Build.FINGERPRINT.lowercase()
        val model = Build.MODEL.lowercase()
        val product = Build.PRODUCT.lowercase()
        val hardware = Build.HARDWARE.lowercase()
        return fingerprint.startsWith("generic") ||
            fingerprint.contains("emulator") ||
            model.contains("emulator") ||
            model.contains("android sdk built for") ||
            product.contains("sdk") ||
            hardware.contains("goldfish") ||
            hardware.contains("ranchu")
    }

    private fun isLikelyRooted(): Boolean? = runCatching {
        val paths = listOf(
            "/system/bin/su",
            "/system/xbin/su",
            "/sbin/su",
            "/system/app/Superuser.apk"
        )
        paths.any { File(it).exists() }
    }.getOrNull()

    private fun isDeveloperOptionsEnabled(): Boolean? = runCatching {
        Settings.Global.getInt(
            context.contentResolver,
            Settings.Global.DEVELOPMENT_SETTINGS_ENABLED,
            0
        ) != 0
    }.getOrNull()
}

