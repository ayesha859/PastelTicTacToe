package com.example.tictactoe

import android.content.Context
import android.content.res.ColorStateList
import android.media.MediaPlayer
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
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

    private var tapPlayer: MediaPlayer? = null
    private var winPlayer: MediaPlayer? = null
    private var drawPlayer: MediaPlayer? = null

    private var lastWinner: CellValue? = null
    private var lastDraw = false
    private var matchDialogShowing = false

    private val cells by lazy {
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

        tapPlayer = createPlayerSafely("tap")
        winPlayer = createPlayerSafely("win")
        drawPlayer = createPlayerSafely("draw")

        val p1 = intent.getStringExtra(EXTRA_PLAYER_1).orEmpty()
        val p2 = intent.getStringExtra(EXTRA_PLAYER_2).orEmpty()
        viewModel.setPlayerNames(p1, p2)

        cells.forEachIndexed { index, button ->
            button.setOnClickListener {
                playTap()
                vibrate(25)
                viewModel.onCellClicked(index)
            }
        }

        binding.btnPlayAgain.setOnClickListener { viewModel.onPlayAgain() }
        binding.btnBackToSetup.setOnClickListener { finish() } // back to PlayerSetupActivity

        lifecycleScope.launch {
            viewModel.uiState.collect { state ->

                binding.tvScore.text =
                    "${state.player1Name} (X): ${state.scoreX} | ${state.player2Name} (O): ${state.scoreO}"

                val normalBg = ContextCompat.getColor(this@GameActivity, R.color.cell_normal_bg)
                val winBg = ContextCompat.getColor(this@GameActivity, R.color.cell_win_bg)
                val xColor = ContextCompat.getColor(this@GameActivity, R.color.x_color)
                val oColor = ContextCompat.getColor(this@GameActivity, R.color.o_color)
                val textColor = ContextCompat.getColor(this@GameActivity, R.color.text_primary)

                state.board.forEachIndexed { i, value ->
                    val cell = cells[i]

                    cell.text = when (value) {
                        CellValue.EMPTY -> ""
                        CellValue.X -> "X"
                        CellValue.O -> "O"
                    }

                    cell.setTextColor(
                        when (value) {
                            CellValue.X -> xColor
                            CellValue.O -> oColor
                            CellValue.EMPTY -> textColor
                        }
                    )

                    val isWinningCell = state.winningIndices.contains(i)
                    cell.backgroundTintList =
                        ColorStateList.valueOf(if (isWinningCell) winBg else normalBg)

                    cell.isEnabled = value == CellValue.EMPTY && !state.showPlayAgain

                    if (isWinningCell) {
                        cell.animate()
                            .scaleX(1.08f)
                            .scaleY(1.08f)
                            .setDuration(220)
                            .setInterpolator(AccelerateDecelerateInterpolator())
                            .withEndAction {
                                cell.animate().scaleX(1f).scaleY(1f).setDuration(220).start()
                            }
                            .start()
                    } else {
                        cell.scaleX = 1f
                        cell.scaleY = 1f
                    }
                }

                binding.tvStatus.text = when {
                    state.winner == CellValue.X ->
                        "Round ${state.round}: ${state.player1Name} wins!"
                    state.winner == CellValue.O ->
                        "Round ${state.round}: ${state.player2Name} wins!"
                    state.isDraw ->
                        "Round ${state.round}: Draw!"
                    else ->
                        "Round ${state.round}/${state.maxRounds} • Turn: ${if (state.currentTurn == CellValue.X) "X" else "O"}"
                }

                binding.btnPlayAgain.visibility = if (state.showPlayAgain) View.VISIBLE else View.GONE

                if (state.winner != null && lastWinner == null) {
                    playWin()
                    vibrate(180)
                }
                if (state.isDraw && !lastDraw) {
                    playDraw()
                    vibrate(120)
                }

                lastWinner = state.winner
                lastDraw = state.isDraw

                if (!state.showPlayAgain) {
                    lastWinner = null
                    lastDraw = false
                }

                if (state.showMatchDialog && !matchDialogShowing) {
                    matchDialogShowing = true

                    val message = when (state.matchWinner) {
                        CellValue.X -> "${state.player1Name} won the match (${state.scoreX}-${state.scoreO})"
                        CellValue.O -> "${state.player2Name} won the match (${state.scoreO}-${state.scoreX})"
                        else -> "Match Draw (${state.scoreX}-${state.scoreO})"
                    }

                    AlertDialog.Builder(this@GameActivity)
                        .setTitle("Best of 3 Finished")
                        .setMessage(message)
                        .setCancelable(false)
                        .setPositiveButton("Continue New Match") { _, _ ->
                            viewModel.startNewMatch()
                            matchDialogShowing = false
                        }
                        .setNegativeButton("Exit") { _, _ ->
                            viewModel.consumeMatchDialog()
                            matchDialogShowing = false
                            finish()
                        }
                        .setOnDismissListener {
                            matchDialogShowing = false
                        }
                        .show()

                    viewModel.consumeMatchDialog()
                }
            }
        }
    }

    private fun createPlayerSafely(rawName: String): MediaPlayer? {
        val resId = resources.getIdentifier(rawName, "raw", packageName)
        return if (resId != 0) MediaPlayer.create(this, resId) else null
    }

    private fun playTap() {
        tapPlayer?.let {
            if (!it.isPlaying) {
                it.seekTo(0)
                it.start()
            }
        }
    }

    private fun playWin() {
        winPlayer?.let {
            it.seekTo(0)
            it.start()
        }
    }

    private fun playDraw() {
        drawPlayer?.let {
            it.seekTo(0)
            it.start()
        }
    }

    private fun vibrate(ms: Long) {
        val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            manager.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }

        vibrator?.let {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                it.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                it.vibrate(ms)
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        tapPlayer?.release()
        winPlayer?.release()
        drawPlayer?.release()
    }
}