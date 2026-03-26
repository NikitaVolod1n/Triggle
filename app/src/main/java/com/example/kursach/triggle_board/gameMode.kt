package com.example.kursach.triggle_board

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color

enum class GameMode(val players: Int) {
    TWO_PLAYERS( 2),
    THREE_PLAYERS( 3),
    FOUR_PLAYERS( 4);

    companion object {
        fun fromInt(value: Int) = values().find { it.players == value } ?: TWO_PLAYERS
    }
}

data class StorageConfig(
    val center: Offset,
    val rotationDegrees: Float,
    val containerColor: Color,
    val borderColor: Color,
    val pieceColor: Color
)