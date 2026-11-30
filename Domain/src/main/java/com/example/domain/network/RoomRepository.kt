package com.example.domain.network

import com.example.domain.dataClasses.PlayerColor
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

enum class ConnectionStatus {
    DISCONNECTED,
    WAKING_SERVER,
    CONNECTED
}

interface RoomRepository {
    val connectionStatus: StateFlow<ConnectionStatus>
    fun getLocalPlayerId(): String
    suspend fun createRoom(maxPlayers: Int = 2, initialColor: PlayerColor = PlayerColor.BLUE): Result<GameRoom>
    suspend fun joinRoom(roomCode: String): Result<GameRoom>
    suspend fun selectColor(roomCode: String, color: PlayerColor): Result<Unit>
    suspend fun updateMaxPlayers(roomCode: String, maxPlayers: Int): Result<Unit>
    suspend fun startGame(roomCode: String): Result<Unit>
    suspend fun submitMove(roomCode: String, moveIndex: Int, startColId: Int, endColId: Int): Result<Unit>
    suspend fun leaveRoom(roomCode: String): Result<Unit>
    fun observeRoom(roomCode: String): Flow<GameRoom?>
}
