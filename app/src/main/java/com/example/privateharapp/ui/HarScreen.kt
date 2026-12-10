package com.example.privateharapp.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Accessibility
import androidx.compose.material.icons.filled.Chair
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Hotel
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.NorthEast
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SouthEast
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.privateharapp.data.ActivityType
import com.example.privateharapp.ui.theme.AccentAmber
import com.example.privateharapp.ui.theme.AccentIndigo
import com.example.privateharapp.ui.theme.AccentOrange
import com.example.privateharapp.ui.theme.AccentRose
import com.example.privateharapp.ui.theme.AccentSky
import com.example.privateharapp.ui.theme.EmeraldDark
import com.example.privateharapp.ui.theme.EmeraldLight
import com.example.privateharapp.ui.theme.EmeraldPrimary
import com.example.privateharapp.ui.theme.PrivacyGreen
import com.example.privateharapp.ui.theme.PrivacyGreenBg
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HarScreen(viewModel: HarViewModel) {
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Private HAR",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            )
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp),
            contentPadding = PaddingValues(top = 8.dp, bottom = 84.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Requirement 6: A small green pill badge at the top saying "100% On-Device • 0 MB Data Sent"
            item {
                PrivacyBadge()
            }

            // Hero Detected Activity Card
            item {
                ActivityHeroCard(
                    isRunning = uiState.isRunning,
                    activity = uiState.currentActivity,
                    confidence = uiState.confidence,
                    bufferProgress = uiState.bufferProgress,
                    statusMessage = uiState.statusMessage
                )
            }

            // Start / Stop Detection Button
            item {
                ControlActionSection(
                    isRunning = uiState.isRunning,
                    onToggle = { viewModel.toggleDetection() }
                )
            }

            // Activity Distribution Breakdown
            item {
                ActivityBreakdownCard(
                    confidences = uiState.activityConfidences,
                    activeActivity = if (uiState.isRunning && uiState.bufferProgress >= 1f) uiState.currentActivity else null
                )
            }

            // Real-time Sensor Telemetry
            item {
                SensorTelemetryCard(
                    accX = uiState.latestSensorSnapshot.accX,
                    accY = uiState.latestSensorSnapshot.accY,
                    accZ = uiState.latestSensorSnapshot.accZ,
                    gyroX = uiState.latestSensorSnapshot.gyroX,
                    gyroY = uiState.latestSensorSnapshot.gyroY,
                    gyroZ = uiState.latestSensorSnapshot.gyroZ,
                    inferenceTimeMs = uiState.inferenceTimeMs,
                    totalInferences = uiState.totalInferences,
                    isRunning = uiState.isRunning
                )
            }

            // Privacy Assurance Note
            item {
                PrivacyCard()
            }
        }
    }
}

/**
 * Requirement 6: A small green pill badge at the top saying "100% On-Device • 0 MB Data Sent"
 */
@Composable
fun PrivacyBadge() {
    Surface(
        shape = CircleShape,
        color = PrivacyGreenBg,
        border = androidx.compose.foundation.BorderStroke(1.dp, PrivacyGreen.copy(alpha = 0.5f)),
        modifier = Modifier.padding(vertical = 4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(PrivacyGreen)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "100% On-Device • 0 MB Data Sent",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    color = PrivacyGreen
                )
            )
        }
    }
}

/**
 * Clean modern card displaying detected activity in large text with matching icon and confidence bar.
 */
@Composable
fun ActivityHeroCard(
    isRunning: Boolean,
    activity: ActivityType,
    confidence: Float,
    bufferProgress: Float,
    statusMessage: String
) {
    val animatedConfidence by animateFloatAsState(
        targetValue = if (isRunning && bufferProgress >= 1f) confidence / 100f else 0f,
        animationSpec = tween(durationMillis = 350, easing = FastOutSlowInEasing),
        label = "confidenceAnimation"
    )

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val icon = getActivityIcon(activity)
            val iconTint = getActivityColor(activity)

            // Animated Activity Icon Container
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(88.dp)
                    .clip(CircleShape)
                    .background(iconTint.copy(alpha = 0.15f))
                    .border(2.dp, iconTint.copy(alpha = 0.35f), CircleShape)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = activity.label,
                    tint = iconTint,
                    modifier = Modifier.size(46.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Detected Activity in large text
            Text(
                text = if (isRunning) activity.label else "Detection Paused",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = if (isRunning) activity.description else "Press Start to begin tracking physical activity",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Confidence percentage bar & readout
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Confidence",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (isRunning && bufferProgress >= 1f) {
                            String.format(Locale.US, "%.1f%%", confidence)
                        } else if (isRunning) {
                            String.format(Locale.US, "Buffering %d%%", (bufferProgress * 100).toInt())
                        } else {
                            "--"
                        },
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        color = if (isRunning) EmeraldLight else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                LinearProgressIndicator(
                    progress = if (bufferProgress < 1f && isRunning) bufferProgress else animatedConfidence,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(CircleShape),
                    color = if (bufferProgress < 1f && isRunning) AccentIndigo else EmeraldLight,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    strokeCap = StrokeCap.Round
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = statusMessage,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Prominent Start / Stop Detection Button
 */
@Composable
fun ControlActionSection(
    isRunning: Boolean,
    onToggle: () -> Unit
) {
    val buttonColor by animateColorAsState(
        targetValue = if (isRunning) AccentRose else EmeraldDark,
        animationSpec = tween(durationMillis = 300),
        label = "buttonColor"
    )

    Button(
        onClick = onToggle,
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = buttonColor
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
    ) {
        Icon(
            imageVector = if (isRunning) Icons.Default.Stop else Icons.Default.PlayArrow,
            contentDescription = if (isRunning) "Stop" else "Start",
            tint = Color.White,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = if (isRunning) "Stop Detection" else "Start Detection",
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        )
    }
}

/**
 * Breakdown of all 6 activities with confidence percentages
 */
@Composable
fun ActivityBreakdownCard(
    confidences: List<Pair<ActivityType, Float>>,
    activeActivity: ActivityType?
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Text(
                text = "Activity Probabilities",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.SemiBold
                ),
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(14.dp))

            confidences.forEach { (type, percentage) ->
                val isCurrent = activeActivity == type
                val barProgress by animateFloatAsState(
                    targetValue = (percentage / 100f).coerceIn(0f, 1f),
                    animationSpec = tween(300),
                    label = "bar_${type.id}"
                )

                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = getActivityIcon(type),
                                contentDescription = null,
                                tint = if (isCurrent) EmeraldLight else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = type.label,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal
                                ),
                                color = if (isCurrent) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Text(
                            text = String.format(Locale.US, "%.1f%%", percentage),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal
                            ),
                            color = if (isCurrent) EmeraldLight else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    LinearProgressIndicator(
                        progress = barProgress,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape),
                        color = if (isCurrent) EmeraldLight else MaterialTheme.colorScheme.surfaceVariant,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        strokeCap = StrokeCap.Round
                    )
                }
            }
        }
    }
}

/**
 * Sensor metrics and inference pipeline telemetry card
 */
@Composable
fun SensorTelemetryCard(
    accX: Float,
    accY: Float,
    accZ: Float,
    gyroX: Float,
    gyroY: Float,
    gyroZ: Float,
    inferenceTimeMs: Long,
    totalInferences: Int,
    isRunning: Boolean
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Live Sensor Telemetry",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Speed,
                        contentDescription = null,
                        tint = EmeraldLight,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "50 Hz (20ms)",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldLight
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Accelerometer row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SensorMetricChip(
                    title = "Acc X",
                    value = String.format(Locale.US, "%+.2f g", accX),
                    modifier = Modifier.weight(1f)
                )
                SensorMetricChip(
                    title = "Acc Y",
                    value = String.format(Locale.US, "%+.2f g", accY),
                    modifier = Modifier.weight(1f)
                )
                SensorMetricChip(
                    title = "Acc Z",
                    value = String.format(Locale.US, "%+.2f g", accZ),
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Gyroscope row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SensorMetricChip(
                    title = "Gyro X",
                    value = String.format(Locale.US, "%+.2f r/s", gyroX),
                    modifier = Modifier.weight(1f)
                )
                SensorMetricChip(
                    title = "Gyro Y",
                    value = String.format(Locale.US, "%+.2f r/s", gyroY),
                    modifier = Modifier.weight(1f)
                )
                SensorMetricChip(
                    title = "Gyro Z",
                    value = String.format(Locale.US, "%+.2f r/s", gyroZ),
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Engine stats
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    .padding(10.dp),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Window", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("128 samples", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Inference Time", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(if (isRunning && inferenceTimeMs > 0) "${inferenceTimeMs} ms" else "--", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Evaluations", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("$totalInferences", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                }
            }
        }
    }
}

@Composable
fun SensorMetricChip(
    title: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
            .padding(vertical = 8.dp, horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

/**
 * Privacy guarantee information card
 */
@Composable
fun PrivacyCard() {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Default.Security,
                contentDescription = "Security",
                tint = PrivacyGreen,
                modifier = Modifier
                    .size(24.dp)
                    .padding(top = 2.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = "Zero Network Exposure",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "This application requests no internet or networking permissions. Model inference runs entirely in volatile RAM using ONNX Runtime for Android.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

fun getActivityIcon(activity: ActivityType): ImageVector {
    return when (activity) {
        ActivityType.WALKING -> Icons.Default.DirectionsWalk
        ActivityType.WALKING_UPSTAIRS -> Icons.Default.NorthEast
        ActivityType.WALKING_DOWNSTAIRS -> Icons.Default.SouthEast
        ActivityType.SITTING -> Icons.Default.Chair
        ActivityType.STANDING -> Icons.Default.Accessibility
        ActivityType.LYING_DOWN -> Icons.Default.Hotel
        ActivityType.RUNNING -> Icons.Default.DirectionsRun
    }
}

fun getActivityColor(activity: ActivityType): Color {
    return when (activity) {
        ActivityType.WALKING -> EmeraldLight
        ActivityType.WALKING_UPSTAIRS -> AccentSky
        ActivityType.WALKING_DOWNSTAIRS -> AccentIndigo
        ActivityType.SITTING -> AccentAmber
        ActivityType.STANDING -> EmeraldPrimary
        ActivityType.LYING_DOWN -> AccentRose
        ActivityType.RUNNING -> AccentOrange
    }
}
