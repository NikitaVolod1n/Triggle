package com.example.kursach.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.network.GameRoom
import com.example.domain.network.RoomRepository
import com.example.domain.network.RoomStatus
import com.example.kursach.viewModel.LobbyViewModel

@Composable
fun CreateRoomScreen(
    repository: RoomRepository,
    onBack: () -> Unit,
    onGameStarted: (GameRoom) -> Unit
) {
    val viewModel = remember { LobbyViewModel(repository) }
    val uiState by viewModel.uiState.collectAsState()
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        viewModel.createRoom()
    }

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
            text = "Создание комнаты",
            color = Color.White,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold
        )

        ConnectionBanner(uiState.connectionStatus)

        val room = uiState.room
        if (room == null) {
            if (uiState.isLoading) {
                Spacer(modifier = Modifier.height(24.dp))
                CircularProgressIndicator(color = Color(0xFF3B82F6))
                Text(
                    text = "Создаём комнату...",
                    color = Color(0xFFCBD5E1),
                    fontSize = 14.sp
                )
            } else if (uiState.errorMessage != null) {
                Text(
                    text = uiState.errorMessage!!,
                    color = Color(0xFFF87171),
                    fontSize = 14.sp
                )
                Button(
                    onClick = { viewModel.createRoom() },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB))
                ) {
                    Text("Повторить")
                }
            }
        } else {
            // Блок с 6-значным кодом
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0F172A), RoundedCornerShape(18.dp))
                    .border(1.5.dp, Color(0xFF2563EB), RoundedCornerShape(18.dp))
                    .clickable {
                        clipboard.setText(AnnotatedString(room.roomCode))
                        Toast.makeText(context, "Код ${room.roomCode} скопирован", Toast.LENGTH_SHORT).show()
                    }
                    .padding(vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "КОД ДОСТУПА (нажмите, чтобы скопировать)",
                    color = Color(0xFF94A3B8),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = room.roomCode,
                    color = Color.White,
                    fontSize = 38.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 6.sp
                )
            }

            // Настройка количества игроков
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Количество игроков",
                    color = Color(0xFFCBD5E1),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    listOf(2, 3, 4).forEach { count ->
                        val selected = room.maxPlayers == count
                        val enabled = count >= room.players.size
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    when {
                                        selected -> Color(0xFF2563EB)
                                        enabled -> Color(0xFF0F172A)
                                        else -> Color(0xFF0F172A).copy(alpha = 0.4f)
                                    }
                                )
                                .border(
                                    1.dp,
                                    if (selected) Color(0xFF60A5FA) else Color(0xFF334155),
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable(enabled = enabled) {
                                    viewModel.updateMaxPlayers(count)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$count игрока",
                                color = if (enabled) Color.White else Color(0xFF64748B),
                                fontSize = 14.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
            }

            val hostPlayer = room.players.find { it.playerId == uiState.localPlayerId }
            AvailableColorsPicker(
                availableColors = room.availableColors,
                selectedColor = hostPlayer?.color,
                onColorClick = { viewModel.selectColor(it) }
            )

            RoomPlayersCard(room = room, localPlayerId = uiState.localPlayerId)

            uiState.errorMessage?.let { err ->
                Text(text = err, color = Color(0xFFF87171), fontSize = 13.sp)
            }

            Button(
                onClick = { viewModel.startGame() },
                enabled = room.canStart && !uiState.isLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF16A34A),
                    disabledContainerColor = Color(0xFF334155),
                    contentColor = Color.White,
                    disabledContentColor = Color(0xFF94A3B8)
                )
            ) {
                val buttonText = when {
                    room.players.size < room.maxPlayers ->
                        "Ожидание игроков (${room.players.size}/${room.maxPlayers})"
                    room.players.any { it.color == null } ->
                        "Ждём выбора цветов"
                    else -> "Начать игру"
                }
                Text(text = buttonText, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }

        OutlinedButton(
            onClick = { viewModel.leaveRoom(onBack) },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text(text = "Отмена", color = Color(0xFFCBD5E1))
        }
    }
}
