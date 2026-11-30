package com.example.kursach.triggle_board

import android.graphics.Paint
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.network.GameRoom
import com.example.domain.network.RoomRepository
import com.example.kursach.R
import com.example.kursach.screens.GameOverOverlay
import com.example.kursach.ui.theme.ColumnColor
import com.example.kursach.ui.theme.Gradient
import com.example.kursach.ui.theme.HexagonBackground


@Composable
fun TriggleBoardWithPoints(
    gameMode: GameMode = GameMode.TWO_PLAYERS,
    roomRepository: RoomRepository? = null,
    initialRoom: GameRoom? = null,
    viewModel: TriggleViewModel = remember(initialRoom?.roomCode) {
        TriggleViewModel(roomRepository = roomRepository, initialRoom = initialRoom)
    },
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    var showExitDialog by remember { mutableStateOf(false) }

    val confirmExitAction = {
        showExitDialog = false
        if (uiState.isOnline) {
            viewModel.leaveOnlineGame(onNavigateBack)
        } else {
            onNavigateBack()
        }
    }

    BackHandler {
        if (uiState.isGameOver || uiState.networkDisconnectReason != null) {
            confirmExitAction()
        } else {
            showExitDialog = true
        }
    }

    val animProgress = remember { Animatable(0f) }

    LaunchedEffect(uiState.flyingPieces) {
        if (uiState.flyingPieces.isNotEmpty()) {
            animProgress.snapTo(0f)
            viewModel.startAnimation()
            animProgress.animateTo(1f, animationSpec = tween(300, easing = FastOutSlowInEasing))
            viewModel.onAnimationFinished()
        }
    }

    val gradient = remember {
        Brush.verticalGradient(
            colors = Gradient
        )
    }
    Box(modifier = Modifier.fillMaxSize()) {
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
                val isBeingAnimatedNow = uiState.flyingPieces.any {
                    it.endPos == uiState.holes.find { h -> h.id == triangle.holeId }?.position?.toOffset()
                }

                if (!isBeingAnimatedNow) {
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
                                width = 12f, cap = StrokeCap.Round, join = StrokeJoin.Round
                            )
                        )
                    }
                }
            }

            // ---4 ОТРИСОВКА ЛЕТЯЩИХ ФИШЕК ---
            if (uiState.flyingPieces.isNotEmpty() && uiState.isAnimating) {
                uiState.flyingPieces.forEach { piece ->
                    val currentPos = lerp(piece.startPos, piece.endPos, animProgress.value)

                    val currentRot =
                        androidx.compose.ui.util.lerp(piece.startRotation, 0f, animProgress.value)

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

            // --- 5. ОТРИСОВКА СТОЛБИКОВ ---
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

            // --- 6. ОТРИСОВКА ЗАФИКСИРОВАННЫХ РЕЗИНОК ---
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

            // --- 7. ОТРИСОВКА АКТИВНОЙ (НАТЯГИВАЕМОЙ) РЕЗИНКИ ---
            if (uiState.selectedColumn != null && uiState.dragPosition != null) {

                val domainColor = uiState.players.getOrNull(uiState.currentPlayerIndex)?.mainColor

                val activeColor = domainColor?.toComposeColor() ?: Color.Cyan

                drawLine(
                    color = activeColor,
                    start = uiState.selectedColumn!!.position.toAnchorOffset(),
                    end = uiState.dragPosition!!,
                    strokeWidth = 10f,
                    cap = StrokeCap.Round
                )
            }

            // --- 8. ОТРИСОВКА БАЗ (ХРАНИЛИЩ) ---
            uiState.storages.forEachIndexed { index, storage ->
                val player = uiState.players.getOrNull(index)

                drawTriangleStorage(
                    center = storage.center,
                    rotationDegrees = storage.rotationDegrees,
                    pieceDistance = uiState.pieceDistance,
                    containerColor = storage.containerColor,
                    borderColor = storage.borderColor,
                    pieceColor = storage.pieceColor,
                    visiblePieces = player?.storagePieces ?: List(15) { true }
                )
            }
        }

        val turnLabel = when {
            !uiState.isOnline -> "ХОД ИГРОКА"
            uiState.isLocalPlayerTurn -> "ВАШ ХОД"
            else -> "ХОД СОПЕРНИКА"
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(top = 48.dp, start = 16.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF131D33).copy(alpha = 0.85f))
                .border(1.dp, Color(0xFF334155), RoundedCornerShape(12.dp))
                .clickable { showExitDialog = true }
                .padding(horizontal = 14.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Выйти",
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        TurnIndicator(
            currentPlayer = uiState.currentPlayer,
            label = turnLabel,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 48.dp)
        )

        if (showExitDialog) {
            AlertDialog(
                onDismissRequest = { showExitDialog = false },
                containerColor = Color(0xFF131D33),
                titleContentColor = Color.White,
                textContentColor = Color(0xFFCBD5E1),
                title = {
                    Text(
                        text = "Выйти из игры?",
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Text(
                        text = if (uiState.isOnline) {
                            "Вы покинете комнату, и сетевой матч будет завершён."
                        } else {
                            "Текущая партия будет завершена, прогресс не сохранится."
                        }
                    )
                },
                dismissButton = {
                    TextButton(onClick = { showExitDialog = false }) {
                        Text("Остаться", color = Color(0xFF93C5FD))
                    }
                },
                confirmButton = {
                    Button(
                        onClick = confirmExitAction,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Выйти", color = Color.White)
                    }
                }
            )
        }

        if (uiState.isGameOver) {
            GameOverOverlay(
                uiState = uiState,
                onExit = {
                    if (uiState.isOnline) {
                        viewModel.leaveOnlineGame(onNavigateBack)
                    } else {
                        onNavigateBack()
                    }
                }
            )
        }

        uiState.networkDisconnectReason?.let { reason ->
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
                        .border(2.dp, Color(0xFFEF4444), RoundedCornerShape(24.dp))
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "МАТЧ ПРЕРВАН",
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = reason,
                        color = Color(0xFFCBD5E1),
                        fontSize = 14.sp
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    Button(
                        onClick = { viewModel.leaveOnlineGame(onNavigateBack) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E88E5)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.to_main_screen), color = Color.White)
                    }
                }
            }
        }
    }
}

@Preview
@Composable
fun boardView(
    gameMode: GameMode = GameMode.TWO_PLAYERS,
    viewModel: TriggleViewModel = remember { TriggleViewModel() }
){
    val uiState by viewModel.uiState.collectAsState()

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
    }
}