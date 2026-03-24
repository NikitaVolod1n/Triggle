package com.example.domain.dataClasses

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

