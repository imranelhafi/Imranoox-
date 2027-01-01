package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.DrivingAlert
import com.example.model.GameUiState
import com.example.model.Gear
import com.example.ui.components.BackupCameraOverlay
import com.example.ui.components.DashboardCluster
import com.example.ui.components.DrillCompleteOverlay
import com.example.ui.components.DrillProgressPill
import com.example.ui.components.ManualShifterControl
import com.example.ui.components.PedalsControl
import com.example.ui.components.RoadAndCarRenderer
import com.example.ui.components.SteeringWheelControl
import com.example.ui.theme.AsphaltDark
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.GaugeCyan
import com.example.ui.theme.InkDim
import com.example.ui.theme.InkLight
import com.example.ui.theme.InstrumentAmber
import com.example.ui.theme.PanelBorder
import com.example.ui.theme.RacingCrimson
import com.example.ui.theme.RedlineGlow

@Composable
fun DrivingScreen(
    state: GameUiState,
    onBack: () -> Unit,
    onCycleCamera: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleTilt: () -> Unit,
    onResetCar: () -> Unit,
    onToggleEngine: () -> Unit,
    onToggleHandbrake: () -> Unit,
    onToggleHeadlights: () -> Unit,
    onToggleLeftSignal: () -> Unit,
    onToggleRightSignal: () -> Unit,
    onToggleHazards: () -> Unit,
    onHornChange: (Boolean) -> Unit,
    onSelectGear: (Gear) -> Unit,
    onPedalsChange: (clutch: Float, brake: Float, gas: Float) -> Unit,
    onSteerChange: (Float) -> Unit,
    onSteerRelease: () -> Unit,
    onFreeDriveFromDrill: () -> Unit,
) {
    BackHandler(onBack = onBack)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(AsphaltDark),
    ) {
        val isLandscape = maxWidth > maxHeight

        if (isLandscape) {
            LandscapeDrivingLayout(
                state = state,
                onBack = onBack,
                onCycleCamera = onCycleCamera,
                onToggleMute = onToggleMute,
                onToggleTilt = onToggleTilt,
                onResetCar = onResetCar,
                onToggleEngine = onToggleEngine,
                onToggleHandbrake = onToggleHandbrake,
                onToggleHeadlights = onToggleHeadlights,
                onToggleLeftSignal = onToggleLeftSignal,
                onToggleRightSignal = onToggleRightSignal,
                onToggleHazards = onToggleHazards,
                onHornChange = onHornChange,
                onSelectGear = onSelectGear,
                onPedalsChange = onPedalsChange,
                onSteerChange = onSteerChange,
                onSteerRelease = onSteerRelease,
            )
        } else {
            PortraitDrivingLayout(
                state = state,
                onBack = onBack,
                onCycleCamera = onCycleCamera,
                onToggleMute = onToggleMute,
                onToggleTilt = onToggleTilt,
                onResetCar = onResetCar,
                onToggleEngine = onToggleEngine,
                onToggleHandbrake = onToggleHandbrake,
                onToggleHeadlights = onToggleHeadlights,
                onToggleLeftSignal = onToggleLeftSignal,
                onToggleRightSignal = onToggleRightSignal,
                onToggleHazards = onToggleHazards,
                onHornChange = onHornChange,
                onSelectGear = onSelectGear,
                onPedalsChange = onPedalsChange,
                onSteerChange = onSteerChange,
                onSteerRelease = onSteerRelease,
            )
        }

        // Challenge completion modal overlay
        val activeDrill = state.drill
        if (activeDrill != null && activeDrill.isComplete) {
            DrillCompleteOverlay(
                drill = activeDrill,
                onRetry = onResetCar,
                onFreeDrive = onFreeDriveFromDrill,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun PortraitDrivingLayout(
    state: GameUiState,
    onBack: () -> Unit,
    onCycleCamera: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleTilt: () -> Unit,
    onResetCar: () -> Unit,
    onToggleEngine: () -> Unit,
    onToggleHandbrake: () -> Unit,
    onToggleHeadlights: () -> Unit,
    onToggleLeftSignal: () -> Unit,
    onToggleRightSignal: () -> Unit,
    onToggleHazards: () -> Unit,
    onHornChange: (Boolean) -> Unit,
    onSelectGear: (Gear) -> Unit,
    onPedalsChange: (clutch: Float, brake: Float, gas: Float) -> Unit,
    onSteerChange: (Float) -> Unit,
    onSteerRelease: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        // Top 50%: Rich Pseudo-3D Road & Car Viewport
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.50f),
        ) {
            RoadAndCarRenderer(
                state = state,
                modifier = Modifier.fillMaxSize(),
            )

            // Floating HUD Top Bar
            TopDrivingBar(
                state = state,
                onBack = onBack,
                onCycleCamera = onCycleCamera,
                onToggleMute = onToggleMute,
                onToggleTilt = onToggleTilt,
                onResetCar = onResetCar,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
            )

            // Challenge Drill Pill (top-left under toolbar)
            state.drill?.takeIf { !it.isComplete }?.let { drill ->
                DrillProgressPill(
                    drill = drill,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 10.dp, end = 10.dp, bottom = 10.dp)
                        .fillMaxWidth(0.62f),
                )
            }

            // Dynamic Backup Camera PIP when in Reverse (Marcharyal)
            androidx.compose.animation.AnimatedVisibility(
                visible = state.reverseActive,
                enter = slideInHorizontally { it } + fadeIn(),
                exit = slideOutHorizontally { it } + fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(top = 56.dp, end = 10.dp),
            ) {
                BackupCameraOverlay(state = state)
            }

            // Live Driving Alert Banner (Stall, Clutch Required, Handbrake, Reverse)
            state.alert?.let { alert ->
                AlertToast(
                    alert = alert,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                )
            }
        }

        // Middle: Sleek Dashboard Cluster (Tachometer, Speed, Gear, Ignition, Signals, Horn)
        DashboardCluster(
            state = state,
            onToggleEngine = onToggleEngine,
            onToggleHandbrake = onToggleHandbrake,
            onToggleHeadlights = onToggleHeadlights,
            onToggleLeftSignal = onToggleLeftSignal,
            onToggleRightSignal = onToggleRightSignal,
            onToggleHazards = onToggleHazards,
            onHornChange = onHornChange,
        )

        // Bottom Deck: Multi-touch Steering Wheel + H-Shifter + 3 Analog Aluminum Pedals
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.32f)
                .background(AsphaltDark)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SteeringWheelControl(
                wheelAngleDeg = state.wheelAngleDeg,
                accentColor = state.selectedCar.gaugeAccent,
                onSteerChange = onSteerChange,
                onSteerRelease = onSteerRelease,
                modifier = Modifier
                    .weight(0.33f)
                    .fillMaxHeight(),
            )
            ManualShifterControl(
                currentGear = state.gear,
                clutchDepth = state.clutchDepth,
                showDarija = state.showDarijaLabels,
                onSelectGear = onSelectGear,
                modifier = Modifier
                    .weight(0.31f)
                    .fillMaxHeight(),
            )
            PedalsControl(
                clutchDepth = state.clutchDepth,
                brakeDepth = state.brakeDepth,
                throttleDepth = state.throttleDepth,
                showDarija = state.showDarijaLabels,
                biteStart = state.selectedCar.clutchBiteStart,
                biteEnd = state.selectedCar.clutchBiteEnd,
                onPedalsChange = onPedalsChange,
                modifier = Modifier
                    .weight(0.36f)
                    .fillMaxHeight(),
            )
        }
    }
}

@Composable
private fun LandscapeDrivingLayout(
    state: GameUiState,
    onBack: () -> Unit,
    onCycleCamera: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleTilt: () -> Unit,
    onResetCar: () -> Unit,
    onToggleEngine: () -> Unit,
    onToggleHandbrake: () -> Unit,
    onToggleHeadlights: () -> Unit,
    onToggleLeftSignal: () -> Unit,
    onToggleRightSignal: () -> Unit,
    onToggleHazards: () -> Unit,
    onHornChange: (Boolean) -> Unit,
    onSelectGear: (Gear) -> Unit,
    onPedalsChange: (clutch: Float, brake: Float, gas: Float) -> Unit,
    onSteerChange: (Float) -> Unit,
    onSteerRelease: () -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        // Fullscreen widescreen pseudo-3D view
        RoadAndCarRenderer(
            state = state,
            modifier = Modifier.fillMaxSize(),
        )

        // Floating top bar
        TopDrivingBar(
            state = state,
            onBack = onBack,
            onCycleCamera = onCycleCamera,
            onToggleMute = onToggleMute,
            onToggleTilt = onToggleTilt,
            onResetCar = onResetCar,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 12.dp, vertical = 6.dp),
        )

        // Drill pill
        state.drill?.takeIf { !it.isComplete }?.let { drill ->
            DrillProgressPill(
                drill = drill,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(top = 56.dp, start = 12.dp)
                    .width(260.dp),
            )
        }

        // Dynamic Backup Camera PIP when in Reverse (Marcharyal)
        androidx.compose.animation.AnimatedVisibility(
            visible = state.reverseActive,
            enter = slideInHorizontally { it } + fadeIn(),
            exit = slideOutHorizontally { it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(top = 56.dp, end = 12.dp),
        ) {
            BackupCameraOverlay(state = state)
        }

        // Alert toast
        state.alert?.let { alert ->
            AlertToast(
                alert = alert,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(top = 58.dp),
            )
        }

        // Bottom panoramic cockpit overlay deck
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(176.dp)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            SteeringWheelControl(
                wheelAngleDeg = state.wheelAngleDeg,
                accentColor = state.selectedCar.gaugeAccent,
                onSteerChange = onSteerChange,
                onSteerRelease = onSteerRelease,
                modifier = Modifier
                    .width(164.dp)
                    .fillMaxHeight(),
            )
            DashboardCluster(
                state = state,
                onToggleEngine = onToggleEngine,
                onToggleHandbrake = onToggleHandbrake,
                onToggleHeadlights = onToggleHeadlights,
                onToggleLeftSignal = onToggleLeftSignal,
                onToggleRightSignal = onToggleRightSignal,
                onToggleHazards = onToggleHazards,
                onHornChange = onHornChange,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp)),
            )
            ManualShifterControl(
                currentGear = state.gear,
                clutchDepth = state.clutchDepth,
                showDarija = state.showDarijaLabels,
                onSelectGear = onSelectGear,
                modifier = Modifier
                    .width(156.dp)
                    .fillMaxHeight(),
            )
            PedalsControl(
                clutchDepth = state.clutchDepth,
                brakeDepth = state.brakeDepth,
                throttleDepth = state.throttleDepth,
                showDarija = state.showDarijaLabels,
                biteStart = state.selectedCar.clutchBiteStart,
                biteEnd = state.selectedCar.clutchBiteEnd,
                onPedalsChange = onPedalsChange,
                modifier = Modifier
                    .width(200.dp)
                    .fillMaxHeight(),
            )
        }
    }
}

@Composable
private fun TopDrivingBar(
    state: GameUiState,
    onBack: () -> Unit,
    onCycleCamera: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleTilt: () -> Unit,
    onResetCar: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HudGlassButton(
            onClick = onBack,
            testTag = "back_button",
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.cd_back),
                tint = InkLight,
                modifier = Modifier.size(18.dp),
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Camera Mode pill
            Row(
                modifier = Modifier
                    .height(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(CarbonSurface.copy(alpha = 0.78f))
                    .border(1.dp, PanelBorder, RoundedCornerShape(10.dp))
                    .clickable(onClick = onCycleCamera)
                    .padding(horizontal = 10.dp)
                    .testTag("camera_toggle_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Cameraswitch,
                    contentDescription = stringResource(R.string.cd_camera_mode),
                    tint = GaugeCyan,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = state.cameraMode.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = InkLight,
                )
            }

            HudGlassButton(
                onClick = onToggleTilt,
                active = state.tiltSteerEnabled,
                testTag = "tilt_toggle_button",
            ) {
                Icon(
                    imageVector = Icons.Default.ScreenRotation,
                    contentDescription = stringResource(R.string.cd_tilt_steer),
                    tint = if (state.tiltSteerEnabled) InstrumentAmber else InkDim,
                    modifier = Modifier.size(16.dp),
                )
            }

            HudGlassButton(
                onClick = onToggleMute,
                active = !state.audioMuted,
                testTag = "audio_mute_button",
            ) {
                Icon(
                    imageVector = if (state.audioMuted) {
                        Icons.AutoMirrored.Filled.VolumeOff
                    } else {
                        Icons.AutoMirrored.Filled.VolumeUp
                    },
                    contentDescription = stringResource(R.string.cd_mute_audio),
                    tint = if (state.audioMuted) RacingCrimson else InkLight,
                    modifier = Modifier.size(17.dp),
                )
            }

            HudGlassButton(
                onClick = onResetCar,
                testTag = "reset_car_button",
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = stringResource(R.string.cd_reset_car),
                    tint = InkLight,
                    modifier = Modifier.size(17.dp),
                )
            }
        }
    }
}

@Composable
private fun HudGlassButton(
    onClick: () -> Unit,
    active: Boolean = false,
    testTag: String,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(38.dp)
            .clip(CircleShape)
            .background(CarbonSurface.copy(alpha = 0.78f))
            .border(
                width = 1.dp,
                color = if (active) InstrumentAmber.copy(alpha = 0.75f) else PanelBorder,
                shape = CircleShape,
            )
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
private fun AlertToast(
    alert: DrivingAlert,
    modifier: Modifier = Modifier,
) {
    val accent = if (alert.isDanger) RedlineGlow else InstrumentAmber
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(AsphaltDark.copy(alpha = 0.88f))
            .border(1.5.dp, accent, RoundedCornerShape(12.dp))
            .padding(horizontal = 14.dp, vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = alert.title,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
            color = accent,
        )
        Text(
            text = alert.subtitle,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = InkLight,
        )
    }
}
