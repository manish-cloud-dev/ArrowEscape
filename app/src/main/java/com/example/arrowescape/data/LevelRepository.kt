package com.example.arrowescape.data

import com.example.arrowescape.model.Arrow
import com.example.arrowescape.model.Direction
import com.example.arrowescape.model.GridCell
import com.example.arrowescape.model.LevelData
import kotlin.random.Random

object LevelRepository {
    private val palette = listOf(
        0xFF4F46E5, // Indigo
        0xFF0EA5E9, // Sky Blue
        0xFF10B981, // Emerald
        0xFFF59E0B, // Amber
        0xFFEC4899  // Pink
    )

    fun getLevels(): List<LevelData> = listOf(
        createSquareLevel(),
        createDiamondLevel(),
        createCrossLevel(),
        createLShapeLevel(),
        createHeartLevel()
    )

    // Built in reverse: places arrows only when their exit ray is currently clear
    private fun generateSolvableArrows(
        rows: Int,
        cols: Int,
        activeCells: Set<GridCell>,
        seed: Int
    ): List<Arrow> {
        val rng = Random(seed)
        val placed = mutableListOf<Arrow>()
        val occupied = mutableSetOf<GridCell>()
        val candidates = activeCells.shuffled(rng).toMutableList()

        var idCounter = 1
        while (candidates.isNotEmpty()) {
            val cell = candidates.removeAt(0)
            val validDirs = Direction.entries.filter { dir ->
                isRayClear(cell.row, cell.col, dir, rows, cols, occupied)
            }
            if (validDirs.isNotEmpty()) {
                val chosenDir = validDirs.random(rng)
                placed.add(
                    Arrow(
                        id = idCounter++,
                        row = cell.row,
                        col = cell.col,
                        direction = chosenDir,
                        colorHex = palette[(idCounter) % palette.size]
                    )
                )
                occupied.add(cell)
            }
        }
        return placed
    }

    private fun isRayClear(
        startRow: Int,
        startCol: Int,
        dir: Direction,
        rows: Int,
        cols: Int,
        occupied: Set<GridCell>
    ): Boolean {
        var r = startRow + dir.dRow
        var c = startCol + dir.dCol
        while (r in 0 until rows && c in 0 until cols) {
            if (GridCell(r, c) in occupied) return false
            r += dir.dRow
            c += dir.dCol
        }
        return true
    }

    private fun createSquareLevel(): LevelData {
        val cells = buildSet {
            for (r in 0..2) for (c in 0..2) add(GridCell(r, c))
        }
        return LevelData(1, "Mini Square", 3, 3, cells, generateSolvableArrows(3, 3, cells, 101))
    }

    private fun createDiamondLevel(): LevelData {
        val cells = buildSet {
            for (r in 0..4) for (c in 0..4) {
                if (kotlin.math.abs(r - 2) + kotlin.math.abs(c - 2) <= 2) add(GridCell(r, c))
            }
        }
        return LevelData(2, "Crystal Diamond", 5, 5, cells, generateSolvableArrows(5, 5, cells, 202))
    }

    private fun createCrossLevel(): LevelData {
        val cells = buildSet {
            for (r in 0..4) for (c in 0..4) {
                if (r in 1..3 || c in 1..3) add(GridCell(r, c))
            }
        }
        return LevelData(3, "Plus Maze", 5, 5, cells, generateSolvableArrows(5, 5, cells, 303))
    }

    private fun createLShapeLevel(): LevelData {
        val cells = buildSet {
            for (r in 0..5) for (c in 0..5) {
                if (c <= 2 || r >= 3) add(GridCell(r, c))
            }
        }
        return LevelData(4, "Corner Fortress", 6, 6, cells, generateSolvableArrows(6, 6, cells, 404))
    }

    private fun createHeartLevel(): LevelData {
        val mask = listOf(
            "0110110",
            "1111111",
            "1111111",
            "0111110",
            "0011100",
            "0001000"
        )
        val cells = buildSet {
            mask.forEachIndexed { r, rowStr ->
                rowStr.forEachIndexed { c, ch ->
                    if (ch == '1') add(GridCell(r, c))
                }
            }
        }
        return LevelData(5, "Grand Heart", 6, 7, cells, generateSolvableArrows(6, 7, cells, 505))
    }
}
