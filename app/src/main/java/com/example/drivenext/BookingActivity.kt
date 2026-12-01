package com.example.drivenext

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton

class BookingActivity : AppCompatActivity() {

    private lateinit var booking: Booking

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_booking)

        @Suppress("DEPRECATION")
        booking = intent.getSerializableExtra(EXTRA_BOOKING) as? Booking ?: Booking()

        bindCarCard()
        bindDetails()
        bindPrice()
        bindActions()
    }

    private fun bindCarCard() {
        setText(R.id.tvBookingModel, booking.model.ifBlank { booking.title })
        setText(R.id.tvBookingBrand, booking.brand)
        setText(R.id.tvBookingPrice, booking.price)

        val car = Car(
            brand = booking.brand,
            model = booking.model.ifBlank { booking.title },
            imageUrl = booking.imageUrl,
            imageName = booking.imageName
        )
        CarImageBinder.bind(findViewById<ImageView>(R.id.ivBookingImage), car)
    }

    private fun bindDetails() {
        setText(R.id.tvBookingAddress, booking.address)
        setText(R.id.tvBookingStart, booking.rentalStart)
        setText(R.id.tvBookingEnd, booking.rentalEnd)
        setText(R.id.tvBookingDriver, booking.driverName)
        setText(R.id.tvBookingLicense, booking.licenseNumber)
        setText(R.id.tvBookingStatus, booking.statusText.ifBlank { booking.status })
    }

    private fun bindPrice() {
        findViewById<TextView>(R.id.tvRentalDaysLabel).text =
            getString(R.string.booking_rental_row, booking.rentalDays)
        findViewById<TextView>(R.id.tvInsuranceDaysLabel).text =
            getString(R.string.booking_insurance_row, booking.insuranceDays)
        setText(R.id.tvRentalPrice, booking.rentalPrice)
        setText(
            R.id.tvInsurancePrice,
            booking.insurancePrice.takeIf { it.isNotBlank() } ?: Pricing.insurancePerDayLabel
        )
        setText(
            R.id.tvBookingTotal,
            booking.total.takeIf { it.isNotBlank() } ?: Pricing.format(booking.totalAmount)
        )
    }

    private fun bindActions() {
        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }

        val cancelButton = findViewById<AppCompatButton>(R.id.btnCancelBooking)
        cancelButton.setOnClickListener {
            cancelButton.isEnabled = false
            BookingRepository.cancelBooking(
                booking = booking,
                onSuccess = { finish() },
                onError = {
                    cancelButton.isEnabled = true
                    Toast.makeText(
                        this,
                        getString(R.string.booking_cancel_error),
                        Toast.LENGTH_LONG
                    ).show()
                }
            )
        }

        findViewById<View>(R.id.tabHome).setOnClickListener {
            startActivity(Intent(this, HomepageActivity::class.java))
            finish()
        }
        findViewById<View>(R.id.tabBookmark).setOnClickListener {
            startActivity(Intent(this, FavouritesActivity::class.java))
            finish()
        }
        // tabSettings — текущий раздел
    }

    private fun setText(id: Int, value: String?) {
        findViewById<TextView>(id).text =
            value?.takeIf { it.isNotBlank() } ?: getString(R.string.common_empty)
    }

    companion object {
        const val EXTRA_BOOKING = "booking"

        fun createIntent(context: Context, booking: Booking): Intent =
            Intent(context, BookingActivity::class.java).putExtra(EXTRA_BOOKING, booking)
    }
}
