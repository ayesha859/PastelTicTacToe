package com.example.tictactoe

data class GameUiState(
    val board: List<CellValue> = List(9) { CellValue.EMPTY },
    val currentTurn: CellValue = CellValue.X,
    val winner: CellValue? = null,
    val winningIndices: List<Int> = emptyList(),
    val isDraw: Boolean = false,
    val showPlayAgain: Boolean = false,

    val player1Name: String = "Player 1",
    val player2Name: String = "Player 2",
    val scoreX: Int = 0,
    val scoreO: Int = 0,

    // Best-of-3 fields
    val round: Int = 1,
    val maxRounds: Int = 3,
    val isMatchOver: Boolean = false,
    val matchWinner: CellValue? = null, // null = draw match
    val showMatchDialog: Boolean = false
)