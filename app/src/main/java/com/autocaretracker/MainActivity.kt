package com.autocaretracker

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.autocaretracker.ui.AutoCareApp
import com.autocaretracker.ui.theme.AutoCareTrackerTheme
import com.autocaretracker.ui.viewmodel.AutoCareViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val app = application as AutoCareApplication
            val viewModel: AutoCareViewModel = viewModel(
                factory = AutoCareViewModel.Factory(app.container),
            )
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val permission = remember {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    Manifest.permission.POST_NOTIFICATIONS
                } else {
                    ""
                }
            }
            val permissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission(),
            ) {}

            AutoCareTrackerTheme(useDynamicColor = uiState.settings.useDynamicColor) {
                AutoCareApp(
                    viewModel = viewModel,
                    onRequestNotificationPermission = {
                        if (permission.isNotBlank()) {
                            permissionLauncher.launch(permission)
                        }
                    },
                )
            }
        }
    }
}
