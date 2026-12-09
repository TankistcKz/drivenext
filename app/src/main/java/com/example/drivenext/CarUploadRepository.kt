package com.example.drivenext

import android.util.Log
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageReference
import java.util.UUID

/**
 * Загружает автомобили в Firebase: фотографии в Storage, данные в Firestore.
 *
 * Фото сохраняются в `cars/{userId}/{uuid}.jpg`, в `Cars` записываются только
 * минимальные поля и URL загруженных изображений.
 */
object CarUploadRepository {

    private const val TAG = "CarUploadRepository"
    private const val COLLECTION_CARS = "Cars"

    /**
     * Загружает все фотографии в Storage и записывает автомобиль в Firestore.
     *
     * @param draft данные автомобиля из шагов 1 и 2.
     * @param userId идентификатор пользователя (путь в Storage и коллекции Cars).
     * @param onSuccess вызывается с id созданного автомобиля.
     * @param onError вызывается при ошибке загрузки или записи.
     */
    fun upload(
        draft: CarDraft,
        userId: String,
        onSuccess: (String) -> Unit,
        onError: (Exception) -> Unit
    ) {
        if (draft.imageUrls.isEmpty()) {
            onError(IllegalArgumentException("Нет фотографий для загрузки"))
            return
        }

        val storage = FirebaseStorage.getInstance()
        val userDir = storage.reference.child("cars").child(userId)

        uploadPhotos(storage, userDir, draft.imageUrls, 0, { urls ->
            saveCar(draft, userId, urls, onSuccess, onError)
        }, onError)
    }

    /** Рекурсивно загружает фотографии по очереди. */
    private fun uploadPhotos(
        storage: FirebaseStorage,
        userDir: StorageReference,
        urls: List<String>,
        index: Int,
        onSuccess: (List<String>) -> Unit,
        onError: (Exception) -> Unit
    ) {
        if (index >= urls.size) {
            onSuccess(urls)
            return
        }

        val file = urls[index]
        val ref = userDir.child("${UUID.randomUUID()}.jpg")
        val uploadTask = ref.putFile(android.net.Uri.parse(file))

        uploadTask
            .addOnSuccessListener {
                // Получаем URL загруженного файла.
                ref.downloadUrl
                    .addOnSuccessListener { uri ->
                        uploadPhotos(storage, userDir, urls, index + 1, onSuccess, onError)
                    }
                    .addOnFailureListener { error ->
                        Log.e(TAG, "Download URL failed: index=$index", error)
                        onError(error)
                    }
            }
            .addOnFailureListener { error ->
                Log.e(TAG, "Upload failed: index=$index", error)
                onError(error)
            }
    }

    /** Пишет автомобиль в Firestore после успешной загрузки фото. */
    private fun saveCar(
        draft: CarDraft,
        userId: String,
        imageUrls: List<String>,
        onSuccess: (String) -> Unit,
        onError: (Exception) -> Unit
    ) {
        val title = listOf(draft.brand, draft.model, draft.year)
            .filter { it.isNotBlank() }
            .joinToString(" ")
        val keywords = buildKeywords(draft.brand, draft.model, title)

        val fields = hashMapOf<String, Any>(
            "brand" to draft.brand,
            "model" to draft.model,
            "year" to draft.year,
            "title" to title,
            "price" to "",
            "transmission" to draft.transmission,
            "fuel" to "",
            "images" to imageUrls,
            "image" to imageUrls.firstOrNull().orEmpty(),
            "imageUrl" to imageUrls.firstOrNull().orEmpty(),
            "address" to draft.address,
            "description" to draft.description,
            "searchKeywords" to keywords,
            "userId" to userId,
            "sortOrder" to -System.currentTimeMillis()
        )

        FirebaseFirestore.getInstance()
            .collection(COLLECTION_CARS)
            .add(fields)
            .addOnSuccessListener { onSuccess(it.id) }
            .addOnFailureListener { error ->
                Log.e(TAG, "Firestore car save failed", error)
                onError(error)
            }
    }

    /** Формирует ключевые слова для поиска из марки, модели и заголовка. */
    private fun buildKeywords(brand: String, model: String, title: String): List<String> {
        val keywords = mutableListOf<String>()
        listOf(brand, model, title).filter { it.isNotBlank() }.forEach { text ->
            val tokens = text.trim().split("\\s+".toRegex())
            keywords.addAll(tokens.map { it.lowercase() })
        }
        return keywords.distinct()
    }
}
