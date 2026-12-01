package com.example.drivenext

import android.util.Log
import com.google.firebase.firestore.FirebaseFirestore

/** Загружает профиль текущего пользователя из коллекции Users. */
object UserProfileRepository {

    private const val TAG = "UserProfileRepository"
    private const val COLLECTION_USERS = "Users"
    const val FALLBACK_USER_ID = "demo@drivenext.app"

    /**
     * Если профиля под сохранённым id нет (например, вход по e-mail без регистрации),
     * используется заполненный демо-профиль — только как источник данных для экранов.
     */
    fun loadProfile(
        userId: String?,
        onSuccess: (UserProfile) -> Unit,
        onError: (Exception) -> Unit
    ) {
        val db = FirebaseFirestore.getInstance()
        val candidates = listOfNotNull(
            userId?.takeIf { it.isNotBlank() },
            FALLBACK_USER_ID
        ).distinct()
        load(db, candidates, 0, onSuccess, onError)
    }

    private fun load(
        db: FirebaseFirestore,
        ids: List<String>,
        index: Int,
        onSuccess: (UserProfile) -> Unit,
        onError: (Exception) -> Unit
    ) {
        if (index >= ids.size) {
            onSuccess(UserProfile())
            return
        }

        val id = ids[index]
        db.collection(COLLECTION_USERS).document(id).get()
            .addOnSuccessListener { doc ->
                if (doc.exists()) {
                    onSuccess(UserProfile.fromDocument(doc))
                } else {
                    load(db, ids, index + 1, onSuccess, onError)
                }
            }
            .addOnFailureListener { error ->
                Log.e(TAG, "Firestore profile load failed: userId=$id", error)
                onError(error)
            }
    }
}
