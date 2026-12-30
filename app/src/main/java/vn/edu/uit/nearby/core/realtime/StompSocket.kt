package vn.edu.uit.nearby.core.realtime

import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import org.hildan.krossbow.stomp.StompClient
import org.hildan.krossbow.stomp.StompConnectionException
import org.hildan.krossbow.stomp.config.HeartBeat
import org.hildan.krossbow.stomp.subscribeText
import org.hildan.krossbow.websocket.okhttp.OkHttpWebSocketClient
import java.io.IOException
import kotlin.time.Duration.Companion.seconds

/** The server answered the CONNECT frame with an error, usually because the token expired. */
class StompRefusedException(cause: Throwable) : IOException("STOMP connection refused", cause)

interface StompSocket {
    /**
     * Connects, runs [block] and always closes. Throws [StompRefusedException] when the server refuses
     * the token, and any other exception when the connection fails or is lost.
     */
    suspend fun use(accessToken: String, block: suspend (StompSubscriber) -> Unit)
}

fun interface StompSubscriber {
    /** Returns once the server knows about the subscription. The flow fails when the connection is lost. */
    suspend fun subscribe(destination: String): Flow<String>
}

class KrossbowStompSocket(okHttpClient: OkHttpClient, private val url: String) : StompSocket {

    private val client = StompClient(OkHttpWebSocketClient(okHttpClient)) {
        heartBeat = HeartBeat(minSendPeriod = 10.seconds, expectedPeriod = 10.seconds)
    }

    override suspend fun use(accessToken: String, block: suspend (StompSubscriber) -> Unit) {
        val session = try {
            client.connect(
                url = url,
                customStompConnectHeaders = mapOf("Authorization" to "Bearer $accessToken")
            )
        } catch (e: StompConnectionException) {
            throw StompRefusedException(e)
        }
        try {
            block { destination -> session.subscribeText(destination) }
        } finally {
            withContext(NonCancellable) {
                withTimeoutOrNull(2.seconds) { runCatching { session.disconnect() } }
            }
        }
    }
}
