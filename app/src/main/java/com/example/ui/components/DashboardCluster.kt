package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.EngineState
import com.example.model.Gear
import com.example.model.GameUiState
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CockpitElevated
import com.example.ui.theme.GaugeCyan
import com.example.ui.theme.InkDim
import com.example.ui.theme.InkLight
import com.example.ui.theme.InstrumentAmber
import com.example.ui.theme.PanelBorder
import com.example.ui.theme.RacingCrimson
import com.example.ui.theme.ReadyEmerald
import com.example.ui.theme.RedlineGlow
import com.example.ui.theme.ReverseBlue
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun DashboardCluster(
    state: GameUiState,
    onToggleEngine: () -> Unit,
    onToggleHandbrake: () -> Unit,
    onToggleHeadlights: () -> Unit,
    onToggleLeftSignal: () -> Unit,
    onToggleRightSignal: () -> Unit,
    onToggleHazards: () -> Unit,
    onHornChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val hornInteraction = remember { MutableInteractionSource() }
    val hornPressed by hornInteraction.collectIsPressedAsState()
    LaunchedEffect(hornPressed) {
        onHornChange(hornPressed)
    }

    val gearColor by animateColorAsState(
        targetValue = when {
            state.gear == Gear.R -> ReverseBlue
            state.gear == Gear.N -> InkDim
            state.rpm >= state.selectedCar.redlineRpm -> RedlineGlow
            else -> state.selectedCar.gaugeAccent
        },
        label = "gear_color",
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(CarbonSurface)
            .border(width = 1.dp, color = PanelBorder)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            // Analog Tachometer Dial (RPM)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                RpmGaugeDial(
                    rpm = state.rpm,
                    maxRpm = state.selectedCar.maxRpm,
                    redlineRpm = state.selectedCar.redlineRpm,
                    accent = state.selectedCar.gaugeAccent,
                    modifier = Modifier.size(60.dp),
                )
                Column {
                    Text(
                        text = "${state.speedKmh.toInt()}",
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontSize = 30.sp,
                            lineHeight = 30.sp,
                        ),
                        color = InkLight,
                    )
                    Text(
                        text = if (state.reverseActive) "KM/H · R" else "KM/H",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (state.reverseActive) ReverseBlue else InkDim,
                    )
                }
            }

            // Center Gear Indicator & Mini Telemetry
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 48.dp, height = 40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(CockpitElevated)
                        .border(1.5.dp, gearColor, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = state.gear.label,
                        style = MaterialTheme.typography.headlineMedium.copy(fontSize = 24.sp),
                        color = gearColor,
                    )
                }
                Text(
                    text = if (state.gear == Gear.R) {
                        stringResource(R.string.label_reverse_tag)
                    } else {
                        "${(state.rpm / 1000f).format1()}k RPM"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = if (state.engineState == EngineState.STALLED) RedlineGlow else InkDim,
                )
            }

            // Start/Stop Engine + Handbrake (P)
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Handbrake button (P)
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(if (state.handbrake) RacingCrimson.copy(alpha = 0.25f) else CockpitElevated)
                        .border(
                            width = 1.5.dp,
                            color = if (state.handbrake) RacingCrimson else PanelBorder,
                            shape = CircleShape,
                        )
                        .clickable(onClick = onToggleHandbrake)
                        .testTag("handbrake_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.label_handbrake),
                        style = MaterialTheme.typography.titleLarge,
                        color = if (state.handbrake) RacingCrimson else InkDim,
                    )
                }

                // Engine START/STOP ignition button
                val engRunning = state.engineState == EngineState.RUNNING
                val engStalled = state.engineState == EngineState.STALLED
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                engRunning -> ReadyEmerald.copy(alpha = 0.22f)
                                engStalled -> RedlineGlow.copy(alpha = 0.30f)
                                else -> CockpitElevated
                            },
                        )
                        .border(
                            width = 2.dp,
                            color = when {
                                engRunning -> ReadyEmerald
                                engStalled -> RedlineGlow
                                else -> InstrumentAmber
                            },
                            shape = CircleShape,
                        )
                        .clickable(onClick = onToggleEngine)
                        .testTag("engine_start_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.PowerSettingsNew,
                            contentDescription = stringResource(R.string.cd_engine_toggle),
                            tint = when {
                                engRunning -> ReadyEmerald
                                engStalled -> RedlineGlow
                                else -> InstrumentAmber
                            },
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = if (engRunning) "ON" else "START",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                            color = InkLight,
                        )
                    }
                }
            }
        }

        // Utility switch row: Blinkers, Hazards, Lights, Horn, Fuel/Temp/Odo
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                DashIconButton(
                    active = state.leftSignalOn,
                    blinking = (state.leftSignalOn || state.hazardsOn) && state.signalBlinkPhase,
                    activeColor = ReadyEmerald,
                    testTag = "signal_left_button",
                    onClick = onToggleLeftSignal,
                ) { tint ->
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = stringResource(R.string.cd_signal_left),
                        tint = tint,
                        modifier = Modifier.size(20.dp),
                    )
                }
                DashIconButton(
                    active = state.hazardsOn,
                    blinking = state.hazardsOn && state.signalBlinkPhase,
                    activeColor = RacingCrimson,
                    testTag = "hazard_button",
                    onClick = onToggleHazards,
                ) { tint ->
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = stringResource(R.string.cd_hazards),
                        tint = tint,
                        modifier = Modifier.size(16.dp),
                    )
                }
                DashIconButton(
                    active = state.rightSignalOn,
                    blinking = (state.rightSignalOn || state.hazardsOn) && state.signalBlinkPhase,
                    activeColor = ReadyEmerald,
                    testTag = "signal_right_button",
                    onClick = onToggleRightSignal,
                ) { tint ->
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = stringResource(R.string.cd_signal_right),
                        tint = tint,
                        modifier = Modifier.size(20.dp),
                    )
                }
                DashIconButton(
                    active = state.headlightsOn,
                    blinking = false,
                    activeColor = GaugeCyan,
                    testTag = "headlights_button",
                    onClick = onToggleHeadlights,
                ) { tint ->
                    Icon(
                        imageVector = Icons.Default.LightMode,
                        contentDescription = stringResource(R.string.cd_headlights),
                        tint = tint,
                        modifier = Modifier.size(16.dp),
                    )
                }
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (hornPressed) InstrumentAmber.copy(alpha = 0.25f) else CockpitElevated)
                        .border(1.dp, if (hornPressed) InstrumentAmber else PanelBorder, RoundedCornerShape(8.dp))
                        .clickable(interactionSource = hornInteraction, indication = null, onClick = {})
                        .testTag("horn_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.Campaign,
                        contentDescription = stringResource(R.string.cd_horn),
                        tint = if (hornPressed) InstrumentAmber else InkDim,
                        modifier = Modifier.size(17.dp),
                    )
                }
            }

            // Compact fuel, coolant & odometer readout
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (state.clutchSlipRatio > 0.12f) {
                    Text(
                        text = "BITE",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = InstrumentAmber,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${"%.2f".format(state.odometerKm)} km",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = InkLight,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "F ${(state.fuelLevel * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = if (state.fuelLevel < 0.2f) RacingCrimson else GaugeCyan,
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = "${state.coolantTempC.toInt()}°C",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = InkDim,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DashIconButton(
    active: Boolean,
    blinking: Boolean,
    activeColor: Color,
    testTag: String,
    onClick: () -> Unit,
    content: @Composable (Color) -> Unit,
) {
    val lit = blinking || (active && !blinking)
    val tint = if (blinking) activeColor else if (active) activeColor.copy(alpha = 0.8f) else InkDim
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(34.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (lit) activeColor.copy(alpha = 0.16f) else CockpitElevated)
            .border(1.dp, if (lit) activeColor.copy(alpha = 0.65f) else PanelBorder, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        content(tint)
    }
}

@Composable
private fun RpmGaugeDial(
    rpm: Float,
    maxRpm: Float,
    redlineRpm: Float,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val strokeW = size.minDimension * 0.11f
        val pad = strokeW * 0.7f
        val arcSize = Size(size.width - pad * 2f, size.height - pad * 2f)
        val startAngle = 135f
        val totalSweep = 270f

        // Background track
        drawArc(
            color = CockpitElevated,
            startAngle = startAngle,
            sweepAngle = totalSweep,
            useCenter = false,
            topLeft = Offset(pad, pad),
            size = arcSize,
            style = Stroke(width = strokeW, cap = StrokeCap.Round),
        )

        // Redline arc zone
        val redStartFrac = (redlineRpm / maxRpm).coerceIn(0f, 1f)
        drawArc(
            color = RedlineGlow.copy(alpha = 0.55f),
            startAngle = startAngle + totalSweep * redStartFrac,
            sweepAngle = totalSweep * (1f - redStartFrac),
            useCenter = false,
            topLeft = Offset(pad, pad),
            size = arcSize,
            style = Stroke(width = strokeW * 0.85f, cap = StrokeCap.Round),
        )

        // Active RPM progress arc
        val frac = (rpm / maxRpm).coerceIn(0f, 1f)
        drawArc(
            color = if (rpm >= redlineRpm) RedlineGlow else accent,
            startAngle = startAngle,
            sweepAngle = totalSweep * frac,
            useCenter = false,
            topLeft = Offset(pad, pad),
            size = arcSize,
            style = Stroke(width = strokeW, cap = StrokeCap.Round),
        )

        // Sweeping needle
        val needleDeg = startAngle + totalSweep * frac
        val rad = needleDeg * PI / 180.0
        val center = Offset(size.width * 0.5f, size.height * 0.5f)
        val len = size.minDimension * 0.36f
        drawLine(
            color = Color.White,
            start = center,
            end = Offset(center.x + (cos(rad) * len).toFloat(), center.y + (sin(rad) * len).toFloat()),
            strokeWidth = 2.4f,
            cap = StrokeCap.Round,
        )
        drawCircle(color = accent, radius = size.minDimension * 0.08f, center = center)
    }
}

private fun Float.format1(): String = "%.1f".format(this)
