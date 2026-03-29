package com.example.tictactoe

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.tictactoe.databinding.ActivityPlayerSetupBinding

class PlayerSetupActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPlayerSetupBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPlayerSetupBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnStartGame.setOnClickListener {
            val p1 = binding.etPlayer1.text?.toString().orEmpty()
            val p2 = binding.etPlayer2.text?.toString().orEmpty()

            val intent = Intent(this, GameActivity::class.java).apply {
                putExtra(GameActivity.EXTRA_PLAYER_1, p1)
                putExtra(GameActivity.EXTRA_PLAYER_2, p2)
            }
            startActivity(intent)
        }
    }
}