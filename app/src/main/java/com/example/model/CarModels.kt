package com.example.model

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.example.R

enum class Gear(val label: String, val ratio: Float, val isForward: Boolean, val isReverse: Boolean) {
    R("R", -3.45f, isForward = false, isReverse = true),
    N("N", 0.0f, isForward = false, isReverse = false),
    G1("1", 3.55f, isForward = true, isReverse = false),
    G2("2", 2.08f, isForward = true, isReverse = false),
    G3("3", 1.41f, isForward = true, isReverse = false),
    G4("4", 1.03f, isForward = true, isReverse = false),
    G5("5", 0.78f, isForward = true, isReverse = false),
}

enum class EngineState {
    OFF,
    CRANKING,
    RUNNING,
    STALLED,
}

enum class CameraMode(val label: String) {
    COCKPIT("Cockpit"),
    HOOD("Hood"),
    CHASE("Chase"),
}

enum class GameMode(val title: String, val darijaSubtitle: String) {
    FREE_DRIVE("Free Drive", "Soga 7orra"),
    REVERSE_PARK("Reverse Park", "Marcharyal"),
    MANUAL_DRILLS("Manual Drills", "Imti7an"),
}

enum class RouteId(val title: String, val subtitle: String) {
    ATLAS_SUNSET("Atlas Sunset", "Tizi n'Tichka"),
    COASTAL_CORNICHE("Coastal Corniche", "Mediterranean"),
    CITY_NIGHT("City Night", "Rain Boulevard"),
}

enum class ScreenRoute {
    HOME,
    DRIVING,
}

data class CarSpec(
    val id: String,
    val name: String,
    val badge: String,
    val engineLabel: String,
    val horsepower: Int,
    val maxRpm: Float,
    val redlineRpm: Float,
    val idleRpm: Float,
    val stallRpm: Float,
    val peakTorqueNm: Float,
    val massKg: Float,
    val finalDrive: Float,
    val wheelRadiusM: Float,
    val clutchBiteStart: Float,
    val clutchBiteEnd: Float,
    val stallForgiveness: Float,
    val bodyColor: Color,
    val bodyAccent: Color,
    val gaugeAccent: Color,
    @DrawableRes val previewRes: Int,
    val cylinders: Int,
)

object CarCatalog {
    val AtlasGt = CarSpec(
        id = "atlas_gt",
        name = "Atlas GT",
        badge = "1.8T MANUAL",
        engineLabel = "1.8L Turbo I4 · 5-Spd + R",
        horsepower = 215,
        maxRpm = 7200f,
        redlineRpm = 6400f,
        idleRpm = 880f,
        stallRpm = 430f,
        peakTorqueNm = 310f,
        massKg = 1320f,
        finalDrive = 3.85f,
        wheelRadiusM = 0.32f,
        clutchBiteStart = 0.28f,
        clutchBiteEnd = 0.68f,
        stallForgiveness = 0.72f,
        bodyColor = Color(0xFFB31B2C),
        bodyAccent = Color(0xFFE63946),
        gaugeAccent = Color(0xFFE63946),
        previewRes = R.drawable.img_car_atlas_gt_1798799977590,
        cylinders = 4,
    )

    val RifTouring = CarSpec(
        id = "rif_touring",
        name = "Rif Touring",
        badge = "2.0D COMFORT",
        engineLabel = "2.0L Diesel · Easy Clutch",
        horsepower = 180,
        maxRpm = 5600f,
        redlineRpm = 4800f,
        idleRpm = 800f,
        stallRpm = 360f,
        peakTorqueNm = 390f,
        massKg = 1480f,
        finalDrive = 3.55f,
        wheelRadiusM = 0.33f,
        clutchBiteStart = 0.22f,
        clutchBiteEnd = 0.74f,
        stallForgiveness = 1.0f,
        bodyColor = Color(0xFFDDE3EB),
        bodyAccent = Color(0xFF94A3B8),
        gaugeAccent = Color(0xFF2EC4B6),
        previewRes = R.drawable.img_car_rif_touring_1798799978356,
        cylinders = 4,
    )

    val SaharaSport = CarSpec(
        id = "sahara_sport",
        name = "Sahara Sport",
        badge = "3.0 V6 PRO",
        engineLabel = "3.0L V6 · Sport Clutch",
        horsepower = 320,
        maxRpm = 8000f,
        redlineRpm = 7200f,
        idleRpm = 980f,
        stallRpm = 500f,
        peakTorqueNm = 420f,
        massKg = 1280f,
        finalDrive = 4.05f,
        wheelRadiusM = 0.32f,
        clutchBiteStart = 0.34f,
        clutchBiteEnd = 0.62f,
        stallForgiveness = 0.48f,
        bodyColor = Color(0xFFCC5F1D),
        bodyAccent = Color(0xFFFF9F1C),
        gaugeAccent = Color(0xFFFFB703),
        previewRes = R.drawable.img_car_sahara_sport_1798799979231,
        cylinders = 6,
    )

    val all: List<CarSpec> = listOf(AtlasGt, RifTouring, SaharaSport)
}

data class TrafficCar(
    val id: Int,
    val roadZ: Float,
    val laneX: Float, // -1.0..1.0 normalized lane center
    val speedMps: Float, // positive forward, negative oncoming
    val color: Color,
    val isBraking: Boolean = false,
)

data class ObstacleCone(
    val id: Int,
    val roadZ: Float,
    val laneX: Float,
)

data class ControlInputs(
    val clutch: Float = 0f,       // 0 = released (engaged!), 1 = fully pressed (disengaged!)
    val brake: Float = 0f,        // 0..1
    val throttle: Float = 0f,     // 0..1
    val steering: Float = 0f,     // -1 left .. +1 right
    val handbrake: Boolean = true,
)

data class DrivingAlert(
    val title: String,
    val subtitle: String,
    val isDanger: Boolean = false,
    val expiresAtMs: Long = 0L,
)

data class DrillStatus(
    val title: String,
    val instruction: String,
    val targetLabel: String,
    val progress: Float,
    val cleanShifts: Int = 0,
    val stalls: Int = 0,
    val grinds: Int = 0,
    val elapsedSec: Float = 0f,
    val isComplete: Boolean = false,
    val grade: String = "A",
)

enum class AudioEvent {
    STARTER_CRANK,
    ENGINE_START,
    ENGINE_STALL,
    SHIFT_CLEAN,
    SHIFT_GRIND,
    HORN_ON,
    HORN_OFF,
    TICK_ON,
    TICK_OFF,
    BUMP,
    CHALLENGE_WIN,
}

data class GameUiState(
    val screen: ScreenRoute = ScreenRoute.HOME,
    val selectedCar: CarSpec = CarCatalog.AtlasGt,
    val selectedRoute: RouteId = RouteId.ATLAS_SUNSET,
    val selectedMode: GameMode = GameMode.FREE_DRIVE,
    val cameraMode: CameraMode = CameraMode.COCKPIT,
    val showDarijaLabels: Boolean = true,
    val audioMuted: Boolean = false,
    val tiltSteerEnabled: Boolean = false,
    // Vehicle physics telemetry
    val engineState: EngineState = EngineState.RUNNING,
    val gear: Gear = Gear.N,
    val speedKmh: Float = 0f,       // signed? No, absolute display speed
    val signedSpeedMps: Float = 0f, // negative when reversing (marcharyal)
    val rpm: Float = 880f,
    val roadZ: Float = 0f,
    val carX: Float = 0.28f,        // right lane by default (-1..1 road width)
    val wheelAngleDeg: Float = 0f,  // visual steering wheel rotation (-180..180)
    val steeringInput: Float = 0f,
    val roadCurve: Float = 0f,
    val roadSlope: Float = 0f,
    val chassisRoll: Float = 0f,
    val chassisPitch: Float = 0f,
    val wiperPhase: Float = 0f,
    val odometerKm: Float = 0f,
    val fuelLevel: Float = 0.88f,
    val coolantTempC: Float = 88f,
    val brakeActive: Boolean = false,
    val reverseActive: Boolean = false,
    val handbrake: Boolean = true,
    val headlightsOn: Boolean = true,
    val leftSignalOn: Boolean = false,
    val rightSignalOn: Boolean = false,
    val hazardsOn: Boolean = false,
    val signalBlinkPhase: Boolean = false,
    val hornPressed: Boolean = false,
    val clutchDepth: Float = 0f,
    val brakeDepth: Float = 0f,
    val throttleDepth: Float = 0f,
    val clutchSlipRatio: Float = 0f, // 0..1 active bite zone visual feedback
    val rearObstacleDistM: Float = 99f, // for backup camera ultrasonic sensors
    val traffic: List<TrafficCar> = emptyList(),
    val cones: List<ObstacleCone> = emptyList(),
    val parkBayStartZ: Float = -24f,
    val parkBayEndZ: Float = -14f,
    val parkBayCenterX: Float = 0.42f,
    val alert: DrivingAlert? = null,
    val drill: DrillStatus? = null,
)
