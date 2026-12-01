package com.example.drivenext.data

import android.content.Context
import com.example.drivenext.Car
import com.example.drivenext.CarRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** Локальное хранилище избранного на основе Room. */
class FavoritesRepository private constructor(context: Context) {

    private val appContext = context.applicationContext
    private val preferences = AppPreferences(appContext)
    private val dao = AppDatabase.getInstance(appContext).favoriteCarDao()
    private val migrationMutex = Mutex()

    suspend fun isFavorite(carId: String): Boolean = withContext(Dispatchers.IO) {
        dao.exists(carId)
    }

    /** Возвращает true, если машина после переключения осталась в избранном. */
    suspend fun toggle(car: Car): Boolean = withContext(Dispatchers.IO) {
        val id = car.id.takeIf { it.isNotBlank() } ?: return@withContext false
        if (dao.exists(id)) {
            dao.delete(id)
            false
        } else {
            dao.upsert(car.toEntity())
            true
        }
    }

    suspend fun add(car: Car) = withContext(Dispatchers.IO) {
        if (car.id.isNotBlank()) dao.upsert(car.toEntity())
    }

    suspend fun remove(carId: String) = withContext(Dispatchers.IO) {
        dao.delete(carId)
    }

    suspend fun getAllCars(): List<Car> = withContext(Dispatchers.IO) {
        dao.getAll().mapNotNull { it.toCar() }
    }

    suspend fun getAllIds(): List<String> = withContext(Dispatchers.IO) {
        dao.getAllIds()
    }

    /**
     * Один раз переносит старые id из SharedPreferences в Room.
     * Для каждого id загружается полная машина из Firestore.
     */
    suspend fun migrateFromPreferences(onError: (Exception) -> Unit) =
        withContext(Dispatchers.IO) {
            migrationMutex.withLock {
                if (preferences.favoritesMigratedToRoom) return@withLock

                val legacyIds = preferences.favoriteCarIds
                if (legacyIds.isNotEmpty()) {
                    val cars = try {
                        loadRemoteCars()
                    } catch (error: Exception) {
                        onError(error)
                        return@withLock
                    }

                    legacyIds.forEach { id ->
                        cars.firstOrNull { it.id == id }?.let { dao.upsert(it.toEntity()) }
                    }
                    preferences.favoriteCarIds = emptySet()
                }

                preferences.favoritesMigratedToRoom = true
            }
        }

    /**
     * Обновляет сохранённые карточки свежими данными из Firestore.
     * Возвращает false, если сеть недоступна — в этом случае остаётся локальный кэш.
     */
    suspend fun refreshFromFirestore(): Boolean = withContext(Dispatchers.IO) {
        try {
            val ids = dao.getAllIds().toSet()
            if (ids.isEmpty()) return@withContext true
            loadRemoteCars()
                .filter { it.id in ids }
                .forEach { dao.upsert(it.toEntity()) }
            true
        } catch (_: Exception) {
            false
        }
    }

    private suspend fun loadRemoteCars(): List<Car> = suspendCancellableCoroutine { cont ->
        CarRepository.loadCars(
            onSuccess = { cars -> if (cont.isActive) cont.resume(cars) },
            onError = { error -> if (cont.isActive) cont.resumeWithException(error) }
        )
    }

    private fun Car.toEntity() = FavoriteCarEntity(
        carId = id,
        model = model,
        brand = brand,
        price = price,
        transmission = transmission,
        fuel = fuel,
        imageUrl = imageUrl,
        imageName = imageName,
        carJson = CarJsonCodec.toJson(this)
    )

    private fun FavoriteCarEntity.toCar(): Car? =
        CarJsonCodec.fromJson(carJson)?.copy(id = carId)

    companion object {
        @Volatile
        private var INSTANCE: FavoritesRepository? = null

        fun getInstance(context: Context): FavoritesRepository =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: FavoritesRepository(context).also { INSTANCE = it }
            }
    }
}
