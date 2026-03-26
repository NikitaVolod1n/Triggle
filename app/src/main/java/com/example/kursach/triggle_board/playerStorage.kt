package com.example.kursach.triggle_board

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.tooling.preview.Preview

@Preview(showBackground = true)
@Composable
fun StoragePreview() {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val centerOffset = Offset(size.width / 2, size.height / 2)
        val d = size.minDimension * 0.1f

        drawTriangleStorage(
            center = centerOffset,
            rotationDegrees = 0f,
            pieceDistance = d,
            containerColor = Color(0xFF131D33),
            borderColor = Color(0xFF1E88E5),
            pieceColor = Color(0xFF29B6F6),
            visiblePieces = List(15) { index -> index >= 3 }
        )
    }
}

fun androidx.compose.ui.graphics.drawscope.DrawScope.drawTriangleStorage(
    center: Offset,
    rotationDegrees: Float,
    pieceDistance: Float,
    containerColor: Color,
    borderColor: Color,
    pieceColor: Color,
    visiblePieces: List<Boolean> = List(15) { true }
) {
    val d = pieceDistance
    val hOffset = d * 0.866f // Смещение по X для сетки

    // Строим Path треугольника (он одинаковый для подложки и обводки)
    val path = Path().apply {
        val pad = d * 1.2f
        // База слева
        moveTo(-d, -2.5f * d - pad)
        lineTo(-d, 2.5f * d + pad)
        // Острие справа
        lineTo(4 * hOffset + pad * 1.5f, 0f)
        close()
    }

    withTransform({
        // Позиционируем и вращаем
        translate(center.x, center.y)
        rotate(rotationDegrees, pivot = Offset.Zero) // Вращаем вокруг СВОЕЙ оси (нуля)
    }) {
        // --- ЧТО МЫ СДЕЛАЛИ !!! ---
        // Рисуем скругленную темную ПОДЛОЖКУ (Fill), сбрасывая на нативный Canvas
        drawIntoCanvas { canvas ->
            val fillPaint = android.graphics.Paint().apply {
                color = containerColor.toArgb() // Конвертируем цвет Compose в Android Int
                style = android.graphics.Paint.Style.FILL // ЗАПОЛНЕНИЕ
                isAntiAlias = true
                // ПРИМЕНЯЕМ СКРУГЛЕНИЕ ПРЯМО К НАТИВНОЙ КИСТИ !!!
                pathEffect = android.graphics.CornerPathEffect(40f) // Радиус скругления
            }
            // Рисуем нативный Path на нативном Canvas
            canvas.nativeCanvas.drawPath(path.asAndroidPath(), fillPaint)
        }

        // Рисуем скругленную синюю ОБВОДКУ (Stroke) стандартными средствами Compose
        drawPath(
            path = path,
            color = borderColor,
            style = androidx.compose.ui.graphics.drawscope.Stroke(
                width = 12f,
                pathEffect = androidx.compose.ui.graphics.PathEffect.cornerPathEffect(40f)
            )
        )

        // --- Рисуем 15 Y-фишек (тот же код) ---
        var piecesInRow = 5
        var pieceIndex = 0
        // Идем в обратном порядке по колонкам: от 1 фишки до 5
        for (colCount in 1..5) {
            // Вычисляем X: теперь colCount=1 — это острие (самое правое положение)
            // Чтобы острие было справа, используем (5 - colCount)
            val currentX = (5 - colCount) * hOffset

            // Центрируем текущую колонку по вертикали
            val startY = -(colCount - 1) * d / 2f

            for (row in 0 until colCount) {
                // Проверяем видимость (теперь индекс 0 — это первая фишка на острие)
                if (visiblePieces.getOrElse(pieceIndex) { true }) {
                    val currentY = startY + row * d

                    val piecePath = drawYShapePath(
                        center = Offset(currentX, currentY),
                        radius = d * 0.35f,
                        rotationDegrees = -90f
                    )

                    drawPath(
                        path = piecePath,
                        color = pieceColor,
                        style = Stroke(
                            width = 12f,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }
                pieceIndex++
            }
        }
    }
}