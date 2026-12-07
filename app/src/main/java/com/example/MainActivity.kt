package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.notifications.NotificationHelper
import com.example.ui.LifeOsApp
import com.example.ui.theme.LifeOsTheme
import com.example.viewmodel.LifeOsViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: LifeOsViewModel by viewModels()
    private var pendingTargetTab by mutableStateOf<String?>(null)

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIntent(intent)

        setContent {
            val isDarkTheme by viewModel.isDarkTheme.collectAsStateWithLifecycle()
            val windowSizeClass = calculateWindowSizeClass(this)

            LifeOsTheme(darkTheme = isDarkTheme) {
                LifeOsApp(
                    viewModel = viewModel,
                    widthSizeClass = windowSizeClass.widthSizeClass,
                    pendingTargetTab = pendingTargetTab,
                    onConsumedTargetTab = { pendingTargetTab = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        val target = intent?.getStringExtra(NotificationHelper.EXTRA_TARGET_TAB)
        if (!target.isNullOrBlank()) {
            pendingTargetTab = target
        }
    }
}
