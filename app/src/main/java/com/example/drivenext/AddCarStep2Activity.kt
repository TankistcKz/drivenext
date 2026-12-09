package com.example.drivenext

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton

/**
 * Добавление автомобиля, шаг 2 — информация об автомобиле.
 */
class AddCarStep2Activity : AppCompatActivity() {

    private lateinit var editYear: EditText
    private lateinit var editBrand: EditText
    private lateinit var editModel: EditText
    private lateinit var editMileage: EditText
    private lateinit var editDescription: EditText
    private lateinit var spinnerTransmission: Spinner
    private lateinit var btnSubmit: AppCompatButton

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_car_step2)

        editYear = findViewById(R.id.editYear)
        editBrand = findViewById(R.id.editBrand)
        editModel = findViewById(R.id.editModel)
        editMileage = findViewById(R.id.editMileage)
        editDescription = findViewById(R.id.editDescription)
        spinnerTransmission = findViewById(R.id.spinnerTransmission)
        btnSubmit = findViewById(R.id.btnSubmit)

        setupTransmissionSpinner()
        setupValidation()

        btnSubmit.isEnabled = false

        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }
        findViewById<View>(R.id.btnClose).setOnClickListener { closeFlow() }

        btnSubmit.setOnClickListener {
            startActivity(AddCarPhotosActivity.createIntent(this))
        }
    }

    override fun onResume() {
        super.onResume()
        validate()
    }

    private fun setupTransmissionSpinner() {
        val options = resources.getStringArray(R.array.add_car_transmission_options)
        val adapter = ArrayAdapter(this, R.layout.item_spinner_selected, options)
        adapter.setDropDownViewResource(R.layout.item_spinner_dropdown)
        spinnerTransmission.adapter = adapter

        spinnerTransmission.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(
                    parent: AdapterView<*>?,
                    view: View?,
                    position: Int,
                    id: Long
                ) {
                    val color = if (position == 0) "#667085" else "#101828"
                    (view as? TextView)?.setTextColor(Color.parseColor(color))
                    validate()
                }

                override fun onNothingSelected(parent: AdapterView<*>?) = validate()
            }
    }

    private fun setupValidation() {
        val watcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                validate()
            }

            override fun afterTextChanged(s: Editable?) {}
        }

        editYear.addTextChangedListener(watcher)
        editBrand.addTextChangedListener(watcher)
        editModel.addTextChangedListener(watcher)
        editMileage.addTextChangedListener(watcher)
        editDescription.addTextChangedListener(watcher)
    }

    private fun validate() {
        if (!::btnSubmit.isInitialized) return
        btnSubmit.isEnabled =
            editYear.text.isNotBlank() &&
                editBrand.text.isNotBlank() &&
                editModel.text.isNotBlank() &&
                editMileage.text.isNotBlank() &&
                editDescription.text.isNotBlank() &&
                spinnerTransmission.selectedItemPosition > 0
    }

    /** Закрывает процесс добавления автомобиля и возвращает на экран арендодателя. */
    private fun closeFlow() {
        val intent = Intent(this, BecomeHostActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        startActivity(intent)
        finish()
    }

    companion object {
        fun createIntent(context: Context): Intent =
            Intent(context, AddCarStep2Activity::class.java)
    }
}
