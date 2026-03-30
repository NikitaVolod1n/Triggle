package com.example.domain

import kotlin.math.abs
import kotlin.math.round

fun calculateDistance(x1: Float, y1: Float, x2: Float, y2: Float): Boolean{
    if(x1 == x2 && round(abs(y1-y2)) == 467.0f){
        return true
    }
    if(x1 != x2 && round(abs(x1 - x2)) == 389.0f && round(abs(y1-y2)) == 233.0f){
        return true
    }
    return false
}