package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.ScreenRoute
import com.example.ui.screens.DrivingScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.theme.AtlasDriveTheme
import com.example.viewmodel.DrivingViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: DrivingViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AtlasDriveTheme {
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                when (state.screen) {
                    ScreenRoute.HOME -> HomeScreen(
                        state = state,
                        onSelectCar = viewModel::selectCar,
                        onSelectRoute = viewModel::selectRoute,
                        onSelectMode = viewModel::selectMode,
                        onToggleDarija = viewModel::toggleDarijaLabels,
                        onStartDrive = viewModel::startDriving,
                    )
                    ScreenRoute.DRIVING -> DrivingScreen(
                        state = state,
                        onBack = viewModel::returnHome,
                        onCycleCamera = viewModel::cycleCameraMode,
                        onToggleMute = viewModel::toggleAudioMute,
                        onToggleTilt = viewModel::toggleTiltSteer,
                        onResetCar = viewModel::resetCar,
                        onToggleEngine = viewModel::toggleIgnition,
                        onToggleHandbrake = viewModel::toggleHandbrake,
                        onToggleHeadlights = viewModel::toggleHeadlights,
                        onToggleLeftSignal = viewModel::toggleLeftSignal,
                        onToggleRightSignal = viewModel::toggleRightSignal,
                        onToggleHazards = viewModel::toggleHazards,
                        onHornChange = viewModel::setHorn,
                        onSelectGear = viewModel::selectGear,
                        onPedalsChange = viewModel::updatePedals,
                        onSteerChange = viewModel::updateSteering,
                        onSteerRelease = viewModel::releaseSteering,
                        onFreeDriveFromDrill = viewModel::switchToFreeDrive,
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.onResume()
    }

    override fun onPause() {
        super.onPause()
        viewModel.onPause()
    }
}
