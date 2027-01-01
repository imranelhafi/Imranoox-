package com.example.engine

import androidx.compose.ui.graphics.Color
import com.example.model.AudioEvent
import com.example.model.CarSpec
import com.example.model.ControlInputs
import com.example.model.DrillStatus
import com.example.model.DrivingAlert
import com.example.model.EngineState
import com.example.model.GameMode
import com.example.model.ObstacleCone
import com.example.model.RouteId
import com.example.model.TrafficCar
import com.example.model.Gear
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Pure Kotlin manual transmission & longitudinal/lateral vehicle physics simulator.
 * Handles clutch bite point (lombryaj), throttle (ksiratour), brake (lfran),
 * reverse gear (marcharyal), stalling, gear grinding, engine braking, road slopes,
 * traffic spawning, and reverse parking ultrasonic distance sensors.
 */
class DrivingPhysicsEngine(
    private var car: CarSpec,
    private var route: RouteId,
    private var mode: GameMode,
) {
    var engineState: EngineState = EngineState.RUNNING
        private set
    var gear: Gear = Gear.N
        private set
    var roadZ: Float = 0f
        private set
    var carX: Float = 0.30f
        private set
    var speedMps: Float = 0f
        private set
    var rpm: Float = car.idleRpm
        private set
    var clutchSlipRatio: Float = 0f
        private set
    var roadCurve: Float = 0f
        private set
    var roadSlope: Float = 0f
        private set
    var chassisRoll: Float = 0f
        private set
    var chassisPitch: Float = 0f
        private set
    var odometerKm: Float = 0f
        private set
    var fuelLevel: Float = 0.90f
        private set
    var coolantTempC: Float = 86f
        private set
    var tireScreechIntensity: Float = 0f
        private set
    var rearObstacleDistM: Float = 99f
        private set
    var wiperPhase: Float = 0f
        private set

    var alert: DrivingAlert? = null
        private set
    var drill: DrillStatus? = null
        private set

    private var crankTimerSec: Float = 0f
    private var redlineCutTimer: Float = 0f
    private var stallCooldownSec: Float = 0f
    private var cleanShiftCount: Int = 0
    private var stallCount: Int = 0
    private var grindCount: Int = 0
    private var drillTimerSec: Float = 0f
    private var parkHoldSec: Float = 0f
    private var highestGearReached: Int = 0
    private var topSpeedKmhReached: Float = 0f
    private var drillComplete: Boolean = false
    private var drillStep: Int = 0
    private var bumpCooldownSec: Float = 0f
    private var drillBannerPhase: Float = 0f

    private val trafficCars = mutableListOf<TrafficCar>()
    private val cones = mutableListOf<ObstacleCone>()
    private var nextEntityId = 1

    val parkBayStartZ = -22f
    val parkBayEndZ = -13f
    val parkBayCenterX = 0.44f

    private val trafficColors = listOf(
        Color(0xFF334155),
        Color(0xFFCBD5E1),
        Color(0xFF1D4ED8),
        Color(0xFF0F766E),
        Color(0xFFB45309),
        Color(0xFF7F1D1D),
        Color(0xFF475569),
    )

    init {
        reset(car, route, mode)
    }

    fun reset(newCar: CarSpec = car, newRoute: RouteId = route, newMode: GameMode = mode) {
        car = newCar
        route = newRoute
        mode = newMode
        engineState = EngineState.RUNNING
        gear = Gear.N
        roadZ = 0f
        carX = if (mode == GameMode.REVERSE_PARK) -0.18f else 0.32f
        speedMps = 0f
        rpm = car.idleRpm
        clutchSlipRatio = 0f
        roadCurve = 0f
        roadSlope = 0f
        chassisRoll = 0f
        chassisPitch = 0f
        tireScreechIntensity = 0f
        rearObstacleDistM = 99f
        crankTimerSec = 0f
        redlineCutTimer = 0f
        stallCooldownSec = 0f
        cleanShiftCount = 0
        stallCount = 0
        grindCount = 0
        drillTimerSec = 0f
        parkHoldSec = 0f
        highestGearReached = 0
        topSpeedKmhReached = 0f
        drillComplete = false
        drillStep = 0
        bumpCooldownSec = 0f
        alert = null
        trafficCars.clear()
        cones.clear()

        when (mode) {
            GameMode.FREE_DRIVE -> {
                drill = null
                seedTraffic()
            }
            GameMode.REVERSE_PARK -> {
                seedParkingCones()
                drill = DrillStatus(
                    title = "Reverse Park (Marcharyal)",
                    instruction = "Press Lombryaj, shift to R, back smoothly into the green bay & stop.",
                    targetLabel = "BAY: 18m BEHIND",
                    progress = 0f,
                )
            }
            GameMode.MANUAL_DRILLS -> {
                seedTraffic()
                drill = DrillStatus(
                    title = "Manual Driving Drill",
                    instruction = "Release (P), hold Lombryaj, shift to 1st & launch cleanly without stalling.",
                    targetLabel = "STEP 1/3 · START",
                    progress = 0f,
                )
            }
        }
    }

    fun getTrafficSnapshot(): List<TrafficCar> = trafficCars.toList()
    fun getConesSnapshot(): List<ObstacleCone> = cones.toList()

    fun toggleIgnition(clutchDepth: Float, onEvent: (AudioEvent) -> Unit) {
        when (engineState) {
            EngineState.RUNNING -> {
                engineState = EngineState.OFF
                pushAlert("ENGINE OFF", "Press START to ignite", isDanger = false, durationMs = 2000L)
            }
            EngineState.CRANKING -> Unit
            EngineState.OFF, EngineState.STALLED -> {
                if (gear != Gear.N && clutchDepth < 0.40f) {
                    pushAlert(
                        "HOLD CLUTCH FIRST",
                        "Wrek 3la Lombryaj ola dir N (Neutral)",
                        isDanger = true,
                        durationMs = 2600L,
                    )
                    onEvent(AudioEvent.SHIFT_GRIND)
                    return
                }
                engineState = EngineState.CRANKING
                crankTimerSec = 0.48f
                onEvent(AudioEvent.STARTER_CRANK)
            }
        }
    }

    /**
     * Attempt to shift the H-pattern manual gearbox.
     * Requires clutch (lombryaj) >= 0.42f when moving out of/into gear.
     */
    fun tryShiftGear(target: Gear, clutchDepth: Float, onEvent: (AudioEvent) -> Unit): Boolean {
        if (target == gear) return true

        val needsClutch = !(gear == Gear.N && target == Gear.N)
        if (needsClutch && clutchDepth < 0.42f) {
            grindCount += 1
            pushAlert(
                "CLUTCH REQUIRED!",
                "Wrek 3la Lombryaj bach tbedel l'vitesse",
                isDanger = true,
                durationMs = 2200L,
            )
            onEvent(AudioEvent.SHIFT_GRIND)
            return false
        }

        val speedKmh = abs(speedMps) * 3.6f
        // Prevent slamming into reverse (marcharyal) at high forward speed
        if (target == Gear.R && speedMps > 2.2f) {
            grindCount += 1
            pushAlert(
                "STOP FIRST FOR R!",
                "W9ef b Lfran 9bel ma dir Marcharyal",
                isDanger = true,
                durationMs = 2400L,
            )
            onEvent(AudioEvent.SHIFT_GRIND)
            return false
        }

        // Prevent slamming into 1st at high reverse speed
        if (target.isForward && speedMps < -2.2f) {
            grindCount += 1
            pushAlert(
                "STOP FIRST!",
                "W9ef b Lfran 9bel ma t'avanci",
                isDanger = true,
                durationMs = 2200L,
            )
            onEvent(AudioEvent.SHIFT_GRIND)
            return false
        }

        gear = target
        if (target != Gear.N) {
            cleanShiftCount += 1
            val gearNum = when (target) {
                Gear.G1 -> 1
                Gear.G2 -> 2
                Gear.G3 -> 3
                Gear.G4 -> 4
                Gear.G5 -> 5
                else -> 0
            }
            if (gearNum > highestGearReached) highestGearReached = gearNum
        }

        onEvent(AudioEvent.SHIFT_CLEAN)
        if (target == Gear.R) {
            pushAlert("MARCHARYAL (R)", "Backup camera active · Watch rear guidelines", isDanger = false, durationMs = 2200L)
        } else if (speedKmh > 12f && target == Gear.G1 && speedKmh > 42f) {
            pushAlert("HIGH RPM DOWNSHIFT", "Rev match smoothly!", isDanger = false, durationMs = 1500L)
        }
        return true
    }

    fun step(dtRaw: Float, inputs: ControlInputs, nowMs: Long, onEvent: (AudioEvent) -> Unit) {
        val dt = dtRaw.coerceIn(0.001f, 0.05f)
        stallCooldownSec = max(0f, stallCooldownSec - dt)
        bumpCooldownSec = max(0f, bumpCooldownSec - dt)
        redlineCutTimer = max(0f, redlineCutTimer - dt)
        drillBannerPhase += dt

        // Rain wipers for city night
        if (route == RouteId.CITY_NIGHT) {
            wiperPhase = (wiperPhase + dt * 1.15f) % 2f
        }

        // Expire transient alert
        alert?.let {
            if (nowMs >= it.expiresAtMs) alert = null
        }

        // Engine cranking sequence
        if (engineState == EngineState.CRANKING) {
            crankTimerSec -= dt
            rpm = 240f + sin(crankTimerSec * 38f) * 70f
            if (crankTimerSec <= 0f) {
                engineState = EngineState.RUNNING
                rpm = car.idleRpm + 260f
                onEvent(AudioEvent.ENGINE_START)
                pushAlert("MOTOR CH3EL", "Wrek 3la Lombryaj + 1st bach t7erek", isDanger = false, durationMs = 1800L)
            }
        }

        // Compute road curvature & slope (flat for parking bay so reversing is crisp!)
        if (mode == GameMode.REVERSE_PARK) {
            roadCurve = 0f
            roadSlope = 0f
        } else {
            roadCurve = when (route) {
                RouteId.ATLAS_SUNSET ->
                    (sin(roadZ * 0.0042) * 0.65 + sin(roadZ * 0.0017) * 0.35).toFloat()
                RouteId.COASTAL_CORNICHE ->
                    (sin(roadZ * 0.0031) * 0.50 + sin(roadZ * 0.0013) * 0.25).toFloat()
                RouteId.CITY_NIGHT ->
                    (sin(roadZ * 0.0024) * 0.28).toFloat()
            }
            roadSlope = when (route) {
                RouteId.ATLAS_SUNSET -> (sin(roadZ * 0.0065) * 0.055).toFloat()
                RouteId.COASTAL_CORNICHE -> (sin(roadZ * 0.0045) * 0.025).toFloat()
                RouteId.CITY_NIGHT -> 0f
            }
        }

        // Compute clutch engagement (0 = fully disengaged/pressed, 1 = fully engaged/released)
        val pedalReleased = 1f - inputs.clutch.coerceIn(0f, 1f)
        val clutchEngage = when {
            gear == Gear.N -> 0f
            inputs.clutch >= 1f - car.clutchBiteStart -> 0f
            inputs.clutch <= 1f - car.clutchBiteEnd -> 1f
            else -> {
                val span = (car.clutchBiteEnd - car.clutchBiteStart).coerceAtLeast(0.05f)
                val normalized = (pedalReleased - car.clutchBiteStart) / span
                normalized.coerceIn(0f, 1f)
            }
        }
        clutchSlipRatio = if (gear != Gear.N && clutchEngage in 0.06f..0.92f) {
            sin(clutchEngage * PI).toFloat().coerceIn(0f, 1f)
        } else {
            0f
        }

        val wheelRpm = abs(speedMps) / (2f * PI.toFloat() * car.wheelRadiusM) * 60f
        val wheelCoupledEngineRpm = abs(gear.ratio) * car.finalDrive * wheelRpm

        val gravityAccel = -9.81f * roadSlope
        val dragForce = 0.34f * speedMps * abs(speedMps)
        val rollingRes = 180f * (speedMps.coerceIn(-1f, 1f))
        var driveForceN = 0f

        if (engineState == EngineState.RUNNING) {
            val throttle = inputs.throttle.coerceIn(0f, 1f)
            val effectiveThrottle = if (redlineCutTimer > 0f) 0f else throttle

            if (gear == Gear.N || clutchEngage <= 0.01f) {
                // Free-revving engine
                val targetRpm = car.idleRpm + effectiveThrottle * (car.maxRpm - car.idleRpm)
                val response = if (effectiveThrottle > 0.05f) 7.5f else 4.2f
                rpm += (targetRpm - rpm) * (response * dt).coerceAtMost(1f)
                if (rpm >= car.maxRpm - 60f) {
                    redlineCutTimer = 0.08f
                    rpm = car.maxRpm - 210f
                }
            } else {
                // Coupled via clutch bite point!
                val torqueFactor = engineTorqueCurve(rpm)
                // Idle anti-stall creep torque when clutch is at bite point
                val idleCreepBoost = if (rpm < car.idleRpm + 250f && effectiveThrottle < 0.15f) 0.42f else 0f
                val grossEngineTorque =
                    car.peakTorqueNm * torqueFactor * (effectiveThrottle * 0.94f + idleCreepBoost)

                val engineBrakingTorque = if (effectiveThrottle < 0.08f) {
                    -car.peakTorqueNm * 0.22f * ((rpm - car.idleRpm) / car.redlineRpm).coerceIn(0f, 1f)
                } else {
                    0f
                }

                // Force delivered to wheels (sign follows gear ratio: negative for Reverse R!)
                val netGearRatio = gear.ratio * car.finalDrive
                val wheelTorque = (grossEngineTorque + engineBrakingTorque) * netGearRatio * clutchEngage * 0.88f
                driveForceN = wheelTorque / car.wheelRadiusM

                // Blend engine RPM between free-revving target and wheel-coupled RPM
                val freeTargetRpm = car.idleRpm + effectiveThrottle * (car.maxRpm - car.idleRpm)
                val wheelSignMatch = (gear.isForward && speedMps >= -0.2f) || (gear.isReverse && speedMps <= 0.2f)
                val loadTarget = if (wheelSignMatch) {
                    wheelCoupledEngineRpm.coerceAtLeast(
                        if (clutchEngage < 0.85f) car.idleRpm * (1f - clutchEngage * 0.35f) + effectiveThrottle * 2400f else 0f
                    )
                } else {
                    // Fighting wrong direction drains RPM fast!
                    220f
                }

                val desiredRpm = lerp(freeTargetRpm, loadTarget, clutchEngage * 0.92f)
                val rpmDrag = if (clutchEngage > 0.65f && abs(speedMps) < 1.2f && inputs.handbrake) {
                    -900f
                } else {
                    0f
                }

                rpm += ((desiredRpm + rpmDrag) - rpm) * (9.5f * dt).coerceAtMost(1f)
                if (rpm >= car.maxRpm - 50f) {
                    redlineCutTimer = 0.08f
                    rpm = car.maxRpm - 190f
                    driveForceN = 0f
                }

                // Check for REALISTIC STALL condition!
                val stalledByHandbrake = inputs.handbrake && clutchEngage > 0.62f && effectiveThrottle < 0.35f && abs(speedMps) < 1.4f
                val stalledByDropClutch = clutchEngage > 0.72f && abs(speedMps) < 1.6f && effectiveThrottle < (0.20f / car.stallForgiveness).coerceAtMost(0.35f)
                val stalledByBrake = inputs.brake > 0.45f && clutchEngage > 0.52f && abs(speedMps) < 1.2f
                val stalledByLowRpm = rpm < car.stallRpm && clutchEngage > 0.58f

                if (stallCooldownSec <= 0f && (stalledByHandbrake || stalledByDropClutch || stalledByBrake || stalledByLowRpm)) {
                    triggerStall(
                        reason = when {
                            stalledByHandbrake -> "Hbet l'Frein à main (P)!"
                            stalledByBrake -> "Wrek 3la Lombryaj mli t'frani!"
                            else -> "Khrej Lombryaj b chwiya m3a Ksiratour!"
                        },
                        onEvent = onEvent,
                    )
                }

                // Subtle fuel burn & warm engine temp
                fuelLevel = (fuelLevel - (0.000018f + effectiveThrottle * 0.000055f) * dt).coerceAtLeast(0.05f)
                val targetTemp = 88f + effectiveThrottle * 7f
                coolantTempC += (targetTemp - coolantTempC) * (0.08f * dt)
            }
        } else if (engineState == EngineState.OFF || engineState == EngineState.STALLED) {
            rpm += (0f - rpm) * (6f * dt).coerceAtMost(1f)
            // Engine compression braking if left in gear while stalled
            if (gear != Gear.N && clutchEngage > 0.3f) {
                driveForceN = -speedMps * 900f * clutchEngage
            }
        }

        // Brakes & Handbrake
        val brakeForceMax = 12800f
        val brakeDir = if (speedMps > 0.05f) -1f else if (speedMps < -0.05f) 1f else 0f
        val brakeForceN = inputs.brake.coerceIn(0f, 1f) * brakeForceMax * brakeDir
        val handbrakeForceN = if (inputs.handbrake) 10500f * brakeDir else 0f

        val netForceN = driveForceN + brakeForceN + handbrakeForceN - dragForce - rollingRes + (gravityAccel * car.massKg)
        val accelMps2 = netForceN / car.massKg
        val prevSpeed = speedMps
        speedMps += accelMps2 * dt

        // Hold stationary when stopped with brake/handbrake
        if (abs(speedMps) < 0.14f && abs(driveForceN) < (if (inputs.handbrake) 9500f else inputs.brake * 11500f)) {
            speedMps = 0f
        } else if ((prevSpeed > 0f && speedMps < 0f && inputs.brake > 0.2f) ||
            (prevSpeed < 0f && speedMps > 0f && inputs.brake > 0.2f)
        ) {
            speedMps = 0f
        }

        // Clamp top forward speed & reverse (marcharyal) speed
        val maxForwardMps = if (mode == GameMode.REVERSE_PARK) 10f else 62f // ~223 km/h
        val maxReverseMps = -11.5f // ~41 km/h reverse
        speedMps = speedMps.coerceIn(maxReverseMps, maxForwardMps)

        // Friendly reminder if pressing gas while handbrake is on
        if (inputs.handbrake && inputs.throttle > 0.28f && gear != Gear.N && clutchEngage > 0.2f && engineState == EngineState.RUNNING) {
            pushAlert("HANDBRAKE ON (P)", "Hbet l'Frein à main bach t7erek!", isDanger = false, durationMs = 1300L)
        }

        // Tire screech intensity (hard braking or spinning wheels)
        tireScreechIntensity = when {
            inputs.brake > 0.78f && abs(speedMps) > 8f -> ((inputs.brake - 0.72f) * 3.5f).coerceIn(0f, 1f)
            inputs.handbrake && abs(speedMps) > 5f -> 0.85f
            gear == Gear.G1 && inputs.throttle > 0.9f && clutchSlipRatio > 0.4f -> 0.5f
            else -> 0f
        }

        // Steering & lateral road motion
        val steerNorm = inputs.steering.coerceIn(-1f, 1f)
        val steerDirection = if (speedMps < -0.1f) -1f else 1f
        val speedSteerScale = (abs(speedMps) / 4.5f).coerceIn(0f, 1f) * (1f - (abs(speedMps) / 95f).coerceAtMost(0.45f))
        val lateralVelocity = steerNorm * 1.48f * speedSteerScale * steerDirection
        // Gentle centrifugal drift on fast curves
        val curveDrift = -roadCurve * (speedMps * speedMps) * 0.00052f
        carX = (carX + (lateralVelocity + curveDrift) * dt).coerceIn(-1.05f, 1.05f)

        // Road shoulder slowdown & warning rumble
        if (abs(carX) > 0.90f && abs(speedMps) > 4f) {
            speedMps *= (1f - 0.75f * dt)
            tireScreechIntensity = max(tireScreechIntensity, 0.35f)
        }

        // Advance world position
        val dz = speedMps * dt
        roadZ += dz
        odometerKm += abs(dz) / 1000f

        // Clamp reverse parking arena so user stays around the lot
        if (mode == GameMode.REVERSE_PARK) {
            roadZ = roadZ.coerceIn(-36f, 22f)
        }

        // Dynamic chassis roll & pitch for immersive cockpit & chase camera feel
        val targetRoll = (-steerNorm * (abs(speedMps) / 18f).coerceAtMost(1f) * 0.9f)
        val targetPitch = ((speedMps - prevSpeed) / dt * 0.04f).coerceIn(-1f, 1f)
        chassisRoll += (targetRoll - chassisRoll) * (8f * dt).coerceAtMost(1f)
        chassisPitch += (targetPitch - chassisPitch) * (7f * dt).coerceAtMost(1f)

        val currentSpeedKmh = abs(speedMps) * 3.6f
        if (currentSpeedKmh > topSpeedKmhReached) topSpeedKmhReached = currentSpeedKmh

        // Update traffic / cones / ultrasonic rear sensor
        if (mode == GameMode.REVERSE_PARK) {
            updateParkingSensors()
        } else {
            updateTraffic(dt, onEvent)
        }

        // Update drill/challenge progress
        updateDrillStatus(dt, inputs, onEvent)
    }

    private fun triggerStall(reason: String, onEvent: (AudioEvent) -> Unit) {
        engineState = EngineState.STALLED
        rpm = 0f
        stallCount += 1
        stallCooldownSec = 0.7f
        onEvent(AudioEvent.ENGINE_STALL)
        pushAlert("MOTOR TFA (STALLED)", "$reason · Wrek Lombryaj + START", isDanger = true, durationMs = 3800L)
    }

    private fun engineTorqueCurve(rpmVal: Float): Float {
        val ratio = (rpmVal / car.redlineRpm).coerceIn(0f, 1.2f)
        // Smooth realistic gasoline/diesel bell curve peaking around 55% of redline
        val peak = 0.55f
        val d = ratio - peak
        return (1.0f - d * d * 1.45f).coerceIn(0.45f, 1.05f)
    }

    private fun seedTraffic() {
        trafficCars.clear()
        val initialSlots = listOf(45f, 88f, 140f, 195f, 250f, -45f)
        initialSlots.forEachIndexed { idx, z ->
            val isOncoming = idx % 2 == 0
            val lane = if (isOncoming) -0.40f else 0.40f
            val speed = if (isOncoming) -(16f + Random.nextFloat() * 8f) else (13f + Random.nextFloat() * 9f)
            trafficCars += TrafficCar(
                id = nextEntityId++,
                roadZ = z,
                laneX = lane,
                speedMps = speed,
                color = trafficColors[idx % trafficColors.size],
            )
        }
    }

    private fun seedParkingCones() {
        cones.clear()
        // Rear bumper end-stop cones + left/right bay boundary cones
        val positions = listOf(
            // Rear wall behind parking bay (ultrasonic sensor triggers!)
            parkBayStartZ - 1.2f to (parkBayCenterX - 0.24f),
            parkBayStartZ - 1.2f to parkBayCenterX,
            parkBayStartZ - 1.2f to (parkBayCenterX + 0.24f),
            // Bay side walls
            parkBayStartZ + 2.5f to (parkBayCenterX - 0.30f),
            parkBayEndZ to (parkBayCenterX - 0.30f),
            parkBayStartZ + 2.5f to (parkBayCenterX + 0.30f),
            parkBayEndZ to (parkBayCenterX + 0.30f),
        )
        positions.forEach { (z, x) ->
            cones += ObstacleCone(id = nextEntityId++, roadZ = z, laneX = x)
        }
    }

    private fun updateParkingSensors() {
        var minDist = 99f
        cones.forEach { cone ->
            // Only measure objects behind the car (roadZ < car.roadZ)
            val dz = roadZ - cone.roadZ
            val dx = abs(carX - cone.laneX) * 6.0f
            if (dz > -0.5f && dz < 14f && dx < 2.2f) {
                val dist = max(0.15f, dz)
                if (dist < minDist) minDist = dist
            }
        }
        rearObstacleDistM = minDist
    }

    private fun updateTraffic(dt: Float, onEvent: (AudioEvent) -> Unit) {
        val iter = trafficCars.listIterator()
        var closestRear = 99f
        while (iter.hasNext()) {
            val t = iter.next()
            val newZ = t.roadZ + t.speedMps * dt
            val relZ = newZ - roadZ

            // Recycle cars far ahead or behind
            if (relZ > 320f || relZ < -90f) {
                val spawnAhead = speedMps >= -1f
                val isOncoming = Random.nextBoolean()
                val lane = if (isOncoming) -0.40f else 0.40f
                val newSpd = if (isOncoming) -(16f + Random.nextFloat() * 10f) else (14f + Random.nextFloat() * 9f)
                iter.set(
                    TrafficCar(
                        id = nextEntityId++,
                        roadZ = roadZ + if (spawnAhead) (200f + Random.nextFloat() * 110f) else -75f,
                        laneX = lane,
                        speedMps = newSpd,
                        color = trafficColors[Random.nextInt(trafficColors.size)],
                    ),
                )
                continue
            }

            // Simple braking light visual if same lane ahead and slow
            val isBraking = t.speedMps > 0f && relZ in 8f..45f && abs(t.laneX - carX) < 0.25f && speedMps > t.speedMps + 6f
            iter.set(t.copy(roadZ = newZ, isBraking = isBraking))

            // Track rear distance for reverse cam sensor
            if (relZ < 0f && relZ > -18f && abs(t.laneX - carX) < 0.34f) {
                closestRear = min(closestRear, abs(relZ))
            }

            // Soft collision bump
            if (bumpCooldownSec <= 0f && abs(relZ) < 4.0f && abs(t.laneX - carX) < 0.27f) {
                bumpCooldownSec = 1.1f
                speedMps *= -0.22f
                carX = (carX + if (carX >= t.laneX) 0.14f else -0.14f).coerceIn(-0.92f, 0.92f)
                onEvent(AudioEvent.BUMP)
                pushAlert("CONTACT!", "Chouf l'maraya ou l'distance!", isDanger = true, durationMs = 2000L)
            }
        }
        rearObstacleDistM = closestRear
    }

    private fun updateDrillStatus(dt: Float, inputs: ControlInputs, onEvent: (AudioEvent) -> Unit) {
        if (mode == GameMode.FREE_DRIVE || drillComplete) return
        drillTimerSec += dt

        when (mode) {
            GameMode.REVERSE_PARK -> {
                val inBayZ = roadZ in (parkBayStartZ + 0.3f)..(parkBayEndZ - 0.3f)
                val inBayX = abs(carX - parkBayCenterX) < 0.22f
                val isStopped = abs(speedMps) < 0.35f
                val progress = if (roadZ > parkBayStartZ) {
                    (1f - ((roadZ - parkBayEndZ + 4f) / 18f)).coerceIn(0f, 0.95f)
                } else {
                    0.95f
                }

                if (inBayZ && inBayX && isStopped) {
                    parkHoldSec += dt
                } else {
                    parkHoldSec = max(0f, parkHoldSec - dt * 1.5f)
                }

                val remaining = (roadZ - (parkBayStartZ + parkBayEndZ) * 0.5f).toInt()
                val label = when {
                    inBayZ && inBayX && isStopped -> "HOLD STOP ${(1f - parkHoldSec).coerceAtLeast(0f).format1()}s"
                    inBayZ && inBayX -> "IN BAY! STOP (LFRAN)"
                    remaining > 0 -> "BAY: ${remaining}m BEHIND"
                    else -> "PULL FORWARD"
                }

                if (parkHoldSec >= 0.85f) {
                    drillComplete = true
                    onEvent(AudioEvent.CHALLENGE_WIN)
                    val grade = when {
                        stallCount == 0 && grindCount == 0 -> "S"
                        stallCount <= 1 && grindCount <= 1 -> "A"
                        else -> "B"
                    }
                    drill = DrillStatus(
                        title = "Reverse Park (Marcharyal)",
                        instruction = "Perfect reverse park! Mezyan bezaf!",
                        targetLabel = "PARKED",
                        progress = 1f,
                        cleanShifts = cleanShiftCount,
                        stalls = stallCount,
                        grinds = grindCount,
                        elapsedSec = drillTimerSec,
                        isComplete = true,
                        grade = grade,
                    )
                } else {
                    drill = DrillStatus(
                        title = "Reverse Park (Marcharyal)",
                        instruction = when {
                            gear != Gear.R && !inBayZ -> "Hold Lombryaj, shift into R (Marcharyal) & reverse."
                            inBayZ && inBayX -> "Nice line! Hold Lfran (Brake) & pull P."
                            else -> "Use backup camera lines & keep distance > 1.2m."
                        },
                        targetLabel = label,
                        progress = if (parkHoldSec > 0f) 0.96f + parkHoldSec * 0.04f else progress,
                        cleanShifts = cleanShiftCount,
                        stalls = stallCount,
                        grinds = grindCount,
                        elapsedSec = drillTimerSec,
                    )
                }
            }

            GameMode.MANUAL_DRILLS -> {
                val speedKmh = abs(speedMps) * 3.6f
                when (drillStep) {
                    0 -> {
                        val prog = (speedKmh / 25f).coerceIn(0f, 1f)
                        if (speedKmh >= 24f && gear.isForward) {
                            drillStep = 1
                            pushAlert("STEP 1 DONE!", "Now shift smoothly into 2nd -> 3rd!", isDanger = false, durationMs = 2000L)
                            onEvent(AudioEvent.SHIFT_CLEAN)
                        }
                        drill = DrillStatus(
                            title = "Manual Driving Drill",
                            instruction = "Release (P), press Lombryaj, shift 1st & reach 25 km/h.",
                            targetLabel = "STEP 1/3 · ${speedKmh.toInt()}/25",
                            progress = prog * 0.33f,
                            cleanShifts = cleanShiftCount,
                            stalls = stallCount,
                            grinds = grindCount,
                            elapsedSec = drillTimerSec,
                        )
                    }
                    1 -> {
                        val prog = (highestGearReached / 3f).coerceIn(0f, 1f)
                        if (highestGearReached >= 3 && speedKmh >= 55f) {
                            drillStep = 2
                            pushAlert("STEP 2 DONE!", "Shift up & cruise smoothly at 85 km/h!", isDanger = false, durationMs = 2000L)
                            onEvent(AudioEvent.SHIFT_CLEAN)
                        }
                        drill = DrillStatus(
                            title = "Manual Driving Drill",
                            instruction = "Shift cleanly with Lombryaj to 3rd gear & reach 55 km/h.",
                            targetLabel = "STEP 2/3 · G$highestGearReached / G3",
                            progress = 0.33f + prog * 0.33f,
                            cleanShifts = cleanShiftCount,
                            stalls = stallCount,
                            grinds = grindCount,
                            elapsedSec = drillTimerSec,
                        )
                    }
                    else -> {
                        val prog = (speedKmh / 85f).coerceIn(0f, 1f)
                        if (speedKmh >= 85f) {
                            drillComplete = true
                            onEvent(AudioEvent.CHALLENGE_WIN)
                            val grade = when {
                                stallCount == 0 && grindCount == 0 -> "S"
                                stallCount <= 1 && grindCount <= 1 -> "A"
                                else -> "B"
                            }
                            drill = DrillStatus(
                                title = "Manual Driving Drill",
                                instruction = "Manual mastery complete! Bssa7a!",
                                targetLabel = "PASSED",
                                progress = 1f,
                                cleanShifts = cleanShiftCount,
                                stalls = stallCount,
                                grinds = grindCount,
                                elapsedSec = drillTimerSec,
                                isComplete = true,
                                grade = grade,
                            )
                        } else {
                            drill = DrillStatus(
                                title = "Manual Driving Drill",
                                instruction = "Use 3rd or 4th gear & reach 85 km/h.",
                                targetLabel = "STEP 3/3 · ${speedKmh.toInt()}/85",
                                progress = 0.66f + prog * 0.34f,
                                cleanShifts = cleanShiftCount,
                                stalls = stallCount,
                                grinds = grindCount,
                                elapsedSec = drillTimerSec,
                            )
                        }
                    }
                }
            }
            GameMode.FREE_DRIVE -> Unit
        }
    }

    private fun pushAlert(title: String, subtitle: String, isDanger: Boolean, durationMs: Long) {
        alert = DrivingAlert(
            title = title,
            subtitle = subtitle,
            isDanger = isDanger,
            expiresAtMs = System.currentTimeMillis() + durationMs,
        )
    }

    private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t.coerceIn(0f, 1f)
    private fun Float.format1(): String = "%.1f".format(this)
}
