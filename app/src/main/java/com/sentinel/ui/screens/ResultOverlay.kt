package com.sentinel.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import com.sentinel.domain.AnalysisState
import com.sentinel.domain.DetectionResult
import com.sentinel.domain.SignalScores
import com.sentinel.ui.components.CompactStatusIndicator
import com.sentinel.ui.components.ConfidenceMeter
import com.sentinel.ui.theme.AlertRed
import com.sentinel.ui.theme.AuthenticGreen
import com.sentinel.ui.theme.BackgroundDark
import com.sentinel.ui.theme.SurfaceDark
import com.sentinel.ui.theme.TextPrimary
import com.sentinel.ui.theme.TextSecondary
import com.sentinel.ui.theme.WarningOrange

/**
 * Overlay showing detection results on top of camera preview.
 */
@Composable
fun ResultOverlay(
    state: AnalysisState,
    showDetails: Boolean = true,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxSize()
    ) {
        // Top status bar
        AnimatedVisibility(
            visible = true,
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it },
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            CompactStatusIndicator(
                state = state,
                modifier = Modifier.padding(top = 32.dp)
            )
        }

        // Bottom result panel
        AnimatedVisibility(
            visible = state.hasResult || state is AnalysisState.Processing,
            enter = fadeIn() + slideInVertically { it },
            exit = fadeOut() + slideOutVertically { it },
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            ResultPanel(
                state = state,
                showDetails = showDetails,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun ResultPanel(
    state: AnalysisState,
    showDetails: Boolean,
    modifier: Modifier = Modifier
) {
    val result = when (state) {
        is AnalysisState.Result -> state.detectionResult
        is AnalysisState.Processing -> DetectionResult.EMPTY
        else -> null
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        BackgroundDark.copy(alpha = 0.95f),
                        BackgroundDark.copy(alpha = 0.85f)
                    )
                )
            )
            .padding(24.dp)
    ) {
        if (result != null && showDetails) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Confidence score
                ConfidenceMeter(
                    confidence = result.confidenceScore,
                    showDetails = false
                )

                if (state is AnalysisState.Result) {
                    Spacer(modifier = Modifier.height(16.dp))

                    // Uncertainty explanation
                    Text(
                        text = result.uncertaintyReason,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Signal breakdown
                    SignalBreakdown(
                        signals = result.signals,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Performance info
                    Text(
                        text = "Processed in ${result.processingTimeMs}ms • ${result.facesDetected} face(s)",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary.copy(alpha = 0.7f),
                        modifier = Modifier.padding(top = 12.dp)
                    )
                }
            }
        } else if (state is AnalysisState.Processing) {
            // Processing state
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Analyzing...",
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary
                )
                Text(
                    text = "${state.frameCount} frames processed",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun SignalBreakdown(
    signals: SignalScores,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 16.dp)
    ) {
        Text(
            text = "Detection Signals",
            style = MaterialTheme.typography.labelLarge,
            color = TextPrimary,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        SignalBar(
            label = "Facial Consistency",
            value = signals.facialConsistency
        )
        SignalBar(
            label = "Temporal Coherence",
            value = signals.temporalCoherence
        )
        SignalBar(
            label = "Biological Signals",
            value = signals.biologicalSignals
        )
        SignalBar(
            label = "Texture Analysis",
            value = signals.textureAnalysis
        )
    }
}

@Composable
private fun SignalBar(
    label: String,
    value: Float
) {
    val color = when {
        value >= 0.7f -> AuthenticGreen
        value >= 0.4f -> WarningOrange
        else -> AlertRed
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            modifier = Modifier.weight(1f)
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(SurfaceDark)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(value)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(color)
            )
        }

        Text(
            text = "${(value * 100).toInt()}%",
            style = MaterialTheme.typography.labelSmall,
            color = color,
            modifier = Modifier.padding(start = 8.dp)
        )
    }
}