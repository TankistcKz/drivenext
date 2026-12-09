package com.example.drivenext.util

import android.content.Intent
import android.os.Build
import java.io.Serializable

/**
 * Безопасное получение Serializable-дополнительных данных из Intent.
 *
 * Использует новый overload начиная с API 33, иначе — устаревший (подавлен).
 */
inline fun <reified T : Serializable> Intent.getSerializableCompat(name: String): T? =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        getSerializableExtra(name, T::class.java)
    } else {
        @Suppress("DEPRECATION")
        getSerializableExtra(name) as? T
    }
