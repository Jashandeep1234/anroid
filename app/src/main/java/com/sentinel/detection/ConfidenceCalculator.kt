package com.sentinel.detection

import com.sentinel.domain.SignalScores
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Calculates calibrated confidence scores from raw detection signals.
 * Provides uncertainty quantification and result interpretation.
 */
class ConfidenceCalculator {

    // Calibration parameters (tune based on validation data)
    private val calibrationParams = CalibrationParams(
        threshold = 0.5f,
        sensitivity = 1.2f,
        uncertaintyMargin = 0.1f
    )

    // Minimum confidence thresholds for different labels
    private val labelThresholds = mapOf(
        "Likely Authentic" to 0.75f,
        "Possibly Authentic" to 0.5f,
        "Possibly Manipulated" to 0.25f,
        "Likely Manipulated" to 0.0f
    )

    /**
     * Calculate calibrated confidence from raw signals.
     */
    fun calculateConfidence(signals: SignalScores): ConfidenceResult {
        // Get combined raw score
        val rawScore = combineRawSignals(signals)

        // Apply calibration
        val calibrated = calibrateScore(rawScore)

        // Calculate uncertainty
        val uncertainty = calculateUncertainty(signals, calibrated)

        // Determine label
        val label = determineLabel(calibrated)

        // Generate explanation
        val explanation = generateExplanation(signals, calibrated, uncertainty)

        return ConfidenceResult(
            confidence = calibrated,
            uncertainty = uncertainty,
            label = label,
            explanation = explanation,
            signals = signals
        )
    }

    /**
     * Combine raw signal scores using weighted geometric mean.
     */
    private fun combineRawSignals(signals: SignalScores): Float {
        // Weights for each signal
        val weights = floatArrayOf(0.35f, 0.30f, 0.20f, 0.15f)
        val values = floatArrayOf(
            signals.facialConsistency,
            signals.temporalCoherence,
            signals.biologicalSignals,
            signals.textureAnalysis
        )

        // Weighted arithmetic mean
        var sum = 0f
        for (i in weights.indices) {
            sum += weights[i] * values[i]
        }

        return sum
    }

    /**
     * Calibrate raw score using sigmoid function.
     */
    private fun calibrateScore(raw: Float): Float {
        // Apply sigmoid calibration
        val centered = (raw - calibrationParams.threshold) * calibrationParams.sensitivity
        val sigmoid = 1f / (1f + kotlin.math.exp(-centered))
        return sigmoid
    }

    /**
     * Calculate uncertainty based on signal variance and magnitude.
     */
    private fun calculateUncertainty(signals: SignalScores, confidence: Float): Float {
        // Variance among signals
        val values = listOf(
            signals.facialConsistency,
            signals.temporalCoherence,
            signals.biologicalSignals,
            signals.textureAnalysis
        )
        val mean = values.average().toFloat()
        val variance = values.map { (it - mean) * (it - mean) }.average().toFloat()

        // Distance from decision boundary
        val boundaryDistance = abs(confidence - 0.5f)

        // Combine factors
        val uncertainty = min(1f, variance * 2f + (1f - boundaryDistance * 2f) * calibrationParams.uncertaintyMargin)

        return uncertainty.coerceIn(0f, 1f)
    }

    /**
     * Determine confidence label based on threshold.
     */
    private fun determineLabel(confidence: Float): String {
        return when {
            confidence >= labelThresholds["Likely Authentic"]!! -> "Likely Authentic"
            confidence >= labelThresholds["Possibly Authentic"]!! -> "Possibly Authentic"
            confidence >= labelThresholds["Possibly Manipulated"]!! -> "Possibly Manipulated"
            else -> "Likely Manipulated"
        }
    }

    /**
     * Generate human-readable explanation.
     */
    private fun generateExplanation(
        signals: SignalScores,
        confidence: Float,
        uncertainty: Float
    ): String {
        val factors = mutableListOf<String>()

        // Check individual signals
        if (signals.facialConsistency < 0.4f) {
            factors.add("facial boundary artifacts")
        }
        if (signals.temporalCoherence < 0.4f) {
            factors.add("frame inconsistencies")
        }
        if (signals.biologicalSignals < 0.4f) {
            factors.add("unnatural biological signals")
        }
        if (signals.textureAnalysis < 0.4f) {
            factors.add("texture anomalies")
        }

        // High uncertainty
        if (uncertainty > 0.3f) {
            factors.add("high uncertainty")
        }

        return when {
            confidence >= 0.75f && factors.isEmpty() -> "High confidence in authenticity. All detection signals are consistent."
            confidence >= 0.75f -> "Likely authentic with some concerns: ${factors.joinToString(", ")}."
            confidence >= 0.5f -> "Content appears moderately authentic. ${if (factors.isNotEmpty()) "Concerns: ${factors.joinToString(", ")}" else "No strong indicators of manipulation."}"
            confidence >= 0.25f -> "Potential manipulation detected. Indicators: ${factors.joinToString(", ")}."
            else -> "Strong indicators of manipulation detected: ${factors.joinToString(", ")}. Exercise caution."
        }
    }

    data class CalibrationParams(
        val threshold: Float,
        val sensitivity: Float,
        val uncertaintyMargin: Float
    )

    data class ConfidenceResult(
        val confidence: Float,
        val uncertainty: Float,
        val label: String,
        val explanation: String,
        val signals: SignalScores
    )
}