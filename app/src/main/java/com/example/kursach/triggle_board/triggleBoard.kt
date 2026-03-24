package com.example.kursach.triggle_board

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.tooling.preview.Preview
import com.example.domain.HolesLogic.generateHoles
import com.example.domain.dataClasses.Column
import com.example.domain.dataClasses.Point
import kotlin.math.cos
import kotlin.math.sin

@Preview(showBackground = true)
@Composable
fun TriggleBoardWithPoints() {
    Canvas(
        modifier = Modifier.fillMaxSize()
    ) {
        val centerX = size.width / 2
        val centerY = size.height / 2
        val radius = size.minDimension * 0.5f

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

        // --- 2. ГЕНЕРАЦИЯ ДАННЫХ ---
        // Теперь используем только один плоский список
        val columns = mutableListOf<Column>()
        var currentId = 0

        val ySteps = listOf(
            0.86f, 0.71f, 0.56f, 0.41f, 0.26f, 0.11f, -0.04f,
            -0.19f, -0.34f, -0.49f, -0.64f, -0.79f, -0.94f
        )
        val rowCounts = listOf(1, 2, 3, 4, 3, 4, 3, 4, 3, 4, 3, 2, 1)

        // Заполнение плоского списка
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

        // Передаем плоский список в генератор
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
    }
}

fun Point.toOffset(): Offset {
    return Offset(x = this.x, y = this.y)
}

fun hexagonPath(center: Offset, radius: Float): Path {
    val path = Path()
    for (i in 0..5) {
        val angle = Math.toRadians((60 * i - 30).toDouble())
        val x = center.x + radius * cos(angle).toFloat()
        val y = center.y + radius * sin(angle).toFloat()

        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}

fun drawYShapePath(center: Offset, radius: Float, rotationDegrees: Float = 0f): Path {
    val path = Path()
    for (i in 0..2) {
        val angle = Math.toRadians((rotationDegrees + i * 120).toDouble())
        val x = center.x + radius * cos(angle - Math.PI/2).toFloat()
        val y = center.y + radius * sin(angle - Math.PI/2).toFloat()

        path.moveTo(center.x, center.y)
        path.lineTo(x, y)
    }
    return path
}