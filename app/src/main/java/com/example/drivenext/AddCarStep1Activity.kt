package com.example.drivenext

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.EditText
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton
import androidx.core.widget.doAfterTextChanged
import com.example.drivenext.util.getSerializableCompat

/**
 * Добавление автомобиля, шаг 1 — адрес автомобиля.
 */
class AddCarStep1Activity : AppCompatActivity() {

    private var draft: CarDraft = CarDraft()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_car_step1)

        draft = intent.getSerializableCompat<CarDraft>(EXTRA_DRAFT) ?: CarDraft()

        val editAddress = findViewById<EditText>(R.id.editAddress)
        val btnNext = findViewById<AppCompatButton>(R.id.btnNext)

        editAddress.setText(draft.address)

        btnNext.isEnabled = false
        editAddress.doAfterTextChanged { text ->
            btnNext.isEnabled = !text.isNullOrBlank()
            draft = draft.copy(address = text?.toString().orEmpty())
        }

        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }

        btnNext.setOnClickListener {
            startActivity(AddCarStep2Activity.createIntent(this, draft))
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putSerializable(EXTRA_DRAFT, draft)
    }

    companion object {
        private const val EXTRA_DRAFT = "extra_draft"

        fun createIntent(context: Context, draft: CarDraft): Intent =
            Intent(context, AddCarStep2Activity::class.java).apply {
                putExtra(EXTRA_DRAFT, draft)
            }
    }
}
