package com.example.data

import android.content.Context
import com.example.domain.dataClasses.PlayerColor
import com.example.domain.network.ConnectionStatus
import com.example.domain.network.GameRoom
import com.example.domain.network.NetworkMove
import com.example.domain.network.RoomPlayer
import com.example.domain.network.RoomRepository
import com.example.domain.network.RoomStatus
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.websocket.DefaultClientWebSocketSession
import io.ktor.client.plugins.websocket.WebSockets
import io.ktor.client.plugins.websocket.webSocketSession
import io.ktor.client.request.get
import io.ktor.http.isSuccess
import io.ktor.websocket.Frame
import io.ktor.websocket.close
import io.ktor.websocket.readText
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

object ServerConfig {
    // Для деплоя на Render укажите ваш домен, например:
    // "wss://triggle-server.onrender.com/ws"
    // Для локального запуска с Android-эмулятора: "ws://10.0.2.2:8080/ws"
    // Для реального телефона в одной Wi-Fi сети с ПК: "ws://<IP_ВАШЕГО_ПК>:8080/ws"
    const val WS_URL = "wss://triggle.onrender.com/ws"
}

class WebSocketRoomRepository(
    context: Context,
    private val wsUrl: String = ServerConfig.WS_URL
) : RoomRepository {

    private val appContext = context.applicationContext
    private val prefs by lazy {
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    private val json = Json {
        ignoreUnknownKeys = true
        classDiscriminator = "type"
    }

    private val client = HttpClient(OkHttp) {
        engine {
            config {
                connectTimeout(60, TimeUnit.SECONDS)
                readTimeout(0, TimeUnit.MILLISECONDS)
                writeTimeout(30, TimeUnit.SECONDS)
                pingInterval(15, TimeUnit.SECONDS)
            }
        }
        install(HttpTimeout) {
            connectTimeoutMillis = 60_000L
            requestTimeoutMillis = 60_000L
        }
        install(WebSockets)
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val connectMutex = Mutex()
    private var session: DefaultClientWebSocketSession? = null
    private var readerJob: Job? = null

    private val pendingAcks = ConcurrentHashMap<String, CompletableDeferred<ServerMessage.Ack>>()
    private val roomsState = MutableStateFlow<Map<String, GameRoom>>(emptyMap())

    private val _connectionStatus = MutableStateFlow(ConnectionStatus.DISCONNECTED)
    override val connectionStatus: StateFlow<ConnectionStatus> = _connectionStatus.asStateFlow()

    override fun getLocalPlayerId(): String {
        val existing = prefs.getString(KEY_PLAYER_ID, null)
        if (!existing.isNullOrBlank()) return existing
        val generated = UUID.randomUUID().toString()
        prefs.edit().putString(KEY_PLAYER_ID, generated).apply()
        return generated
    }

    override suspend fun createRoom(maxPlayers: Int, initialColor: PlayerColor): Result<GameRoom> {
        return sendCommand { requestId, playerId ->
            ClientMessage.CreateRoom(
                requestId = requestId,
                playerId = playerId,
                maxPlayers = maxPlayers.coerceIn(2, 4),
                initialColor = initialColor.name
            )
        }.mapCatching { ack ->
            val room = ack.room?.toDomain()
                ?: throw IllegalStateException("Сервер не вернул данные комнаты")
            updateRoomCache(room)
            room
        }
    }

    override suspend fun joinRoom(roomCode: String): Result<GameRoom> {
        val normalized = roomCode.trim()
        if (normalized.length != 6 || !normalized.all { it.isDigit() }) {
            return Result.failure(IllegalArgumentException("Введите корректный 6-значный код комнаты"))
        }
        return sendCommand { requestId, playerId ->
            ClientMessage.JoinRoom(
                requestId = requestId,
                playerId = playerId,
                roomCode = normalized
            )
        }.mapCatching { ack ->
            val room = ack.room?.toDomain()
                ?: throw IllegalStateException("Сервер не вернул данные комнаты")
            updateRoomCache(room)
            room
        }
    }

    override suspend fun selectColor(roomCode: String, color: PlayerColor): Result<Unit> {
        return sendCommand { requestId, playerId ->
            ClientMessage.SelectColor(
                requestId = requestId,
                playerId = playerId,
                roomCode = roomCode.trim(),
                color = color.name
            )
        }.map { ack ->
            ack.room?.toDomain()?.let(::updateRoomCache)
        }
    }

    override suspend fun updateMaxPlayers(roomCode: String, maxPlayers: Int): Result<Unit> {
        return sendCommand { requestId, playerId ->
            ClientMessage.UpdateMaxPlayers(
                requestId = requestId,
                playerId = playerId,
                roomCode = roomCode.trim(),
                maxPlayers = maxPlayers.coerceIn(2, 4)
            )
        }.map { ack ->
            ack.room?.toDomain()?.let(::updateRoomCache)
        }
    }

    override suspend fun startGame(roomCode: String): Result<Unit> {
        return sendCommand { requestId, playerId ->
            ClientMessage.StartGame(
                requestId = requestId,
                playerId = playerId,
                roomCode = roomCode.trim()
            )
        }.map { ack ->
            ack.room?.toDomain()?.let(::updateRoomCache)
        }
    }

    override suspend fun submitMove(
        roomCode: String,
        moveIndex: Int,
        startColId: Int,
        endColId: Int
    ): Result<Unit> {
        return sendCommand { requestId, playerId ->
            ClientMessage.SubmitMove(
                requestId = requestId,
                playerId = playerId,
                roomCode = roomCode.trim(),
                moveIndex = moveIndex,
                startColId = startColId,
                endColId = endColId
            )
        }.map { ack ->
            ack.room?.toDomain()?.let(::updateRoomCache)
        }
    }

    override suspend fun leaveRoom(roomCode: String): Result<Unit> {
        val code = roomCode.trim()
        val currentSession = session
        val result = if (currentSession != null && currentSession.isActive) {
            sendCommand { requestId, playerId ->
                ClientMessage.LeaveRoom(
                    requestId = requestId,
                    playerId = playerId,
                    roomCode = code
                )
            }.map { Unit }
        } else {
            Result.success(Unit)
        }
        roomsState.value = roomsState.value - code
        return result
    }

    override fun observeRoom(roomCode: String): Flow<GameRoom?> {
        val code = roomCode.trim()
        return roomsState
            .map { it[code] }
            .distinctUntilChanged()
    }

    private suspend fun sendCommand(
        builder: (requestId: String, playerId: String) -> ClientMessage
    ): Result<ServerMessage.Ack> = runCatching {
        val activeSession = ensureConnected()
        val requestId = UUID.randomUUID().toString()
        val playerId = getLocalPlayerId()
        val deferred = CompletableDeferred<ServerMessage.Ack>()
        pendingAcks[requestId] = deferred

        try {
            val payload = json.encodeToString(builder(requestId, playerId))
            activeSession.send(Frame.Text(payload))
            val ack = withTimeout(15_000L) { deferred.await() }
            if (!ack.success) {
                throw IllegalStateException(ack.error ?: "Ошибка сервера")
            }
            ack
        } finally {
            pendingAcks.remove(requestId)
        }
    }

    private suspend fun ensureConnected(): DefaultClientWebSocketSession = connectMutex.withLock {
        val existing = session
        if (existing != null && existing.isActive) {
            _connectionStatus.value = ConnectionStatus.CONNECTED
            return existing
        }

        _connectionStatus.value = ConnectionStatus.WAKING_SERVER
        val newSession = try {
            wakeUpServerIfNeeded()
            client.webSocketSession(wsUrl)
        } catch (e: Exception) {
            _connectionStatus.value = ConnectionStatus.DISCONNECTED
            throw e
        }
        session = newSession
        _connectionStatus.value = ConnectionStatus.CONNECTED

        readerJob?.cancel()
        readerJob = scope.launch {
            try {
                for (frame in newSession.incoming) {
                    if (frame is Frame.Text) {
                        handleIncomingText(frame.readText())
                    }
                }
            } catch (_: Exception) {
            } finally {
                if (session === newSession) {
                    session = null
                    _connectionStatus.value = ConnectionStatus.DISCONNECTED
                    failAllPending("Соединение с сервером потеряно")
                    markActiveRoomsClosed("Соединение с сервером потеряно")
                }
            }
        }

        return newSession
    }

    private suspend fun wakeUpServerIfNeeded() {
        val healthUrl = wsUrl
            .replaceFirst("wss://", "https://")
            .replaceFirst("ws://", "http://")
            .replace(Regex("/ws$"), "/health")

        val deadline = System.currentTimeMillis() + 60_000L
        while (System.currentTimeMillis() < deadline) {
            val ok = runCatching {
                kotlinx.coroutines.withTimeout(6_000L) {
                    val response = client.get(healthUrl)
                    response.status.isSuccess()
                }
            }.getOrDefault(false)
            if (ok) return
            delay(2_000L)
        }
    }

    private fun handleIncomingText(text: String) {
        val message = runCatching { json.decodeFromString<ServerMessage>(text) }.getOrNull() ?: return
        when (message) {
            is ServerMessage.Ack -> {
                message.room?.toDomain()?.let(::updateRoomCache)
                pendingAcks[message.requestId]?.complete(message)
            }
            is ServerMessage.RoomUpdated -> {
                updateRoomCache(message.room.toDomain())
            }
        }
    }

    private fun updateRoomCache(room: GameRoom) {
        roomsState.value = roomsState.value + (room.roomCode to room)
    }

    private fun markActiveRoomsClosed(reason: String) {
        val current = roomsState.value
        if (current.isEmpty()) return
        val updated = current.mapValues { (_, room) ->
            if (room.status == RoomStatus.WAITING || room.status == RoomStatus.PLAYING) {
                room.copy(
                    status = RoomStatus.CLOSED,
                    closeReason = room.closeReason ?: reason
                )
            } else {
                room
            }
        }
        roomsState.value = updated
    }

    private fun failAllPending(reason: String) {
        val error = IllegalStateException(reason)
        pendingAcks.values.forEach { it.completeExceptionally(error) }
        pendingAcks.clear()
    }

    fun close() {
        readerJob?.cancel()
        scope.launch {
            runCatching { session?.close() }
            client.close()
        }
    }

    private fun GameRoomDto.toDomain(): GameRoom {
        return GameRoom(
            roomCode = roomCode,
            hostId = hostId,
            maxPlayers = maxPlayers,
            status = runCatching { RoomStatus.valueOf(status) }.getOrDefault(RoomStatus.WAITING),
            players = players.map { p ->
                RoomPlayer(
                    playerId = p.playerId,
                    color = p.color?.let { runCatching { PlayerColor.valueOf(it) }.getOrNull() },
                    joinedAt = p.joinedAt,
                    isHost = p.isHost
                )
            },
            playerOrder = playerOrder,
            moves = moves.map { m ->
                NetworkMove(
                    index = m.index,
                    playerId = m.playerId,
                    startColId = m.startColId,
                    endColId = m.endColId
                )
            },
            closeReason = closeReason
        )
    }

    companion object {
        private const val PREFS_NAME = "triggle_ws_prefs"
        private const val KEY_PLAYER_ID = "local_player_id"
    }
}
