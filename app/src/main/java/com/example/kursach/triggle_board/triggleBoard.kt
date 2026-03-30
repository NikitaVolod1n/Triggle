package com.example.kursach.triggle_board

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.tooling.preview.Preview

@Composable
fun TriggleBoardWithPoints(
    gameMode: GameMode = GameMode.TWO_PLAYERS,
    viewModel: TriggleViewModel = TriggleViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    val gradient = remember {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFF0F172A),
                Color(0xFF1E293B)
            )
        )
    }

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .background(gradient)
            .onSizeChanged { size ->
                viewModel.calculateBoard(
                    width = size.width.toFloat(),
                    height = size.height.toFloat(),
                    gameMode = gameMode
                )
            }
            .pointerInput(Unit) {
            }
    ) {
        // Защита: не рисуем доску, пока ViewModel не закончила расчет координат
        if (uiState.columns.isEmpty()) return@Canvas

        // --- 1. ФОН (ГЕКСАГОН) ---
        val path = hexagonPath(
            center = Offset(uiState.centerX, uiState.centerY),
            radius = uiState.radius
        )

        drawIntoCanvas { canvas ->
            val shadowPaint = Paint().apply {
                color = android.graphics.Color.BLACK
                alpha = 90
                setShadowLayer(60f, 0f, 30f, android.graphics.Color.BLACK)
            }
            canvas.nativeCanvas.drawPath(path.asAndroidPath(), shadowPaint)
        }
        drawPath(path = path, color = Color(0xFF292b42))

        // --- 2. ОТРИСОВКА ЛУНОК ---
        uiState.holes.forEach { hole ->
            val yPath = drawYShapePath(
                center = hole.position.toOffset(),
                radius = 20f
            )

            drawIntoCanvas { canvas ->
                val paint = Paint().apply {
                    color = android.graphics.Color.BLACK
                    style = Paint.Style.STROKE
                    strokeWidth = 14f
                    strokeCap = Paint.Cap.ROUND
                    alpha = 180
                }
                canvas.nativeCanvas.drawPath(yPath.asAndroidPath(), paint)
            }
        }

        // --- 3. ОТРИСОВКА СТОЛБИКОВ ---
        uiState.columns.forEach { column ->
            drawRoundRect(
                color = Color(0xFF020514),
                topLeft = Offset(column.position.x - 13f, column.position.y - 40f),
                size = Size(26f, 45f),
                cornerRadius = CornerRadius(13f, 13f)
            )
        }

        // --- 4. ОТРИСОВКА БАЗ (ХРАНИЛИЩ) ---
        uiState.storages.forEach { storage ->
            drawTriangleStorage(
                center = storage.center,
                rotationDegrees = storage.rotationDegrees,
                pieceDistance = uiState.pieceDistance,
                containerColor = storage.containerColor,
                borderColor = storage.borderColor,
                pieceColor = storage.pieceColor
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun TriggleBoardPreview() {
    TriggleBoardWithPoints(GameMode.FOUR_PLAYERS)
}