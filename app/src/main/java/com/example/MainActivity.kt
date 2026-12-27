package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.AppContainer
import com.example.core.configureAppCheck
import com.example.ui.SprachWegApp
import com.example.ui.SprachWegViewModel
import com.example.ui.theme.SprachWegTheme

class MainActivity : ComponentActivity() {
    private lateinit var appContainer: AppContainer

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        com.example.core.Translations.init(this)

        // Configure Firebase App Check with launch intent before any UI, ViewModels, or Firebase calls.
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        appContainer = AppContainer(applicationContext)
        val viewModel = ViewModelProvider(
            this,
            SprachWegViewModel.Factory(appContainer)
        )[SprachWegViewModel::class.java]

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            SprachWegTheme(themeMode = settings.themeMode) {
                SprachWegApp(viewModel = viewModel)
                com.example.core.UpdatePrompt()
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::appContainer.isInitialized && isFinishing) {
            appContainer.dispose()
        }
    }
}
