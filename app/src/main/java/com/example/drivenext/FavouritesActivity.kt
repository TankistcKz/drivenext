package com.example.drivenext

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.drivenext.data.FavoritesRepository
import kotlinx.coroutines.launch

class FavouritesActivity : AppCompatActivity() {

    private val favoritesRepository by lazy { FavoritesRepository.getInstance(this) }

    private lateinit var recyclerView: RecyclerView
    private lateinit var progress: ProgressBar
    private lateinit var emptyState: View
    private lateinit var emptyText: TextView
    private lateinit var retryButton: AppCompatButton

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_favourites)

        recyclerView = findViewById(R.id.rvFavourites)
        progress = findViewById(R.id.pbLoading)
        emptyState = findViewById(R.id.llEmpty)
        emptyText = findViewById(R.id.tvEmpty)
        retryButton = findViewById(R.id.btnRetry)

        recyclerView.layoutManager = LinearLayoutManager(this)
        retryButton.setOnClickListener {
            lifecycleScope.launch { loadFavourites(forceRemote = true) }
        }

        findViewById<View>(R.id.tabHome).setOnClickListener {
            startActivity(Intent(this, HomepageActivity::class.java))
            finish()
        }
        // tabBookmark — текущий раздел
        findViewById<View>(R.id.tabSettings).setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
            finish()
        }
    }

    override fun onResume() {
        super.onResume()
        lifecycleScope.launch {
            favoritesRepository.migrateFromPreferences { }
            loadFavourites(forceRemote = false)
        }
    }

    private suspend fun loadFavourites(forceRemote: Boolean) {
        val cached = favoritesRepository.getAllCars()
        if (cached.isNotEmpty() && !forceRemote) {
            showCars(cached)
        } else {
            showLoading(true)
        }

        val refreshed = favoritesRepository.refreshFromFirestore()
        val cars = favoritesRepository.getAllCars()
        showLoading(false)

        if (cars.isEmpty()) {
            val showError = !refreshed && forceRemote
            showEmpty(
                getString(if (showError) R.string.favourites_error else R.string.favourites_empty),
                showRetry = showError
            )
        } else {
            showCars(cars)
        }
    }

    private fun showCars(cars: List<Car>) {
        emptyState.visibility = View.GONE
        recyclerView.visibility = View.VISIBLE
        recyclerView.adapter = CarAdapter(
            cars,
            onBook = { startActivity(CheckoutActivity.createIntent(this, it)) },
            onDetails = { startActivity(CarDetailsActivity.createIntent(this, it)) }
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

    private class CarAdapter(
        private val cars: List<Car>,
        private val onBook: (Car) -> Unit,
        private val onDetails: (Car) -> Unit
    ) : RecyclerView.Adapter<CarAdapter.VH>() {

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
            VH(LayoutInflater.from(parent.context).inflate(R.layout.item_car_card, parent, false))

        override fun onBindViewHolder(holder: VH, position: Int) {
            val car = cars[position]
            holder.model.text = car.model
            holder.brand.text = car.brand
            holder.price.text = car.price
            holder.transmission.text = car.transmission
            holder.fuel.text = car.fuel
            CarImageBinder.bind(holder.image, car)
            holder.btnBook.setOnClickListener { onBook(car) }
            holder.btnDetails.setOnClickListener { onDetails(car) }
        }

        override fun getItemCount(): Int = cars.size

        private class VH(itemView: View) : RecyclerView.ViewHolder(itemView) {
            val model: TextView = itemView.findViewById(R.id.carModel)
            val brand: TextView = itemView.findViewById(R.id.carBrand)
            val price: TextView = itemView.findViewById(R.id.carPrice)
            val transmission: TextView = itemView.findViewById(R.id.carTransmission)
            val fuel: TextView = itemView.findViewById(R.id.carFuel)
            val image: ImageView = itemView.findViewById(R.id.carImage)
            val btnBook: AppCompatButton = itemView.findViewById(R.id.btnBook)
            val btnDetails: AppCompatButton = itemView.findViewById(R.id.btnDetails)
        }
    }
}
