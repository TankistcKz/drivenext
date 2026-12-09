package com.example.drivenext

import java.io.Serializable

/**
 * Черновик автомобиля, передаваемый между шагами добавления.
 *
 * Хранит данные шагов 1 и 2, а также список загруженных URL фотографий.
 * Данные сохраняются в Firestore только после успешной загрузки всех фото.
 */
data class CarDraft(
    val address: String = "",
    val year: String = "",
    val brand: String = "",
    val model: String = "",
    val mileage: String = "",
    val transmission: String = "",
    val description: String = "",
    val imageUrls: List<String> = emptyList()
) : Serializable {

    companion object {
        private const val serialVersionUID = 1L
    }
}
