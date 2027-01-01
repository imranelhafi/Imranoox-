package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.LocalParking
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Terrain
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Water
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.CarCatalog
import com.example.model.CarSpec
import com.example.model.GameMode
import com.example.model.GameUiState
import com.example.model.RouteId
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
import com.example.ui.theme.ReverseBlue

@Composable
fun HomeScreen(
    state: GameUiState,
    onSelectCar: (CarSpec) -> Unit,
    onSelectRoute: (RouteId) -> Unit,
    onSelectMode: (GameMode) -> Unit,
    onToggleDarija: () -> Unit,
    onStartDrive: () -> Unit,
) {
    val isPreview = LocalInspectionMode.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AsphaltDark),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // Cinematic Atlas Sunset Hero Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f),
            ) {
                val heroPlaceholder = if (isPreview) {
                    painterResource(R.drawable.img_atlas_hero_1798799976111)
                } else {
                    null
                }
                AsyncImage(
                    model = R.drawable.img_atlas_hero_1798799976111,
                    contentDescription = "Atlas Drive sunset mountain cockpit view",
                    placeholder = heroPlaceholder,
                    error = heroPlaceholder,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to Color.Transparent,
                                0.55f to AsphaltDark.copy(alpha = 0.28f),
                                1f to AsphaltDark,
                            ),
                        ),
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                ) {
                    Text(
                        text = stringResource(R.string.app_name).uppercase(),
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = 42.sp,
                            letterSpacing = 2.sp,
                        ),
                        color = InkLight,
                    )
                    Text(
                        text = stringResource(R.string.brand_subtitle),
                        style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 1.6.sp),
                        color = InstrumentAmber,
                    )
                }
            }

            // Mode Selection Row (Free Drive, Reverse Park / Marcharyal, Manual Drills)
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SectionHeader(title = "MODE")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ModeCard(
                        title = stringResource(R.string.label_free_drive),
                        subtitle = stringResource(R.string.label_free_drive_sub),
                        icon = Icons.Default.Speed,
                        selected = state.selectedMode == GameMode.FREE_DRIVE,
                        accent = RacingCrimson,
                        testTag = "mode_free_drive",
                        onClick = { onSelectMode(GameMode.FREE_DRIVE) },
                        modifier = Modifier.weight(1f),
                    )
                    ModeCard(
                        title = stringResource(R.string.label_reverse_park),
                        subtitle = stringResource(R.string.label_reverse_park_sub),
                        icon = Icons.Default.LocalParking,
                        selected = state.selectedMode == GameMode.REVERSE_PARK,
                        accent = ReverseBlue,
                        testTag = "mode_reverse_park",
                        onClick = { onSelectMode(GameMode.REVERSE_PARK) },
                        modifier = Modifier.weight(1f),
                    )
                    ModeCard(
                        title = stringResource(R.string.label_manual_school),
                        subtitle = stringResource(R.string.label_manual_school_sub),
                        icon = Icons.Default.DirectionsCar,
                        selected = state.selectedMode == GameMode.MANUAL_DRILLS,
                        accent = InstrumentAmber,
                        testTag = "mode_manual_drills",
                        onClick = { onSelectMode(GameMode.MANUAL_DRILLS) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Garage Car Selector Carousel
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    SectionHeader(title = stringResource(R.string.label_select_car))
                }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(CarCatalog.all, key = { it.id }) { car ->
                        CarShowcaseCard(
                            car = car,
                            selected = car.id == state.selectedCar.id,
                            onClick = { onSelectCar(car) },
                        )
                    }
                }
            }

            // Route Selector
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SectionHeader(title = stringResource(R.string.label_select_route))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    RoutePill(
                        label = stringResource(R.string.route_atlas),
                        icon = Icons.Default.Terrain,
                        selected = state.selectedRoute == RouteId.ATLAS_SUNSET,
                        accent = InstrumentAmber,
                        testTag = "route_atlas",
                        onClick = { onSelectRoute(RouteId.ATLAS_SUNSET) },
                        modifier = Modifier.weight(1f),
                    )
                    RoutePill(
                        label = stringResource(R.string.route_coastal),
                        icon = Icons.Default.Water,
                        selected = state.selectedRoute == RouteId.COASTAL_CORNICHE,
                        accent = GaugeCyan,
                        testTag = "route_coastal",
                        onClick = { onSelectRoute(RouteId.COASTAL_CORNICHE) },
                        modifier = Modifier.weight(1f),
                    )
                    RoutePill(
                        label = stringResource(R.string.route_city),
                        icon = Icons.Default.NightsStay,
                        selected = state.selectedRoute == RouteId.CITY_NIGHT,
                        accent = ReverseBlue,
                        testTag = "route_city",
                        onClick = { onSelectRoute(RouteId.CITY_NIGHT) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Pedal Labels Preference Toggle (Darija: Lombryaj / Lfran / Ksiratour vs English)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(CarbonSurface)
                    .border(1.dp, PanelBorder, RoundedCornerShape(14.dp))
                    .clickable(onClick = onToggleDarija)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .testTag("darija_labels_row"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(
                        imageVector = Icons.Default.Translate,
                        contentDescription = stringResource(R.string.cd_labels_toggle),
                        tint = GaugeCyan,
                        modifier = Modifier.size(20.dp),
                    )
                    Column {
                        Text(
                            text = "Darija Pedal Labels",
                            style = MaterialTheme.typography.titleMedium,
                            color = InkLight,
                        )
                        Text(
                            text = "Lombryaj · Lfran · Ksiratour · Marcharyal",
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkDim,
                        )
                    }
                }
                Switch(
                    checked = state.showDarijaLabels,
                    onCheckedChange = { onToggleDarija() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = InkLight,
                        checkedTrackColor = ReadyEmerald,
                    ),
                )
            }
        }

        // Fixed Bottom Primary Start Button respecting navigation bar insets
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .widthIn(max = 680.dp)
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.38f to AsphaltDark.copy(alpha = 0.96f),
                        1f to AsphaltDark,
                    ),
                )
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Button(
                onClick = onStartDrive,
                colors = ButtonDefaults.buttonColors(containerColor = RacingCrimson),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("start_drive_button"),
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(24.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.label_start_drive),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = 18.sp,
                        letterSpacing = 1.2.sp,
                    ),
                    color = Color.White,
                )
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge.copy(
            fontSize = 12.sp,
            letterSpacing = 1.8.sp,
        ),
        color = InkDim,
    )
}

@Composable
private fun ModeCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    accent: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val borderCol by animateColorAsState(if (selected) accent else PanelBorder, label = "mode_border")
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) accent.copy(alpha = 0.14f) else CarbonSurface)
            .border(1.5.dp, borderCol, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 12.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(if (selected) accent.copy(alpha = 0.25f) else CockpitElevated),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) accent else InkDim,
                modifier = Modifier.size(18.dp),
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
            color = if (selected) InkLight else InkDim,
            maxLines = 1,
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
            color = if (selected) accent else InkDim,
            maxLines = 1,
        )
    }
}

@Composable
private fun CarShowcaseCard(
    car: CarSpec,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val isPreview = LocalInspectionMode.current
    val placeholder = if (isPreview) painterResource(car.previewRes) else null
    val borderColor by animateColorAsState(if (selected) car.gaugeAccent else PanelBorder, label = "car_border")

    Column(
        modifier = Modifier
            .width(226.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(CarbonSurface)
            .border(if (selected) 2.dp else 1.dp, borderColor, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("car_card_${car.id}"),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(4f / 3f),
        ) {
            AsyncImage(
                model = car.previewRes,
                contentDescription = car.name,
                placeholder = placeholder,
                error = placeholder,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(AsphaltDark.copy(alpha = 0.82f))
                    .border(1.dp, car.gaugeAccent.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 7.dp, vertical = 3.dp),
            ) {
                Text(
                    text = car.badge,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                    color = car.gaugeAccent,
                )
            }
        }
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = car.name,
                    style = MaterialTheme.typography.titleLarge,
                    color = InkLight,
                )
                Text(
                    text = "${car.horsepower} HP",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = car.gaugeAccent,
                )
            }
            Text(
                text = car.engineLabel,
                style = MaterialTheme.typography.bodyMedium,
                color = InkDim,
            )
        }
    }
}

@Composable
private fun RoutePill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    accent: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) accent.copy(alpha = 0.16f) else CarbonSurface)
            .border(1.dp, if (selected) accent else PanelBorder, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 10.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) accent else InkDim,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = if (selected) InkLight else InkDim,
            maxLines = 1,
        )
    }
}
