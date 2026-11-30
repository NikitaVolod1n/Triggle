package com.example.domain

import kotlin.math.abs

fun calculateDistance(
    x1: Float,
    y1: Float,
    x2: Float,
    y2: Float,
    boardRadius: Float
): Boolean {
    if (boardRadius <= 0f) return false
    val tolerance = boardRadius * 0.035f
    val dx = abs(x1 - x2)
    val dy = abs(y1 - y2)

    // Вертикальная линия (3 шага сетки: dy = 0.90 * radius)
    if (dx < tolerance && abs(dy - boardRadius * 0.90f) < tolerance) {
        return true
    }
    // Диагональная линия (3 шага сетки: dx = 0.75 * radius, dy = 0.45 * radius)
    if (abs(dx - boardRadius * 0.75f) < tolerance && abs(dy - boardRadius * 0.45f) < tolerance) {
        return true
    }
    return false
}