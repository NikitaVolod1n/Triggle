package com.example.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class RoomPlayerDto(
    val playerId: String,
    val color: String?,
    val joinedAt: Long,
    val isHost: Boolean
)

@Serializable
internal data class NetworkMoveDto(
    val index: Int,
    val playerId: String,
    val startColId: Int,
    val endColId: Int
)

@Serializable
internal data class GameRoomDto(
    val roomCode: String,
    val hostId: String,
    val maxPlayers: Int,
    val status: String,
    val players: List<RoomPlayerDto>,
    val playerOrder: List<String>,
    val moves: List<NetworkMoveDto>,
    val closeReason: String? = null
)

@Serializable
internal sealed interface ClientMessage {
    @Serializable
    @SerialName("create_room")
    data class CreateRoom(
        val requestId: String,
        val playerId: String,
        val maxPlayers: Int,
        val initialColor: String
    ) : ClientMessage

    @Serializable
    @SerialName("join_room")
    data class JoinRoom(
        val requestId: String,
        val playerId: String,
        val roomCode: String
    ) : ClientMessage

    @Serializable
    @SerialName("select_color")
    data class SelectColor(
        val requestId: String,
        val playerId: String,
        val roomCode: String,
        val color: String
    ) : ClientMessage

    @Serializable
    @SerialName("update_max_players")
    data class UpdateMaxPlayers(
        val requestId: String,
        val playerId: String,
        val roomCode: String,
        val maxPlayers: Int
    ) : ClientMessage

    @Serializable
    @SerialName("start_game")
    data class StartGame(
        val requestId: String,
        val playerId: String,
        val roomCode: String
    ) : ClientMessage

    @Serializable
    @SerialName("submit_move")
    data class SubmitMove(
        val requestId: String,
        val playerId: String,
        val roomCode: String,
        val moveIndex: Int,
        val startColId: Int,
        val endColId: Int
    ) : ClientMessage

    @Serializable
    @SerialName("leave_room")
    data class LeaveRoom(
        val requestId: String,
        val playerId: String,
        val roomCode: String
    ) : ClientMessage
}

@Serializable
internal sealed interface ServerMessage {
    @Serializable
    @SerialName("ack")
    data class Ack(
        val requestId: String,
        val success: Boolean,
        val error: String? = null,
        val room: GameRoomDto? = null
    ) : ServerMessage

    @Serializable
    @SerialName("room_updated")
    data class RoomUpdated(
        val room: GameRoomDto
    ) : ServerMessage
}
