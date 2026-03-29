package com.example.tictactoe
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.graphics.Typeface
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.example.tictactoe.databinding.ActivityGameBinding
import kotlinx.coroutines.launch

class GameActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_PLAYER_1 = "extra_player_1"
        const val EXTRA_PLAYER_2 = "extra_player_2"
    }

    private lateinit var binding: ActivityGameBinding
    private val viewModel: GameViewModel by viewModels()

    private val boardButtons: List<Button> by lazy {
        listOf(
            binding.cell0, binding.cell1, binding.cell2,
            binding.cell3, binding.cell4, binding.cell5,
            binding.cell6, binding.cell7, binding.cell8
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityGameBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val p1 = intent.getStringExtra(EXTRA_PLAYER_1).orEmpty()
        val p2 = intent.getStringExtra(EXTRA_PLAYER_2).orEmpty()
        viewModel.setPlayerNames(p1, p2)

        setupBoardClicks()
        setupControls()
        observeState()
    }

    private fun setupBoardClicks() {
        boardButtons.forEachIndexed { index, button ->
            button.setOnClickListener { viewModel.onCellClicked(index) }
        }
    }

    private fun setupControls() {
        binding.btnPlayAgain.setOnClickListener { viewModel.onPlayAgain() }
        binding.btnBackToSetup.setOnClickListener { finish() }
    }

    private fun observeState() {
        lifecycleScope.launch {
            viewModel.uiState.collect { state ->
                renderBoard(state)
                renderTexts(state)

                binding.btnPlayAgain.visibility =
                    if (state.showPlayAgain && !state.isMatchOver) View.VISIBLE else View.GONE

                if (state.showMatchDialog) {
                    showMatchDialog(state)
                    viewModel.consumeMatchDialog()
                }
            }
        }
    }

    private fun renderTexts(state: GameUiState) {
        binding.tvScore.text =
            "${state.player1Name} (X): ${state.scoreX}   ${state.player2Name} (O): ${state.scoreO}"

        val status = when {
            state.isMatchOver -> when (state.matchWinner) {
                CellValue.X -> "Match Over • Winner: ${state.player1Name} (X)"
                CellValue.O -> "Match Over • Winner: ${state.player2Name} (O)"
                else -> "Match Over • It's a tie"
            }

            state.showPlayAgain -> when {
                state.winner == CellValue.X -> "Round ${state.round}/${state.maxRounds} • ${state.player1Name} won"
                state.winner == CellValue.O -> "Round ${state.round}/${state.maxRounds} • ${state.player2Name} won"
                state.isDraw -> "Round ${state.round}/${state.maxRounds} • Draw"
                else -> "Round ${state.round}/${state.maxRounds}"
            }

            else -> {
                val turnText = if (state.currentTurn == CellValue.X) {
                    "${state.player1Name} (X)"
                } else {
                    "${state.player2Name} (O)"
                }
                "Round ${state.round}/${state.maxRounds} • Turn: $turnText"
            }
        }

        binding.tvStatus.text = status

        binding.tvStatus.setTextColor(ContextCompat.getColor(this, R.color.mint_deep))
        binding.tvScore.setTextColor(ContextCompat.getColor(this, R.color.mint_deep))
        binding.tvGameTitle.setTextColor(ContextCompat.getColor(this, R.color.pink_primary))
    }

    private fun renderBoard(state: GameUiState) {
        val board = state.board
        val winningIndices = state.winningIndices

        board.forEachIndexed { index, cell ->
            val button = boardButtons[index]

            button.text = when (cell) {
                CellValue.X -> "X"
                CellValue.O -> "O"
                CellValue.EMPTY -> ""
            }

            val colorRes = when (cell) {
                CellValue.X -> R.color.text_primary
                CellValue.O -> R.color.mint_deep
                CellValue.EMPTY -> R.color.text_primary
            }
            button.setTextColor(ContextCompat.getColor(this, colorRes))

            button.isEnabled = true
            button.isClickable = !(state.showPlayAgain || state.isMatchOver)

            val isWinningCell = winningIndices.contains(index)
            button.alpha = if (winningIndices.isEmpty() || isWinningCell) 1f else 0.45f
        }
    }
    private fun showMatchDialog(state: GameUiState) {
        val title: String
        val message: String

        when (state.matchWinner) {
            CellValue.X -> {
                title = "🏆 ${state.player1Name} Wins!"
                message = "Final Score\n${state.player1Name}: ${state.scoreX}\n${state.player2Name}: ${state.scoreO}"
            }

            CellValue.O -> {
                title = "🏆 ${state.player2Name} Wins!"
                message = "Final Score\n${state.player1Name}: ${state.scoreX}\n${state.player2Name}: ${state.scoreO}"
            }

            else -> {
                title = "Match Draw"
                message = "Final Score\n${state.player1Name}: ${state.scoreX}\n${state.player2Name}: ${state.scoreO}"
            }
        }

        val green = ContextCompat.getColor(this, R.color.mint_deep)
        val styledTitle = SpannableString(title).apply {
            setSpan(ForegroundColorSpan(green), 0, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            setSpan(StyleSpan(Typeface.BOLD), 0, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }

        val dialog = AlertDialog.Builder(this)
            .setTitle(styledTitle) // force title color + bold
            .setMessage(message)
            .setCancelable(false)
            .setPositiveButton("New Match") { _, _ -> viewModel.startNewMatch() }
            .setNegativeButton("Back to Setup") { _, _ -> finish() }
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE)?.apply {
                setTextColor(green)
                setTypeface(typeface, Typeface.BOLD)
            }
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE)?.apply {
                setTextColor(ContextCompat.getColor(this@GameActivity, R.color.pink_primary))
                setTypeface(typeface, Typeface.BOLD)
            }

            dialog.findViewById<TextView>(android.R.id.message)?.apply {
                setTextColor(green)
                setTypeface(typeface, Typeface.BOLD)
                textSize = 24f
            }
        }

        dialog.show()
    }


}