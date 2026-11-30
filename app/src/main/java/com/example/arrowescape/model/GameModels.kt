package com.example.arrowescape.model

enum class Direction(val dRow: Int, val dCol: Int, val angle: Float) {
    UP(-1, 0, 0f),
    RIGHT(0, 1, 90f),
    DOWN(1, 0, 180f),
    LEFT(0, -1, 270f)
}

data class GridCell(
    val row: Int,
    val col: Int
)

data class Arrow(
    val id: Int,
    val row: Int,
    val col: Int,
    val direction: Direction,
    val colorHex: Long
)

data class LevelData(
    val levelNumber: Int,
    val name: String,
    val rows: Int,
    val cols: Int,
    val activeCells: Set<GridCell>,
    val arrows: List<Arrow>
)

data class GameUiState(
    val currentLevelIndex: Int = 0,
    val level: LevelData,
    val activeArrows: List<Arrow>,
    val escapingArrows: List<Arrow> = emptyList(),
    val blockedArrowId: Int? = null,
    val hintArrowId: Int? = null,
    val undoStack: List<List<Arrow>> = emptyList(),
    val isLevelComplete: Boolean = false,
    val isPaused: Boolean = false,
    val soundEnabled: Boolean = true
)
