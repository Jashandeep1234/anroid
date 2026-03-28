package com.sentinel.domain

/**
 * Represents the current state of video analysis.
 */
sealed class AnalysisState {
    /** Initial state - waiting for camera */
    data object Idle : AnalysisState()

    /** Camera is active but no faces detected */
    data object NoFace : AnalysisState()

    /** Processing frames */
    data class Processing(
        val frameCount: Int = 0,
        val fps: Float = 0f
    ) : AnalysisState()

    /** Analysis complete with result */
    data class Result(
        val detectionResult: DetectionResult
    ) : AnalysisState()

    /** Error occurred */
    data class Error(
        val message: String
    ) : AnalysisState()

    val isAnalyzing: Boolean
        get() = this is Processing

    val hasResult: Boolean
        get() = this is Result
}

/**
 * Performance metrics for the detection pipeline.
 */
data class PerformanceMetrics(
    val averageFps: Float = 0f,
    val averageProcessingTimeMs: Long = 0L,
    val framesProcessed: Int = 0,
    val faceDetectionRate: Float = 0f,
    val memoryUsageMb: Float = 0f
) {
    companion object {
        val EMPTY = PerformanceMetrics()
    }
}