package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.example.model.DrillStatus
import com.example.ui.theme.AsphaltDark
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

@Composable
fun DrillProgressPill(
    drill: DrillStatus,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(CarbonSurface.copy(alpha = 0.88f))
            .border(1.dp, InstrumentAmber.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = drill.targetLabel,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                color = InstrumentAmber,
            )
            Text(
                text = "${"%.1f".format(drill.elapsedSec)}s",
                style = MaterialTheme.typography.labelSmall,
                color = InkDim,
            )
        }
        Text(
            text = drill.instruction,
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 10.5.sp),
            color = InkLight,
            maxLines = 2,
        )
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { drill.progress.coerceIn(0f, 1f) },
            color = ReadyEmerald,
            trackColor = CockpitElevated,
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp)),
        )
    }
}

@Composable
fun DrillCompleteOverlay(
    drill: DrillStatus,
    onRetry: () -> Unit,
    onFreeDrive: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .background(AsphaltDark.copy(alpha = 0.78f))
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(CarbonSurface)
                .border(1.5.dp, ReadyEmerald, RoundedCornerShape(20.dp))
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(ReadyEmerald.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.EmojiEvents,
                    contentDescription = null,
                    tint = InstrumentAmber,
                    modifier = Modifier.size(32.dp),
                )
            }
            Text(
                text = stringResource(R.string.label_complete),
                style = MaterialTheme.typography.headlineMedium,
                color = ReadyEmerald,
            )
            Text(
                text = drill.instruction,
                style = MaterialTheme.typography.bodyLarge,
                color = InkLight,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                StatChip("GRADE", drill.grade, InstrumentAmber)
                StatChip("TIME", "${"%.1f".format(drill.elapsedSec)}s", GaugeCyan)
                StatChip("STALLS", "${drill.stalls}", if (drill.stalls == 0) ReadyEmerald else RedlineGlow)
                StatChip("GRINDS", "${drill.grinds}", if (drill.grinds == 0) ReadyEmerald else InstrumentAmber)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onRetry,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("drill_retry_button"),
                ) {
                    Text(stringResource(R.string.label_retry), color = InkLight)
                }
                Button(
                    onClick = onFreeDrive,
                    colors = ButtonDefaults.buttonColors(containerColor = RacingCrimson),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("drill_free_drive_button"),
                ) {
                    Text(stringResource(R.string.label_drive_more), color = Color.White)
                }
            }
        }
    }
}

@Composable
private fun StatChip(label: String, value: String, valueColor: Color) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(CockpitElevated)
            .border(1.dp, PanelBorder, RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = InkDim)
        Text(
            value,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = valueColor,
        )
    }
}
