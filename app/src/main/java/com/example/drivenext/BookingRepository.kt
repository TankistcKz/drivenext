package com.example.drivenext

import android.util.Log
import com.google.android.gms.tasks.Task
import com.google.android.gms.tasks.Tasks
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object BookingRepository {

    private const val TAG = "BookingRepository"
    private const val COLLECTION_BOOKINGS = "Bookings"
    private const val COLLECTION_USERS = "Users"
    private const val COLLECTION_CARS = "Cars"
    private const val CANCELLED_STATUS = "Аренда отменена"

    /**
     * В демо-режиме авторизация не привязана к Firebase Auth. Этот id используется
     * только как источник данных профиля, но не как источник бронирований.
     */
    const val FALLBACK_USER_ID = UserProfileRepository.FALLBACK_USER_ID

    /** В списке показываются только бронирования, созданные текущим пользователем. */
    fun loadBookings(
        userId: String?,
        onSuccess: (List<Booking>) -> Unit,
        onError: (Exception) -> Unit
    ) {
        val id = userId?.takeIf { it.isNotBlank() } ?: FALLBACK_USER_ID
        FirebaseFirestore.getInstance()
            .collection(COLLECTION_BOOKINGS)
            .whereEqualTo("userId", id)
            .get()
            .addOnSuccessListener { snapshot ->
                val bookings = snapshot.documents.mapNotNull { Booking.fromDocument(it) }.sorted()
                if (bookings.isEmpty()) {
                    onSuccess(emptyList())
                } else {
                    enrich(FirebaseFirestore.getInstance(), bookings, onSuccess, onError)
                }
            }
            .addOnFailureListener { error ->
                Log.e(TAG, "Firestore bookings load failed: userId=$id", error)
                onError(error)
            }
    }

    /** Создаёт бронирование после оформления заказа в Checkout. */
    fun createBooking(
        car: Car,
        start: Date,
        end: Date,
        rentalDays: Int,
        userId: String?,
        onSuccess: (String) -> Unit,
        onError: (Exception) -> Unit
    ) {
        val id = userId?.takeIf { it.isNotBlank() } ?: FALLBACK_USER_ID
        UserProfileRepository.loadProfile(
            userId = id,
            onSuccess = { profile ->
                val days = rentalDays.coerceAtLeast(1).toLong()
                val startIso = isoDate(start)
                val endIso = isoDate(end)
                val startText = Pricing.formatRentalDate(startIso, null)
                val endText = Pricing.formatRentalDate(endIso, null)
                val primaryImage = car.images.firstOrNull { it.isNotBlank() }
                    ?: car.imageUrl
                    ?: car.imageName.orEmpty()
                val isRemoteImage = primaryImage.startsWith("http", ignoreCase = true)
                val subtitle = listOf(car.brand, startText)
                    .filter { it.isNotBlank() }
                    .joinToString(" • ")

                val fields = hashMapOf<String, Any>(
                    "userId" to id,
                    "carId" to car.id,
                    "title" to car.displayTitle,
                    "subtitle" to subtitle,
                    "status" to profile.rentalStatus.ifBlank { "Ожидает подтверждения" },
                    "sortOrder" to -System.currentTimeMillis(),
                    "startDate" to startIso,
                    "endDate" to endIso,
                    "price" to car.price,
                    "model" to car.model,
                    "brand" to car.brand,
                    "imageUrl" to if (isRemoteImage) primaryImage else "",
                    "imageName" to if (!isRemoteImage) primaryImage else "",
                    "address" to car.address,
                    "rentalStart" to startText,
                    "rentalEnd" to endText,
                    "driverName" to profile.fullName,
                    "licenseNumber" to profile.licenseNumber,
                    "statusText" to profile.rentalStatus.ifBlank { "Ожидает подтверждения" },
                    "rentalDays" to days,
                    "insuranceDays" to days,
                    "rentalPrice" to car.price,
                    "insurancePrice" to Pricing.insurancePerDayLabel,
                    "total" to Pricing.format(Pricing.total(car.price, days))
                )

                FirebaseFirestore.getInstance()
                    .collection(COLLECTION_BOOKINGS)
                    .add(fields)
                    .addOnSuccessListener { onSuccess(it.id) }
                    .addOnFailureListener { error ->
                        Log.e(TAG, "Firestore booking create failed", error)
                        onError(error)
                    }
            },
            onError = { error ->
                Log.e(TAG, "Firestore profile for booking failed", error)
                onError(error)
            }
        )
    }

    /** Отменяет бронирование: статус сохраняется в документе Bookings. */
    fun cancelBooking(
        booking: Booking,
        onSuccess: () -> Unit,
        onError: (Exception) -> Unit
    ) {
        if (booking.id.isBlank()) {
            onError(IllegalArgumentException("Booking id is empty"))
            return
        }
        FirebaseFirestore.getInstance()
            .collection(COLLECTION_BOOKINGS)
            .document(booking.id)
            .update(
                "status", CANCELLED_STATUS,
                "statusText", CANCELLED_STATUS
            )
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { error ->
                Log.e(TAG, "Firestore booking cancel failed: id=${booking.id}", error)
                onError(error)
            }
    }

    /**
     * Подтягивает адрес из Cars и ФИО / номер ВУ / статус аренды из Users.
     * Время аренды и страховка фиксированы в [Pricing].
     */
    private fun enrich(
        db: FirebaseFirestore,
        bookings: List<Booking>,
        onSuccess: (List<Booking>) -> Unit,
        onError: (Exception) -> Unit
    ) {
        val userIds = (listOf(FALLBACK_USER_ID) + bookings.map { it.userId })
            .filter { it.isNotBlank() }
            .distinct()
        val carIds = bookings.mapNotNull { it.carId.takeIf { id -> id.isNotBlank() } }.distinct()

        val tasks = mutableListOf<Task<DocumentSnapshot>>()
        userIds.forEach { tasks += db.collection(COLLECTION_USERS).document(it).get() }
        carIds.forEach { tasks += db.collection(COLLECTION_CARS).document(it).get() }

        if (tasks.isEmpty()) {
            onSuccess(bookings.map { it.withCalculatedTotal() })
            return
        }

        Tasks.whenAllSuccess<DocumentSnapshot>(tasks)
            .addOnSuccessListener { docs ->
                val users = mutableMapOf<String, UserProfile>()
                val addresses = mutableMapOf<String, String>()
                docs.forEach { doc ->
                    when (doc.reference.parent.id) {
                        COLLECTION_USERS -> if (doc.exists()) {
                            users[doc.id] = UserProfile.fromDocument(doc)
                        }
                        COLLECTION_CARS -> doc.getString("address")
                            ?.takeIf { it.isNotBlank() }
                            ?.let { addresses[doc.id] = it }
                    }
                }

                onSuccess(bookings.map { booking ->
                    val user = users[booking.userId] ?: users[FALLBACK_USER_ID]
                    val status = booking.statusText.takeIf { it.isNotBlank() }
                        ?: user?.rentalStatus?.takeIf { it.isNotBlank() }
                        ?: booking.status
                    val listSubtitle = listOf(status, booking.subtitle)
                        .filter { it.isNotBlank() }
                        .joinToString(" • ")
                    booking.copy(
                        address = addresses[booking.carId]?.takeIf { it.isNotBlank() }
                            ?: booking.address,
                        driverName = booking.driverName.takeIf { it.isNotBlank() }
                            ?: user?.fullName.orEmpty(),
                        licenseNumber = booking.licenseNumber.takeIf { it.isNotBlank() }
                            ?: user?.licenseNumber.orEmpty(),
                        statusText = status,
                        subtitle = listSubtitle,
                        rentalStart = Pricing.formatRentalDate(booking.startDate, booking.rentalStart),
                        rentalEnd = Pricing.formatRentalDate(booking.endDate, booking.rentalEnd),
                        insurancePrice = Pricing.insurancePerDayLabel,
                        total = Pricing.format(booking.totalAmount)
                    )
                })
            }
            .addOnFailureListener { error ->
                Log.e(TAG, "Firestore booking details load failed", error)
                onError(error)
            }
    }

    private fun isoDate(date: Date): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(date)

    private fun List<Booking>.sorted(): List<Booking> =
        sortedWith(compareBy<Booking> { it.sortOrder }.thenBy { it.title })
}
