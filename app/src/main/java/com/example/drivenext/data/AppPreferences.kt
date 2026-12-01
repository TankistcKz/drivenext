package com.example.drivenext.data

import android.content.Context
import androidx.core.content.edit

/**
 * Хранилище простых настроек приложения на основе SharedPreferences.
 */
class AppPreferences(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /** Пройден ли онбординг (экран приветствия). */
    var isOnboardingCompleted: Boolean
        get() = prefs.getBoolean(KEY_ONBOARDING_COMPLETED, false)
        set(value) = prefs.edit { putBoolean(KEY_ONBOARDING_COMPLETED, value) }

    /** URI выбранного пользователем изображения профиля. */
    var avatarUri: String?
        get() = prefs.getString(KEY_AVATAR_URI, null)
        set(value) = prefs.edit { putString(KEY_AVATAR_URI, value) }

    /** Идентификатор текущего пользователя (e-mail или Google ID). */
    var currentUserId: String?
        get() = prefs.getString(KEY_CURRENT_USER_ID, DEFAULT_USER_ID)
        set(value) = prefs.edit { putString(KEY_CURRENT_USER_ID, value) }

    /**
     * Устаревшие id избранного. Используются только для одноразового переноса в Room.
     * Новые изменения избранного пишутся в локальную базу данных.
     */
    var favoriteCarIds: Set<String>
        get() = prefs.getString(KEY_FAVORITE_CAR_IDS, "")
            .orEmpty()
            .split(FAVORITE_SEPARATOR)
            .filter { it.isNotBlank() }
            .toSet()
        set(value) = prefs.edit {
            putString(KEY_FAVORITE_CAR_IDS, value.joinToString(FAVORITE_SEPARATOR))
        }

    /** Выполнен ли перенос избранного из SharedPreferences в Room. */
    var favoritesMigratedToRoom: Boolean
        get() = prefs.getBoolean(KEY_FAVORITES_MIGRATED_TO_ROOM, false)
        set(value) = prefs.edit { putBoolean(KEY_FAVORITES_MIGRATED_TO_ROOM, value) }

    companion object {
        private const val PREFS_NAME = "drive_next_prefs"
        private const val KEY_ONBOARDING_COMPLETED = "onboarding_completed"
        private const val KEY_AVATAR_URI = "avatar_uri"
        private const val KEY_CURRENT_USER_ID = "current_user_id"
        private const val KEY_FAVORITE_CAR_IDS = "favorite_car_ids"
        private const val KEY_FAVORITES_MIGRATED_TO_ROOM = "favorites_migrated_to_room"
        private const val DEFAULT_USER_ID = "demo@drivenext.app"
        private const val FAVORITE_SEPARATOR = "|"
    }
}
