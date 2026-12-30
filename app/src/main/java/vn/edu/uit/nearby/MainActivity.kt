package vn.edu.uit.nearby

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.MutableStateFlow
import vn.edu.uit.nearby.core.designsystem.NearbyTheme
import vn.edu.uit.nearby.core.network.SessionEventBus
import vn.edu.uit.nearby.data.realtime.ChatConnection
import vn.edu.uit.nearby.ui.navigation.NearbyNavHost
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var sessionEventBus: SessionEventBus

    @Inject
    lateinit var chatConnection: ChatConnection

    private val deepLinkIntentState = MutableStateFlow<Intent?>(null)

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ -> }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestNotificationPermissionIfNeeded()
        // A recreated activity gets the same intent again, which was already followed.
        if (savedInstanceState == null) deepLinkIntentState.value = intent

        setContent {
            val pendingDeepLink by deepLinkIntentState.collectAsStateWithLifecycle()
            NearbyTheme {
                NearbyNavHost(
                    sessionEvents = sessionEventBus.events,
                    deepLinkIntent = pendingDeepLink,
                    onDeepLinkConsumed = { deepLinkIntentState.value = null }
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        chatConnection.onForeground()
    }

    override fun onStop() {
        if (!isChangingConfigurations) chatConnection.onBackground()
        super.onStop()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        deepLinkIntentState.value = intent
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}
