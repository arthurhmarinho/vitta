package com.vitta.app

import android.content.Context
import com.vitta.app.data.local.UserPreferencesStorage
import com.vitta.app.data.local.VittaDatabase
import com.vitta.app.data.remote.EncryptedTokenStorage
import com.vitta.app.data.remote.NetworkClientFactory
import com.vitta.app.data.remote.SupabaseStorageUploader
import com.vitta.app.data.repository.CoachRepository
import com.vitta.app.data.repository.ImportRepository
import com.vitta.app.data.repository.WorkoutRepository

class AppContainer(context: Context) {
    val database = VittaDatabase.getInstance(context)
    val tokenStorage = EncryptedTokenStorage(context)
    val preferencesStorage = UserPreferencesStorage(context)
    val authApi = NetworkClientFactory.createSupabaseAuthApi()
    val vittaApi = NetworkClientFactory.createVittaApi(tokenStorage, authApi)
    val avatarUploader = SupabaseStorageUploader(context = context, tokenStorage = tokenStorage)
    val repository = WorkoutRepository(
        workoutDao = database.workoutDao(),
        sessionDao = database.sessionDao(),
        authApi = authApi,
        vittaApi = vittaApi,
        tokenStorage = tokenStorage
    )
    val coachRepository = CoachRepository(vittaApi = vittaApi)
    val importRepository = ImportRepository(vittaApi = vittaApi)
}
