package com.example.drivenext

import com.google.firebase.firestore.DocumentSnapshot

/** Профиль пользователя из коллекции Users. */
data class UserProfile(
    val fullName: String = "",
    val licenseNumber: String = "",
    val rentalStatus: String = "",
    val avatarUrl: String? = null,
    val gender: String = ""
) {

    companion object {
        fun fromDocument(doc: DocumentSnapshot): UserProfile = UserProfile(
            fullName = text(doc, "fullName", "fio", "name", "displayName"),
            licenseNumber = text(doc, "licenseNumber", "license", "driverLicense", "vu"),
            rentalStatus = text(doc, "rentalStatus", "status", "bookingStatus"),
            avatarUrl = text(
                doc, "avatarUrl", "avatar", "photoUrl", "imageUrl", "image"
            ).takeIf { it.isNotBlank() },
            gender = text(doc, "gender", "sex", "пол")
        )

        private fun text(doc: DocumentSnapshot, vararg keys: String): String {
            keys.forEach { key ->
                val value = doc.getString(key)
                if (!value.isNullOrBlank()) return value.trim()
            }
            return ""
        }
    }
}
