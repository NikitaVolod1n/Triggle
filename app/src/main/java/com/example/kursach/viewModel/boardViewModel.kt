package com.example.kursach.triggle_board

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import com.example.domain.HolesLogic.generateHoles
import com.example.domain.calculateDistance
import com.example.domain.dataClasses.Column
import com.example.domain.dataClasses.Hole
import com.example.domain.dataClasses.Player
import com.example.domain.dataClasses.PlayerColor
import com.example.domain.dataClasses.Point
import com.example.domain.dataClasses.RubberBand
import com.example.domain.dataClasses.Triangle
import com.example.kursach.ui.theme.GameColor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.min

data class FlyingPiece(
    val startPos: Offset,
    val endPos: Offset,
    val color: PlayerColor,
    val startRotation: Float
)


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

    // Переменные для обозначения хода
    val selectedColumn: Column? = null,
    val dragPosition: Offset? = null,
    val availableColumns: List<Column> = emptyList(),

    val players: List<Player> = emptyList(),
    val currentPlayerIndex: Int = 0,
    val placedBands: List<RubberBand> = emptyList(),
    val capturedTriangles: List<Triangle> = emptyList(),

    val isAnimating: Boolean = false,
    val flyingPieces: List<FlyingPiece> = emptyList(),
    val pendingTriangles: List<Triangle> = emptyList(),

    val boardWidth: Float = 0f,
    val boardHeight: Float = 0f
){
    val currentPlayer: Player?
        get() = players.getOrNull(currentPlayerIndex)
}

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

        val initialPlayers = _uiState.value.players.ifEmpty {
            when (gameMode) {
                GameMode.TWO_PLAYERS -> listOf(
                    Player(0, PlayerColor.BLUE),
                    Player(1, PlayerColor.RED)
                )

                GameMode.THREE_PLAYERS -> listOf(
                    Player(0, PlayerColor.BLUE),
                    Player(1, PlayerColor.RED),
                    Player(2, PlayerColor.GREEN)
                )

                GameMode.FOUR_PLAYERS -> listOf(
                    Player(0, PlayerColor.BLUE),
                    Player(1, PlayerColor.RED),
                    Player(2, PlayerColor.GREEN),
                    Player(3, PlayerColor.YELLOW)
                )
            }
        }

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
                boardHeight = height,
                players = initialPlayers
            )
        }
    }

    private fun generateStorages(width: Float, height: Float, gameMode: GameMode): List<StorageConfig> {
        val baseStorages = listOf(
            StorageConfig(
                center = Offset(width / 3.9f, height / 3.5f),
                rotationDegrees = -120f,
                containerColor = GameColor.BLUE.container,
                borderColor = GameColor.BLUE.border,
                pieceColor = GameColor.BLUE.piece
            ),
            StorageConfig(
                center = Offset(width / 1.35f, height / 1.39f),
                rotationDegrees = 60f,
                containerColor = GameColor.RED.container,
                borderColor = GameColor.RED.border,
                pieceColor = GameColor.RED.piece
            )
        )

        return when (gameMode) {
            GameMode.TWO_PLAYERS -> baseStorages
            GameMode.THREE_PLAYERS -> baseStorages + listOf(
                StorageConfig(
                    center = Offset(width / 1.35f, height / 3.5f),
                    rotationDegrees = -60f,
                    containerColor = GameColor.GREEN.container,
                    borderColor = GameColor.GREEN.border,
                    pieceColor = GameColor.GREEN.piece
                )
            )
            GameMode.FOUR_PLAYERS -> baseStorages + listOf(
                StorageConfig(
                    center = Offset(width / 1.35f, height / 3.5f),
                    rotationDegrees = -60f,
                    containerColor = GameColor.GREEN.container,
                    borderColor = GameColor.GREEN.border,
                    pieceColor = GameColor.GREEN.piece
                ),
                StorageConfig(
                    center = Offset(width / 3.9f, height / 1.39f),
                    rotationDegrees = 120f,
                    containerColor = GameColor.YELLOW.container,
                    borderColor = GameColor.YELLOW.border,
                    pieceColor = GameColor.YELLOW.piece
                )
            )
        }
    }

    fun onDragStart(offset: Offset) {
        val column = _uiState.value.columns.find { col ->
            (offset - col.position.toOffset()).getDistance() < 50f
        }
        _uiState.update {
            it.copy(
                selectedColumn = column,
                dragPosition = offset,
                availableColumns = if (column != null) {
                    _uiState.value.columns.filter { col ->
                        col.id != column.id && calculateDistance(
                            column.position.x, column.position.y,
                            col.position.x, col.position.y
                        )
                    }
                } else emptyList()
            )
        }
    }

    fun onDrag(offset: Offset) {
        val state = _uiState.value
        val startPos = state.selectedColumn?.position?.toOffset() ?: return
        val currentDragPos = state.dragPosition ?: startPos

        val targetPos = currentDragPos + offset

        val vector = targetPos - startPos
        val distance = vector.getDistance()

        val maxDistance = 460f

        val finalPos = if (distance > maxDistance) {
            startPos + (vector / distance) * maxDistance
        } else {
            targetPos
        }

        _uiState.update { it.copy(dragPosition = finalPos) }
    }

    fun onDragEnd(){
        val startCol = uiState.value.selectedColumn
        val currentPos = uiState.value.dragPosition

        if(startCol != null && currentPos != null){
            val targetCol = uiState.value.availableColumns.find { col ->
                (currentPos - col.position.toOffset()).getDistance() < 60f
            }
            if(targetCol != null){
                makeMove(startColId = startCol.id, endColId = targetCol.id)
                return
            }
        }
        _uiState.update { it.copy(selectedColumn = null, dragPosition = null, availableColumns = emptyList()) }
    }

    fun makeMove(startColId: Int, endColId: Int) {
        val state = _uiState.value
        val currentPlayer = state.currentPlayer ?: return

        // 1. Проверяем, есть ли вообще фишки. Если нет - игрок не может ходить
        val availablePieceIndex = currentPlayer.storagePieces.indexOfFirst { it == true }
        if (availablePieceIndex == -1) return

        // 2. Создаем новую резинку на поле
        val newBand = RubberBand(
            startColumnId = startColId,
            endColumnId = endColId,
            playerId = currentPlayer.id,
            color = currentPlayer.mainColor
        )

        val allBands = state.placedBands + newBand
        val newTriangles = mutableListOf<Triangle>()

        // --- 3. ЛОГИКА ПОИСКА ТРЕУГОЛЬНИКОВ И ЛУНОК ---
        val baseDist = getMathDist(state.columns[1].position, state.columns[2].position)
        val tolerance = baseDist * 1.05f // Строгий допуск (только ближайшие соседи)

        for (i in 0 until state.columns.size) {
            for (j in i + 1 until state.columns.size) {
                for (k in j + 1 until state.columns.size) {
                    val c1 = state.columns[i]
                    val c2 = state.columns[j]
                    val c3 = state.columns[k]

                    val d12 = getMathDist(c1.position, c2.position)
                    val d23 = getMathDist(c2.position, c3.position)
                    val d31 = getMathDist(c3.position, c1.position)

                    if (d12 < tolerance && d23 < tolerance && d31 < tolerance) {
                        val vertices = setOf(c1.id, c2.id, c3.id)
                        val alreadyExists = state.capturedTriangles.any { it.vertices == vertices }

                        if (!alreadyExists) {
                            val edge1Covered = allBands.any { isEdgeCovered(c1, c2, it, state.columns) }
                            val edge2Covered = allBands.any { isEdgeCovered(c2, c3, it, state.columns) }
                            val edge3Covered = allBands.any { isEdgeCovered(c3, c1, it, state.columns) }

                            if (edge1Covered && edge2Covered && edge3Covered) {

                                // Ищем центральную лунку для этого треугольника
                                val centerX = (c1.position.x + c2.position.x + c3.position.x) / 3f
                                val centerY = (c1.position.y + c2.position.y + c3.position.y) / 3f

                                val capturedHole = state.holes.minByOrNull { hole ->
                                    val dx = hole.position.x - centerX
                                    val dy = hole.position.y - centerY
                                    dx * dx + dy * dy
                                }

                                if (capturedHole != null) {
                                    newTriangles.add(
                                        Triangle(c1.id, c2.id, c3.id, currentPlayer.id, capturedHole.id)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        val pointsGained = newTriangles.size

        // --- 4. РАЗДЕЛЯЕМ ЛОГИКУ: ЕСТЬ ТРЕУГОЛЬНИК ИЛИ НЕТ ---
        if (pointsGained > 0) {
            // СЛУЧАЙ А: Захватили треугольник -> Забираем фишки и запускаем АНИМАЦИЮ
            val newStorage = currentPlayer.storagePieces.toMutableList()
            val flyingPieces = mutableListOf<FlyingPiece>()
            val storageConfig = state.storages[state.currentPlayerIndex]
            var piecesTaken = 0

            for (i in newStorage.indices) {
                if (newStorage[i] == true && piecesTaken < pointsGained) {
                    newStorage[i] = false // Визуально убираем фишку из базы

                    // Вычисляем, откуда летит фишка и куда
                    val startOffset = getStoragePieceGlobalOffset(storageConfig, i, state.pieceDistance)
                    val targetHole = state.holes.find { it.id == newTriangles[piecesTaken].holeId }!!

                    flyingPieces.add(
                        FlyingPiece(
                            startPos = startOffset,
                            endPos = targetHole.position.toOffset(),
                            color = currentPlayer.mainColor,
                            startRotation = storageConfig.rotationDegrees
                        )
                    )
                    piecesTaken++
                }
            }

            // Обновляем только хранилище (очки дадим после завершения анимации)
            val updatedPlayer = currentPlayer.copy(storagePieces = newStorage)
            val newPlayersList = state.players.map { if (it.id == updatedPlayer.id) updatedPlayer else it }

            _uiState.update { currentState ->
                currentState.copy(
                    players = newPlayersList,
                    placedBands = allBands,
                    isAnimating = true,
                    flyingPieces = flyingPieces,
                    pendingTriangles = newTriangles, // Кладем в ОЖИДАНИЕ
                    // capturedTriangles = currentState.capturedTriangles + newTriangles, <--- УДАЛИ ЭТУ СТРОЧКУ ОТСЮДА!
                    selectedColumn = null,
                    dragPosition = null,
                    availableColumns = emptyList()
                )
            }
        } else {
            // СЛУЧАЙ Б: Обычный ход (резинку натянули, но ничего не захватили)
            val nextPlayerIndex = (state.currentPlayerIndex + 1) % state.players.size

            _uiState.update { currentState ->
                currentState.copy(
                    placedBands = allBands,
                    currentPlayerIndex = nextPlayerIndex, // ХОД ПЕРЕХОДИТ ЖЕСТКО
                    selectedColumn = null,
                    dragPosition = null,
                    availableColumns = emptyList() // Снимаем синюю подсветку
                )
            }
        }
    }

    fun onAnimationFinished() {
        val state = _uiState.value
        val currentPlayer = state.currentPlayer ?: return

        val finalScore = currentPlayer.score + state.pendingTriangles.size
        val finalPlayer = currentPlayer.copy(score = finalScore)
        val newPlayersList = state.players.map { if (it.id == finalPlayer.id) finalPlayer else it }

        // Доп ход при успешном захвате
        val nextPlayerIndex = (state.currentPlayerIndex + 1) % state.players.size

        _uiState.update {
            it.copy(
                players = newPlayersList,
                capturedTriangles = it.capturedTriangles + it.pendingTriangles, // Фиксируем треугольники
                isAnimating = false, // РАЗБЛОКИРУЕМ ЭКРАН
                flyingPieces = emptyList(),
                pendingTriangles = emptyList(),
                currentPlayerIndex = nextPlayerIndex
            )
        }
    }

    // Проверяет, лежит ли точка (столбик) на натянутой резинке
    // Вычисляет расстояние между двумя точками на экране
    private fun getMathDist(p1: Point, p2: Point): Float {
        val dx = p2.x - p1.x
        val dy = p2.y - p1.y
        return kotlin.math.sqrt(dx * dx + dy * dy)
    }

    // Проверяет, лежит ли точка на отрезке между a и b
    private fun isPointOnSegment(p: Point, a: Point, b: Point): Boolean {
        val distAP = getMathDist(a, p)
        val distPB = getMathDist(p, b)
        val distAB = getMathDist(a, b)
        return Math.abs((distAP + distPB) - distAB) < 2f
    }

    // Проверяет, перекрыта ли грань c1-c2 длинной резинкой
    private fun isEdgeCovered(c1: Column, c2: Column, band: RubberBand, columns: List<Column>): Boolean {
        val bandStart = columns.find { it.id == band.startColumnId }?.position ?: return false
        val bandEnd = columns.find { it.id == band.endColumnId }?.position ?: return false
        return isPointOnSegment(c1.position, bandStart, bandEnd) &&
                isPointOnSegment(c2.position, bandStart, bandEnd)
    }
}

fun PlayerColor.toComposeColor(): Color {
    return when (this) {
        PlayerColor.BLUE -> Color(0xFF1E88E5)
        PlayerColor.RED -> Color(0xFFE53935)
        PlayerColor.GREEN -> Color(0xFF4CAF50)
        PlayerColor.YELLOW -> Color(0xFFFFEB3B)
    }
}

fun getStoragePieceGlobalOffset(
    storage: StorageConfig,
    pieceIndex: Int,
    pieceDistance: Float
): Offset {
    val d = pieceDistance
    val hOffset = d * 0.866f
    var currentIdx = 0
    var localX = 0f
    var localY = 0f

    // Повторяем твою логику обхода сетки из drawTriangleStorage
    for (colCount in 1..5) {
        val cx = (5 - colCount) * hOffset
        val startY = -(colCount - 1) * d / 2f
        for (row in 0 until colCount) {
            if (currentIdx == pieceIndex) {
                localX = cx
                localY = startY + row * d
                break
            }
            currentIdx++
        }
        if (currentIdx > pieceIndex) break
    }

    // Математика поворота точки (с учетом угла хранилища)
    val angleRad = Math.toRadians(storage.rotationDegrees.toDouble())
    val cosA = Math.cos(angleRad).toFloat()
    val sinA = Math.sin(angleRad).toFloat()

    val globalX = localX * cosA - localY * sinA + storage.center.x
    val globalY = localX * sinA + localY * cosA + storage.center.y

    return Offset(globalX, globalY)
}