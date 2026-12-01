package com.example.drivenext

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.recyclerview.widget.RecyclerView

/** Страницы галереи изображений автомобиля. */
class CarImagesAdapter(
    private val images: List<String>,
    private val description: String,
    private val onImageClick: (Int) -> Unit
) : RecyclerView.Adapter<CarImagesAdapter.ViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder =
        ViewHolder(LayoutInflater.from(parent.context).inflate(R.layout.item_car_image, parent, false))

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        CarImageBinder.bindReference(
            holder.image,
            CarImageBinder.resolve(images[position]),
            description
        )
        holder.image.setOnClickListener { onImageClick(position) }
    }

    override fun getItemCount(): Int = images.size

    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val image: ImageView = itemView.findViewById(R.id.ivGalleryImage)
    }
}
