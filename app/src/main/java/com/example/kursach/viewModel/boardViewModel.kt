package com.example.kursach.triggle_board

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import com.example.domain.HolesLogic.generateHoles
import com.example.domain.dataClasses.Column
import com.example.domain.dataClasses.Hole
import com.example.domain.dataClasses.Point
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.min

data class TriggleUiState(
    val columns: List<Column> = emptyList(),
    val holes: List<Hole> = emptyList(),
    val storages: List<StorageConfig> = emptyList(),

    // Переменные для взаимодействия (пока пустые, ждут логики нажатий)
    val activeCol: Column? = null,
    val targetCols: List<Column?> = emptyList(),

    // Базовые параметры для отрисовки фона
    val centerX: Float = 0f,
    val centerY: Float = 0f,
    val radius: Float = 0f,
    val pieceDistance: Float = 0f,

    // Чтобы не пересчитывать доску при каждом чихе
    val boardWidth: Float = 0f,
    val boardHeight: Float = 0f
)

class TriggleViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(TriggleUiState())
    val uiState: StateFlow<TriggleUiState> = _uiState.asStateFlow()

    fun calculateBoard(width: Float, height: Float, gameMode: GameMode) {
        if (width == _uiState.value.boardWidth && height == _uiState.value.boardHeight) return

        val centerX = width / 2
        val centerY = height / 2
        val radius = min(width, height) * 0.48f
        val pieceDistance = min(width, height) * 0.065f

        val columns = mutableListOf<Column>()
        var currentId = 0

        val ySteps = listOf(
            0.86f, 0.71f, 0.56f, 0.41f, 0.26f, 0.11f, -0.04f,
            -0.19f, -0.34f, -0.49f, -0.64f, -0.79f, -0.94f
        )
        val rowCounts = listOf(1, 2, 3, 4, 3, 4, 3, 4, 3, 4, 3, 2, 1)

        for (i in ySteps.indices) {
            val yPos = centerY - radius * ySteps[i]
            val pointCount = rowCounts[i]

            when (pointCount) {
                1 -> columns.add(Column(id = currentId++, position = Point(centerX, yPos)))
                2 -> {
                    columns.add(Column(id = currentId++, position = Point(centerX - radius * 0.25f, yPos)))
                    columns.add(Column(id = currentId++, position = Point(centerX + radius * 0.25f, yPos)))
                }
                3 -> {
                    columns.add(Column(id = currentId++, position = Point(centerX - radius * 0.5f, yPos)))
                    columns.add(Column(id = currentId++, position = Point(centerX, yPos)))
                    columns.add(Column(id = currentId++, position = Point(centerX + radius * 0.5f, yPos)))
                }
                4 -> {
                    columns.add(Column(id = currentId++, position = Point(centerX - radius * 0.75f, yPos)))
                    columns.add(Column(id = currentId++, position = Point(centerX - radius * 0.25f, yPos)))
                    columns.add(Column(id = currentId++, position = Point(centerX + radius * 0.25f, yPos)))
                    columns.add(Column(id = currentId++, position = Point(centerX + radius * 0.75f, yPos)))
                }
            }
        }

        val holes = generateHoles(columns)
        val storageConfigs = generateStorages(width, height, gameMode)

        _uiState.update { currentState ->
            currentState.copy(
                columns = columns,
                holes = holes,
                storages = storageConfigs,
                centerX = centerX,
                centerY = centerY,
                radius = radius,
                pieceDistance = pieceDistance,
                boardWidth = width,
                boardHeight = height
            )
        }
    }

    private fun generateStorages(width: Float, height: Float, gameMode: GameMode): List<StorageConfig> {
        val baseStorages = listOf(
            StorageConfig(
                center = Offset(width / 3.9f, height / 3.5f),
                rotationDegrees = -120f,
                containerColor = Color(0xFF131D33),
                borderColor = Color(0xFF1E88E5),
                pieceColor = Color(0xFF29B6F6)
            ),
            StorageConfig(
                center = Offset(width / 1.35f, height / 1.39f),
                rotationDegrees = 60f,
                containerColor = Color(0xFF2D1616),
                borderColor = Color(0xFFE53935),
                pieceColor = Color(0xFFFF5252)
            )
        )

        return when (gameMode) {
            GameMode.TWO_PLAYERS -> baseStorages
            GameMode.THREE_PLAYERS -> baseStorages + listOf(
                StorageConfig(
                    center = Offset(width / 1.35f, height / 3.5f),
                    rotationDegrees = -60f,
                    containerColor = Color(0xFF162D16),
                    borderColor = Color(0xFF43A047),
                    pieceColor = Color(0xFF66BB6A)
                )
            )
            GameMode.FOUR_PLAYERS -> baseStorages + listOf(
                StorageConfig(
                    center = Offset(width / 1.35f, height / 3.5f),
                    rotationDegrees = -60f,
                    containerColor = Color(0xFF162D16),
                    borderColor = Color(0xFF43A047),
                    pieceColor = Color(0xFF66BB6A)
                ),
                StorageConfig(
                    center = Offset(width / 3.9f, height / 1.39f),
                    rotationDegrees = 120f,
                    containerColor = Color(0xFF725B2D),
                    borderColor = Color(0xFFE07F34),
                    pieceColor = Color(0xFFF5BA4C)
                )
            )
        }
    }
}