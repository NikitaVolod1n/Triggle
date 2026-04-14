package com.example.kursach.triggle_board

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import com.example.domain.dataClasses.Point
import kotlin.math.cos
import kotlin.math.sin


fun Point.toOffset(): Offset {
    return Offset(x = this.x, y = this.y)
}

fun Point.toAnchorOffset(): Offset = Offset(x = this.x, y = this.y - 15f)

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