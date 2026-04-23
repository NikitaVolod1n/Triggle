package com.example.kursach.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.kursach.triggle_board.GameMode
import com.example.kursach.triggle_board.TriggleBoardWithPoints
import com.example.triangularchess.ui.StartScreen

@Composable
fun MainNavigation() {
    var selectedMode by remember { mutableStateOf<GameMode?>(null) }

    if (selectedMode == null) {
        StartScreen(onModeSelected = { players ->
            selectedMode = GameMode.fromInt(players)
        })
    } else {
        TriggleBoardWithPoints(
            gameMode = selectedMode!!,
            onNavigateBack = { selectedMode = null }
        )
    }
}