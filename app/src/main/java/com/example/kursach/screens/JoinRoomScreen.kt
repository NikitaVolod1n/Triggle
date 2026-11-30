package com.example.kursach.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.network.GameRoom
import com.example.domain.network.RoomRepository
import com.example.domain.network.RoomStatus
import com.example.kursach.viewModel.LobbyViewModel

@Composable
fun JoinRoomScreen(
    repository: RoomRepository,
    onBack: () -> Unit,
    onGameStarted: (GameRoom) -> Unit
) {
    val viewModel = remember { LobbyViewModel(repository) }
    val uiState by viewModel.uiState.collectAsState()
    var codeInput by remember { mutableStateOf("") }

    LaunchedEffect(uiState.room?.status) {
        val room = uiState.room
        if (room != null && room.status == RoomStatus.PLAYING) {
            onGameStarted(room)
        }
    }

    BackHandler {
        viewModel.leaveRoom(onBack)
    }

    val gradient = remember {
        Brush.verticalGradient(listOf(Color(0xFF0F172A), Color(0xFF1E293B)))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(gradient)
            .padding(horizontal = 24.dp, vertical = 48.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Text(
            text = "Присоединиться к игре",
            color = Color.White,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold
        )

        ConnectionBanner(uiState.connectionStatus)

        val room = uiState.room
        if (room == null) {
            Text(
                text = "Введите 6-значный код комнаты, который вам дал хост",
                color = Color(0xFFCBD5E1),
                fontSize = 14.sp
            )

            OutlinedTextField(
                value = codeInput,
                onValueChange = { raw ->
                    val filtered = raw.filter { it.isDigit() }.take(6)
                    codeInput = filtered
                    viewModel.clearError()
                },
                label = { Text("Код комнаты") },
                placeholder = { Text("Например: 482910") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedPlaceholderColor = Color(0xFF475569),
                    unfocusedPlaceholderColor = Color(0xFF475569),
                    focusedBorderColor = Color(0xFF3B82F6),
                    unfocusedBorderColor = Color(0xFF475569),
                    focusedLabelColor = Color(0xFF93C5FD),
                    unfocusedLabelColor = Color(0xFF94A3B8)
                ),
                modifier = Modifier.fillMaxWidth()
            )

            uiState.errorMessage?.let { err ->
                Text(text = err, color = Color(0xFFF87171), fontSize = 13.sp)
            }

            Button(
                onClick = { viewModel.joinRoom(codeInput) },
                enabled = codeInput.length == 6 && !uiState.isLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF2563EB),
                    contentColor = Color.White
                )
            ) {
                if (uiState.isLoading) {
                    CircularProgressIndicator(
                        color = Color.White,
                        modifier = Modifier.height(22.dp)
                    )
                } else {
                    Text("Войти в комнату", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }
        } else if (room.status == RoomStatus.CLOSED) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = room.closeReason ?: "Комната была закрыта",
                color = Color(0xFFF87171),
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
        } else {
            Text(
                text = "Комната #${room.roomCode}",
                color = Color(0xFF93C5FD),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )

            val myPlayer = room.players.find { it.playerId == uiState.localPlayerId }
            AvailableColorsPicker(
                availableColors = room.availableColors,
                selectedColor = myPlayer?.color,
                onColorClick = { viewModel.selectColor(it) }
            )

            RoomPlayersCard(room = room, localPlayerId = uiState.localPlayerId)

            uiState.errorMessage?.let { err ->
                Text(text = err, color = Color(0xFFF87171), fontSize = 13.sp)
            }

            Text(
                text = if (myPlayer?.color == null) {
                    "Выберите свободный цвет для начала игры"
                } else {
                    "Ожидание запуска игры от хоста..."
                },
                color = Color(0xFFCBD5E1),
                fontSize = 14.sp
            )
        }

        OutlinedButton(
            onClick = { viewModel.leaveRoom(onBack) },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text(text = "Выйти в меню", color = Color(0xFFCBD5E1))
        }
    }
}
