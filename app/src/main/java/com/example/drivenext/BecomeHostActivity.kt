package com.example.drivenext

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton

/**
 * Экран «Стать арендодателем».
 *
 * Точка входа — поле «Подключить свой автомобиль» на экране настроек.
 */
class BecomeHostActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_become_host)

        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }
        findViewById<View>(R.id.btnClose).setOnClickListener { finish() }

        findViewById<AppCompatButton>(R.id.btnStart).setOnClickListener {
            startActivity(AddCarStep1Activity.createIntent(this, CarDraft()))
        }
    }

    companion object {
        fun createIntent(context: Context): Intent =
            Intent(context, BecomeHostActivity::class.java)
    }
}
