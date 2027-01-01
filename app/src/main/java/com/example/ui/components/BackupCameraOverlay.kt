package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.GameMode
import com.example.model.GameUiState
import com.example.ui.theme.GaugeCyan
import com.example.ui.theme.InstrumentAmber
import com.example.ui.theme.ReadyEmerald
import com.example.ui.theme.RedlineGlow
import com.example.ui.theme.ReverseBlue
import kotlin.math.abs

/**
 * Realistic backup camera PIP automatically displayed when shifted into R (Marcharyal).
 * Features dynamic steering-linked curved guidelines (Green/Amber/Red) and ultrasonic sensor readout.
 */
@Composable
fun BackupCameraOverlay(
    state: GameUiState,
    modifier: Modifier = Modifier,
) {
    val dist = state.rearObstacleDistM
    val sensorColor = when {
        dist < 1.8f -> RedlineGlow
        dist < 4.0f -> InstrumentAmber
        else -> ReadyEmerald
    }
    val distLabel = if (dist < 20f) "%.1f m".format(dist) else "CLEAR"

    Box(
        modifier = modifier
            .width(168.dp)
            .height(108.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF0A0F18))
            .border(1.5.dp, ReverseBlue.copy(alpha = 0.85f), RoundedCornerShape(12.dp)),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val horizon = h * 0.34f

            // Rear asphalt feed
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF1F2937), Color(0xFF111827)),
                    startY = 0f,
                    endY = horizon,
                ),
                size = androidx.compose.ui.geometry.Size(w, horizon),
            )
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF28303D), Color(0xFF181C24)),
                    startY = horizon,
                    endY = h,
                ),
                topLeft = Offset(0f, horizon),
                size = androidx.compose.ui.geometry.Size(w, h - horizon),
            )

            // Draw parking bay rectangle if inside Reverse Park mode
            if (state.selectedMode == GameMode.REVERSE_PARK) {
                val relStart = state.roadZ - state.parkBayEndZ
                val bayShiftX = (state.parkBayCenterX - state.carX) * w * 0.48f
                val bayTop = (horizon + (1f - (relStart / 20f).coerceIn(0f, 1f)) * h * 0.35f)
                drawPath(
                    Path().apply {
                        moveTo(w * 0.28f + bayShiftX * 0.55f, bayTop)
                        lineTo(w * 0.72f + bayShiftX * 0.55f, bayTop)
                        lineTo(w * 0.84f + bayShiftX, h * 0.96f)
                        lineTo(w * 0.16f + bayShiftX, h * 0.96f)
                        close()
                    },
                    color = ReadyEmerald.copy(alpha = 0.25f),
                )
            }

            // Dynamic steering-linked backup guidelines (Green far, Amber mid, Red near bumper)
            val bend = state.steeringInput * w * 0.26f
            val leftGuide = Path().apply {
                moveTo(w * 0.22f, h * 0.95f)
                quadraticTo(w * 0.28f + bend * 0.45f, h * 0.62f, w * 0.34f + bend, h * 0.38f)
            }
            val rightGuide = Path().apply {
                moveTo(w * 0.78f, h * 0.95f)
                quadraticTo(w * 0.72f + bend * 0.45f, h * 0.62f, w * 0.66f + bend, h * 0.38f)
            }
            drawPath(leftGuide, color = ReadyEmerald.copy(alpha = 0.92f), style = Stroke(width = 2.6f))
            drawPath(rightGuide, color = ReadyEmerald.copy(alpha = 0.92f), style = Stroke(width = 2.6f))

            // Crossbars (Amber mid + Red danger zone)
            drawLine(
                color = InstrumentAmber,
                start = Offset(w * 0.28f + bend * 0.4f, h * 0.64f),
                end = Offset(w * 0.72f + bend * 0.4f, h * 0.64f),
                strokeWidth = 2.2f,
            )
            drawLine(
                color = RedlineGlow,
                start = Offset(w * 0.23f + bend * 0.15f, h * 0.82f),
                end = Offset(w * 0.77f + bend * 0.15f, h * 0.82f),
                strokeWidth = 2.6f,
            )

            // Center axis dashes
            drawLine(
                color = Color.White.copy(alpha = 0.4f),
                start = Offset(w * 0.5f, h * 0.95f),
                end = Offset(w * 0.5f + bend, h * 0.38f),
                strokeWidth = 1.4f,
            )

            // Show cone warning marker if close to obstacle
            if (dist < 10f && abs(state.carX - state.parkBayCenterX) < 0.8f) {
                val intensity = (1f - (dist / 10f)).coerceIn(0f, 1f)
                drawRect(
                    color = sensorColor.copy(alpha = 0.3f * intensity),
                    topLeft = Offset(w * 0.2f, h * 0.84f),
                    size = androidx.compose.ui.geometry.Size(w * 0.6f, h * 0.12f),
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.label_backup_cam),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                    color = ReverseBlue,
                )
                Text(
                    text = "R",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                    color = Color.White,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "PDC",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = GaugeCyan,
                )
                Text(
                    text = distLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                    color = sensorColor,
                )
            }
        }
    }
}
