package com.example.kursach.viewModel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.dataClasses.PlayerColor
import com.example.domain.network.ConnectionStatus
import com.example.domain.network.GameRoom
import com.example.domain.network.RoomRepository
import com.example.domain.network.RoomStatus
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LobbyUiState(
    val room: GameRoom? = null,
    val localPlayerId: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val connectionStatus: ConnectionStatus = ConnectionStatus.DISCONNECTED
)

class LobbyViewModel(
    private val repository: RoomRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        LobbyUiState(localPlayerId = repository.getLocalPlayerId())
    )
    val uiState: StateFlow<LobbyUiState> = _uiState.asStateFlow()

    private var observeJob: Job? = null

    init {
        viewModelScope.launch {
            repository.connectionStatus.collect { status ->
                _uiState.update { it.copy(connectionStatus = status) }
            }
        }
    }

    fun createRoom(maxPlayers: Int = 2, initialColor: PlayerColor = PlayerColor.BLUE) {
        if (_uiState.value.isLoading || _uiState.value.room != null) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            repository.createRoom(maxPlayers, initialColor)
                .onSuccess { room ->
                    _uiState.update { it.copy(room = room, isLoading = false) }
                    startObservingRoom(room.roomCode)
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = err.message ?: "Не удалось создать комнату"
                        )
                    }
                }
        }
    }

    fun joinRoom(roomCode: String) {
        if (_uiState.value.isLoading) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            repository.joinRoom(roomCode)
                .onSuccess { room ->
                    _uiState.update { it.copy(room = room, isLoading = false) }
                    startObservingRoom(room.roomCode)
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = err.message ?: "Не удалось войти в комнату"
                        )
                    }
                }
        }
    }

    fun selectColor(color: PlayerColor) {
        val code = _uiState.value.room?.roomCode ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(errorMessage = null) }
            repository.selectColor(code, color)
                .onFailure { err ->
                    _uiState.update { it.copy(errorMessage = err.message ?: "Не удалось выбрать цвет") }
                }
        }
    }

    fun updateMaxPlayers(maxPlayers: Int) {
        val code = _uiState.value.room?.roomCode ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(errorMessage = null) }
            repository.updateMaxPlayers(code, maxPlayers)
                .onFailure { err ->
                    _uiState.update { it.copy(errorMessage = err.message ?: "Не удалось обновить лимит") }
                }
        }
    }

    fun startGame() {
        val code = _uiState.value.room?.roomCode ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            repository.startGame(code)
                .onSuccess {
                    _uiState.update { it.copy(isLoading = false) }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = err.message ?: "Не удалось начать игру"
                        )
                    }
                }
        }
    }

    fun leaveRoom(onDone: () -> Unit) {
        val code = _uiState.value.room?.roomCode
        observeJob?.cancel()
        if (code == null) {
            onDone()
            return
        }
        viewModelScope.launch {
            repository.leaveRoom(code)
            _uiState.update { it.copy(room = null) }
            onDone()
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    private fun startObservingRoom(roomCode: String) {
        observeJob?.cancel()
        observeJob = viewModelScope.launch {
            repository.observeRoom(roomCode).collect { updated ->
                if (updated != null) {
                    _uiState.update { state ->
                        val closeMsg = if (updated.status == RoomStatus.CLOSED) {
                            updated.closeReason ?: "Комната закрыта"
                        } else {
                            state.errorMessage
                        }
                        state.copy(room = updated, errorMessage = closeMsg)
                    }
                }
            }
        }
    }
}
