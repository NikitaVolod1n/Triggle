package com.example.kursach.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.kursach.R
import com.example.kursach.triggle_board.TriggleUiState
import com.example.kursach.triggle_board.drawYShapePath
import com.example.kursach.triggle_board.toComposeColor

@Composable
fun GameOverOverlay(
    uiState: TriggleUiState,
    onExit: () -> Unit
) {
    val sortedPlayers = remember(uiState.isGameOver) {
        val winners = uiState.finishedPlayerIds.mapNotNull { id ->
            uiState.players.find { it.id == id }
        }
        val remaining = uiState.players
            .filter { !uiState.finishedPlayerIds.contains(it.id) }
            .sortedBy { p -> p.storagePieces.count { it == true } }
        winners + remaining
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.7f))
            .pointerInput(Unit) {},
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .width(300.dp)
                .background(Color(0xFF131D33), RoundedCornerShape(24.dp))
                .border(2.dp, Color(0xFF1E88E5), RoundedCornerShape(24.dp))
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.game_over),
                color = Color.White,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(16.dp))

            sortedPlayers.forEachIndexed { index, player ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "${index + 1} МЕСТО",
                        modifier = Modifier.width(80.dp),
                        color = if (index == 0) Color.Yellow else Color.LightGray,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )

                    Box(
                        modifier = Modifier
                            .padding(start = 15.dp)
                            .size(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(Modifier.fillMaxSize()) {
                            val path = drawYShapePath(
                                center = Offset(size.width / 2, size.height / 2),
                                radius = 8.dp.toPx()
                            )
                            drawPath(
                                path = path,
                                color = player.mainColor.toComposeColor(),
                                style = Stroke(width = 4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )
                        }
                    }

                    val left = player.storagePieces.count { it == true }
                    Text(
                        text = "ОСТАЛОСЬ: $left",
                        modifier = Modifier.padding(start = 25.dp),
                        color = Color.White.copy(alpha = 0.8f),
                        fontSize = 14.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = onExit,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E88E5)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.to_main_screen), color = Color.White)
            }
        }
    }
}