package com.sentinel.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.sentinel.domain.AnalysisState
import com.sentinel.ui.theme.AlertRed
import com.sentinel.ui.theme.AuthenticGreen
import com.sentinel.ui.theme.SurfaceLight
import com.sentinel.ui.theme.TextPrimary
import com.sentinel.ui.theme.TextSecondary
import com.sentinel.ui.theme.WarningOrange

/**
 * Status indicator showing current analysis state.
 */
@Composable
fun StatusIndicator(
    state: AnalysisState,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")

    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(SurfaceLight.copy(alpha = 0.9f))
            .padding(16.dp)
    ) {
        when (state) {
            is AnalysisState.Idle -> {
                StatusRow(
                    icon = Icons.Rounded.CameraAlt,
                    iconColor = TextSecondary,
                    title = "Ready",
                    subtitle = "Point camera at a video or person"
                )
            }

            is AnalysisState.NoFace -> {
                StatusRow(
                    icon = Icons.Rounded.Face,
                    iconColor = WarningOrange,
                    title = "No Face Detected",
                    subtitle = "Position camera to capture faces",
                    animate = true,
                    pulseAlpha = pulseAlpha
                )
            }

            is AnalysisState.Processing -> {
                Column {
                    StatusRow(
                        icon = Icons.Rounded.Face,
                        iconColor = AuthenticGreen,
                        title = "Analyzing",
                        subtitle = "Processing ${state.frameCount} frames",
                        animate = true,
                        pulseAlpha = pulseAlpha
                    )
                    if (state.fps > 0) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "${String.format("%.1f", state.fps)} FPS",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            is AnalysisState.Result -> {
                val result = state.detectionResult
                val (icon, color) = if (result.isLikelyDeepfake) {
                    Icons.Rounded.Warning to AlertRed
                } else {
                    Icons.Rounded.CheckCircle to AuthenticGreen
                }

                StatusRow(
                    icon = icon,
                    iconColor = color,
                    title = result.authenticityLabel,
                    subtitle = result.uncertaintyReason.take(60) +
                        if (result.uncertaintyReason.length > 60) "..." else ""
                )
            }

            is AnalysisState.Error -> {
                StatusRow(
                    icon = Icons.Rounded.Error,
                    iconColor = AlertRed,
                    title = "Error",
                    subtitle = state.message
                )
            }
        }
    }
}

@Composable
private fun StatusRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconColor: Color,
    title: String,
    subtitle: String,
    animate: Boolean = false,
    pulseAlpha: Float = 1f
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(iconColor.copy(alpha = if (animate) pulseAlpha * 0.2f else 0.2f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(24.dp)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }
    }
}

/**
 * Compact status indicator for overlay use.
 */
@Composable
fun CompactStatusIndicator(
    state: AnalysisState,
    modifier: Modifier = Modifier
) {
    val (icon, color, text) = when (state) {
        is AnalysisState.Idle -> Triple(Icons.Rounded.CameraAlt, TextSecondary, "Ready")
        is AnalysisState.NoFace -> Triple(Icons.Rounded.Face, WarningOrange, "No Face")
        is AnalysisState.Processing -> Triple(Icons.Rounded.Face, AuthenticGreen, "Analyzing")
        is AnalysisState.Result -> {
            if (state.detectionResult.isLikelyDeepfake) {
                Triple(Icons.Rounded.Warning, AlertRed, "Manipulated")
            } else {
                Triple(Icons.Rounded.CheckCircle, AuthenticGreen, "Authentic")
            }
        }
        is AnalysisState.Error -> Triple(Icons.Rounded.Error, AlertRed, "Error")
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(SurfaceLight.copy(alpha = 0.8f))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = TextPrimary
        )
    }
}