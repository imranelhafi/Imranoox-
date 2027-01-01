package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.model.CameraMode
import com.example.model.GameMode
import com.example.model.GameUiState
import com.example.model.ObstacleCone
import com.example.model.RouteId
import com.example.model.TrafficCar
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private data class RoutePalette(
    val skyTop: Color,
    val skyMid: Color,
    val skyHorizon: Color,
    val sunColor: Color,
    val groundA: Color,
    val groundB: Color,
    val roadA: Color,
    val roadB: Color,
    val curbA: Color,
    val curbB: Color,
    val laneLine: Color,
    val mountainFar: Color,
    val mountainNear: Color,
    val snowCap: Color,
    val hasRain: Boolean,
)

private fun paletteFor(route: RouteId): RoutePalette = when (route) {
    RouteId.ATLAS_SUNSET -> RoutePalette(
        skyTop = Color(0xFF141B36),
        skyMid = Color(0xFF6B3249),
        skyHorizon = Color(0xFFF39C53),
        sunColor = Color(0xFFFFE599),
        groundA = Color(0xFF5A3728),
        groundB = Color(0xFF472A1E),
        roadA = Color(0xFF282B33),
        roadB = Color(0xFF20232A),
        curbA = Color(0xFFD64045),
        curbB = Color(0xFFE5DFD3),
        laneLine = Color(0xFFF6E7CB),
        mountainFar = Color(0xFF422841),
        mountainNear = Color(0xFF2F1D26),
        snowCap = Color(0xFFF3D5C1),
        hasRain = false,
    )
    RouteId.COASTAL_CORNICHE -> RoutePalette(
        skyTop = Color(0xFF10559A),
        skyMid = Color(0xFF3E97D1),
        skyHorizon = Color(0xFFB7E4F9),
        sunColor = Color(0xFFFFF8CC),
        groundA = Color(0xFF177E89),
        groundB = Color(0xFF136973),
        roadA = Color(0xFF363C45),
        roadB = Color(0xFF2E333B),
        curbA = Color(0xFFECEFF4),
        curbB = Color(0xFF1E88E5),
        laneLine = Color(0xFFFFFFFF),
        mountainFar = Color(0xFF4E89AE),
        mountainNear = Color(0xFF2C6E63),
        snowCap = Color(0xFFD8F3DC),
        hasRain = false,
    )
    RouteId.CITY_NIGHT -> RoutePalette(
        skyTop = Color(0xFF070A14),
        skyMid = Color(0xFF121A34),
        skyHorizon = Color(0xFF283053),
        sunColor = Color(0xFFDCE6FF),
        groundA = Color(0xFF0E131E),
        groundB = Color(0xFF0B0F18),
        roadA = Color(0xFF161A23),
        roadB = Color(0xFF10131A),
        curbA = Color(0xFFF59E0B),
        curbB = Color(0xFF242B3B),
        laneLine = Color(0xFF94A3B8),
        mountainFar = Color(0xFF10162B),
        mountainNear = Color(0xFF0A0F1F),
        snowCap = Color(0xFF334155),
        hasRain = true,
    )
}

@Composable
fun RoadAndCarRenderer(
    state: GameUiState,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f) return@Canvas

        val palette = paletteFor(state.selectedRoute)
        val horizonBase = when (state.cameraMode) {
            CameraMode.COCKPIT -> h * 0.44f
            CameraMode.HOOD -> h * 0.41f
            CameraMode.CHASE -> h * 0.37f
        }
        val horizonY = (horizonBase - state.roadSlope * h * 0.9f + state.chassisPitch * h * 0.03f)
            .coerceIn(h * 0.25f, h * 0.54f)

        rotate(degrees = state.chassisRoll * 1.4f, pivot = Offset(w * 0.5f, h * 0.5f)) {
            drawSkyAndSun(w, horizonY, palette, state.selectedRoute, state.roadCurve, state.carX)
            drawBackdrop(w, horizonY, palette, state.selectedRoute, state.roadCurve, state.roadZ)
            drawRoadSegments(w, h, horizonY, palette, state)

            if (state.headlightsOn) {
                drawHeadlightCones(w, h, horizonY, state.selectedRoute)
            }

            // Draw parking bay cones if in Reverse Park mode
            if (state.selectedMode == GameMode.REVERSE_PARK) {
                drawParkingCones(w, h, horizonY, state)
            }

            // Draw traffic cars back-to-front
            val visibleTraffic = state.traffic
                .mapNotNull { car ->
                    val relZ = car.roadZ - state.roadZ
                    if (relZ in 3f..210f) car to relZ else null
                }
                .sortedByDescending { it.second }
            visibleTraffic.forEach { (car, relZ) ->
                drawTrafficCar(w, h, horizonY, state, car, relZ, palette.hasRain)
            }

            // Speed rush lines above 100 km/h
            if (state.speedKmh > 95f) {
                drawSpeedLines(w, h, horizonY, state.speedKmh, state.roadZ)
            }

            // Rain streaks for City Night
            if (palette.hasRain) {
                drawRainStreaks(w, h, state.roadZ, state.wiperPhase)
            }

            // Camera overlays
            when (state.cameraMode) {
                CameraMode.COCKPIT -> {
                    drawCockpitFrame(w, h, state, palette)
                }
                CameraMode.HOOD -> {
                    drawHoodOverlay(w, h, state)
                }
                CameraMode.CHASE -> {
                    drawChasePlayerCar(w, h, state)
                }
            }
        }
    }
}

private fun DrawScope.drawSkyAndSun(
    w: Float,
    horizonY: Float,
    palette: RoutePalette,
    route: RouteId,
    roadCurve: Float,
    carX: Float,
) {
    drawRect(
        brush = Brush.verticalGradient(
            0f to palette.skyTop,
            0.55f to palette.skyMid,
            1f to palette.skyHorizon,
            startY = 0f,
            endY = horizonY + 12f,
        ),
        topLeft = Offset.Zero,
        size = Size(w, horizonY + 16f),
    )

    // Atmospheric sun / moon halo
    val sunX = w * (if (route == RouteId.ATLAS_SUNSET) 0.62f else 0.72f) - roadCurve * w * 0.14f - carX * 14f
    val sunY = horizonY * (if (route == RouteId.CITY_NIGHT) 0.36f else 0.78f)
    val haloRadius = if (route == RouteId.CITY_NIGHT) w * 0.18f else w * 0.36f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                palette.sunColor.copy(alpha = if (route == RouteId.CITY_NIGHT) 0.25f else 0.55f),
                palette.skyHorizon.copy(alpha = 0.22f),
                Color.Transparent,
            ),
            center = Offset(sunX, sunY),
            radius = haloRadius,
        ),
        radius = haloRadius,
        center = Offset(sunX, sunY),
    )

    val diskRadius = if (route == RouteId.CITY_NIGHT) w * 0.042f else w * 0.068f
    drawCircle(
        color = palette.sunColor.copy(alpha = 0.92f),
        radius = diskRadius,
        center = Offset(sunX, sunY),
    )

    // Soft layered clouds for sunset / coastal
    if (route != RouteId.CITY_NIGHT) {
        val cloudColor = Color.White.copy(alpha = if (route == RouteId.ATLAS_SUNSET) 0.14f else 0.32f)
        for (i in 0..4) {
            val cx = ((i * w * 0.28f - roadCurve * 80f) + w * 2f) % (w * 1.3f) - w * 0.15f
            val cy = horizonY * (0.26f + (i % 3) * 0.14f)
            drawRoundRect(
                color = cloudColor,
                topLeft = Offset(cx, cy),
                size = Size(w * 0.24f, 14f + (i % 2) * 8f),
                cornerRadius = CornerRadius(12f, 12f),
            )
        }
    } else {
        // Subtle stars on City Night zenith
        for (i in 0..22) {
            val sx = ((i * 97 + 31) % 100) / 100f * w
            val sy = ((i * 53 + 17) % 100) / 100f * horizonY * 0.65f
            drawCircle(
                color = Color.White.copy(alpha = 0.25f + (i % 3) * 0.15f),
                radius = 1.2f + (i % 2) * 0.8f,
                center = Offset(sx, sy),
            )
        }
    }
}

private fun DrawScope.drawBackdrop(
    w: Float,
    horizonY: Float,
    palette: RoutePalette,
    route: RouteId,
    roadCurve: Float,
    roadZ: Float,
) {
    val shiftFar = -roadCurve * 55f
    val shiftNear = -roadCurve * 95f

    if (route == RouteId.CITY_NIGHT) {
        // Layered neon city skyline with glowing windows
        val farPath = Path().apply {
            moveTo(0f, horizonY + 4f)
            var x = -60f + (shiftFar % 120f)
            var idx = 0
            while (x < w + 120f) {
                val bw = 38f + (idx % 3) * 18f
                val bh = 36f + ((idx * 37) % 68).toFloat()
                lineTo(x, horizonY - bh)
                lineTo(x + bw, horizonY - bh)
                lineTo(x + bw, horizonY + 4f)
                x += bw + 6f
                idx++
            }
            lineTo(w, horizonY + 4f)
            close()
        }
        drawPath(farPath, color = palette.mountainFar)

        // Glowing skyline windows
        var wx = -30f + (shiftNear % 90f)
        var bIdx = 0
        while (wx < w + 60f) {
            val bw = 42f + (bIdx % 3) * 16f
            val bh = 28f + ((bIdx * 43) % 74).toFloat()
            drawRect(
                color = palette.mountainNear,
                topLeft = Offset(wx, horizonY - bh),
                size = Size(bw, bh + 4f),
            )
            // Warm/cyan window strips
            val cols = (bw / 10f).toInt()
            val rows = (bh / 12f).toInt()
            for (r in 1 until rows) {
                for (c in 0 until cols) {
                    if ((r * 7 + c * 13 + bIdx * 3) % 4 != 0) {
                        val litColor = if ((r + bIdx) % 5 == 0) {
                            Color(0xFF38BDF8).copy(alpha = 0.52f)
                        } else {
                            Color(0xFFFBBF24).copy(alpha = 0.45f)
                        }
                        drawRect(
                            color = litColor,
                            topLeft = Offset(wx + 4f + c * 9f, horizonY - bh + r * 11f),
                            size = Size(4.5f, 5f),
                        )
                    }
                }
            }
            wx += bw + 12f
            bIdx++
        }
        return
    }

    // Mountain / cliff silhouettes for Atlas Sunset & Coastal Corniche
    val farMountain = Path().apply {
        moveTo(-40f, horizonY + 6f)
        val steps = 12
        for (i in 0..steps) {
            val t = i.toFloat() / steps
            val x = t * (w + 80f) - 40f
            val peak = sin(t * PI * 3.8 + 0.6 + shiftFar * 0.01).toFloat() * 0.5f + 0.5f
            val sharp = sin(t * PI * 7.5 + shiftFar * 0.012).toFloat() * 0.25f
            val height = if (route == RouteId.ATLAS_SUNSET) {
                horizonY * (0.18f + (peak + sharp).coerceIn(0f, 1.1f) * 0.36f)
            } else {
                // Shimmering flat sea horizon on left, coastal hills on right
                if (t < 0.48f) 4f else horizonY * (0.10f + peak * 0.22f)
            }
            lineTo(x, horizonY - height)
        }
        lineTo(w + 40f, horizonY + 6f)
        close()
    }
    drawPath(farMountain, color = palette.mountainFar)

    // Snow caps along Atlas ridges
    if (route == RouteId.ATLAS_SUNSET) {
        val snowRidge = Path().apply {
            moveTo(-40f, horizonY - horizonY * 0.25f)
            for (i in 0..10) {
                val t = i / 10f
                val x = t * (w + 80f) - 40f
                val p = sin(t * PI * 3.8 + 0.6 + shiftFar * 0.01).toFloat() * 0.5f + 0.5f
                if (p > 0.62f) {
                    val y = horizonY - horizonY * (0.18f + p * 0.36f)
                    drawPath(
                        Path().apply {
                            moveTo(x, y)
                            lineTo(x - 18f, y + 18f)
                            lineTo(x - 4f, y + 14f)
                            lineTo(x + 12f, y + 20f)
                            close()
                        },
                        color = palette.snowCap.copy(alpha = 0.42f),
                    )
                }
            }
        }
        snowRidge.close()
    }

    // Near foothills / coast cliffs
    val nearHills = Path().apply {
        moveTo(-40f, horizonY + 8f)
        val steps = 10
        for (i in 0..steps) {
            val t = i.toFloat() / steps
            val x = t * (w + 80f) - 40f
            val hMul = if (route == RouteId.COASTAL_CORNICHE && t < 0.45f) {
                0f
            } else {
                0.08f + (sin(t * PI * 2.9 + shiftNear * 0.018).toFloat() * 0.5f + 0.5f) * 0.16f
            }
            lineTo(x, horizonY - horizonY * hMul)
        }
        lineTo(w + 40f, horizonY + 8f)
        close()
    }
    drawPath(nearHills, color = palette.mountainNear)

    // Ocean shimmer stripe for Coastal Corniche
    if (route == RouteId.COASTAL_CORNICHE) {
        val shimmer = (sin(roadZ * 0.15) * 8f).toFloat()
        for (i in 0..5) {
            val sy = horizonY + 8f + i * 7f
            drawLine(
                color = Color.White.copy(alpha = 0.25f - i * 0.03f),
                start = Offset(12f + shimmer * (i % 2), sy),
                end = Offset(w * 0.36f - i * 16f, sy),
                strokeWidth = 2f,
            )
        }
    }
}

private fun DrawScope.drawRoadSegments(
    w: Float,
    h: Float,
    horizonY: Float,
    palette: RoutePalette,
    state: GameUiState,
) {
    val roadHeight = h - horizonY
    val segments = 54
    val baseRoadHalfWidth = w * 0.72f
    val cameraOffsetX = state.carX
    val zScroll = state.roadZ

    var prevY = h
    var prevHalfW = baseRoadHalfWidth
    var prevCenterX = w * 0.5f - cameraOffsetX * prevHalfW * 0.78f

    for (i in 1..segments) {
        val tFar = i.toFloat() / segments
        // Nonlinear perspective depth curve
        val depth = 1f - (1f - tFar) * (1f - tFar)
        val y = h - roadHeight * depth
        val perspScale = (1f - depth).coerceAtLeast(0.035f)
        val worldDist = 4.5f / perspScale
        val sampleZ = zScroll + worldDist

        val stripe = ((sampleZ / 4.2f).toInt() and 1) == 0
        val halfW = baseRoadHalfWidth * perspScale
        val curveShift = state.roadCurve * w * 0.30f * (depth * depth)
        val centerX = w * 0.5f + curveShift - cameraOffsetX * halfW * 0.78f

        // Ground strip
        drawRect(
            color = if (stripe) palette.groundA else palette.groundB,
            topLeft = Offset(0f, y),
            size = Size(w, (prevY - y) + 1.5f),
        )

        // Asphalt quad
        val roadPath = Path().apply {
            moveTo(prevCenterX - prevHalfW, prevY + 1f)
            lineTo(prevCenterX + prevHalfW, prevY + 1f)
            lineTo(centerX + halfW, y)
            lineTo(centerX - halfW, y)
            close()
        }
        drawPath(roadPath, color = if (stripe) palette.roadA else palette.roadB)

        // Subtle wet specular sheen on City Night
        if (palette.hasRain) {
            val sheenPath = Path().apply {
                moveTo(prevCenterX - prevHalfW * 0.25f, prevY + 1f)
                lineTo(prevCenterX + prevHalfW * 0.25f, prevY + 1f)
                lineTo(centerX + halfW * 0.22f, y)
                lineTo(centerX - halfW * 0.22f, y)
                close()
            }
            drawPath(
                sheenPath,
                color = (if (stripe) Color(0xFF38BDF8) else Color(0xFFF59E0B)).copy(alpha = 0.04f),
            )
        }

        // Rumble curbs (left & right)
        val curbPrev = prevHalfW * 0.075f
        val curbNow = halfW * 0.075f
        val curbColor = if (stripe) palette.curbA else palette.curbB
        drawPath(
            Path().apply {
                moveTo(prevCenterX - prevHalfW - curbPrev, prevY + 1f)
                lineTo(prevCenterX - prevHalfW, prevY + 1f)
                lineTo(centerX - halfW, y)
                lineTo(centerX - halfW - curbNow, y)
                close()
            },
            color = curbColor,
        )
        drawPath(
            Path().apply {
                moveTo(prevCenterX + prevHalfW, prevY + 1f)
                lineTo(prevCenterX + prevHalfW + curbPrev, prevY + 1f)
                lineTo(centerX + halfW + curbNow, y)
                lineTo(centerX + halfW, y)
                close()
            },
            color = curbColor,
        )

        // Solid outer lane edges
        val edgeW = (2.5f * perspScale).coerceAtLeast(1f)
        drawLine(
            color = palette.laneLine.copy(alpha = 0.72f),
            start = Offset(prevCenterX - prevHalfW * 0.90f, prevY),
            end = Offset(centerX - halfW * 0.90f, y),
            strokeWidth = edgeW,
        )
        drawLine(
            color = palette.laneLine.copy(alpha = 0.72f),
            start = Offset(prevCenterX + prevHalfW * 0.90f, prevY),
            end = Offset(centerX + halfW * 0.90f, y),
            strokeWidth = edgeW,
        )

        // Dashed center divider line
        if (stripe) {
            drawLine(
                color = if (state.selectedRoute == RouteId.ATLAS_SUNSET) {
                    Color(0xFFF59E0B).copy(alpha = 0.92f)
                } else {
                    palette.laneLine.copy(alpha = 0.88f)
                },
                start = Offset(prevCenterX, prevY),
                end = Offset(centerX, y),
                strokeWidth = (5f * perspScale).coerceAtLeast(1f),
            )
        }

        // Parking Bay visual target lines (Reverse Park / Marcharyal mode)
        if (state.selectedMode == GameMode.REVERSE_PARK) {
            if (sampleZ in state.parkBayStartZ..state.parkBayEndZ) {
                val bayL = state.parkBayCenterX - 0.28f
                val bayR = state.parkBayCenterX + 0.28f
                drawPath(
                    Path().apply {
                        moveTo(prevCenterX + bayL * prevHalfW, prevY)
                        lineTo(prevCenterX + bayR * prevHalfW, prevY)
                        lineTo(centerX + bayR * halfW, y)
                        lineTo(centerX + bayL * halfW, y)
                        close()
                    },
                    color = Color(0xFF22C55E).copy(alpha = 0.26f),
                )
            }
        }

        // Roadside trees / streetlights spaced along segments
        val propIndex = ((sampleZ / 16f).toInt())
        val nearPropEdge = abs((sampleZ % 16f + 16f) % 16f) < 1.9f
        if (nearPropEdge && perspScale > 0.08f && perspScale < 0.88f) {
            drawRoadsideProp(centerX - halfW * 1.24f, y, perspScale, state.selectedRoute, isLeft = true, propIndex)
            drawRoadsideProp(centerX + halfW * 1.24f, y, perspScale, state.selectedRoute, isLeft = false, propIndex)
        }

        prevY = y
        prevHalfW = halfW
        prevCenterX = centerX
    }

    // Horizon atmospheric haze blending road into distance seamlessly
    drawRect(
        brush = Brush.verticalGradient(
            0f to palette.skyHorizon.copy(alpha = 0.48f),
            1f to Color.Transparent,
            startY = horizonY - 4f,
            endY = horizonY + roadHeight * 0.24f,
        ),
        topLeft = Offset(0f, horizonY - 4f),
        size = Size(w, roadHeight * 0.26f),
    )
}

private fun DrawScope.drawRoadsideProp(
    x: Float,
    groundY: Float,
    scale: Float,
    route: RouteId,
    isLeft: Boolean,
    seed: Int,
) {
    when (route) {
        RouteId.CITY_NIGHT -> {
            // Modern streetlight pole + warm glow pool
            val poleH = 128f * scale
            val poleW = (4.5f * scale).coerceAtLeast(1.5f)
            val armDir = if (isLeft) 1f else -1f
            drawLine(
                color = Color(0xFF334155),
                start = Offset(x, groundY),
                end = Offset(x, groundY - poleH),
                strokeWidth = poleW,
            )
            drawLine(
                color = Color(0xFF475569),
                start = Offset(x, groundY - poleH),
                end = Offset(x + armDir * 32f * scale, groundY - poleH + 6f * scale),
                strokeWidth = poleW * 0.8f,
            )
            val lampX = x + armDir * 32f * scale
            val lampY = groundY - poleH + 8f * scale
            val glowR = 34f * scale
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFD166).copy(alpha = 0.72f), Color.Transparent),
                    center = Offset(lampX, lampY),
                    radius = glowR,
                ),
                radius = glowR,
                center = Offset(lampX, lampY),
            )
            drawCircle(
                color = Color(0xFFFFF3B0),
                radius = (4.5f * scale).coerceAtLeast(1.5f),
                center = Offset(lampX, lampY),
            )
        }
        RouteId.COASTAL_CORNICHE -> {
            // Palm tree swaying slightly
            val trunkH = 108f * scale
            val sway = if (isLeft) -12f * scale else 12f * scale
            val topX = x + sway
            val topY = groundY - trunkH
            drawLine(
                color = Color(0xFF5D4037),
                start = Offset(x, groundY),
                end = Offset(topX, topY),
                strokeWidth = (8f * scale).coerceAtLeast(2f),
                cap = StrokeCap.Round,
            )
            for (k in 0..4) {
                val angle = (k * 72f + (seed % 3) * 15f) * PI / 180.0
                val fx = topX + (cos(angle) * 38f * scale).toFloat()
                val fy = topY + (sin(angle) * 18f * scale).toFloat() + 10f * scale
                drawLine(
                    color = Color(0xFF1B5E20),
                    start = Offset(topX, topY),
                    end = Offset(fx, fy),
                    strokeWidth = (6f * scale).coerceAtLeast(1.8f),
                    cap = StrokeCap.Round,
                )
            }
        }
        RouteId.ATLAS_SUNSET -> {
            // Moroccan cypress & kilometer post alternating
            if (seed % 2 == 0) {
                val treeH = 104f * scale
                val treeW = 28f * scale
                drawLine(
                    color = Color(0xFF3E2723),
                    start = Offset(x, groundY),
                    end = Offset(x, groundY - 22f * scale),
                    strokeWidth = (6f * scale).coerceAtLeast(1.5f),
                )
                drawOval(
                    color = Color(0xFF283618),
                    topLeft = Offset(x - treeW * 0.5f, groundY - treeH),
                    size = Size(treeW, treeH * 0.85f),
                )
            } else {
                // Orange highway reflector post
                val postH = 26f * scale
                val postW = (5f * scale).coerceAtLeast(1.8f)
                drawRect(
                    color = Color(0xFFE2E8F0),
                    topLeft = Offset(x - postW * 0.5f, groundY - postH),
                    size = Size(postW, postH),
                )
                drawRect(
                    color = Color(0xFFF97316),
                    topLeft = Offset(x - postW * 0.5f, groundY - postH + 4f * scale),
                    size = Size(postW, 5f * scale),
                )
            }
        }
    }
}

private fun DrawScope.drawHeadlightCones(
    w: Float,
    h: Float,
    horizonY: Float,
    route: RouteId,
) {
    val alpha = if (route == RouteId.CITY_NIGHT) 0.16f else 0.06f
    val leftCone = Path().apply {
        moveTo(w * 0.14f, h * 0.96f)
        lineTo(w * 0.34f, h * 0.96f)
        lineTo(w * 0.49f, horizonY + 8f)
        lineTo(w * 0.35f, horizonY + 8f)
        close()
    }
    val rightCone = Path().apply {
        moveTo(w * 0.66f, h * 0.96f)
        lineTo(w * 0.86f, h * 0.96f)
        lineTo(w * 0.65f, horizonY + 8f)
        lineTo(w * 0.51f, horizonY + 8f)
        close()
    }
    val beamBrush = Brush.verticalGradient(
        colors = listOf(Color.Transparent, Color(0xFFFFF8DC).copy(alpha = alpha)),
        startY = horizonY,
        endY = h,
    )
    drawPath(leftCone, brush = beamBrush)
    drawPath(rightCone, brush = beamBrush)
}

private fun DrawScope.projectPoint(
    w: Float,
    h: Float,
    horizonY: Float,
    state: GameUiState,
    relZ: Float,
    laneX: Float,
): Triple<Float, Float, Float> {
    val perspScale = (4.5f / relZ.coerceAtLeast(1.8f)).coerceIn(0.02f, 1.3f)
    val depth = (1f - perspScale).coerceIn(0f, 1f)
    val y = h - (h - horizonY) * depth
    val halfW = w * 0.72f * perspScale
    val curveShift = state.roadCurve * w * 0.30f * (depth * depth)
    val centerX = w * 0.5f + curveShift - state.carX * halfW * 0.78f
    return Triple(centerX + laneX * halfW, y, perspScale)
}

private fun DrawScope.drawTrafficCar(
    w: Float,
    h: Float,
    horizonY: Float,
    state: GameUiState,
    car: TrafficCar,
    relZ: Float,
    isNight: Boolean,
) {
    val (cx, y, scale) = projectPoint(w, h, horizonY, state, relZ, car.laneX)
    val carW = w * 0.24f * scale
    val carH = carW * 0.62f
    if (carW < 4f) return

    val isOncoming = car.speedMps < 0f
    // Soft ground contact shadow
    drawOval(
        color = Color.Black.copy(alpha = 0.42f),
        topLeft = Offset(cx - carW * 0.56f, y - carH * 0.08f),
        size = Size(carW * 1.12f, carH * 0.22f),
    )

    // Tires
    val tireW = carW * 0.16f
    val tireH = carH * 0.24f
    drawRoundRect(
        color = Color(0xFF0E1117),
        topLeft = Offset(cx - carW * 0.48f, y - tireH * 0.85f),
        size = Size(tireW, tireH),
        cornerRadius = CornerRadius(3f * scale, 3f * scale),
    )
    drawRoundRect(
        color = Color(0xFF0E1117),
        topLeft = Offset(cx + carW * 0.32f, y - tireH * 0.85f),
        size = Size(tireW, tireH),
        cornerRadius = CornerRadius(3f * scale, 3f * scale),
    )

    // Lower body chassis
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(car.color.copy(alpha = 1f), Color(0xFF0F172A)),
            startY = y - carH * 0.68f,
            endY = y - carH * 0.06f,
        ),
        topLeft = Offset(cx - carW * 0.5f, y - carH * 0.68f),
        size = Size(carW, carH * 0.56f),
        cornerRadius = CornerRadius(8f * scale, 8f * scale),
    )

    // Upper cabin + glass
    val cabinPath = Path().apply {
        moveTo(cx - carW * 0.40f, y - carH * 0.66f)
        lineTo(cx - carW * 0.28f, y - carH * 1.02f)
        lineTo(cx + carW * 0.28f, y - carH * 1.02f)
        lineTo(cx + carW * 0.40f, y - carH * 0.66f)
        close()
    }
    drawPath(cabinPath, color = car.color)

    val glassPath = Path().apply {
        moveTo(cx - carW * 0.33f, y - carH * 0.68f)
        lineTo(cx - carW * 0.23f, y - carH * 0.94f)
        lineTo(cx + carW * 0.23f, y - carH * 0.94f)
        lineTo(cx + carW * 0.33f, y - carH * 0.68f)
        close()
    }
    drawPath(
        glassPath,
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF1E293B), Color(0xFF475569).copy(alpha = 0.7f)),
            startY = y - carH * 0.94f,
            endY = y - carH * 0.68f,
        ),
    )

    // Headlights (oncoming) OR Brake/Taillights (same direction)
    val lightW = carW * 0.22f
    val lightH = (carH * 0.14f).coerceAtLeast(2.2f)
    val lightY = y - carH * 0.45f
    if (isOncoming) {
        val headlightColor = Color(0xFFFFF8DC)
        drawRoundRect(headlightColor, Offset(cx - carW * 0.44f, lightY), Size(lightW, lightH), CornerRadius(3f, 3f))
        drawRoundRect(headlightColor, Offset(cx + carW * 0.22f, lightY), Size(lightW, lightH), CornerRadius(3f, 3f))
        if (isNight) {
            drawCircle(
                Color(0xFFFFF8DC).copy(alpha = 0.38f),
                radius = carW * 0.24f,
                center = Offset(cx - carW * 0.33f, lightY + lightH * 0.5f),
            )
            drawCircle(
                Color(0xFFFFF8DC).copy(alpha = 0.38f),
                radius = carW * 0.24f,
                center = Offset(cx + carW * 0.33f, lightY + lightH * 0.5f),
            )
        }
    } else {
        val tailColor = if (car.isBraking) Color(0xFFFF2A3B) else Color(0xFFDC2626)
        drawRoundRect(tailColor, Offset(cx - carW * 0.44f, lightY), Size(lightW, lightH), CornerRadius(3f, 3f))
        drawRoundRect(tailColor, Offset(cx + carW * 0.22f, lightY), Size(lightW, lightH), CornerRadius(3f, 3f))
        if (isNight || car.isBraking) {
            drawCircle(
                tailColor.copy(alpha = if (car.isBraking) 0.48f else 0.26f),
                radius = carW * 0.18f,
                center = Offset(cx - carW * 0.33f, lightY + lightH * 0.5f),
            )
            drawCircle(
                tailColor.copy(alpha = if (car.isBraking) 0.48f else 0.26f),
                radius = carW * 0.18f,
                center = Offset(cx + carW * 0.33f, lightY + lightH * 0.5f),
            )
        }
    }
}

private fun DrawScope.drawParkingCones(
    w: Float,
    h: Float,
    horizonY: Float,
    state: GameUiState,
) {
    state.cones
        .mapNotNull { cone ->
            val relZ = cone.roadZ - state.roadZ
            if (relZ in 2f..85f) cone to relZ else null
        }
        .sortedByDescending { it.second }
        .forEach { (cone: ObstacleCone, relZ) ->
            val (cx, y, scale) = projectPoint(w, h, horizonY, state, relZ, cone.laneX)
            val cw = 22f * scale
            val ch = 30f * scale
            if (cw < 3f) return@forEach
            drawRect(Color(0xFF1F2937), Offset(cx - cw * 0.6f, y - 4f * scale), Size(cw * 1.2f, 4f * scale))
            drawPath(
                Path().apply {
                    moveTo(cx - cw * 0.45f, y - 3f * scale)
                    lineTo(cx, y - ch)
                    lineTo(cx + cw * 0.45f, y - 3f * scale)
                    close()
                },
                color = Color(0xFFF97316),
            )
            drawLine(
                color = Color.White,
                start = Offset(cx - cw * 0.22f, y - ch * 0.52f),
                end = Offset(cx + cw * 0.22f, y - ch * 0.52f),
                strokeWidth = (4f * scale).coerceAtLeast(1.2f),
            )
        }
}

private fun DrawScope.drawSpeedLines(
    w: Float,
    h: Float,
    horizonY: Float,
    speedKmh: Float,
    roadZ: Float,
) {
    val intensity = ((speedKmh - 95f) / 100f).coerceIn(0f, 0.7f)
    for (i in 0..9) {
        val side = if (i % 2 == 0) 0f else w
        val seed = ((i * 73 + (roadZ * 4f).toInt()) % 100) / 100f
        val y = horizonY + seed * (h - horizonY) * 0.85f
        val len = 30f + intensity * 65f
        drawLine(
            color = Color.White.copy(alpha = 0.22f * intensity),
            start = Offset(side, y),
            end = Offset(if (side == 0f) len else w - len, y + 6f),
            strokeWidth = 2f,
        )
    }
}

private fun DrawScope.drawRainStreaks(
    w: Float,
    h: Float,
    roadZ: Float,
    wiperPhase: Float,
) {
    val offset = (roadZ * 9f) % 40f
    for (i in 0..32) {
        val rx = ((i * 61 + offset.toInt() * 7) % 100) / 100f * w
        val ry = ((i * 89 + offset.toInt() * 17) % 100) / 100f * h
        drawLine(
            color = Color(0xFFA8DADC).copy(alpha = 0.24f),
            start = Offset(rx, ry),
            end = Offset(rx - 5f, ry + 18f),
            strokeWidth = 1.2f,
        )
    }
    // Animated sweeping windshield wiper blades
    val sweep = abs(wiperPhase - 1f) // 0..1..0
    val angle = -18f - sweep * 112f
    val rad = angle * PI / 180.0
    val pivotL = Offset(w * 0.26f, h * 0.99f)
    val pivotR = Offset(w * 0.68f, h * 0.99f)
    val bladeLen = h * 0.42f
    drawLine(
        color = Color(0xFF0A0D12),
        start = pivotL,
        end = Offset(pivotL.x + (cos(rad) * bladeLen).toFloat(), pivotL.y + (sin(rad) * bladeLen).toFloat()),
        strokeWidth = 5f,
        cap = StrokeCap.Round,
    )
    drawLine(
        color = Color(0xFF0A0D12),
        start = pivotR,
        end = Offset(pivotR.x + (cos(rad) * bladeLen).toFloat(), pivotR.y + (sin(rad) * bladeLen).toFloat()),
        strokeWidth = 5f,
        cap = StrokeCap.Round,
    )
}

private fun DrawScope.drawCockpitFrame(
    w: Float,
    h: Float,
    state: GameUiState,
    palette: RoutePalette,
) {
    // Sleek A-pillars framing the windshield
    drawPath(
        Path().apply {
            moveTo(0f, 0f)
            lineTo(w * 0.09f, 0f)
            lineTo(w * 0.025f, h * 0.90f)
            lineTo(0f, h)
            close()
        },
        color = Color(0xFF0E1117),
    )
    drawPath(
        Path().apply {
            moveTo(w, 0f)
            lineTo(w * 0.91f, 0f)
            lineTo(w * 0.975f, h * 0.90f)
            lineTo(w, h)
            close()
        },
        color = Color(0xFF0E1117),
    )

    // Subtle hood peek at bottom edge
    val hoodTop = h * 0.88f
    drawPath(
        Path().apply {
            moveTo(0f, h)
            lineTo(w * 0.16f, hoodTop)
            lineTo(w * 0.84f, hoodTop)
            lineTo(w, h)
            close()
        },
        brush = Brush.verticalGradient(
            colors = listOf(state.selectedCar.bodyColor, Color(0xFF0F131A)),
            startY = hoodTop,
            endY = h,
        ),
    )
    drawLine(
        color = Color.White.copy(alpha = 0.25f),
        start = Offset(w * 0.20f, hoodTop + 1.5f),
        end = Offset(w * 0.80f, hoodTop + 1.5f),
        strokeWidth = 2f,
    )

    // Leather-stitched dashboard lip
    drawPath(
        Path().apply {
            moveTo(0f, h)
            lineTo(0f, h * 0.93f)
            quadraticTo(w * 0.5f, h * 0.89f, w, h * 0.93f)
            lineTo(w, h)
            close()
        },
        color = Color(0xFF101319),
    )

    // Authentic interior Rear-View Mirror at top center
    val mirrorW = (w * 0.28f).coerceIn(110f, 180f)
    val mirrorH = (h * 0.13f).coerceIn(32f, 48f)
    val mirrorLeft = (w - mirrorW) * 0.5f
    val mirrorTop = h * 0.03f

    // Mirror stalk
    drawLine(
        color = Color(0xFF0C0F15),
        start = Offset(w * 0.5f, 0f),
        end = Offset(w * 0.5f, mirrorTop + 4f),
        strokeWidth = 8f,
    )
    // Mirror bezel
    drawRoundRect(
        color = Color(0xFF161B26),
        topLeft = Offset(mirrorLeft - 3f, mirrorTop - 3f),
        size = Size(mirrorW + 6f, mirrorH + 6f),
        cornerRadius = CornerRadius(10f, 10f),
    )
    // Mirror glass reflecting sky + road behind
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(palette.skyMid, palette.skyHorizon, palette.roadA),
            startY = mirrorTop,
            endY = mirrorTop + mirrorH,
        ),
        topLeft = Offset(mirrorLeft, mirrorTop),
        size = Size(mirrorW, mirrorH),
        cornerRadius = CornerRadius(8f, 8f),
    )
    // Reflected road behind in mirror
    drawPath(
        Path().apply {
            moveTo(mirrorLeft + mirrorW * 0.42f, mirrorTop + mirrorH * 0.52f)
            lineTo(mirrorLeft + mirrorW * 0.58f, mirrorTop + mirrorH * 0.52f)
            lineTo(mirrorLeft + mirrorW * 0.85f, mirrorTop + mirrorH)
            lineTo(mirrorLeft + mirrorW * 0.15f, mirrorTop + mirrorH)
            close()
        },
        color = palette.roadB,
    )
    // Reflected center dashed stripe
    drawLine(
        color = palette.laneLine.copy(alpha = 0.7f),
        start = Offset(mirrorLeft + mirrorW * 0.5f, mirrorTop + mirrorH * 0.55f),
        end = Offset(mirrorLeft + mirrorW * 0.5f, mirrorTop + mirrorH),
        strokeWidth = 1.6f,
    )
    // Show rear traffic lights inside the mirror if a car is behind!
    state.traffic.firstOrNull { (it.roadZ - state.roadZ) in -38f..-3f }?.let {
        drawCircle(
            color = Color(0xFFFFF3B0),
            radius = 3.5f,
            center = Offset(mirrorLeft + mirrorW * 0.44f, mirrorTop + mirrorH * 0.72f),
        )
        drawCircle(
            color = Color(0xFFFFF3B0),
            radius = 3.5f,
            center = Offset(mirrorLeft + mirrorW * 0.56f, mirrorTop + mirrorH * 0.72f),
        )
    }
    drawRoundRect(
        color = Color(0xFF334155),
        topLeft = Offset(mirrorLeft - 3f, mirrorTop - 3f),
        size = Size(mirrorW + 6f, mirrorH + 6f),
        cornerRadius = CornerRadius(10f, 10f),
        style = Stroke(width = 1.8f),
    )
}

private fun DrawScope.drawHoodOverlay(w: Float, h: Float, state: GameUiState) {
    val hoodTop = h * 0.74f
    val hoodPath = Path().apply {
        moveTo(w * 0.08f, h)
        lineTo(w * 0.24f, hoodTop)
        quadraticTo(w * 0.5f, hoodTop - 8f, w * 0.76f, hoodTop)
        lineTo(w * 0.92f, h)
        close()
    }
    drawPath(
        hoodPath,
        brush = Brush.verticalGradient(
            colors = listOf(state.selectedCar.bodyAccent, state.selectedCar.bodyColor, Color(0xFF1A1E26)),
            startY = hoodTop,
            endY = h,
        ),
    )
    // Sculpted center hood creases catching light
    drawLine(
        color = Color.White.copy(alpha = 0.26f),
        start = Offset(w * 0.34f, hoodTop + 4f),
        end = Offset(w * 0.28f, h),
        strokeWidth = 2.5f,
    )
    drawLine(
        color = Color.White.copy(alpha = 0.26f),
        start = Offset(w * 0.66f, hoodTop + 4f),
        end = Offset(w * 0.72f, h),
        strokeWidth = 2.5f,
    )
}

private fun DrawScope.drawChasePlayerCar(w: Float, h: Float, state: GameUiState) {
    val cx = w * 0.5f + state.steeringInput * 12f
    val baseY = h * 0.90f
    val carW = (w * 0.42f).coerceIn(140f, 240f)
    val carH = carW * 0.56f

    // Ground shadow
    drawOval(
        color = Color.Black.copy(alpha = 0.55f),
        topLeft = Offset(cx - carW * 0.58f, baseY - carH * 0.14f),
        size = Size(carW * 1.16f, carH * 0.30f),
    )

    // Rear tires with subtle steer angle visual
    val tireW = carW * 0.16f
    val tireH = carH * 0.32f
    drawRoundRect(
        color = Color(0xFF0A0D12),
        topLeft = Offset(cx - carW * 0.48f, baseY - tireH * 0.85f),
        size = Size(tireW, tireH),
        cornerRadius = CornerRadius(6f, 6f),
    )
    drawRoundRect(
        color = Color(0xFF0A0D12),
        topLeft = Offset(cx + carW * 0.32f, baseY - tireH * 0.85f),
        size = Size(tireW, tireH),
        cornerRadius = CornerRadius(6f, 6f),
    )

    // Lower metallic bumper + diffuser
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(state.selectedCar.bodyColor, Color(0xFF0F141E)),
            startY = baseY - carH * 0.70f,
            endY = baseY - carH * 0.06f,
        ),
        topLeft = Offset(cx - carW * 0.5f, baseY - carH * 0.70f),
        size = Size(carW, carH * 0.60f),
        cornerRadius = CornerRadius(14f, 14f),
    )
    // Diffuser
    drawRoundRect(
        color = Color(0xFF101318),
        topLeft = Offset(cx - carW * 0.36f, baseY - carH * 0.24f),
        size = Size(carW * 0.72f, carH * 0.14f),
        cornerRadius = CornerRadius(6f, 6f),
    )
    // Twin chrome exhausts
    val exhaustGlow = if (state.throttleDepth > 0.65f && state.rpm > state.selectedCar.redlineRpm * 0.8f) {
        Color(0xFFFF9F1C)
    } else {
        Color(0xFF64748B)
    }
    drawCircle(exhaustGlow, radius = 6f, center = Offset(cx - carW * 0.25f, baseY - carH * 0.16f))
    drawCircle(exhaustGlow, radius = 6f, center = Offset(cx + carW * 0.25f, baseY - carH * 0.16f))

    // Rear deck & cabin roof
    val cabinPath = Path().apply {
        moveTo(cx - carW * 0.42f, baseY - carH * 0.68f)
        lineTo(cx - carW * 0.28f, baseY - carH * 1.06f)
        lineTo(cx + carW * 0.28f, baseY - carH * 1.06f)
        lineTo(cx + carW * 0.42f, baseY - carH * 0.68f)
        close()
    }
    drawPath(cabinPath, color = state.selectedCar.bodyAccent)

    // Rear window glass
    val glassPath = Path().apply {
        moveTo(cx - carW * 0.35f, baseY - carH * 0.70f)
        lineTo(cx - carW * 0.24f, baseY - carH * 0.99f)
        lineTo(cx + carW * 0.24f, baseY - carH * 0.99f)
        lineTo(cx + carW * 0.35f, baseY - carH * 0.70f)
        close()
    }
    drawPath(
        glassPath,
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF334155), Color(0xFF0F172A)),
            startY = baseY - carH * 0.99f,
            endY = baseY - carH * 0.70f,
        ),
    )

    // Rear license plate area
    drawRoundRect(
        color = Color(0xFFE5E7EB),
        topLeft = Offset(cx - carW * 0.14f, baseY - carH * 0.44f),
        size = Size(carW * 0.28f, carH * 0.12f),
        cornerRadius = CornerRadius(3f, 3f),
    )

    // Taillights & BRAKE LIGHTS
    val lightY = baseY - carH * 0.56f
    val tailColor = if (state.brakeActive) Color(0xFFFF1E34) else Color(0xFFB91C1C)
    drawRoundRect(tailColor, Offset(cx - carW * 0.45f, lightY), Size(carW * 0.24f, carH * 0.14f), CornerRadius(5f, 5f))
    drawRoundRect(tailColor, Offset(cx + carW * 0.21f, lightY), Size(carW * 0.24f, carH * 0.14f), CornerRadius(5f, 5f))
    if (state.brakeActive) {
        drawCircle(
            Color(0xFFFF2A3B).copy(alpha = 0.55f),
            radius = carW * 0.16f,
            center = Offset(cx - carW * 0.33f, lightY + carH * 0.07f),
        )
        drawCircle(
            Color(0xFFFF2A3B).copy(alpha = 0.55f),
            radius = carW * 0.16f,
            center = Offset(cx + carW * 0.33f, lightY + carH * 0.07f),
        )
    }

    // Crisp WHITE REVERSE LIGHTS (R / Marcharyal!)
    if (state.reverseActive) {
        val revGlow = Color(0xFFE0F7FF)
        drawRoundRect(revGlow, Offset(cx - carW * 0.29f, lightY + 2f), Size(carW * 0.08f, carH * 0.09f), CornerRadius(3f, 3f))
        drawRoundRect(revGlow, Offset(cx + carW * 0.21f, lightY + 2f), Size(carW * 0.08f, carH * 0.09f), CornerRadius(3f, 3f))
        drawCircle(
            Color(0xFF7CD4FF).copy(alpha = 0.42f),
            radius = carW * 0.12f,
            center = Offset(cx - carW * 0.25f, lightY + carH * 0.07f),
        )
        drawCircle(
            Color(0xFF7CD4FF).copy(alpha = 0.42f),
            radius = carW * 0.12f,
            center = Offset(cx + carW * 0.25f, lightY + carH * 0.07f),
        )
    }

    // Blinking amber turn signals
    val showLeft = (state.leftSignalOn || state.hazardsOn) && state.signalBlinkPhase
    val showRight = (state.rightSignalOn || state.hazardsOn) && state.signalBlinkPhase
    if (showLeft) {
        drawCircle(Color(0xFFFFB703), radius = 9f, center = Offset(cx - carW * 0.43f, lightY + carH * 0.07f))
    }
    if (showRight) {
        drawCircle(Color(0xFFFFB703), radius = 9f, center = Offset(cx + carW * 0.43f, lightY + carH * 0.07f))
    }
}
