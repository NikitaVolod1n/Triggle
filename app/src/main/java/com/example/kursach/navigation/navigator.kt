package com.example.kursach.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.example.data.WebSocketRoomRepository
import com.example.domain.network.GameRoom
import com.example.kursach.screens.CreateRoomScreen
import com.example.kursach.screens.JoinRoomScreen
import com.example.kursach.triggle_board.GameMode
import com.example.kursach.triggle_board.TriggleBoardWithPoints
import com.example.triangularchess.ui.StartScreen

sealed interface Screen {
    data object Start : Screen
    data class LocalGame(val gameMode: GameMode) : Screen
    data object CreateRoom : Screen
    data object JoinRoom : Screen
    data class OnlineGame(val initialRoom: GameRoom) : Screen
}

@Composable
fun MainNavigation() {
    val context = LocalContext.current
    val roomRepository = remember { WebSocketRoomRepository(context) }

    DisposableEffect(Unit) {
        onDispose {
            roomRepository.close()
        }
    }

    var currentScreen by remember { mutableStateOf<Screen>(Screen.Start) }

    when (val screen = currentScreen) {
        Screen.Start -> {
            StartScreen(
                onModeSelected = { players ->
                    currentScreen = Screen.LocalGame(GameMode.fromInt(players))
                },
                onCreateOnlineGame = {
                    currentScreen = Screen.CreateRoom
                },
                onJoinOnlineGame = {
                    currentScreen = Screen.JoinRoom
                }
            )
        }

        is Screen.LocalGame -> {
            TriggleBoardWithPoints(
                gameMode = screen.gameMode,
                onNavigateBack = { currentScreen = Screen.Start }
            )
        }

        Screen.CreateRoom -> {
            CreateRoomScreen(
                repository = roomRepository,
                onBack = { currentScreen = Screen.Start },
                onGameStarted = { room ->
                    currentScreen = Screen.OnlineGame(room)
                }
            )
        }

        Screen.JoinRoom -> {
            JoinRoomScreen(
                repository = roomRepository,
                onBack = { currentScreen = Screen.Start },
                onGameStarted = { room ->
                    currentScreen = Screen.OnlineGame(room)
                }
            )
        }

        is Screen.OnlineGame -> {
            TriggleBoardWithPoints(
                gameMode = GameMode.fromInt(screen.initialRoom.maxPlayers),
                roomRepository = roomRepository,
                initialRoom = screen.initialRoom,
                onNavigateBack = { currentScreen = Screen.Start }
            )
        }
    }
}
