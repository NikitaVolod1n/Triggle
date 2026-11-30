package com.example.domain.dataClasses

enum class PlayerColor {
    BLUE, RED, GREEN, YELLOW
}

data class Point(
    val x: Float,
    val y: Float
)

data class Column(
    val id: Int,
    val position: Point
)

data class Hole(
    val id: Int,
    val position: Point
)

data class Player(
    val id: Int,
    val mainColor: PlayerColor,
    val score: Int = 0,
    val storagePieces: List<Boolean> = List(15) { true },
    val networkId: String? = null
)

data class RubberBand(
    val startColumnId: Int,
    val endColumnId: Int,
    val playerId: Int,
    val color: PlayerColor
)

data class Triangle(
    val p1: Int,
    val p2: Int,
    val p3: Int,
    val playerId: Int,
    val holeId: Int
) {
    val vertices: Set<Int>
        get() = setOf(p1, p2, p3)
}