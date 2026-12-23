package com.vitta.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.vitta.app.data.sync.SessionSyncWorker
import com.vitta.app.ui.navigation.VittaApp
import com.vitta.app.ui.theme.VittaTheme
import com.vitta.app.ui.theme.isVittaDarkTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        )

        val app = application as VittaApplication
        if (app.container.repository.isLoggedIn()) {
            SessionSyncWorker.enqueue(this)
        }

        setContent {
            val preferences by app.container.preferencesStorage.preferences.collectAsState()
            val isDark = isVittaDarkTheme(preferences.themeMode)

            LaunchedEffect(isDark) {
                val barStyle = if (isDark) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(
                    statusBarStyle = barStyle,
                    navigationBarStyle = barStyle
                )
            }

            VittaTheme(darkTheme = isDark) {
                VittaApp(
                    repository = app.container.repository,
                    coachRepository = app.container.coachRepository,
                    importRepository = app.container.importRepository,
                    preferencesStorage = app.container.preferencesStorage,
                    avatarUploader = app.container.avatarUploader,
                    isDarkTheme = isDark
                )
            }
        }
    }
}
