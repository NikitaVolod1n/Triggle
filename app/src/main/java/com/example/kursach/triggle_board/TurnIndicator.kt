package com.example.kursach.triggle_board

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.dataClasses.Player

@Composable
fun TurnIndicator(
    currentPlayer: Player?,
    label: String = "ХОД ИГРОКА",
    modifier: Modifier = Modifier
) {
    // Если игрок еще не определен, ничего не рисуем
    val color = currentPlayer?.mainColor?.toComposeColor() ?: Color.Gray

    // Анимация цвета
    val indicatorColor by animateColorAsState(
        targetValue = color,
        animationSpec = tween(500),
        label = "ColorAnim"
    )

    // Анимация вращения
    val rotationAnim = remember { Animatable(0f) }

    // Запускаем вращение при смене ID игрока
    LaunchedEffect(currentPlayer?.id) {
        rotationAnim.animateTo(
            targetValue = rotationAnim.targetValue + 360f,
            animationSpec = tween(600, easing = FastOutSlowInEasing)
        )
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            color = Color.White.copy(alpha = 0.6f),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 2.sp
        )

        Spacer(modifier = Modifier.height(8.dp))

        Canvas(modifier = Modifier.size(50.dp)) {
            val center = Offset(size.width / 2, size.height / 2)
            val radius = size.width * 0.4f

            // Рисуем свечение
            drawCircle(
                color = indicatorColor.copy(alpha = 0.15f),
                radius = radius * 1.8f,
                center = center
            )

            val yPath = drawYShapePath(
                center = center,
                radius = radius,
                rotationDegrees = rotationAnim.value
            )

            drawPath(
                path = yPath,
                color = indicatorColor,
                style = Stroke(
                    width = 10f,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }
    }
}