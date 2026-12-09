package com.example.drivenext

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton

/**
 * Финальный экран добавления автомобиля.
 *
 * Подтверждает, что автомобиль успешно добавлен и одобрен.
 */
class CarAddedSuccessActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_car_added_success)

        findViewById<AppCompatButton>(R.id.btnHome).setOnClickListener {
            val intent = Intent(this, HomepageActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
            }
            startActivity(intent)
            finish()
        }
    }

    companion object {
        fun createIntent(context: Context): Intent =
            Intent(context, CarAddedSuccessActivity::class.java)
    }
}
