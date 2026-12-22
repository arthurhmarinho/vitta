package com.vitta.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.vitta.app.data.sync.SessionSyncWorker
import com.vitta.app.ui.navigation.VittaApp
import com.vitta.app.ui.theme.VittaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as VittaApplication
        if (app.container.repository.isLoggedIn()) {
            SessionSyncWorker.enqueue(this)
        }

        setContent {
            VittaTheme {
                VittaApp(
                    repository = app.container.repository,
                    coachRepository = app.container.coachRepository
                )
            }
        }
    }
}
