package com.example.drivenext

import com.google.firebase.firestore.DocumentSnapshot
import java.io.Serializable

private fun asString(value: Any?): String = when (value) {
    null -> ""
    is String -> value.trim()
    is Number -> value.toString()
    is Boolean -> value.toString()
    else -> value.toString().trim()
}

private fun asStringList(value: Any?): List<String> = when (value) {
    is List<*> -> value.mapNotNull { asString(it).takeIf { text -> text.isNotBlank() } }
    is String -> value.split(',').map { it.trim() }.filter { it.isNotBlank() }
    else -> emptyList()
}

/**
 * Минимальная модель автомобиля: только поля, которые используются в приложении.
 */
data class Car(
    val id: String = "",
    val model: String = "",
    val brand: String = "",
    val price: String = "",
    val transmission: String = "",
    val fuel: String = "",
    val imageUrl: String? = null,
    val imageName: String? = null,
    val images: List<String> = emptyList(),
    val title: String = "",
    val year: String = "",
    val address: String = "",
    val description: String = "",
    val searchKeywords: List<String> = emptyList()
) : Serializable {

    val displayTitle: String
        get() = title.takeIf { it.isNotBlank() }
            ?: listOf(brand, model, year).filter { it.isNotBlank() }.joinToString(" ")

    fun matches(query: String): Boolean {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return false
        return model.lowercase().contains(q) ||
            brand.lowercase().contains(q) ||
            displayTitle.lowercase().contains(q)
    }

    companion object {
        private const val serialVersionUID = 3L

        fun fromDocument(doc: DocumentSnapshot): Car? {
            val model = docString(doc, "model", "name", "carModel")
            if (model.isBlank()) return null

            return Car(
                id = doc.id,
                model = model,
                brand = docString(doc, "brand", "brend", "manufacturer"),
                price = formatPrice(docValue(doc, "price", "pricePerDay", "dailyPrice")),
                transmission = docString(doc, "transmission", "gearbox"),
                fuel = docString(doc, "fuel", "fuelType"),
                imageUrl = docString(doc, "imageUrl", "photoUrl")
                    .takeIf { it.startsWith("http", ignoreCase = true) },
                imageName = docString(doc, "image", "imageName", "localImage")
                    .takeIf { it.isNotBlank() },
                images = asStringList(docValue(doc, "images", "imageUrls", "photos", "gallery", "photoUrls")),
                title = docString(doc, "title", "displayName"),
                year = docString(doc, "year", "modelYear"),
                address = docString(doc, "address", "location", "locationAddress"),
                description = docString(doc, "description", "about", "details"),
                searchKeywords = asStringList(docValue(doc, "searchKeywords"))
            )
        }

        private fun docValue(doc: DocumentSnapshot, vararg keys: String): Any? {
            keys.forEach { key ->
                val value = try {
                    doc.get(key)
                } catch (_: IllegalArgumentException) {
                    null
                }
                if (value != null) return value
            }
            return null
        }

        private fun docString(doc: DocumentSnapshot, vararg keys: String): String {
            keys.forEach { key ->
                val value = asString(docValue(doc, key))
                if (value.isNotBlank()) return value
            }
            return ""
        }

        private fun formatPrice(value: Any?): String = when (value) {
            is Number -> "${value.toLong()}₽ в день"
            is String -> value.trim()
            else -> ""
        }
    }
}
