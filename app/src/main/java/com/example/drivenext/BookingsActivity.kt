package com.example.drivenext

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.drivenext.data.AppPreferences

class BookingsActivity : AppCompatActivity() {

    private val preferences by lazy { AppPreferences(this) }

    private lateinit var recyclerView: RecyclerView
    private lateinit var progress: ProgressBar
    private lateinit var emptyState: View
    private lateinit var emptyText: TextView
    private lateinit var retryButton: AppCompatButton

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_bookings)

        recyclerView = findViewById(R.id.rvBookings)
        progress = findViewById(R.id.pbLoading)
        emptyState = findViewById(R.id.llEmpty)
        emptyText = findViewById(R.id.tvEmpty)
        retryButton = findViewById(R.id.btnRetry)

        recyclerView.layoutManager = LinearLayoutManager(this)

        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }
        retryButton.setOnClickListener { loadBookings() }
        findViewById<View>(R.id.btnBecomeHost).setOnClickListener {
            startActivity(BecomeHostActivity.createIntent(this))
        }

        bindTabs()
    }

    override fun onResume() {
        super.onResume()
        loadBookings()
    }

    private fun loadBookings() {
        showLoading(true)
        BookingRepository.loadBookings(
            userId = preferences.currentUserId,
            onSuccess = { bookings ->
                showLoading(false)
                if (bookings.isEmpty()) {
                    showEmpty(getString(R.string.bookings_empty), showRetry = false)
                } else {
                    emptyState.visibility = View.GONE
                    recyclerView.visibility = View.VISIBLE
                    recyclerView.adapter = BookingAdapter(bookings) { booking ->
                        startActivity(BookingActivity.createIntent(this, booking))
                    }
                }
            },
            onError = {
                showLoading(false)
                showEmpty(getString(R.string.bookings_error), showRetry = true)
            }
        )
    }

    private fun showLoading(loading: Boolean) {
        progress.visibility = if (loading) View.VISIBLE else View.GONE
        if (loading) {
            emptyState.visibility = View.GONE
            recyclerView.visibility = View.GONE
        }
    }

    private fun showEmpty(message: String, showRetry: Boolean) {
        recyclerView.visibility = View.GONE
        emptyState.visibility = View.VISIBLE
        emptyText.text = message
        retryButton.visibility = if (showRetry) View.VISIBLE else View.GONE
    }

    private fun bindTabs() {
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

    private class BookingAdapter(
        private val bookings: List<Booking>,
        private val onBookingClick: (Booking) -> Unit
    ) : RecyclerView.Adapter<BookingAdapter.ViewHolder>() {

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder =
            ViewHolder(LayoutInflater.from(parent.context).inflate(R.layout.item_booking, parent, false))

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val booking = bookings[position]
            holder.title.text = booking.title.ifBlank { "—" }
            holder.subtitle.text = booking.subtitle.ifBlank { "—" }
            holder.itemView.setOnClickListener { onBookingClick(booking) }
        }

        override fun getItemCount(): Int = bookings.size

        private class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
            val title: TextView = itemView.findViewById(R.id.tvBookingTitle)
            val subtitle: TextView = itemView.findViewById(R.id.tvBookingSubtitle)
        }
    }
}
