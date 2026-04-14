package com.example.kursach.triggle_board

import android.graphics.Paint
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.tooling.preview.Preview
import com.example.kursach.ui.theme.ColumnColor
import com.example.kursach.ui.theme.Gradient
import com.example.kursach.ui.theme.HexagonBackground


@Composable
fun TriggleBoardWithPoints(
    gameMode: GameMode = GameMode.TWO_PLAYERS,
    viewModel: TriggleViewModel = remember { TriggleViewModel() }
) {
    val uiState by viewModel.uiState.collectAsState()

    val animProgress = remember { Animatable(0f) }

    // Анимация
    LaunchedEffect(uiState.isAnimating) {
        if (uiState.isAnimating) {
            animProgress.snapTo(0f)
            animProgress.animateTo(1f, animationSpec = tween(600, easing = FastOutSlowInEasing))
            viewModel.onAnimationFinished()
        }
    }

    val gradient = remember {
        Brush.verticalGradient(
            colors = Gradient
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
                detectDragGestures(
                    onDragStart = { offset ->
                        viewModel.onDragStart(offset)
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        viewModel.onDrag(dragAmount)
                    },
                    onDragEnd = {
                        viewModel.onDragEnd()
                    },
                    onDragCancel = {
                        viewModel.onDragEnd()
                    }
                )
            }
    ) {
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
        drawPath(path = path, color = HexagonBackground)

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

        // --- 3. ОТРИСОВКА ЗАХВАЧЕННЫХ ФИШЕК (УЖЕ НА ПОЛЕ) ---
        uiState.capturedTriangles.forEach { triangle ->
            // Рисуем ТОЛЬКО из списка захваченных.
            // Главное: убедись, что во ViewModel в функцию makeMove
            // ты НЕ добавляешь новые треугольники в capturedTriangles СРАЗУ.
            // Они должны попадать туда только в onAnimationFinished.

            val centerHole = uiState.holes.find { it.id == triangle.holeId }
            if (centerHole != null) {
                val domainColor = uiState.players.find { it.id == triangle.playerId }?.mainColor
                val composeColor = domainColor?.toComposeColor() ?: Color.Gray

                val yPath = drawYShapePath(
                    center = centerHole.position.toOffset(),
                    radius = uiState.pieceDistance * 0.35f,
                    rotationDegrees = 0f
                )
                drawPath(
                    path = yPath,
                    color = composeColor,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(
                        width = 12f,
                        cap = StrokeCap.Round,
                        join = androidx.compose.ui.graphics.StrokeJoin.Round
                    )
                )
            }
        }

        // --- НОВЫЙ БЛОК: ОТРИСОВКА ЛЕТЯЩИХ ФИШЕК ---
        if (uiState.isAnimating) {
            uiState.flyingPieces.forEach { piece ->
                // Анимируем позицию от старта к финишу
                val currentPos = lerp(piece.startPos, piece.endPos, animProgress.value)

                // Анимируем вращение: из угла хранилища в 0 градусов
                val currentRot = androidx.compose.ui.util.lerp(piece.startRotation, 0f, animProgress.value)

                val flyingPath = drawYShapePath(
                    center = currentPos,
                    radius = uiState.pieceDistance * 0.35f,
                    rotationDegrees = currentRot
                )

                drawPath(
                    path = flyingPath,
                    color = piece.color.toComposeColor(),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(
                        width = 14f, // Чуть толще в полете для эффекта "над доской"
                        cap = StrokeCap.Round,
                        join = androidx.compose.ui.graphics.StrokeJoin.Round
                    )
                )
            }
        }

        // --- 4. ОТРИСОВКА СТОЛБИКОВ ---
        uiState.columns.forEach { column ->
            val isSelected = column == uiState.selectedColumn
            val isTarget = uiState.availableColumns.contains(column)

            val color = when {
                isSelected -> Color.Cyan
                isTarget -> Color.Cyan
                else -> ColumnColor
            }

            drawRoundRect(
                color = color,
                topLeft = Offset(column.position.x - 13f, column.position.y - 40f),
                size = Size(26f, 45f),
                cornerRadius = CornerRadius(13f, 13f)
            )
        }

        // --- 5. ОТРИСОВКА ЗАФИКСИРОВАННЫХ РЕЗИНОК ---
        uiState.placedBands.forEach { band ->
            val startCol = uiState.columns.find { it.id == band.startColumnId }
            val endCol = uiState.columns.find { it.id == band.endColumnId }

            if (startCol != null && endCol != null) {
                drawLine(
                    color = band.color.toComposeColor(),
                    start = startCol.position.toAnchorOffset(),
                    end = endCol.position.toAnchorOffset(),
                    strokeWidth = 10f,
                    cap = StrokeCap.Round
                )
            }
        }

        // --- 6. ОТРИСОВКА АКТИВНОЙ (НАТЯГИВАЕМОЙ) РЕЗИНКИ ---
        if (uiState.selectedColumn != null && uiState.dragPosition != null) {

            // 1. Достаем цвет из домена (Enum)
            val domainColor = uiState.players.getOrNull(uiState.currentPlayerIndex)?.mainColor

            // 2. Превращаем Enum в Compose Color (если null - берем Cyan)
            val activeColor = domainColor?.toComposeColor() ?: Color.Cyan

            drawLine(
                color = activeColor,
                start = uiState.selectedColumn!!.position.toAnchorOffset(),
                end = uiState.dragPosition!!,
                strokeWidth = 10f,
                cap = StrokeCap.Round
            )
        }

        // --- 7. ОТРИСОВКА БАЗ (ХРАНИЛИЩ) ---
        uiState.storages.forEachIndexed { index, storage ->
            // Находим игрока, которому принадлежит эта база
            val player = uiState.players.getOrNull(index)

            drawTriangleStorage(
                center = storage.center,
                rotationDegrees = storage.rotationDegrees,
                pieceDistance = uiState.pieceDistance,
                containerColor = storage.containerColor,
                borderColor = storage.borderColor,
                pieceColor = storage.pieceColor,
                // ВОТ ЭТОТ ПАРАМЕТР ВСЁ РЕШАЕТ:
                // Мы передаем список Boolean из игрока. Если там false, фишка не рисуется.
                visiblePieces = player?.storagePieces ?: List(15) { true }
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun TriggleBoardPreview() {
    TriggleBoardWithPoints(GameMode.FOUR_PLAYERS)
}