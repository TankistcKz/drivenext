package com.example.drivenext.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Локальная запись избранного.
 *
 * В отдельных колонках хранятся поля, которые видны на карточке,
 * а [carJson] содержит полный объект Car для экранов деталей и оформления.
 */
@Entity(tableName = "favorite_cars")
data class FavoriteCarEntity(
    @PrimaryKey val carId: String,
    val model: String,
    val brand: String,
    val price: String,
    val transmission: String,
    val fuel: String,
    val imageUrl: String?,
    val imageName: String?,
    val carJson: String,
    val addedAt: Long = System.currentTimeMillis()
)
