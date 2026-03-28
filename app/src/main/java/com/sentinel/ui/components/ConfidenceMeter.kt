package com.sentinel.ui.components

import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sentinel.ui.theme.AlertRed
import com.sentinel.ui.theme.AlertRedLight
import com.sentinel.ui.theme.AuthenticGreen
import com.sentinel.ui.theme.AuthenticGreenLight
import com.sentinel.ui.theme.WarningOrange
import com.sentinel.ui.theme.ConfidenceHighEnd
import com.sentinel.ui.theme.ConfidenceHighStart
import com.sentinel.ui.theme.ConfidenceLowEnd
import com.sentinel.ui.theme.ConfidenceLowStart
import com.sentinel.ui.theme.ConfidenceMidEnd
import com.sentinel.ui.theme.ConfidenceMidStart
import com.sentinel.ui.theme.SurfaceLight
import com.sentinel.ui.theme.TextPrimary
import com.sentinel.ui.theme.TextSecondary

/**
 * Animated confidence meter showing deepfake detection probability.
 */
@Composable
fun ConfidenceMeter(
    confidence: Float,
    modifier: Modifier = Modifier,
    showDetails: Boolean = true
) {
    val animatedConfidence by animateFloatAsState(
        targetValue = confidence,
        animationSpec = tween(durationMillis = 300),
        label = "confidence_animation"
    )

    val displayPercentage = (animatedConfidence * 100).toInt()

    val (color, gradientColors) = remember(confidence) {
        when {
            confidence >= 0.7f -> Pair(AuthenticGreen, listOf(ConfidenceHighStart, ConfidenceHighEnd))
            confidence >= 0.4f -> Pair(WarningOrange, listOf(ConfidenceMidStart, ConfidenceMidEnd))
            else -> Pair(AlertRed, listOf(ConfidenceLowStart, ConfidenceLowEnd))
        }
    }

    val statusText = remember(confidence) {
        when {
            confidence >= 0.75f -> "Likely Authentic"
            confidence >= 0.5f -> "Possibly Authentic"
            confidence >= 0.25f -> "Possibly Manipulated"
            else -> "Likely Manipulated"
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Main confidence score
        Box(
            modifier = Modifier
                .size(180.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = gradientColors.map { it.copy(alpha = 0.3f) }
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "$displayPercentage%",
                    style = MaterialTheme.typography.displayLarge,
                    color = color,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Progress bar
        Box(
            modifier = Modifier
                .fillMaxWidth(0.8f)
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(SurfaceLight)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedConfidence)
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(
                        Brush.horizontalGradient(gradientColors)
                    )
            )
        }

        // Labels
        Row(
            modifier = Modifier
                .fillMaxWidth(0.8f)
                .padding(top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Fake",
                style = MaterialTheme.typography.labelSmall,
                color = AlertRed
            )
            Text(
                text = "Authentic",
                style = MaterialTheme.typography.labelSmall,
                color = AuthenticGreen
            )
        }

        if (showDetails) {
            Spacer(modifier = Modifier.height(24.dp))
            ConfidenceLegend()
        }
    }
}

@Composable
private fun ConfidenceLegend() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
    ) {
        Text(
            text = "Confidence Level Guide",
            style = MaterialTheme.typography.labelLarge,
            color = TextPrimary,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        LegendItem(
            color = AuthenticGreen,
            label = "70-100%",
            description = "High confidence authentic content"
        )
        LegendItem(
            color = WarningOrange,
            label = "40-69%",
            description = "Uncertain - review recommended"
        )
        LegendItem(
            color = AlertRed,
            label = "0-39%",
            description = "High confidence manipulation detected"
        )
    }
}

@Composable
private fun LegendItem(
    color: Color,
    label: String,
    description: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(12.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = TextPrimary,
            modifier = Modifier.padding(start = 8.dp, end = 8.dp)
        )
        Text(
            text = description,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
    }
}