package com.sentinel.detection

import com.sentinel.domain.SignalScores
import kotlin.math.exp
import kotlin.math.sqrt

/**
 * Fuses multiple detection signals into a single confidence score.
 * Uses weighted combination with uncertainty estimation.
 */
class SignalFusion {

    // Weights for different signals (can be tuned based on model performance)
    private val weights = SignalWeights(
        facialConsistency = 0.35f,
        temporalCoherence = 0.30f,
        biologicalSignals = 0.20f,
        textureAnalysis = 0.15f
    )

    // Signal history for temporal smoothing
    private val signalHistory = SignalHistory(maxSize = 15)

    /**
     * Combine multiple signals into final confidence score.
     * @param signals Individual signal scores (0-1)
     * @return Combined confidence score (0-1)
     */
    fun combineSignals(signals: SignalScores): Float {
        // Add to history for smoothing
        signalHistory.add(signals)

        // Get smoothed signals
        val smoothed = signalHistory.getAverage()

        // Weighted combination
        val combined = (
            smoothed.facialConsistency * weights.facialConsistency +
            smoothed.temporalCoherence * weights.temporalCoherence +
            smoothed.biologicalSignals * weights.biologicalSignals +
            smoothed.textureAnalysis * weights.textureAnalysis
        )

        // Apply confidence scaling
        return scaleConfidence(combined)
    }

    /**
     * Get uncertainty explanation based on signal patterns.
     */
    fun getUncertaintyExplanation(signals: SignalScores): String {
        val smoothed = signalHistory.getAverage()
        val explanations = mutableListOf<String>()

        // Check for conflicting signals
        val signalValues = listOf(
            Pair("Facial Consistency", smoothed.facialConsistency),
            Pair("Temporal Coherence", smoothed.temporalCoherence),
            Pair("Biological Signals", smoothed.biologicalSignals),
            Pair("Texture Analysis", smoothed.textureAnalysis)
        )

        // Find low-scoring signals
        val lowSignals = signalValues.filter { it.second < 0.4f }
        val highSignals = signalValues.filter { it.second >= 0.6f }

        if (lowSignals.isNotEmpty()) {
            explanations.add("Low scores in: ${lowSignals.joinToString(", ") { it.first }}")
        }

        // Check for signal disagreement
        if (lowSignals.isNotEmpty() && highSignals.isNotEmpty()) {
            explanations.add("Signal disagreement detected")
        }

        // Check for variance in history
        val variance = signalHistory.getVariance()
        if (variance > 0.1f) {
            explanations.add("High temporal variance in signals")
        }

        return if (explanations.isEmpty()) {
            "All signals appear consistent"
        } else {
            explanations.joinToString(". ")
        }
    }

    /**
     * Scale raw combined score to calibrated confidence.
     */
    private fun scaleConfidence(rawScore: Float): Float {
        // Apply sigmoid-like scaling for better separation
        // Centered around 0.5 with controlled steepness
        val centered = (rawScore - 0.5f) * 4f // Amplify differences
        val scaled = 1f / (1f + exp(-centered))
        return scaled.coerceIn(0f, 1f)
    }

    /**
     * Reset signal history.
     */
    fun reset() {
        signalHistory.clear()
    }

    /**
     * Get current weights (for debugging/tuning).
     */
    fun getWeights(): SignalWeights = weights

    data class SignalWeights(
        val facialConsistency: Float,
        val temporalCoherence: Float,
        val biologicalSignals: Float,
        val textureAnalysis: Float
    )
}

/**
 * Maintains history of signal scores for temporal smoothing.
 */
private class SignalHistory(private val maxSize: Int) {
    private val history = mutableListOf<SignalScores>()

    fun add(signals: SignalScores) {
        history.add(signals)
        if (history.size > maxSize) {
            history.removeAt(0)
        }
    }

    fun getAverage(): SignalScores {
        if (history.isEmpty()) return SignalScores()

        val avgFacial = history.map { it.facialConsistency }.average().toFloat()
        val avgTemporal = history.map { it.temporalCoherence }.average().toFloat()
        val avgBio = history.map { it.biologicalSignals }.average().toFloat()
        val avgTexture = history.map { it.textureAnalysis }.average().toFloat()

        return SignalScores(
            facialConsistency = avgFacial,
            temporalCoherence = avgTemporal,
            biologicalSignals = avgBio,
            textureAnalysis = avgTexture
        )
    }

    fun getVariance(): Float {
        if (history.size < 2) return 0f

        val allValues = history.flatMap {
            listOf(
                it.facialConsistency,
                it.temporalCoherence,
                it.biologicalSignals,
                it.textureAnalysis
            )
        }

        val mean = allValues.average()
        val variance = allValues.map { (it - mean) * (it - mean) }.average()
        return variance.toFloat()
    }

    fun clear() {
        history.clear()
    }
}