package com.example.drivenext

import android.widget.ImageView
import coil.load

/**
 * Подбирает изображение для карточки машины.
 *
 * Приоритет: [Car.imageUrl] (сеть) → [Car.imageName] (локальный drawable) → заглушка `car.jpg`.
 */
object CarImageBinder {

    private const val FALLBACK_IMAGE = R.drawable.car

    /** Локальные изображения по имени из поля `image` документа Firestore. */
    private val localImages: Map<String, Int> = mapOf(
        "mercedes_s500" to R.drawable.mercedes_s500,
        "car" to R.drawable.car,
    )

    fun bind(imageView: ImageView, car: Car) {
        val description = "${car.brand} ${car.model}".trim()
        imageView.contentDescription = description
        bindReference(imageView, primary(car), description)
    }

    /** Основное изображение автомобиля: URL → локальный drawable → заглушка. */
    fun primary(car: Car): Any =
        resolve(car.imageUrl)
            ?: resolve(car.imageName)
            ?: FALLBACK_IMAGE

    /**
     * Преобразует строку из БД в источник для Coil:
     * http(s)-ссылка остаётся строкой, имя локальной картинки — drawable.
     */
    fun resolve(reference: String?): Any? {
        val value = reference?.trim()?.takeIf { it.isNotBlank() } ?: return null
        if (value.startsWith("http", ignoreCase = true)) return value
        return localImages[value]
    }

    fun bindReference(imageView: ImageView, source: Any?, description: String?) {
        imageView.contentDescription = description ?: imageView.contentDescription
        // Картинка должна целиком влезать в рамку карточки, без обрезки краёв.
        imageView.scaleType = ImageView.ScaleType.FIT_CENTER

        when (source) {
            is String -> imageView.load(source) {
                placeholder(FALLBACK_IMAGE)
                error(FALLBACK_IMAGE)
                fallback(FALLBACK_IMAGE)
                crossfade(true)
            }
            is Int -> imageView.load(source) {
                placeholder(FALLBACK_IMAGE)
                error(FALLBACK_IMAGE)
                fallback(FALLBACK_IMAGE)
            }
            else -> imageView.load(FALLBACK_IMAGE)
        }
    }
}
