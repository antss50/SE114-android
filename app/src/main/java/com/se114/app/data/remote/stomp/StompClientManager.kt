package com.se114.app.data.remote.stomp

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.mapNotNull
import okhttp3.OkHttpClient
import org.hildan.krossbow.stomp.StompClient
import org.hildan.krossbow.stomp.StompSession
import org.hildan.krossbow.stomp.sendText
import org.hildan.krossbow.stomp.subscribeText
import org.hildan.krossbow.websocket.okhttp.OkHttpWebSocketClient

enum class StompConnectionState {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    ERROR
}

/**
 * Manages real-time STOMP WebSocket sessions using Krossbow + OkHttp.
 */
class StompClientManager(
    okHttpClient: OkHttpClient
) {
    private val stompClient = StompClient(OkHttpWebSocketClient(okHttpClient))
    private var session: StompSession? = null

    private val _connectionState = MutableStateFlow(StompConnectionState.DISCONNECTED)
    val connectionState: StateFlow<StompConnectionState> = _connectionState.asStateFlow()

    suspend fun connect(url: String) {
        if (_connectionState.value == StompConnectionState.CONNECTED) return
        _connectionState.value = StompConnectionState.CONNECTING
        try {
            session = stompClient.connect(url)
            _connectionState.value = StompConnectionState.CONNECTED
        } catch (e: Exception) {
            _connectionState.value = StompConnectionState.ERROR
            throw e
        }
    }

    suspend fun subscribe(destination: String): Flow<String> {
        val activeSession = session
            ?: error("STOMP session is not connected. Call connect() first.")
        return activeSession.subscribeText(destination).mapNotNull { it }
    }

    suspend fun send(destination: String, body: String) {
        val activeSession = session
            ?: error("STOMP session is not connected. Call connect() first.")
        activeSession.sendText(destination, body)
    }

    suspend fun disconnect() {
        try {
            session?.disconnect()
        } finally {
            session = null
            _connectionState.value = StompConnectionState.DISCONNECTED
        }
    }
}

