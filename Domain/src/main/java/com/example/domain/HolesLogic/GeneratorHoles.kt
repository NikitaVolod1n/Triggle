package com.example.domain.HolesLogic

import com.example.domain.dataClasses.Column
import com.example.domain.dataClasses.Hole
import com.example.domain.dataClasses.Point

fun getTriangleCenter(p1: Point, p2: Point): Point {
    val offset = if(p2.x < p1.x) 15f else -15f
    return Point(
        x = (p1.x + p2.x) / 2f + offset,
        y = p2.y - 15f
    )
}

fun generateHoles(columns: List<Column>): List<Hole> {
    val holes = mutableListOf<Hole>()
    var id = 0

    // Локальная функция для чистоты кода: берет два столбика по индексу и создает лунку
    fun addHole(index1: Int, index2: Int) {
        holes.add(
            Hole(
                id = id++,
                position = getTriangleCenter(columns[index1].position, columns[index2].position)
            )
        )
    }

    val wrongIndices = listOf(27,30,31,33,34,35,36)
    val leftIndices = listOf(6,13,20)
    val rightIndices = listOf(9,16,23)
    columns.forEach { column ->
        if (column.id < 1){
            addHole(column.id, column.id + 1)
            addHole(column.id, column.id + 2)
        }
        else if (column.id < 3) {
            addHole(column.id, column.id + 2)
            addHole(column.id, column.id + 3)
        }
        else if (column.id < 32 && !wrongIndices.contains(column.id) && !leftIndices.contains(column.id) && !rightIndices.contains(column.id)) {
            addHole(column.id, column.id + 3)
            addHole(column.id, column.id + 4)
        }
        else if (column.id == 32){
            addHole(column.id, column.id + 2)
            addHole(column.id, column.id + 3)
        }
        if(column.id in leftIndices){
            addHole(column.id, column.id + 4)
        }
        else if (column.id in rightIndices){
            addHole(column.id, column.id + 3)
        }
    }

    return holes
}