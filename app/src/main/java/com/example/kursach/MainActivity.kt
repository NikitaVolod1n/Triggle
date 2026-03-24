package com.example.kursach

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.kursach.triggle_board.TriggleBoardWithPoints
import com.example.kursach.ui.theme.KursachTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            KursachTheme {
                TriggleBoardWithPoints()
            }
        }
    }
}