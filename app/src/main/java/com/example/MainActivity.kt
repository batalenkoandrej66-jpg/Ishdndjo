package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.VrHapticEvent
import com.example.ui.VrViewModel
import com.example.ui.screens.VrExperienceScreen
import com.example.ui.screens.WelcomeScreen
import com.example.ui.theme.KeyVrTheme

class MainActivity : ComponentActivity() {

    private val viewModel: VrViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            KeyVrTheme {
                val context = LocalContext.current
                val haptics = LocalHapticFeedback.current
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                var cameraDeniedOnce by remember { mutableStateOf(false) }

                val permissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) { granted ->
                    viewModel.setCameraGranted(granted)
                    if (granted) {
                        cameraDeniedOnce = false
                        viewModel.enterVr()
                    } else {
                        cameraDeniedOnce = true
                    }
                }

                LaunchedEffect(Unit) {
                    val granted = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.CAMERA
                    ) == PackageManager.PERMISSION_GRANTED
                    viewModel.setCameraGranted(granted)
                }

                LaunchedEffect(Unit) {
                    viewModel.haptics.collect { event ->
                        when (event) {
                            VrHapticEvent.KeyClick -> haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            VrHapticEvent.MenuToggle -> haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                    }
                }

                val requestCamera = {
                    permissionLauncher.launch(Manifest.permission.CAMERA)
                }

                val openAppSettings = {
                    val intent = Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", context.packageName, null)
                    )
                    context.startActivity(intent)
                }

                if (state.enteredVr) {
                    BackHandler {
                        when {
                            state.settings.stereoMode -> viewModel.toggleStereoMode()
                            state.isMenuOpen -> viewModel.closeMenu()
                            else -> viewModel.exitToWelcome()
                        }
                    }
                    VrExperienceScreen(
                        state = state,
                        viewModel = viewModel,
                        onRequestCameraPermission = requestCamera
                    )
                } else {
                    WelcomeScreen(
                        isCameraGranted = state.isCameraGranted,
                        cameraDeniedOnce = cameraDeniedOnce,
                        onRequestCamera = requestCamera,
                        onOpenSettings = openAppSettings,
                        onEnterVr = { viewModel.enterVr() }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        val granted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        viewModel.setCameraGranted(granted)
    }
}
