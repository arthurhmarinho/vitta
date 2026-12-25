package com.vitta.app.data.remote

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

interface TokenStorage {
    fun getAccessToken(): String?
    fun getRefreshToken(): String?
    fun getUserId(): String?
    fun getUserEmail(): String?
    fun getUserName(): String?
    fun getUserHandle(): String?
    fun getUserAvatarUrl(): String?
    fun getUserRole(): String?
    fun getWeeklyGoal(): Int?
    fun getCoach(): CoachDto?
    fun saveSession(
        accessToken: String,
        refreshToken: String,
        userId: String?,
        email: String?,
        fullName: String? = null,
        role: String? = null
    )
    fun saveUserName(fullName: String)
    fun saveUserHandle(handle: String?)
    fun saveUserAvatarUrl(avatarUrl: String?)
    fun saveUserRole(role: String)
    fun saveWeeklyGoal(goal: Int?)
    fun saveCoach(coach: CoachDto?)
    fun clear()
    fun hasSession(): Boolean = !getAccessToken().isNullOrBlank()
}

class EncryptedTokenStorage(context: Context) : TokenStorage {
    private val prefs: SharedPreferences = createPreferences(context.applicationContext)

    override fun getAccessToken(): String? = prefs.getString(KEY_ACCESS_TOKEN, null)
    override fun getRefreshToken(): String? = prefs.getString(KEY_REFRESH_TOKEN, null)
    override fun getUserId(): String? = prefs.getString(KEY_USER_ID, null)
    override fun getUserEmail(): String? = prefs.getString(KEY_USER_EMAIL, null)
    override fun getUserName(): String? = prefs.getString(KEY_USER_NAME, null)
    override fun getUserHandle(): String? = prefs.getString(KEY_USER_HANDLE, null)
    override fun getUserAvatarUrl(): String? = prefs.getString(KEY_USER_AVATAR_URL, null)
    override fun getUserRole(): String? = prefs.getString(KEY_USER_ROLE, null)

    override fun saveSession(
        accessToken: String,
        refreshToken: String,
        userId: String?,
        email: String?,
        fullName: String?,
        role: String?
    ) {
        prefs.edit().apply {
            putString(KEY_ACCESS_TOKEN, accessToken)
            putString(KEY_REFRESH_TOKEN, refreshToken)
            if (userId != null) putString(KEY_USER_ID, userId)
            if (email != null) putString(KEY_USER_EMAIL, email)
            if (!fullName.isNullOrBlank()) putString(KEY_USER_NAME, fullName)
            if (!role.isNullOrBlank()) putString(KEY_USER_ROLE, role)
            apply()
        }
    }

    override fun saveUserName(fullName: String) {
        prefs.edit().putString(KEY_USER_NAME, fullName).apply()
    }

    override fun saveUserHandle(handle: String?) {
        prefs.edit().apply {
            if (handle.isNullOrBlank()) remove(KEY_USER_HANDLE) else putString(KEY_USER_HANDLE, handle)
            apply()
        }
    }

    override fun saveUserAvatarUrl(avatarUrl: String?) {
        prefs.edit().apply {
            if (avatarUrl.isNullOrBlank()) remove(KEY_USER_AVATAR_URL) else putString(KEY_USER_AVATAR_URL, avatarUrl)
            apply()
        }
    }

    override fun saveUserRole(role: String) {
        prefs.edit().putString(KEY_USER_ROLE, role).apply()
    }

    override fun getWeeklyGoal(): Int? =
        if (prefs.contains(KEY_WEEKLY_GOAL)) prefs.getInt(KEY_WEEKLY_GOAL, 0) else null

    override fun saveWeeklyGoal(goal: Int?) {
        prefs.edit().apply {
            if (goal == null) remove(KEY_WEEKLY_GOAL) else putInt(KEY_WEEKLY_GOAL, goal)
            apply()
        }
    }

    override fun getCoach(): CoachDto? = prefs.getString(KEY_COACH, null)?.let {
        runCatching { NetworkClientFactory.json.decodeFromString<CoachDto>(it) }.getOrNull()
    }

    override fun saveCoach(coach: CoachDto?) {
        prefs.edit().apply {
            if (coach == null) remove(KEY_COACH)
            else putString(KEY_COACH, NetworkClientFactory.json.encodeToString(CoachDto.serializer(), coach))
            apply()
        }
    }

    override fun clear() {
        prefs.edit().clear().apply()
    }

    private companion object {
        const val PREFS_NAME = "vitta_auth_secure"
        const val KEY_ACCESS_TOKEN = "access_token"
        const val KEY_REFRESH_TOKEN = "refresh_token"
        const val KEY_USER_ID = "user_id"
        const val KEY_USER_EMAIL = "user_email"
        const val KEY_USER_NAME = "user_name"
        const val KEY_USER_HANDLE = "user_handle"
        const val KEY_USER_AVATAR_URL = "user_avatar_url"
        const val KEY_USER_ROLE = "user_role"
        const val KEY_WEEKLY_GOAL = "weekly_goal"
        const val KEY_COACH = "coach"

        fun createPreferences(context: Context): SharedPreferences {
            return runCatching {
                val masterKey = MasterKey.Builder(context)
                    .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                    .build()
                EncryptedSharedPreferences.create(
                    context,
                    PREFS_NAME,
                    masterKey,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
                )
            }.getOrElse {
                context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            }
        }
    }
}
