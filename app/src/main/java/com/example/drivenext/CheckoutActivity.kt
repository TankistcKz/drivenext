package com.example.drivenext

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton
import com.example.drivenext.data.AppPreferences
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.max

class CheckoutActivity : AppCompatActivity() {

    private val preferences by lazy { AppPreferences(this) }

    private lateinit var car: Car
    private var dailyPrice = 0L
    private var rentalDays = 1
    private var startDate = Date()
    private var endDate = Date()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_checkout)

        @Suppress("DEPRECATION", "UNCHECKED_CAST")
        car = intent.getSerializableExtra(EXTRA_CAR) as? Car ?: Car()

        dailyPrice = Pricing.parseAmount(car.price)

        startDate = defaultStart()
        endDate = addDays(startDate, DEFAULT_RENTAL_DAYS)
        rentalDays = max(1, TimeUnit.MILLISECONDS.toDays(endDate.time - startDate.time).toInt())

        bindCarCard()
        bindRentalDetails(startDate, endDate)
        bindPrice()
        bindActions()
    }

    private fun bindCarCard() {
        CarImageBinder.bind(findViewById(R.id.ivCheckoutImage), car)
        setText(R.id.tvCheckoutModel, car.displayTitle)
        setText(R.id.tvCheckoutBrand, car.brand)
        setText(R.id.tvCheckoutPrice, car.price)
    }

    private fun bindRentalDetails(start: Date, end: Date) {
        findViewById<TextView>(R.id.tvRentalStart).text = formatDate(start)
        findViewById<TextView>(R.id.tvRentalEnd).text = formatDate(end)
        setText(R.id.tvCheckoutAddress, car.address)
    }

    private fun bindPrice() {
        findViewById<TextView>(R.id.tvRentalDaysLabel).text =
            getString(R.string.checkout_rental_row, rentalDays)
        findViewById<TextView>(R.id.tvInsuranceDaysLabel).text =
            getString(R.string.checkout_insurance_row, rentalDays)

        findViewById<TextView>(R.id.tvRentalPerDay).text = perDay(dailyPrice)
        findViewById<TextView>(R.id.tvInsurancePerDay).text = Pricing.insurancePerDayLabel
        setText(R.id.tvDeposit, Pricing.REFUNDABLE_DEPOSIT)

        findViewById<TextView>(R.id.tvTotal).text =
            money(Pricing.total(car.price, rentalDays.toLong()))
    }

    private fun bindActions() {
        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }

        val continueButton = findViewById<AppCompatButton>(R.id.btnContinue)
        continueButton.setOnClickListener {
            continueButton.isEnabled = false
            BookingRepository.createBooking(
                car = car,
                start = startDate,
                end = endDate,
                rentalDays = rentalDays,
                userId = preferences.currentUserId,
                onSuccess = {
                    startActivity(Intent(this, SuccessfulActivity::class.java))
                    finish()
                },
                onError = {
                    continueButton.isEnabled = true
                    Toast.makeText(
                        this,
                        getString(R.string.checkout_booking_error),
                        Toast.LENGTH_LONG
                    ).show()
                }
            )
        }
    }

    private fun setText(id: Int, value: String?) {
        findViewById<TextView>(id).text =
            value?.takeIf { it.isNotBlank() } ?: getString(R.string.common_empty)
    }

    private fun money(value: Long): String =
        if (value > 0) "${value}₽" else getString(R.string.common_empty)

    private fun perDay(value: Long): String =
        if (value > 0) "${value}₽/день" else getString(R.string.common_empty)

    private fun defaultStart(): Date = Calendar.getInstance().apply {
        add(Calendar.DAY_OF_YEAR, 1)
        set(Calendar.HOUR_OF_DAY, 8)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.time

    private fun addDays(date: Date, amount: Int): Date = Calendar.getInstance().apply {
        time = date
        add(Calendar.DAY_OF_YEAR, amount)
    }.time

    private fun formatDate(date: Date): String =
        SimpleDateFormat("HH:mm, d MMMM yyyy", Locale.forLanguageTag("ru")).format(date)

    companion object {
        private const val EXTRA_CAR = "car"
        private const val DEFAULT_RENTAL_DAYS = 3

        fun createIntent(context: Context, car: Car): Intent =
            Intent(context, CheckoutActivity::class.java).putExtra(EXTRA_CAR, car)
    }
}
