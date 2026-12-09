package com.example.drivenext

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.EditText
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton
import androidx.core.widget.doAfterTextChanged

/**
 * Добавление автомобиля, шаг 1 — адрес автомобиля.
 */
class AddCarStep1Activity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_car_step1)

        val editAddress = findViewById<EditText>(R.id.editAddress)
        val btnNext = findViewById<AppCompatButton>(R.id.btnNext)

        btnNext.isEnabled = false
        editAddress.doAfterTextChanged { text ->
            btnNext.isEnabled = !text.isNullOrBlank()
        }

        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }

        btnNext.setOnClickListener {
            startActivity(AddCarStep2Activity.createIntent(this))
        }
    }

    companion object {
        fun createIntent(context: Context): Intent =
            Intent(context, AddCarStep1Activity::class.java)
    }
}
