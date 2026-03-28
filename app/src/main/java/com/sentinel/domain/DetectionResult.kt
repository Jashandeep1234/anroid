package com.sentinel.domain

/**
 * Represents the result of deepfake detection analysis.
 *
 * @param confidenceScore Probability that the content is authentic (0.0 = deepfake, 1.0 = authentic)
 * @param isLikelyDeepfake Boolean flag based on threshold (default 0.5)
 * @param uncertaintyReason Human-readable explanation of uncertainty factors
 * @param signals Map of individual detection signal scores
 * @param processingTimeMs Time taken for processing in milliseconds
 */
data class DetectionResult(
    val confidenceScore: Float,
    val isLikelyDeepfake: Boolean = confidenceScore < 0.5f,
    val authenticityLabel: String = when {
        confidenceScore >= 0.75f -> "Likely Authentic"
        confidenceScore >= 0.5f -> "Possibly Authentic"
        confidenceScore >= 0.25f -> "Possibly Manipulated"
        else -> "Likely Manipulated"
    },
    val uncertaintyReason: String,
    val signals: SignalScores = SignalScores(),
    val processingTimeMs: Long = 0L,
    val facesDetected: Int = 0
) {
    companion object {
        val EMPTY = DetectionResult(
            confidenceScore = 0.5f,
            uncertaintyReason = "No analysis performed",
            signals = SignalScores()
        )
    }
}

/**
 * Individual signal scores for multi-signal detection.
 */
data class SignalScores(
    val facialConsistency: Float = 0.5f,
    val temporalCoherence: Float = 0.5f,
    val biologicalSignals: Float = 0.5f,
    val textureAnalysis: Float = 0.5f
) {
    fun toMap(): Map<String, Float> = mapOf(
        "Facial Consistency" to facialConsistency,
        "Temporal Coherence" to temporalCoherence,
        "Biological Signals" to biologicalSignals,
        "Texture Analysis" to textureAnalysis
    )
}