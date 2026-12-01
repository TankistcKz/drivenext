package com.example.drivenext

import com.google.firebase.firestore.DocumentSnapshot
import java.io.Serializable

/**
 * Бронирование, загружаемое из коллекции Bookings.
 * Все отображаемые тексты приходят из Firestore.
 */
data class Booking(
    val id: String = "",
    val userId: String = "",
    val carId: String = "",
    val title: String = "",
    val subtitle: String = "",
    val status: String = "",
    val sortOrder: Long = 0L,
    val startDate: String = "",
    val endDate: String = "",
    val price: String = "",

    // Карточка бронирования
    val model: String = "",
    val brand: String = "",
    val imageUrl: String? = null,
    val imageName: String? = null,

    // Детали поездки
    val address: String = "",
    val rentalStart: String = "",
    val rentalEnd: String = "",
    val driverName: String = "",
    val licenseNumber: String = "",
    val statusText: String = "",

    // Стоимость
    val rentalDays: Long = 0L,
    val insuranceDays: Long = 0L,
    val rentalPrice: String = "",
    val insurancePrice: String = "",
    val total: String = ""
) : Serializable {

    /** Итого = Аренда + фиксированная страховка. */
    val totalAmount: Long
        get() = Pricing.total(rentalPrice, rentalDays)

    fun withCalculatedTotal(): Booking = copy(total = Pricing.format(totalAmount))

    companion object {
        private const val serialVersionUID = 3L

        fun fromDocument(doc: DocumentSnapshot): Booking? {
            val title = stringValue(doc, "title", "carTitle", "carName", "model")
            val subtitle = stringValue(doc, "subtitle", "description", "details")
            if (title.isNullOrBlank() && subtitle.isNullOrBlank()) return null

            return Booking(
                id = doc.id,
                userId = stringValue(doc, "userId", "user", "ownerId", "email").orEmpty(),
                carId = stringValue(doc, "carId", "carDocId", "car").orEmpty(),
                title = title ?: stringValue(doc, "brand", "car").orEmpty(),
                subtitle = subtitle.orEmpty(),
                status = stringValue(doc, "status", "bookingStatus").orEmpty(),
                sortOrder = numberValue(doc, "sortOrder", "order", "position"),
                startDate = stringValue(doc, "startDate", "start").orEmpty(),
                endDate = stringValue(doc, "endDate", "end").orEmpty(),
                price = stringValue(doc, "price", "dailyPrice").orEmpty(),

                model = stringValue(doc, "model", "carModel").orEmpty(),
                brand = stringValue(doc, "brand", "carBrand").orEmpty(),
                imageUrl = stringValue(doc, "imageUrl", "carImageUrl"),
                imageName = stringValue(doc, "image", "imageName", "carImage"),

                address = stringValue(doc, "address", "location", "pickupAddress").orEmpty(),
                rentalStart = stringValue(doc, "rentalStart", "rentalStartText", "startText")
                    ?: stringValue(doc, "startDate", "start").orEmpty(),
                rentalEnd = stringValue(doc, "rentalEnd", "rentalEndText", "endText")
                    ?: stringValue(doc, "endDate", "end").orEmpty(),
                driverName = stringValue(doc, "driverName", "driver", "fio").orEmpty(),
                licenseNumber = stringValue(doc, "licenseNumber", "license", "driverLicense").orEmpty(),
                statusText = stringValue(doc, "statusText", "statusLabel")
                    ?: stringValue(doc, "status", "bookingStatus").orEmpty(),

                rentalDays = numberValue(doc, "rentalDays", "days"),
                insuranceDays = numberValue(doc, "insuranceDays"),
                rentalPrice = stringValue(doc, "rentalPrice", "pricePerDay")
                    ?: stringValue(doc, "price", "dailyPrice").orEmpty(),
                insurancePrice = stringValue(doc, "insurancePrice", "insurancePerDay").orEmpty(),
                total = stringValue(doc, "total", "totalPrice").orEmpty()
            )
        }

        private fun stringValue(doc: DocumentSnapshot, vararg keys: String): String? {
            for (key in keys) {
                val value = doc.getString(key)
                if (!value.isNullOrBlank()) return value
            }
            return null
        }

        private fun numberValue(doc: DocumentSnapshot, vararg keys: String): Long {
            for (key in keys) {
                val value = doc.get(key)
                if (value is Number) return value.toLong()
            }
            return 0L
        }
    }
}
