package com.example.tictactoe

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

class GameViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState

    private val winPatterns = listOf(
        listOf(0, 1, 2), listOf(3, 4, 5), listOf(6, 7, 8),
        listOf(0, 3, 6), listOf(1, 4, 7), listOf(2, 5, 8),
        listOf(0, 4, 8), listOf(2, 4, 6)
    )

    fun setPlayerNames(p1: String, p2: String) {
        _uiState.update {
            it.copy(
                player1Name = p1.ifBlank { "Player 1" },
                player2Name = p2.ifBlank { "Player 2" }
            )
        }
    }

    fun onCellClicked(index: Int) {
        val state = _uiState.value
        if (state.isMatchOver || state.showPlayAgain) return
        if (state.board[index] != CellValue.EMPTY) return

        val newBoard = state.board.toMutableList()
        newBoard[index] = state.currentTurn

        val winningPattern = winPatterns.firstOrNull { pattern ->
            pattern.all { newBoard[it] == state.currentTurn }
        }

        if (winningPattern != null) {
            val newScoreX = if (state.currentTurn == CellValue.X) state.scoreX + 1 else state.scoreX
            val newScoreO = if (state.currentTurn == CellValue.O) state.scoreO + 1 else state.scoreO

            val updated = state.copy(
                board = newBoard,
                winner = state.currentTurn,
                winningIndices = winningPattern,
                isDraw = false,
                showPlayAgain = true,
                scoreX = newScoreX,
                scoreO = newScoreO
            )
            _uiState.value = applyMatchRules(updated)
            return
        }

        val isBoardFull = newBoard.none { it == CellValue.EMPTY }
        if (isBoardFull) {
            val updated = state.copy(
                board = newBoard,
                winner = null,
                winningIndices = emptyList(),
                isDraw = true,
                showPlayAgain = true
            )
            _uiState.value = applyMatchRules(updated)
            return
        }

        _uiState.value = state.copy(
            board = newBoard,
            currentTurn = if (state.currentTurn == CellValue.X) CellValue.O else CellValue.X
        )
    }

    fun onPlayAgain() {
        val state = _uiState.value
        if (state.isMatchOver) return

        _uiState.update {
            it.copy(
                board = List(9) { CellValue.EMPTY },
                currentTurn = CellValue.X,
                winner = null,
                winningIndices = emptyList(),
                isDraw = false,
                showPlayAgain = false,
                showMatchDialog = false
            )
        }
    }

    fun startNewMatch() {
        _uiState.update {
            it.copy(
                board = List(9) { CellValue.EMPTY },
                currentTurn = CellValue.X,
                winner = null,
                winningIndices = emptyList(),
                isDraw = false,
                showPlayAgain = false,
                scoreX = 0,
                scoreO = 0,
                round = 1,
                isMatchOver = false,
                matchWinner = null,
                showMatchDialog = false
            )
        }
    }

    fun consumeMatchDialog() {
        _uiState.update { it.copy(showMatchDialog = false) }
    }

    private fun applyMatchRules(state: GameUiState): GameUiState {
        val nextRound = state.round + 1
        val xReached2 = state.scoreX >= 2
        val oReached2 = state.scoreO >= 2
        val roundsFinished = nextRound > state.maxRounds

        return when {
            xReached2 -> state.copy(
                isMatchOver = true,
                matchWinner = CellValue.X,
                showMatchDialog = true
            )
            oReached2 -> state.copy(
                isMatchOver = true,
                matchWinner = CellValue.O,
                showMatchDialog = true
            )
            roundsFinished -> {
                val finalWinner = when {
                    state.scoreX > state.scoreO -> CellValue.X
                    state.scoreO > state.scoreX -> CellValue.O
                    else -> null
                }
                state.copy(
                    isMatchOver = true,
                    matchWinner = finalWinner,
                    showMatchDialog = true
                )
            }
            else -> state.copy(round = nextRound)
        }
    }
}