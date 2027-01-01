package com.example.viewmodel

import android.app.Application
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.view.Display
import android.view.Surface
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.engine.DrivingPhysicsEngine
import com.example.engine.EngineAudioSynthesizer
import com.example.engine.HapticManager
import com.example.model.AudioEvent
import com.example.model.CameraMode
import com.example.model.CarCatalog
import com.example.model.CarSpec
import com.example.model.ControlInputs
import com.example.model.GameMode
import com.example.model.GameUiState
import com.example.model.Gear
import com.example.model.RouteId
import com.example.model.ScreenRoute
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs

class DrivingViewModel(application: Application) : AndroidViewModel(application), SensorEventListener {
    private val audioSynth = EngineAudioSynthesizer()
    private val haptics = HapticManager(application)
    private val sensorManager = application.getSystemService(SensorManager::class.java)
    private val displayManager = application.getSystemService(DisplayManager::class.java)
    private val accelerometer: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    private val physics = DrivingPhysicsEngine(
        car = CarCatalog.AtlasGt,
        route = RouteId.ATLAS_SUNSET,
        mode = GameMode.FREE_DRIVE,
    )

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    @Volatile private var clutchInput: Float = 0f
    @Volatile private var brakeInput: Float = 0f
    @Volatile private var throttleInput: Float = 0f
    @Volatile private var touchSteerInput: Float = 0f
    @Volatile private var touchSteerActive: Boolean = false
    @Volatile private var tiltSteerInput: Float = 0f
    @Volatile private var smoothedSteer: Float = 0f
    @Volatile private var handbrakeInput: Boolean = true
    @Volatile private var hornActive: Boolean = false

    private var simJob: Job? = null
    private var blinkerAccumSec = 0f
    private var blinkerOn = false

    fun selectCar(car: CarSpec) {
        _uiState.update { it.copy(selectedCar = car) }
        haptics.lightClick()
    }

    fun selectRoute(route: RouteId) {
        _uiState.update { it.copy(selectedRoute = route) }
        haptics.lightClick()
    }

    fun selectMode(mode: GameMode) {
        _uiState.update { it.copy(selectedMode = mode) }
        haptics.lightClick()
    }

    fun toggleDarijaLabels() {
        _uiState.update { it.copy(showDarijaLabels = !it.showDarijaLabels) }
        haptics.lightClick()
    }

    fun startDriving() {
        val current = _uiState.value
        clutchInput = 0f
        brakeInput = 0f
        throttleInput = 0f
        touchSteerInput = 0f
        touchSteerActive = false
        smoothedSteer = 0f
        handbrakeInput = true
        hornActive = false
        physics.reset(current.selectedCar, current.selectedRoute, current.selectedMode)
        _uiState.update {
            it.copy(
                screen = ScreenRoute.DRIVING,
                handbrake = true,
                leftSignalOn = false,
                rightSignalOn = false,
                hazardsOn = false,
                cameraMode = if (current.selectedMode == GameMode.REVERSE_PARK) CameraMode.COCKPIT else current.cameraMode,
            )
        }
        startSimulationLoop()
        audioSynth.start()
        updateSensorRegistration()
        audioSynth.triggerEvent(AudioEvent.ENGINE_START)
    }

    fun returnHome() {
        stopSimulationLoop()
        audioSynth.stop()
        unregisterSensor()
        _uiState.update {
            it.copy(
                screen = ScreenRoute.HOME,
                hornPressed = false,
            )
        }
    }

    fun resetCar() {
        val current = _uiState.value
        clutchInput = 0f
        brakeInput = 0f
        throttleInput = 0f
        handbrakeInput = true
        physics.reset(current.selectedCar, current.selectedRoute, current.selectedMode)
        _uiState.update { it.copy(handbrake = true) }
        haptics.lightClick()
    }

    fun switchToFreeDrive() {
        val current = _uiState.value
        _uiState.update { it.copy(selectedMode = GameMode.FREE_DRIVE) }
        physics.reset(current.selectedCar, current.selectedRoute, GameMode.FREE_DRIVE)
        handbrakeInput = true
        _uiState.update { it.copy(handbrake = true) }
    }

    fun cycleCameraMode() {
        val modes = CameraMode.entries
        _uiState.update { state ->
            val next = modes[(modes.indexOf(state.cameraMode) + 1) % modes.size]
            state.copy(cameraMode = next)
        }
        haptics.lightClick()
    }

    fun toggleAudioMute() {
        _uiState.update { state ->
            val next = !state.audioMuted
            audioSynth.setMuted(next)
            state.copy(audioMuted = next)
        }
    }

    fun toggleTiltSteer() {
        _uiState.update { it.copy(tiltSteerEnabled = !it.tiltSteerEnabled) }
        updateSensorRegistration()
        haptics.lightClick()
    }

    fun toggleHeadlights() {
        _uiState.update { it.copy(headlightsOn = !it.headlightsOn) }
        haptics.lightClick()
    }

    fun toggleHandbrake() {
        handbrakeInput = !handbrakeInput
        _uiState.update { it.copy(handbrake = handbrakeInput) }
        haptics.lightClick()
    }

    fun toggleLeftSignal() {
        _uiState.update {
            val next = !it.leftSignalOn
            it.copy(leftSignalOn = next, rightSignalOn = false)
        }
        haptics.lightClick()
    }

    fun toggleRightSignal() {
        _uiState.update {
            val next = !it.rightSignalOn
            it.copy(rightSignalOn = next, leftSignalOn = false)
        }
        haptics.lightClick()
    }

    fun toggleHazards() {
        _uiState.update { it.copy(hazardsOn = !it.hazardsOn) }
        haptics.lightClick()
    }

    fun setHorn(pressed: Boolean) {
        if (hornActive == pressed) return
        hornActive = pressed
        audioSynth.triggerEvent(if (pressed) AudioEvent.HORN_ON else AudioEvent.HORN_OFF)
        _uiState.update { it.copy(hornPressed = pressed) }
    }

    fun toggleIgnition() {
        physics.toggleIgnition(clutchInput, ::handleAudioAndHapticEvent)
    }

    fun selectGear(target: Gear) {
        physics.tryShiftGear(target, clutchInput, ::handleAudioAndHapticEvent)
    }

    fun updatePedals(clutch: Float, brake: Float, throttle: Float) {
        clutchInput = clutch.coerceIn(0f, 1f)
        brakeInput = brake.coerceIn(0f, 1f)
        throttleInput = throttle.coerceIn(0f, 1f)
    }

    fun updateSteering(value: Float) {
        touchSteerActive = true
        touchSteerInput = value.coerceIn(-1f, 1f)
    }

    fun releaseSteering() {
        touchSteerActive = false
        touchSteerInput = 0f
    }

    private fun handleAudioAndHapticEvent(event: AudioEvent) {
        audioSynth.triggerEvent(event)
        when (event) {
            AudioEvent.SHIFT_CLEAN -> haptics.gearShiftClean()
            AudioEvent.SHIFT_GRIND -> haptics.gearGrind()
            AudioEvent.ENGINE_STALL -> haptics.stallJolt()
            AudioEvent.BUMP -> haptics.bump()
            AudioEvent.ENGINE_START -> haptics.lightClick()
            else -> Unit
        }
    }

    private fun startSimulationLoop() {
        stopSimulationLoop()
        simJob = viewModelScope.launch {
            var lastNs = System.nanoTime()
            while (isActive) {
                val nowNs = System.nanoTime()
                val dt = ((nowNs - lastNs) / 1_000_000_000f).coerceIn(0.004f, 0.045f)
                lastNs = nowNs

                val state = _uiState.value
                val rawTargetSteer = when {
                    touchSteerActive -> touchSteerInput
                    state.tiltSteerEnabled -> tiltSteerInput
                    else -> 0f
                }
                val returnRate = if (touchSteerActive) 18f else 7.5f
                smoothedSteer += (rawTargetSteer - smoothedSteer) * (returnRate * dt).coerceAtMost(1f)

                val inputs = ControlInputs(
                    clutch = clutchInput,
                    brake = brakeInput,
                    throttle = throttleInput,
                    steering = smoothedSteer,
                    handbrake = handbrakeInput,
                )

                val nowMs = System.currentTimeMillis()
                physics.step(dt, inputs, nowMs, ::handleAudioAndHapticEvent)

                // Turn signal blinker cadence + tick-tock sound
                val anySignal = state.leftSignalOn || state.rightSignalOn || state.hazardsOn
                if (anySignal) {
                    blinkerAccumSec += dt
                    if (blinkerAccumSec >= 0.42f) {
                        blinkerAccumSec = 0f
                        blinkerOn = !blinkerOn
                        audioSynth.triggerEvent(if (blinkerOn) AudioEvent.TICK_ON else AudioEvent.TICK_OFF)
                    }
                } else {
                    blinkerAccumSec = 0f
                    blinkerOn = false
                }

                // Feed real-time engine synthesizer
                audioSynth.updateTelemetry(
                    rpm = physics.rpm,
                    throttle = throttleInput,
                    screech = physics.tireScreechIntensity,
                    speedMps = physics.speedMps,
                    cylinders = state.selectedCar.cylinders,
                    engineState = physics.engineState,
                    isReverse = physics.gear == Gear.R,
                    rearDistM = physics.rearObstacleDistM,
                )

                _uiState.update {
                    it.copy(
                        engineState = physics.engineState,
                        gear = physics.gear,
                        speedKmh = abs(physics.speedMps) * 3.6f,
                        signedSpeedMps = physics.speedMps,
                        rpm = physics.rpm,
                        roadZ = physics.roadZ,
                        carX = physics.carX,
                        wheelAngleDeg = smoothedSteer * 135f,
                        steeringInput = smoothedSteer,
                        roadCurve = physics.roadCurve,
                        roadSlope = physics.roadSlope,
                        chassisRoll = physics.chassisRoll,
                        chassisPitch = physics.chassisPitch,
                        wiperPhase = physics.wiperPhase,
                        odometerKm = physics.odometerKm,
                        fuelLevel = physics.fuelLevel,
                        coolantTempC = physics.coolantTempC,
                        brakeActive = brakeInput > 0.1f || handbrakeInput,
                        reverseActive = physics.gear == Gear.R,
                        signalBlinkPhase = blinkerOn,
                        clutchDepth = clutchInput,
                        brakeDepth = brakeInput,
                        throttleDepth = throttleInput,
                        clutchSlipRatio = physics.clutchSlipRatio,
                        rearObstacleDistM = physics.rearObstacleDistM,
                        traffic = physics.getTrafficSnapshot(),
                        cones = physics.getConesSnapshot(),
                        alert = physics.alert,
                        drill = physics.drill,
                    )
                }

                delay(16L) // ~60 FPS physics & UI telemetry tick
            }
        }
    }

    private fun stopSimulationLoop() {
        simJob?.cancel()
        simJob = null
    }

    private fun updateSensorRegistration() {
        val wantTilt = _uiState.value.tiltSteerEnabled && _uiState.value.screen == ScreenRoute.DRIVING
        if (wantTilt && accelerometer != null) {
            sensorManager?.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_GAME)
        } else {
            unregisterSensor()
        }
    }

    private fun unregisterSensor() {
        sensorManager?.unregisterListener(this)
        tiltSteerInput = 0f
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type != Sensor.TYPE_ACCELEROMETER) return
        val rotation = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: Surface.ROTATION_0
        val rawX = when (rotation) {
            Surface.ROTATION_90 -> -event.values[1]
            Surface.ROTATION_270 -> event.values[1]
            Surface.ROTATION_180 -> event.values[0]
            else -> -event.values[0]
        }
        tiltSteerInput = (rawX / 5.5f).coerceIn(-1f, 1f)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    fun onPause() {
        audioSynth.stop()
        unregisterSensor()
    }

    fun onResume() {
        if (_uiState.value.screen == ScreenRoute.DRIVING) {
            audioSynth.start()
            updateSensorRegistration()
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopSimulationLoop()
        audioSynth.stop()
        unregisterSensor()
    }
}
