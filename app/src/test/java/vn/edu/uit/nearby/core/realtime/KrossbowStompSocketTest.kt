package vn.edu.uit.nearby.core.realtime

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import okhttp3.OkHttpClient
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.concurrent.CopyOnWriteArrayList

/** Real STOMP frames over a real WebSocket, against a small scripted server. */
class KrossbowStompSocketTest {

    private val server = MockWebServer()
    private val client = OkHttpClient()
    private val frames = CopyOnWriteArrayList<String>()

    @AfterEach
    fun tearDown() {
        client.dispatcher.executorService.shutdown()
        client.connectionPool.evictAll()
        server.shutdown()
    }

    private fun start(onConnect: String): KrossbowStompSocket {
        server.enqueue(MockResponse().withWebSocketUpgrade(object : WebSocketListener() {
            override fun onMessage(webSocket: WebSocket, text: String) {
                frames += text
                when {
                    text.startsWith("CONNECT") || text.startsWith("STOMP") -> {
                        webSocket.send(onConnect)
                        if (onConnect.startsWith("ERROR")) webSocket.close(1002, null)
                    }
                    text.startsWith("SUBSCRIBE") -> {
                        val id = Regex("\nid:(.+)").find(text)?.groupValues?.get(1)
                        webSocket.send("MESSAGE\nsubscription:$id\nmessage-id:1\ndestination:/user/queue/messages\n\nhello\u0000")
                    }
                }
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                webSocket.close(code, reason)
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) = Unit
        }))
        server.start()
        return KrossbowStompSocket(client, "ws://${server.hostName}:${server.port}/ws")
    }

    @Test
    fun `sends the token and heartbeat in CONNECT and receives a subscribed message`() = runBlocking(Dispatchers.IO) {
        val socket = start("CONNECTED\nversion:1.2\nheart-beat:10000,10000\n\n\u0000")
        var body: String? = null

        withTimeout(10_000) {
            socket.use("token-1") { subscriber -> body = subscriber.subscribe("/user/queue/messages").first() }
        }

        assertEquals("hello", body)
        assertEquals("/ws", server.takeRequest().path)
        assertTrue(frames.first().contains("Authorization:Bearer token-1"))
        assertTrue(frames.first().contains("heart-beat:10000,10000"))
        assertTrue(frames.any { it.startsWith("SUBSCRIBE") && it.contains("destination:/user/queue/messages") })
    }

    @Test
    fun `an ERROR answer to CONNECT is reported as a refusal`() = runBlocking(Dispatchers.IO) {
        val socket = start("ERROR\nmessage:UNAUTHENTICATED\n\n\u0000")

        val failure = withTimeout(10_000) { runCatching { socket.use("old") {} }.exceptionOrNull() }

        assertTrue(failure is StompRefusedException, "was $failure")
    }
}
