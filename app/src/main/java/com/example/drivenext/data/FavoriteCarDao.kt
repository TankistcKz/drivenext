package com.example.drivenext.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface FavoriteCarDao {

    @Query("SELECT * FROM favorite_cars ORDER BY addedAt DESC")
    suspend fun getAll(): List<FavoriteCarEntity>

    @Query("SELECT carId FROM favorite_cars ORDER BY addedAt DESC")
    suspend fun getAllIds(): List<String>

    @Query("SELECT carJson FROM favorite_cars WHERE carId = :carId")
    suspend fun getJson(carId: String): String?

    @Query("SELECT EXISTS(SELECT 1 FROM favorite_cars WHERE carId = :carId)")
    suspend fun exists(carId: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: FavoriteCarEntity)

    @Query("DELETE FROM favorite_cars WHERE carId = :carId")
    suspend fun delete(carId: String)

    @Query("DELETE FROM favorite_cars")
    suspend fun clear()
}
