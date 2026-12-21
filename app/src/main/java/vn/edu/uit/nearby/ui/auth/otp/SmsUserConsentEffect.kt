package vn.edu.uit.nearby.ui.auth.otp

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.os.BundleCompat
import com.google.android.gms.auth.api.phone.SmsRetriever
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.gms.common.api.Status

@Composable
fun SmsUserConsentEffect(
    restartKey: Any?,
    onOtpExtracted: (String) -> Unit
) {
    val context = LocalContext.current
    val currentOnOtpExtracted by rememberUpdatedState(onOtpExtracted)

    val smsConsentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val message = result.data?.getStringExtra(SmsRetriever.EXTRA_SMS_MESSAGE).orEmpty()
            val code = Regex("\\b\\d{6}\\b").find(message)?.value
            if (!code.isNullOrBlank()) {
                currentOnOtpExtracted(code)
            }
        }
    }

    LaunchedEffect(restartKey) {
        runCatching {
            SmsRetriever.getClient(context).startSmsUserConsent(null)
        }
    }

    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                if (intent?.action != SmsRetriever.SMS_RETRIEVED_ACTION) return
                val extras = intent.extras ?: return
                val status = BundleCompat.getParcelable(
                    extras,
                    SmsRetriever.EXTRA_STATUS,
                    Status::class.java
                ) ?: return
                if (status.statusCode == CommonStatusCodes.SUCCESS) {
                    val consentIntent = BundleCompat.getParcelable(
                        extras,
                        SmsRetriever.EXTRA_CONSENT_INTENT,
                        Intent::class.java
                    ) ?: return
                    runCatching {
                        smsConsentLauncher.launch(consentIntent)
                    }
                }
            }
        }

        val filter = IntentFilter(SmsRetriever.SMS_RETRIEVED_ACTION)
        ContextCompat.registerReceiver(
            context,
            receiver,
            filter,
            SmsRetriever.SEND_PERMISSION,
            null,
            ContextCompat.RECEIVER_EXPORTED
        )

        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }
}

