package com.example.kursach.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.dataClasses.PlayerColor
import com.example.domain.network.ConnectionStatus
import com.example.domain.network.GameRoom
import com.example.kursach.triggle_board.drawYShapePath
import com.example.kursach.triggle_board.toComposeColor

fun PlayerColor.displayNameRu(): String = when (this) {
    PlayerColor.BLUE -> "Синий"
    PlayerColor.RED -> "Красный"
    PlayerColor.GREEN -> "Зелёный"
    PlayerColor.YELLOW -> "Жёлтый"
}

@Composable
fun ConnectionBanner(status: ConnectionStatus) {
    if (status == ConnectionStatus.WAKING_SERVER) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF1E3A8A), RoundedCornerShape(12.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = Color.White
            )
            Text(
                text = "Пробуждаем сервер (до 30–50 сек)...",
                color = Color.White,
                fontSize = 13.sp
            )
        }
    }
}

@Composable
fun AvailableColorsPicker(
    availableColors: List<PlayerColor>,
    selectedColor: PlayerColor?,
    onColorClick: (PlayerColor) -> Unit
) {
    val displayedColors = buildList {
        if (selectedColor != null && selectedColor !in availableColors) {
            add(selectedColor)
        }
        addAll(availableColors)
    }.distinct()

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "Доступные цвета",
            color = Color(0xFFCBD5E1),
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
        )

        if (displayedColors.isEmpty()) {
            Text(
                text = "Свободных цветов не осталось",
                color = Color(0xFF94A3B8),
                fontSize = 14.sp
            )
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                displayedColors.forEach { color ->
                    val isSelected = color == selectedColor
                    val composeColor = color.toComposeColor()
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (isSelected) composeColor.copy(alpha = 0.25f)
                                else Color(0xFF0F172A)
                            )
                            .border(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) composeColor else Color(0xFF334155),
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable { onColorClick(color) }
                            .padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .background(composeColor, CircleShape)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = color.displayNameRu(),
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun RoomPlayersCard(
    room: GameRoom,
    localPlayerId: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF0F172A), RoundedCornerShape(16.dp))
            .border(1.dp, Color(0xFF334155), RoundedCornerShape(16.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "Игроки (${room.players.size}/${room.maxPlayers})",
            color = Color.White,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold
        )

        room.players.forEachIndexed { index, player ->
            val roleLabel = buildString {
                if (player.isHost) append("Хост") else append("Игрок ${index + 1}")
                if (player.playerId == localPlayerId) append(" (Вы)")
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF1E293B), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = roleLabel,
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = if (player.playerId == localPlayerId) FontWeight.Bold else FontWeight.Normal
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (player.color != null) {
                        Box(modifier = Modifier.size(20.dp)) {
                            Canvas(Modifier.fillMaxSize()) {
                                val path = drawYShapePath(
                                    center = Offset(size.width / 2, size.height / 2),
                                    radius = 7.dp.toPx()
                                )
                                drawPath(
                                    path = path,
                                    color = player.color!!.toComposeColor(),
                                    style = Stroke(width = 4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = player.color!!.displayNameRu(),
                            color = Color(0xFFCBD5E1),
                            fontSize = 13.sp
                        )
                    } else {
                        Text(
                            text = "Выбирает цвет...",
                            color = Color(0xFF94A3B8),
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }
    }
}
