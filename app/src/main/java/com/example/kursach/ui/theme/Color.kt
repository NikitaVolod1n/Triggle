package com.example.kursach.ui.theme

import androidx.compose.ui.graphics.Color

val Purple80 = Color(0xFFD0BCFF)
val PurpleGrey80 = Color(0xFFCCC2DC)
val Pink80 = Color(0xFFEFB8C8)

val BackgroundStart = Color(0xffbaa278)

val BoxColor = Color(0xFFb4b4b4)

val Purple40 = Color(0xFF6650a4)
val PurpleGrey40 = Color(0xFF625b71)
val Pink40 = Color(0xFF7D5260)

val Gradient = listOf(
    Color(0xFF0F172A),
    Color(0xFF1E293B)
)

val HexagonBackground = Color(0xFF292b42)

val ColumnColor = Color(0xFF020514)


enum class GameColor(
    val container: Color,
    val border: Color,
    val piece: Color
) {
    BLUE(Color(0xFF131D33), Color(0xFF1E88E5), Color(0xFF29B6F6)),
    RED(Color(0xFF2D1616), Color(0xFFE53935), Color(0xFFFF5252)),
    GREEN(Color(0xFF162D16), Color(0xFF43A047), Color(0xFF66BB6A)),
    YELLOW(Color(0xFF564424), Color(0xFFD59929), Color(0xFFF5BA4C));

    companion object {
        fun fromPlayerColor(color: com.example.domain.dataClasses.PlayerColor): GameColor {
            return when (color) {
                com.example.domain.dataClasses.PlayerColor.BLUE -> BLUE
                com.example.domain.dataClasses.PlayerColor.RED -> RED
                com.example.domain.dataClasses.PlayerColor.GREEN -> GREEN
                com.example.domain.dataClasses.PlayerColor.YELLOW -> YELLOW
            }
        }
    }
}