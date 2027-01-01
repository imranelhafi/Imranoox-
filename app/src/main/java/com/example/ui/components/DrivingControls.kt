package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.Gear
import com.example.ui.theme.AsphaltDark
import com.example.ui.theme.BrushedAluminum
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CockpitElevated
import com.example.ui.theme.GaugeCyan
import com.example.ui.theme.InkDim
import com.example.ui.theme.InkLight
import com.example.ui.theme.InstrumentAmber
import com.example.ui.theme.MutedSteel
import com.example.ui.theme.PanelBorder
import com.example.ui.theme.RacingCrimson
import com.example.ui.theme.ReadyEmerald
import com.example.ui.theme.ReverseBlue
import kotlin.math.atan2

/**
 * Multi-touch leather-wrapped steering wheel with brushed aluminum 3-spoke core
 * and red top-center racing stripe. Tracks continuous drag rotation and releases
 * cleanly to center.
 */
@Composable
fun SteeringWheelControl(
    wheelAngleDeg: Float,
    accentColor: Color,
    onSteerChange: (Float) -> Unit,
    onSteerRelease: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val latestOnSteer by rememberUpdatedState(onSteerChange)
    val latestOnRelease by rememberUpdatedState(onSteerRelease)
    val steerCd = stringResource(R.string.cd_steering_wheel)

    Box(
        modifier = modifier
            .semantics { contentDescription = steerCd }
            .testTag("steering_wheel")
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitPointerEvent().changes.firstOrNull { it.pressed } ?: return@awaitEachGesture
                    val cx = size.width * 0.5f
                    val cy = size.height * 0.5f
                    var activeId = down.id
                    var startAngle = atan2(down.position.y - cy, down.position.x - cx)
                    var startX = down.position.x

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == activeId }
                        if (change == null || !change.pressed) {
                            latestOnRelease()
                            break
                        }
                        val curAngle = atan2(change.position.y - cy, change.position.x - cx)
                        var deltaRad = curAngle - startAngle
                        while (deltaRad > Math.PI) deltaRad -= (2.0 * Math.PI).toFloat()
                        while (deltaRad < -Math.PI) deltaRad += (2.0 * Math.PI).toFloat()

                        // Blend horizontal pull & radial angle for intuitive feel on both thumbs & drag
                        val horizNorm = ((change.position.x - startX) / (size.width * 0.42f)).coerceIn(-1f, 1f)
                        val radialNorm = (deltaRad / 1.45f).coerceIn(-1f, 1f)
                        val blended = if (kotlin.math.abs(horizNorm) > kotlin.math.abs(radialNorm)) horizNorm else radialNorm
                        latestOnSteer(blended.coerceIn(-1f, 1f))
                        change.consume()
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(4.dp)) {
            val radius = size.minDimension * 0.44f
            val center = Offset(size.width * 0.5f, size.height * 0.5f)
            val rimThickness = radius * 0.24f

            // Subtle base ring shadow
            drawCircle(
                color = Color.Black.copy(alpha = 0.45f),
                radius = radius + 4f,
                center = Offset(center.x, center.y + 4f),
                style = Stroke(width = rimThickness + 6f),
            )

            rotate(degrees = wheelAngleDeg, pivot = center) {
                // Brushed aluminum 3 spokes
                drawLine(
                    brush = Brush.linearGradient(listOf(MutedSteel, BrushedAluminum, MutedSteel)),
                    start = Offset(center.x - radius * 0.88f, center.y + radius * 0.08f),
                    end = Offset(center.x + radius * 0.88f, center.y + radius * 0.08f),
                    strokeWidth = rimThickness * 0.92f,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    brush = Brush.verticalGradient(listOf(BrushedAluminum, MutedSteel)),
                    start = Offset(center.x, center.y + radius * 0.05f),
                    end = Offset(center.x, center.y + radius * 0.90f),
                    strokeWidth = rimThickness * 0.95f,
                    cap = StrokeCap.Round,
                )

                // Leather rim
                drawCircle(
                    color = Color(0xFF1E232B),
                    radius = radius,
                    center = center,
                    style = Stroke(width = rimThickness),
                )
                // Inner subtle highlight stitching
                drawCircle(
                    color = Color(0xFF3A4352),
                    radius = radius - rimThickness * 0.36f,
                    center = center,
                    style = Stroke(width = 2f),
                )
                // Racing top-center stripe (12 o'clock)
                drawArc(
                    color = accentColor,
                    startAngle = -99f,
                    sweepAngle = 18f,
                    useCenter = false,
                    topLeft = Offset(center.x - radius, center.y - radius),
                    size = Size(radius * 2f, radius * 2f),
                    style = Stroke(width = rimThickness + 1.5f, cap = StrokeCap.Butt),
                )

                // Center airbag hub
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF28303E), Color(0xFF12161E)),
                        center = Offset(center.x - 6f, center.y - 6f),
                        radius = radius * 0.42f,
                    ),
                    radius = radius * 0.38f,
                    center = center,
                )
                drawCircle(
                    color = PanelBorder,
                    radius = radius * 0.38f,
                    center = center,
                    style = Stroke(width = 2f),
                )
                // Metallic center emblem
                drawCircle(
                    color = accentColor,
                    radius = radius * 0.14f,
                    center = center,
                    style = Stroke(width = 2.6f),
                )
            }
        }
    }
}

/**
 * Interactive H-Pattern Manual Shifter (1, 2, 3, 4, 5, N, R - Marcharyal).
 * Enforces clutch (Lombryaj) engagement visually and supports tap-to-shift cleanly.
 */
@Composable
fun ManualShifterControl(
    currentGear: Gear,
    clutchDepth: Float,
    showDarija: Boolean,
    onSelectGear: (Gear) -> Unit,
    modifier: Modifier = Modifier,
) {
    val clutchReady = clutchDepth >= 0.42f
    val borderColor by animateColorAsState(
        targetValue = if (clutchReady) ReadyEmerald.copy(alpha = 0.85f) else PanelBorder,
        label = "shifter_border",
    )

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(CarbonSurface)
            .border(1.5.dp, borderColor, RoundedCornerShape(14.dp))
            .padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = if (clutchReady) {
                "SHIFT READY"
            } else if (showDarija) {
                "HOLD LOMBRYAJ"
            } else {
                "HOLD CLUTCH"
            },
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
            color = if (clutchReady) ReadyEmerald else InstrumentAmber,
            maxLines = 1,
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(vertical = 3.dp),
            contentAlignment = Alignment.Center,
        ) {
            // H-Gate metallic track backdrop
            Canvas(modifier = Modifier.fillMaxSize()) {
                val col1 = size.width * 0.18f
                val col2 = size.width * 0.50f
                val col3 = size.width * 0.82f
                val rowTop = size.height * 0.22f
                val rowMid = size.height * 0.50f
                val rowBot = size.height * 0.78f
                val railColor = Color(0xFF283142)

                // Horizontal neutral bar
                drawLine(railColor, Offset(col1, rowMid), Offset(col3, rowMid), strokeWidth = 10f, cap = StrokeCap.Round)
                // Vertical gear gates
                drawLine(railColor, Offset(col1, rowTop), Offset(col1, rowBot), strokeWidth = 10f, cap = StrokeCap.Round)
                drawLine(railColor, Offset(col2, rowTop), Offset(col2, rowBot), strokeWidth = 10f, cap = StrokeCap.Round)
                drawLine(railColor, Offset(col3, rowTop), Offset(col3, rowBot), strokeWidth = 10f, cap = StrokeCap.Round)
            }

            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                // Top Row: 1 - 3 - 5
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    GearSlotButton(Gear.G1, currentGear, onSelectGear, testTag = "gear_1")
                    GearSlotButton(Gear.G3, currentGear, onSelectGear, testTag = "gear_3")
                    GearSlotButton(Gear.G5, currentGear, onSelectGear, testTag = "gear_5")
                }

                // Middle Neutral bar (tap anywhere to pop to Neutral)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(30.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onSelectGear(Gear.N) }
                        .testTag("gear_n"),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (currentGear == Gear.N) InstrumentAmber.copy(alpha = 0.25f) else CockpitElevated)
                            .border(
                                1.2.dp,
                                if (currentGear == Gear.N) InstrumentAmber else PanelBorder,
                                RoundedCornerShape(6.dp),
                            )
                            .padding(horizontal = 12.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = "N",
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                            color = if (currentGear == Gear.N) InstrumentAmber else InkDim,
                        )
                    }
                }

                // Bottom Row: 2 - 4 - R (Marcharyal)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    GearSlotButton(Gear.G2, currentGear, onSelectGear, testTag = "gear_2")
                    GearSlotButton(Gear.G4, currentGear, onSelectGear, testTag = "gear_4")
                    GearSlotButton(Gear.R, currentGear, onSelectGear, isReverse = true, testTag = "gear_r")
                }
            }
        }
    }
}

@Composable
private fun GearSlotButton(
    gear: Gear,
    currentGear: Gear,
    onSelect: (Gear) -> Unit,
    isReverse: Boolean = false,
    testTag: String,
) {
    val active = gear == currentGear
    val activeColor = if (isReverse) ReverseBlue else RacingCrimson
    val bgColor = when {
        active -> activeColor
        isReverse -> ReverseBlue.copy(alpha = 0.14f)
        else -> CockpitElevated
    }
    Box(
        modifier = Modifier
            .size(34.dp)
            .shadow(if (active) 6.dp else 0.dp, CircleShape)
            .clip(CircleShape)
            .background(bgColor)
            .border(
                width = if (active) 2.dp else 1.2.dp,
                color = if (active) Color.White.copy(alpha = 0.9f) else if (isReverse) ReverseBlue.copy(alpha = 0.6f) else PanelBorder,
                shape = CircleShape,
            )
            .clickable { onSelect(gear) }
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = gear.label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
            ),
            color = if (active) AsphaltDark else if (isReverse) ReverseBlue else InkLight,
        )
    }
}

/**
 * Multi-touch analog 3-pedal assembly:
 * Left: CLUTCH / Lombryaj
 * Middle: BRAKE / Lfran
 * Right: GAS / Ksiratour
 *
 * Uses one shared pointerInput loop tracking every pointerId so players can
 * hold multiple pedals simultaneously (e.g., Clutch + Brake, Clutch + Gas).
 */
@Composable
fun PedalsControl(
    clutchDepth: Float,
    brakeDepth: Float,
    throttleDepth: Float,
    showDarija: Boolean,
    biteStart: Float,
    biteEnd: Float,
    onPedalsChange: (clutch: Float, brake: Float, gas: Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val latestCallback by rememberUpdatedState(onPedalsChange)
    var boxSize = IntSize.Zero

    Row(
        modifier = modifier
            .onSizeChanged { boxSize = it }
            .pointerInput(Unit) {
                awaitEachGesture {
                    while (true) {
                        val event = awaitPointerEvent()
                        var c = 0f
                        var b = 0f
                        var g = 0f
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        val h = size.height.toFloat().coerceAtLeast(1f)

                        event.changes.forEach { change ->
                            if (change.pressed) {
                                val nx = (change.position.x / w).coerceIn(0f, 1f)
                                // Press lower = deeper pedal, tap anywhere near top/mid still gives solid responsive input
                                val ny = (0.35f + (change.position.y / h) * 0.85f).coerceIn(0.15f, 1f)
                                when {
                                    nx < 0.34f -> if (ny > c) c = ny
                                    nx < 0.67f -> if (ny > b) b = ny
                                    else -> if (ny > g) g = ny
                                }
                                change.consume()
                            }
                        }
                        latestCallback(c, b, g)
                        if (event.changes.none { it.pressed }) {
                            latestCallback(0f, 0f, 0f)
                            break
                        }
                    }
                }
            }
            .testTag("pedals_assembly"),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        // CLUTCH (Lombryaj)
        AluminumPedal(
            depth = clutchDepth,
            label = if (showDarija) stringResource(R.string.label_clutch_darija) else stringResource(R.string.label_clutch),
            subTag = "C",
            accentColor = GaugeCyan,
            biteZone = biteStart to biteEnd,
            testTag = "pedal_clutch",
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
        )
        // BRAKE (Lfran)
        AluminumPedal(
            depth = brakeDepth,
            label = if (showDarija) stringResource(R.string.label_brake_darija) else stringResource(R.string.label_brake),
            subTag = "B",
            accentColor = RacingCrimson,
            biteZone = null,
            testTag = "pedal_brake",
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(0.90f),
        )
        // GAS (Ksiratour)
        AluminumPedal(
            depth = throttleDepth,
            label = if (showDarija) stringResource(R.string.label_gas_darija) else stringResource(R.string.label_gas),
            subTag = "G",
            accentColor = ReadyEmerald,
            biteZone = null,
            testTag = "pedal_gas",
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
        )
    }
}

@Composable
private fun AluminumPedal(
    depth: Float,
    label: String,
    subTag: String,
    accentColor: Color,
    biteZone: Pair<Float, Float>?,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    val visualDepth by animateFloatAsState(
        targetValue = depth,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 900f),
        label = "pedal_depth",
    )

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (visualDepth > 0.05f) accentColor.copy(alpha = 0.14f) else CarbonSurface)
            .border(
                width = if (visualDepth > 0.05f) 1.6.dp else 1.dp,
                color = if (visualDepth > 0.05f) accentColor else PanelBorder,
                shape = RoundedCornerShape(10.dp),
            )
            .padding(horizontal = 3.dp, vertical = 4.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = subTag,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
            color = if (visualDepth > 0.05f) accentColor else InkDim,
        )

        // Brushed aluminum pedal face with rubber grip slots & LED pressure bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 3.dp, vertical = 3.dp),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val pressOffset = visualDepth * (h * 0.12f)

                // Back recess slot
                drawRoundRect(
                    color = Color(0xFF0A0D12),
                    topLeft = Offset.Zero,
                    size = Size(w, h),
                    cornerRadius = CornerRadius(8f, 8f),
                )

                // Optional clutch bite-point amber marker band
                biteZone?.let { (bStart, bEnd) ->
                    val topFrac = 1f - bEnd
                    val botFrac = 1f - bStart
                    drawRoundRect(
                        color = InstrumentAmber.copy(alpha = 0.25f),
                        topLeft = Offset(2f, h * topFrac),
                        size = Size(w - 4f, h * (botFrac - topFrac)),
                        cornerRadius = CornerRadius(4f, 4f),
                    )
                }

                // Brushed aluminum pedal plate
                val plateTop = pressOffset
                val plateH = h - pressOffset * 0.6f
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFF8C97A8), Color(0xFF475569), Color(0xFF28303E)),
                        startY = plateTop,
                        endY = plateTop + plateH,
                    ),
                    topLeft = Offset(3f, plateTop + 2f),
                    size = Size(w - 6f, (plateH - 4f).coerceAtLeast(10f)),
                    cornerRadius = CornerRadius(6f, 6f),
                )

                // Anti-slip rubber ribs
                val ribs = 5
                for (i in 1..ribs) {
                    val ry = plateTop + (plateH * i / (ribs + 1))
                    drawLine(
                        color = Color(0xFF101319),
                        start = Offset(9f, ry),
                        end = Offset(w - 9f, ry),
                        strokeWidth = 4.2f,
                        cap = StrokeCap.Round,
                    )
                }

                // Live pressure LED fill bar on bottom/side
                if (visualDepth > 0.02f) {
                    val barH = h * visualDepth
                    drawRoundRect(
                        color = accentColor,
                        topLeft = Offset(0f, h - barH),
                        size = Size(4.5f, barH),
                        cornerRadius = CornerRadius(3f, 3f),
                    )
                }
            }
        }

        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
            color = if (visualDepth > 0.05f) InkLight else InkDim,
            maxLines = 1,
        )
    }
}
