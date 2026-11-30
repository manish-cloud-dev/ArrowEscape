package com.example.arrowescape.logic

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.arrowescape.data.LevelRepository
import com.example.arrowescape.model.Arrow
import com.example.arrowescape.model.GameUiState
import com.example.arrowescape.model.GridCell
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class TapOutcome {
    ESCAPED, BLOCKED, IGNORED
}

class GameViewModel : ViewModel() {
    private val levels = LevelRepository.getLevels()

    private val _uiState = MutableStateFlow(
        GameUiState(
            currentLevelIndex = 0,
            level = levels[0],
            activeArrows = levels[0].arrows
        )
    )
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    fun onArrowTapped(arrow: Arrow, onResult: (TapOutcome) -> Unit) {
        val state = _uiState.value
        if (state.isPaused || state.isLevelComplete) {
            onResult(TapOutcome.IGNORED)
            return
        }
        if (state.activeArrows.none { it.id == arrow.id }) {
            onResult(TapOutcome.IGNORED)
            return
        }

        if (canArrowEscape(arrow, state.activeArrows, state.level.rows, state.level.cols)) {
            val previousSnapshot = state.activeArrows
            val remainingArrows = state.activeArrows.filterNot { it.id == arrow.id }
            val won = remainingArrows.isEmpty()

            _uiState.update {
                it.copy(
                    activeArrows = remainingArrows,
                    escapingArrows = it.escapingArrows + arrow,
                    undoStack = it.undoStack + listOf(previousSnapshot),
                    hintArrowId = null,
                    blockedArrowId = null,
                    isLevelComplete = won
                )
            }
            onResult(TapOutcome.ESCAPED)

            // Remove arrow from flying animation list after animation finishes
            viewModelScope.launch {
                delay(420L)
                _uiState.update { current ->
                    current.copy(
                        escapingArrows = current.escapingArrows.filterNot { it.id == arrow.id }
                    )
                }
            }
        } else {
            _uiState.update { it.copy(blockedArrowId = arrow.id) }
            onResult(TapOutcome.BLOCKED)

            viewModelScope.launch {
                delay(360L)
                _uiState.update { current ->
                    if (current.blockedArrowId == arrow.id) {
                        current.copy(blockedArrowId = null)
                    } else current
                }
            }
        }
    }

    private fun canArrowEscape(
        target: Arrow,
        allActive: List<Arrow>,
        rows: Int,
        cols: Int
    ): Boolean {
        val occupied = allActive
            .filter { it.id != target.id }
            .map { GridCell(it.row, it.col) }
            .toSet()

        var r = target.row + target.direction.dRow
        var c = target.col + target.direction.dCol

        while (r in 0 until rows && c in 0 until cols) {
            if (GridCell(r, c) in occupied) {
                return false
            }
            r += target.direction.dRow
            c += target.direction.dCol
        }
        return true
    }

    fun undo() {
        _uiState.update { state ->
            if (state.undoStack.isEmpty() || state.isLevelComplete) return@update state
            val lastArrows = state.undoStack.last()
            state.copy(
                activeArrows = lastArrows,
                undoStack = state.undoStack.dropLast(1),
                hintArrowId = null,
                blockedArrowId = null
            )
        }
    }

    fun requestHint() {
        _uiState.update { state ->
            val movable = state.activeArrows.firstOrNull { arrow ->
                canArrowEscape(arrow, state.activeArrows, state.level.rows, state.level.cols)
            }
            state.copy(hintArrowId = movable?.id)
        }
    }

    fun restartLevel() {
        _uiState.update { state ->
            val lvl = levels[state.currentLevelIndex]
            state.copy(
                level = lvl,
                activeArrows = lvl.arrows,
                escapingArrows = emptyList(),
                undoStack = emptyList(),
                blockedArrowId = null,
                hintArrowId = null,
                isLevelComplete = false,
                isPaused = false
            )
        }
    }

    fun nextLevel() {
        _uiState.update { state ->
            val nextIdx = (state.currentLevelIndex + 1) % levels.size
            val nextLvl = levels[nextIdx]
            state.copy(
                currentLevelIndex = nextIdx,
                level = nextLvl,
                activeArrows = nextLvl.arrows,
                escapingArrows = emptyList(),
                undoStack = emptyList(),
                blockedArrowId = null,
                hintArrowId = null,
                isLevelComplete = false,
                isPaused = false
            )
        }
    }

    fun setPaused(paused: Boolean) {
        _uiState.update { it.copy(isPaused = paused) }
    }

    fun toggleSound() {
        _uiState.update { it.copy(soundEnabled = !it.soundEnabled) }
    }
}
