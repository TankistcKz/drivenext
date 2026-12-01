package com.example.drivenext.data

import com.example.drivenext.Car
import com.google.gson.Gson
import com.google.gson.GsonBuilder

/** Сериализует полный объект Car для хранения в одной колонке Room. */
object CarJsonCodec {

    private val gson: Gson = GsonBuilder().serializeNulls().create()

    fun toJson(car: Car): String = gson.toJson(car)

    fun fromJson(json: String?): Car? {
        if (json.isNullOrBlank()) return null
        return try {
            gson.fromJson(json, Car::class.java)
        } catch (_: Exception) {
            null
        }
    }
}
