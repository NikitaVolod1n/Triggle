package com.example.kursach.triggle_board

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.tooling.preview.Preview
import com.example.domain.HolesLogic.generateHoles
import com.example.domain.dataClasses.Column
import com.example.domain.dataClasses.Point

@Composable
fun TriggleBoardWithPoints(gameMode: GameMode = GameMode.TWO_PLAYERS) {
    val gradient = remember {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFF0F172A),
                Color(0xFF1E293B)
            )
        )
    }
    Canvas(
        modifier = Modifier.fillMaxSize().background(gradient)
    ) {
        val centerX = size.width / 2
        val centerY = size.height / 2
        val radius = size.minDimension * 0.48f
        val d = size.minDimension * 0.065f

        val storageConfigs = when(gameMode){
            GameMode.TWO_PLAYERS -> listOf(
                StorageConfig(
                    center = Offset(size.width / 3.9f, size.height / 3.5f),
                    rotationDegrees = -120f,
                    containerColor = Color(0xFF131D33),
                    borderColor = Color(0xFF1E88E5),
                    pieceColor = Color(0xFF29B6F6)
                ),
                StorageConfig(
                    center = Offset(size.width / 1.35f, size.height / 1.39f),
                    rotationDegrees = 60f,
                    containerColor = Color(0xFF2D1616),
                    borderColor = Color(0xFFE53935),
                    pieceColor = Color(0xFFFF5252)
                )
            )
            GameMode.THREE_PLAYERS -> listOf(
                StorageConfig(
                    center = Offset(size.width / 3.9f, size.height / 3.5f),
                    rotationDegrees = -120f,
                    containerColor = Color(0xFF131D33),
                    borderColor = Color(0xFF1E88E5),
                    pieceColor = Color(0xFF29B6F6)
                ),
                StorageConfig(
                    center = Offset(size.width / 1.35f, size.height / 1.39f),
                    rotationDegrees = 60f,
                    containerColor = Color(0xFF2D1616),
                    borderColor = Color(0xFFE53935),
                    pieceColor = Color(0xFFFF5252)
                ),
                StorageConfig(
                    center = Offset(size.width / 1.35f, size.height / 3.5f),
                    rotationDegrees = -60f,
                    containerColor = Color(0xFF162D16),
                    borderColor = Color(0xFF43A047),
                    pieceColor = Color(0xFF66BB6A)
                )
            )
            GameMode.FOUR_PLAYERS -> listOf(
                StorageConfig(
                    center = Offset(size.width / 3.9f, size.height / 3.5f),
                    rotationDegrees = -120f,
                    containerColor = Color(0xFF131D33),
                    borderColor = Color(0xFF1E88E5),
                    pieceColor = Color(0xFF29B6F6)
                ),
                StorageConfig(
                    center = Offset(size.width / 1.35f, size.height / 1.39f),
                    rotationDegrees = 60f,
                    containerColor = Color(0xFF2D1616),
                    borderColor = Color(0xFFE53935),
                    pieceColor = Color(0xFFFF5252)
                ),
                StorageConfig(
                    center = Offset(size.width / 1.35f, size.height / 3.5f),
                    rotationDegrees = -60f,
                    containerColor = Color(0xFF162D16),
                    borderColor = Color(0xFF43A047),
                    pieceColor = Color(0xFF66BB6A)
                ),
                StorageConfig(
                    center = Offset(size.width / 3.9f, size.height / 1.39f),
                    rotationDegrees = 120f,
                    containerColor = Color(0xFF725B2D),
                    borderColor = Color(0xFFE07F34),
                    pieceColor = Color(0xFFF5BA4C)
                )
            )
        }

        // --- 1. ФОН (ГЕКСАГОН) ---
        val path = hexagonPath(center = Offset(centerX, centerY), radius = radius)
        drawIntoCanvas { canvas ->
            val shadowPaint = android.graphics.Paint().apply {
                color = android.graphics.Color.BLACK
                alpha = 90
                setShadowLayer(60f, 0f, 30f, android.graphics.Color.BLACK)
            }
            canvas.nativeCanvas.drawPath(path.asAndroidPath(), shadowPaint)
        }
        drawPath(path = path, color = Color(0xFF292b42))

        val columns = mutableListOf<Column>()
        var currentId = 0

        val ySteps = listOf(
            0.86f, 0.71f, 0.56f, 0.41f, 0.26f, 0.11f, -0.04f,
            -0.19f, -0.34f, -0.49f, -0.64f, -0.79f, -0.94f
        )
        val rowCounts = listOf(1, 2, 3, 4, 3, 4, 3, 4, 3, 4, 3, 2, 1)

        for (i in ySteps.indices) {
            val yPos = centerY - radius * ySteps[i]
            val pointCount = rowCounts[i]

            when (pointCount) {
                1 -> columns.add(Column(id = currentId++, position = Point(centerX, yPos)))
                2 -> {
                    columns.add(Column(id = currentId++, position = Point(centerX - radius * 0.25f, yPos)))
                    columns.add(Column(id = currentId++, position = Point(centerX + radius * 0.25f, yPos)))
                }
                3 -> {
                    columns.add(Column(id = currentId++, position = Point(centerX - radius * 0.5f, yPos)))
                    columns.add(Column(id = currentId++, position = Point(centerX, yPos)))
                    columns.add(Column(id = currentId++, position = Point(centerX + radius * 0.5f, yPos)))
                }
                4 -> {
                    columns.add(Column(id = currentId++, position = Point(centerX - radius * 0.75f, yPos)))
                    columns.add(Column(id = currentId++, position = Point(centerX - radius * 0.25f, yPos)))
                    columns.add(Column(id = currentId++, position = Point(centerX + radius * 0.25f, yPos)))
                    columns.add(Column(id = currentId++, position = Point(centerX + radius * 0.75f, yPos)))
                }
            }
        }

        val holes = generateHoles(columns)

        // --- 3. ОТРИСОВКА ЛУНОК ---
        holes.forEach { hole ->
            val yPath = drawYShapePath(
                center = hole.position.toOffset(),
                radius = 20f
            )

            drawIntoCanvas { canvas ->
                val paint = android.graphics.Paint().apply {
                    color = android.graphics.Color.BLACK
                    style = android.graphics.Paint.Style.STROKE
                    strokeWidth = 14f
                    strokeCap = android.graphics.Paint.Cap.ROUND
                    alpha = 180
                }
                canvas.nativeCanvas.drawPath(yPath.asAndroidPath(), paint)
            }
        }

        // --- 4. ОТРИСОВКА СТОЛБИКОВ ---
        columns.forEach { column ->
            drawRoundRect(
                color = Color(0xFF020514),
                topLeft = Offset(column.position.x - 13f, column.position.y - 40f),
                size = Size(26f, 45f),
                cornerRadius = CornerRadius(13f, 13f)
            )
        }

        storageConfigs.forEach { storages ->
            drawTriangleStorage(
                center = storages.center,
                rotationDegrees = storages.rotationDegrees,
                pieceDistance = d,
                containerColor = storages.containerColor,
                borderColor = storages.borderColor,
                pieceColor = storages.pieceColor
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun TriggleBoardPreview() {
    TriggleBoardWithPoints(GameMode.FOUR_PLAYERS)
}