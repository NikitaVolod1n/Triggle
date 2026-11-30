package com.example.domain.network

import com.example.domain.dataClasses.PlayerColor

enum class RoomStatus {
    WAITING,
    PLAYING,
    FINISHED,
    CLOSED
}

data class RoomPlayer(
    val playerId: String,
    val color: PlayerColor?,
    val joinedAt: Long,
    val isHost: Boolean
)

data class NetworkMove(
    val index: Int,
    val playerId: String,
    val startColId: Int,
    val endColId: Int
)

data class GameRoom(
    val roomCode: String,
    val hostId: String,
    val maxPlayers: Int,
    val status: RoomStatus,
    val players: List<RoomPlayer>,
    val playerOrder: List<String>,
    val moves: List<NetworkMove>,
    val closeReason: String? = null
) {
    val takenColors: Set<PlayerColor>
        get() = players.mapNotNull { it.color }.toSet()

    val availableColors: List<PlayerColor>
        get() = PlayerColor.entries.filter { it !in takenColors }

    val canStart: Boolean
        get() = status == RoomStatus.WAITING &&
            players.size == maxPlayers &&
            players.all { it.color != null }
}
