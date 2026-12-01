package com.example.drivenext

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton
import androidx.lifecycle.lifecycleScope
import androidx.viewpager2.widget.ViewPager2
import com.example.drivenext.data.FavoritesRepository
import kotlinx.coroutines.launch

class CarDetailsActivity : AppCompatActivity() {

    private val favoritesRepository by lazy { FavoritesRepository.getInstance(this) }
    private lateinit var car: Car

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_car_details)

        @Suppress("DEPRECATION", "UNCHECKED_CAST")
        car = intent.getSerializableExtra(EXTRA_CAR) as? Car ?: Car()

        bindHeader()
        bindGallery()
        bindContent()
        bindBottomBar()
        bindTabs()
    }

    private fun bindHeader() {
        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }
        setText(R.id.tvCarTitle, car.displayTitle)

        val favorite = findViewById<View>(R.id.btnFavorite)
        fun renderFavorite(isFavorite: Boolean) {
            (favorite as? ImageView)?.setImageResource(
                if (isFavorite) R.drawable.ic_heart_filled else R.drawable.ic_heart_outline
            )
            favorite.contentDescription = getString(
                if (isFavorite) R.string.car_details_remove_from_wishlist
                else R.string.car_details_add_to_wishlist
            )
        }

        lifecycleScope.launch {
            favoritesRepository.migrateFromPreferences { }
            renderFavorite(favoritesRepository.isFavorite(car.id))
        }
        favorite.setOnClickListener {
            lifecycleScope.launch {
                renderFavorite(favoritesRepository.toggle(car))
            }
        }
    }

    private fun bindGallery() {
        val images = car.images.filter { it.isNotBlank() }.ifEmpty {
            listOfNotNull(car.imageUrl, car.imageName).ifEmpty { listOf("car") }
        }
        val description = car.displayTitle
        val viewPager = findViewById<ViewPager2>(R.id.vpCarImages)
        val dots = findViewById<LinearLayout>(R.id.dotsContainer)
        val counter = findViewById<TextView>(R.id.tvImageCounter)

        viewPager.adapter = CarImagesAdapter(images, description) { position ->
            startActivity(CarGalleryActivity.createIntent(this, images, position, description))
        }

        dots.removeAllViews()
        images.forEachIndexed { index, _ ->
            val dot = View(this).apply {
                layoutParams = LinearLayout.LayoutParams(dp(8), dp(8)).apply {
                    if (index > 0) marginStart = dp(4)
                }
                setBackgroundResource(R.drawable.dot_indicator)
                isSelected = index == 0
            }
            dots.addView(dot)
        }

        fun render(position: Int) {
            counter.text = getString(R.string.car_gallery_counter, position + 1, images.size)
            for (index in 0 until dots.childCount) {
                val dot = dots.getChildAt(index)
                dot.isSelected = index == position
                dot.layoutParams = (dot.layoutParams as LinearLayout.LayoutParams).apply {
                    width = if (index == position) dp(16) else dp(8)
                }
            }
        }
        render(0)
        viewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) = render(position)
        })
    }

    private fun bindContent() {
        setText(R.id.tvTitle, car.displayTitle)
        setText(R.id.tvDescription, car.description)
    }

    private fun bindBottomBar() {
        findViewById<TextView>(R.id.tvBottomPrice).text =
            car.price.ifBlank { getString(R.string.common_empty) }
        findViewById<AppCompatButton>(R.id.btnConfirm).setOnClickListener {
            startActivity(CheckoutActivity.createIntent(this, car))
        }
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
        findViewById<View>(R.id.tabSettings).setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
            finish()
        }
    }

    private fun setText(id: Int, value: String?) {
        findViewById<TextView>(id).text =
            value?.takeIf { it.isNotBlank() } ?: getString(R.string.common_empty)
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    companion object {
        const val EXTRA_CAR = "car"

        fun createIntent(context: Context, car: Car): Intent =
            Intent(context, CarDetailsActivity::class.java).putExtra(EXTRA_CAR, car)
    }
}
