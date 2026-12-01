package com.example.drivenext

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.ImageButton
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.viewpager2.widget.ViewPager2

/** Полноэкранный просмотр фотографий автомобиля со свайпом. */
class CarGalleryActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_car_gallery)

        val images = intent.getStringArrayListExtra(EXTRA_IMAGES).orEmpty()
        val startPosition = intent.getIntExtra(EXTRA_POSITION, 0)
        val title = intent.getStringExtra(EXTRA_TITLE).orEmpty()

        val counter = findViewById<TextView>(R.id.tvGalleryCounter)
        val viewPager = findViewById<ViewPager2>(R.id.vpGallery)
        viewPager.adapter = CarImagesAdapter(images, title) { }
        viewPager.setCurrentItem(startPosition.coerceIn(0, images.lastIndex.coerceAtLeast(0)), false)

        fun renderCounter(position: Int) {
            counter.text = getString(R.string.car_gallery_counter, position + 1, images.size)
        }
        renderCounter(viewPager.currentItem)
        viewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) = renderCounter(position)
        })

        findViewById<ImageButton>(R.id.btnCloseGallery).setOnClickListener { finish() }
    }

    companion object {
        const val EXTRA_IMAGES = "car_images"
        const val EXTRA_POSITION = "car_image_position"
        const val EXTRA_TITLE = "car_image_title"

        fun createIntent(
            context: Context,
            images: List<String>,
            position: Int = 0,
            title: String = ""
        ): Intent = Intent(context, CarGalleryActivity::class.java)
            .putStringArrayListExtra(EXTRA_IMAGES, ArrayList(images))
            .putExtra(EXTRA_POSITION, position)
            .putExtra(EXTRA_TITLE, title)
    }
}
