package com.example.server

import io.ktor.server.websocket.WebSocketServerSession
import io.ktor.websocket.Frame
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.slf4j.LoggerFactory
import java.util.concurrent.ConcurrentHashMap
import kotlin.random.Random

private class MutableRoom(
    val roomCode: String,
    val hostId: String,
    var maxPlayers: Int,
    var status: String = "WAITING",
    val players: MutableList<RoomPlayerDto> = mutableListOf(),
    val playerOrder: MutableList<String> = mutableListOf(),
    val moves: MutableList<NetworkMoveDto> = mutableListOf(),
    var closeReason: String? = null,
    val sessions: MutableMap<String, WebSocketServerSession> = mutableMapOf(),
    val mutex: Mutex = Mutex()
) {
    fun toDto(): GameRoomDto {
        val sortedPlayers = players.sortedWith(
            compareByDescending<RoomPlayerDto> { it.isHost }
                .thenBy { it.joinedAt }
                .thenBy { it.playerId }
        )
        return GameRoomDto(
            roomCode = roomCode,
            hostId = hostId,
            maxPlayers = maxPlayers,
            status = status,
            players = sortedPlayers,
            playerOrder = playerOrder.toList(),
            moves = moves.toList(),
            closeReason = closeReason
        )
    }
}

class RoomManager(
    private val json: Json
) {
    private val logger = LoggerFactory.getLogger(RoomManager::class.java)
    private val rooms = ConcurrentHashMap<String, MutableRoom>()
    private val sessionRooms = ConcurrentHashMap<WebSocketServerSession, Pair<String, String>>()

    suspend fun handleMessage(session: WebSocketServerSession, rawText: String) {
        val message = runCatching { json.decodeFromString<ClientMessage>(rawText) }.getOrNull()
        if (message == null) {
            logger.warn("UNKNOWN_MESSAGE session={} raw={}", session.hashCode(), rawText.take(200))
            return
        }

        when (message) {
            is ClientMessage.CreateRoom -> handleCreateRoom(session, message)
            is ClientMessage.JoinRoom -> handleJoinRoom(session, message)
            is ClientMessage.SelectColor -> handleSelectColor(session, message)
            is ClientMessage.UpdateMaxPlayers -> handleUpdateMaxPlayers(session, message)
            is ClientMessage.StartGame -> handleStartGame(session, message)
            is ClientMessage.SubmitMove -> handleSubmitMove(session, message)
            is ClientMessage.LeaveRoom -> handleLeaveRoom(session, message)
        }
    }

    suspend fun onDisconnect(session: WebSocketServerSession) {
        val (roomCode, playerId) = sessionRooms.remove(session) ?: return
        val room = rooms[roomCode] ?: return

        val snapshotToBroadcast: GameRoomDto?
        val targetSessions: List<WebSocketServerSession>

        room.mutex.withLock {
            // Если игрок уже переподключился с другой сессией — старую игнорируем
            if (room.sessions[playerId] != session) return
            room.sessions.remove(playerId)

            if (room.hostId == playerId) {
                room.status = "CLOSED"
                room.closeReason = "Хост покинул комнату"
                snapshotToBroadcast = room.toDto()
                targetSessions = room.sessions.values.toList()
                rooms.remove(roomCode)
                logger.info("DISCONNECT room={} player={} (HOST) -> CLOSED", roomCode, playerId.take(8))
            } else if (room.status == "WAITING") {
                room.players.removeAll { it.playerId == playerId }
                snapshotToBroadcast = room.toDto()
                targetSessions = room.sessions.values.toList()
                logger.info("DISCONNECT room={} player={} (WAITING) -> removed", roomCode, playerId.take(8))
            } else if (room.status == "PLAYING") {
                room.status = "CLOSED"
                room.closeReason = "Один из игроков отключился от матча"
                snapshotToBroadcast = room.toDto()
                targetSessions = room.sessions.values.toList()
                rooms.remove(roomCode)
                logger.info("DISCONNECT room={} player={} (PLAYING) -> CLOSED", roomCode, playerId.take(8))
            } else {
                snapshotToBroadcast = null
                targetSessions = emptyList()
            }
        }

        if (snapshotToBroadcast != null) {
            broadcast(targetSessions, snapshotToBroadcast)
        }
    }

    private suspend fun handleCreateRoom(session: WebSocketServerSession, msg: ClientMessage.CreateRoom) {
        var generatedCode: String? = null
        var createdRoom: MutableRoom? = null

        repeat(20) {
            val candidate = Random.nextInt(100_000, 1_000_000).toString()
            val newRoom = MutableRoom(
                roomCode = candidate,
                hostId = msg.playerId,
                maxPlayers = msg.maxPlayers.coerceIn(2, 4),
                players = mutableListOf(
                    RoomPlayerDto(
                        playerId = msg.playerId,
                        color = msg.initialColor,
                        joinedAt = System.currentTimeMillis(),
                        isHost = true
                    )
                ),
                sessions = mutableMapOf(msg.playerId to session)
            )
            if (rooms.putIfAbsent(candidate, newRoom) == null) {
                generatedCode = candidate
                createdRoom = newRoom
                return@repeat
            }
        }

        if (generatedCode == null || createdRoom == null) {
            sendAck(session, msg.requestId, false, "Не удалось сгенерировать код комнаты")
            return
        }

        sessionRooms[session] = generatedCode!! to msg.playerId
        logger.info("CREATE_ROOM room={} host={} maxPlayers={} color={}", generatedCode, msg.playerId.take(8), msg.maxPlayers, msg.initialColor)
        sendAck(session, msg.requestId, true, room = createdRoom!!.toDto())
    }

    private suspend fun handleJoinRoom(session: WebSocketServerSession, msg: ClientMessage.JoinRoom) {
        val code = msg.roomCode.trim()
        val room = rooms[code]
        if (room == null) {
            logger.info("JOIN_FAILED room={} player={} reason=NOT_FOUND", code, msg.playerId.take(8))
            sendAck(session, msg.requestId, false, "Комната с кодом $code не найдена")
            return
        }

        val dto: GameRoomDto
        val otherSessions: List<WebSocketServerSession>

        room.mutex.withLock {
            if (room.status == "CLOSED") {
                sendAck(session, msg.requestId, false, "Комната закрыта")
                return
            }
            val alreadyIn = room.players.any { it.playerId == msg.playerId }
            if (room.status != "WAITING" && !alreadyIn) {
                sendAck(session, msg.requestId, false, "Игра в этой комнате уже началась")
                return
            }
            if (!alreadyIn && room.players.size >= room.maxPlayers) {
                sendAck(session, msg.requestId, false, "Комната уже заполнена (${room.maxPlayers}/${room.maxPlayers})")
                return
            }

            if (!alreadyIn) {
                room.players.add(
                    RoomPlayerDto(
                        playerId = msg.playerId,
                        color = null,
                        joinedAt = System.currentTimeMillis(),
                        isHost = false
                    )
                )
            }
            room.sessions[msg.playerId] = session
            sessionRooms[session] = code to msg.playerId

            dto = room.toDto()
            otherSessions = room.sessions.filterKeys { it != msg.playerId }.values.toList()
        }

        logger.info("JOIN_ROOM room={} player={} players={}/{}", code, msg.playerId.take(8), dto.players.size, dto.maxPlayers)
        sendAck(session, msg.requestId, true, room = dto)
        broadcast(otherSessions, dto)
    }

    private suspend fun handleSelectColor(session: WebSocketServerSession, msg: ClientMessage.SelectColor) {
        val room = rooms[msg.roomCode.trim()]
        if (room == null) {
            sendAck(session, msg.requestId, false, "Комната больше не существует")
            return
        }

        val dto: GameRoomDto
        val allSessions: List<WebSocketServerSession>

        room.mutex.withLock {
            if (room.status != "WAITING") {
                sendAck(session, msg.requestId, false, "Нельзя менять цвет после начала игры")
                return
            }
            val playerIdx = room.players.indexOfFirst { it.playerId == msg.playerId }
            if (playerIdx == -1) {
                sendAck(session, msg.requestId, false, "Вы не состоите в этой комнате")
                return
            }
            val takenByOther = room.players.any { it.playerId != msg.playerId && it.color == msg.color }
            if (takenByOther) {
                sendAck(session, msg.requestId, false, "Этот цвет уже занят другим игроком")
                return
            }

            val current = room.players[playerIdx]
            room.players[playerIdx] = current.copy(color = msg.color)
            dto = room.toDto()
            allSessions = room.sessions.values.toList()
        }

        logger.info("SELECT_COLOR room={} player={} color={}", msg.roomCode.trim(), msg.playerId.take(8), msg.color)
        sendAck(session, msg.requestId, true, room = dto)
        broadcast(allSessions, dto)
    }

    private suspend fun handleUpdateMaxPlayers(session: WebSocketServerSession, msg: ClientMessage.UpdateMaxPlayers) {
        val room = rooms[msg.roomCode.trim()]
        if (room == null) {
            sendAck(session, msg.requestId, false, "Комната не найдена")
            return
        }

        val dto: GameRoomDto
        val allSessions: List<WebSocketServerSession>

        room.mutex.withLock {
            if (room.hostId != msg.playerId) {
                sendAck(session, msg.requestId, false, "Только хост может менять количество игроков")
                return
            }
            val clamped = msg.maxPlayers.coerceIn(2, 4)
            if (clamped < room.players.size) {
                sendAck(session, msg.requestId, false, "В комнате уже ${room.players.size} игрока(ов)")
                return
            }
            room.maxPlayers = clamped
            dto = room.toDto()
            allSessions = room.sessions.values.toList()
        }

        logger.info("UPDATE_MAX_PLAYERS room={} maxPlayers={}", msg.roomCode.trim(), dto.maxPlayers)
        sendAck(session, msg.requestId, true, room = dto)
        broadcast(allSessions, dto)
    }

    private suspend fun handleStartGame(session: WebSocketServerSession, msg: ClientMessage.StartGame) {
        val room = rooms[msg.roomCode.trim()]
        if (room == null) {
            sendAck(session, msg.requestId, false, "Комната не найдена")
            return
        }

        val dto: GameRoomDto
        val allSessions: List<WebSocketServerSession>

        room.mutex.withLock {
            if (room.hostId != msg.playerId) {
                sendAck(session, msg.requestId, false, "Только хост может начать игру")
                return
            }
            if (room.players.size != room.maxPlayers) {
                sendAck(session, msg.requestId, false, "Ожидание всех игроков (${room.players.size}/${room.maxPlayers})")
                return
            }
            if (room.players.any { it.color == null }) {
                sendAck(session, msg.requestId, false, "Не все игроки выбрали цвет")
                return
            }

            val order = room.players
                .sortedWith(compareByDescending<RoomPlayerDto> { it.isHost }.thenBy { it.joinedAt }.thenBy { it.playerId })
                .map { it.playerId }

            room.playerOrder.clear()
            room.playerOrder.addAll(order)
            room.status = "PLAYING"

            dto = room.toDto()
            allSessions = room.sessions.values.toList()
        }

        logger.info("START_GAME room={} order={}", msg.roomCode.trim(), dto.playerOrder.map { it.take(8) })
        sendAck(session, msg.requestId, true, room = dto)
        broadcast(allSessions, dto)
    }

    private suspend fun handleSubmitMove(session: WebSocketServerSession, msg: ClientMessage.SubmitMove) {
        val room = rooms[msg.roomCode.trim()]
        if (room == null) {
            sendAck(session, msg.requestId, false, "Комната не найдена")
            return
        }

        val dto: GameRoomDto
        val allSessions: List<WebSocketServerSession>

        room.mutex.withLock {
            if (room.status != "PLAYING") {
                sendAck(session, msg.requestId, false, "Игра ещё не начата или уже завершена")
                return
            }
            if (room.moves.any { it.index == msg.moveIndex }) {
                sendAck(session, msg.requestId, false, "Этот ход уже обработан")
                return
            }
            room.moves.add(
                NetworkMoveDto(
                    index = msg.moveIndex,
                    playerId = msg.playerId,
                    startColId = msg.startColId,
                    endColId = msg.endColId
                )
            )
            dto = room.toDto()
            allSessions = room.sessions.values.toList()
        }

        logger.info("SUBMIT_MOVE room={} player={} idx={} cols={}->{}", msg.roomCode.trim(), msg.playerId.take(8), msg.moveIndex, msg.startColId, msg.endColId)
        sendAck(session, msg.requestId, true, room = dto)
        broadcast(allSessions, dto)
    }

    private suspend fun handleLeaveRoom(session: WebSocketServerSession, msg: ClientMessage.LeaveRoom) {
        val code = msg.roomCode.trim()
        val room = rooms[code]
        sessionRooms.remove(session)
        if (room == null) {
            sendAck(session, msg.requestId, true)
            return
        }

        val dto: GameRoomDto?
        val targetSessions: List<WebSocketServerSession>

        room.mutex.withLock {
            room.sessions.remove(msg.playerId)
            if (room.hostId == msg.playerId) {
                room.status = "CLOSED"
                room.closeReason = "Хост закрыл комнату"
                dto = room.toDto()
                targetSessions = room.sessions.values.toList()
                rooms.remove(code)
            } else if (room.status == "WAITING") {
                room.players.removeAll { it.playerId == msg.playerId }
                dto = room.toDto()
                targetSessions = room.sessions.values.toList()
            } else if (room.status == "PLAYING") {
                room.status = "CLOSED"
                room.closeReason = "Один из игроков вышел из матча"
                dto = room.toDto()
                targetSessions = room.sessions.values.toList()
                rooms.remove(code)
            } else {
                dto = null
                targetSessions = emptyList()
            }
        }

        logger.info("LEAVE_ROOM room={} player={} status={}", code, msg.playerId.take(8), dto?.status ?: "NONE")
        sendAck(session, msg.requestId, true)
        if (dto != null) {
            broadcast(targetSessions, dto)
        }
    }

    private suspend fun sendAck(
        session: WebSocketServerSession,
        requestId: String,
        success: Boolean,
        error: String? = null,
        room: GameRoomDto? = null
    ) {
        val text = json.encodeToString<ServerMessage>(
            ServerMessage.Ack(requestId = requestId, success = success, error = error, room = room)
        )
        runCatching { session.send(Frame.Text(text)) }
    }

    private suspend fun broadcast(sessions: List<WebSocketServerSession>, room: GameRoomDto) {
        val text = json.encodeToString<ServerMessage>(ServerMessage.RoomUpdated(room))
        sessions.forEach { target ->
            runCatching { target.send(Frame.Text(text)) }
        }
    }
}
