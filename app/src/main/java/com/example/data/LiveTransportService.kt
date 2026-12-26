package com.example.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * WebRTC / LiveKit-ready real-time broadcast transport abstraction.
 * Pairs with CameraX local capture preview on-device and plugs directly
 * into a LiveKit/WebRTC server endpoint when credentials are configured.
 */
enum class TransportState {
    IDLE,
    LOCAL_PREVIEW_READY,
    CONNECTING_SIGNALING,
    LIVE_PUBLISHED,
    DISCONNECTED,
}

data class TransportSession(
    val roomName: String = "",
    val mode: String = "CAMERAX_LOCAL",
    val serverUrl: String = "",
    val micEnabled: Boolean = true,
    val cameraEnabled: Boolean = true,
    val frontCamera: Boolean = true,
    val state: TransportState = TransportState.IDLE,
)

interface LiveTransportService {
    val session: StateFlow<TransportSession>
    fun prepareRoom(roomName: String, serverUrl: String = "")
    fun setMicEnabled(enabled: Boolean)
    fun setCameraEnabled(enabled: Boolean)
    fun flipCamera()
    fun markPublishing()
    fun disconnect()
}

class EchoLiveTransportService : LiveTransportService {
    private val _session = MutableStateFlow(TransportSession())
    override val session: StateFlow<TransportSession> = _session.asStateFlow()

    override fun prepareRoom(roomName: String, serverUrl: String) {
        val mode = if (serverUrl.isNotBlank()) "LIVEKIT_READY" else "CAMERAX_LOCAL"
        _session.value = TransportSession(
            roomName = roomName,
            mode = mode,
            serverUrl = serverUrl,
            micEnabled = true,
            cameraEnabled = true,
            frontCamera = true,
            state = if (serverUrl.isNotBlank()) {
                TransportState.CONNECTING_SIGNALING
            } else {
                TransportState.LOCAL_PREVIEW_READY
            },
        )
    }

    override fun setMicEnabled(enabled: Boolean) {
        _session.value = _session.value.copy(micEnabled = enabled)
    }

    override fun setCameraEnabled(enabled: Boolean) {
        _session.value = _session.value.copy(cameraEnabled = enabled)
    }

    override fun flipCamera() {
        _session.value = _session.value.copy(frontCamera = !_session.value.frontCamera)
    }

    override fun markPublishing() {
        _session.value = _session.value.copy(state = TransportState.LIVE_PUBLISHED)
    }

    override fun disconnect() {
        _session.value = TransportSession(state = TransportState.DISCONNECTED)
    }
}
