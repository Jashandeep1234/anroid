package com.sentinel.util

import android.util.Log
import java.util.concurrent.TimeUnit

/**
 * Monitors and tracks performance metrics for the detection pipeline.
 */
class PerformanceMonitor {

    private val frameTimes = mutableListOf<Long>()
    private val processingTimes = mutableListOf<Long>()
    private val memorySamples = mutableListOf<Long>()

    private var startTime = 0L
    private var lastFrameTime = 0L
    private var totalFrames = 0
    private var droppedFrames = 0

    private val maxSamples = 100

    companion object {
        private const val TAG = "PerformanceMonitor"

        // Performance thresholds
        private const val TARGET_FPS = 15f
        private const val MAX_PROCESSING_TIME_MS = 100L
        private const val MAX_MEMORY_MB = 500L
    }

    /**
     * Start performance monitoring session.
     */
    fun startSession() {
        startTime = System.currentTimeMillis()
        lastFrameTime = startTime
        frameTimes.clear()
        processingTimes.clear()
        memorySamples.clear()
        totalFrames = 0
        droppedFrames = 0
    }

    /**
     * Record frame processing start.
     */
    fun startFrame() {
        lastFrameTime = System.nanoTime()
    }

    /**
     * Record frame processing completion.
     */
    fun endFrame(processingTimeMs: Long) {
        val frameTime = System.nanoTime() - lastFrameTime
        val frameTimeMs = TimeUnit.NANOSECONDS.toMillis(frameTime)

        synchronized(frameTimes) {
            frameTimes.add(frameTimeMs)
            if (frameTimes.size > maxSamples) {
                frameTimes.removeAt(0)
            }
        }

        synchronized(processingTimes) {
            processingTimes.add(processingTimeMs)
            if (processingTimes.size > maxSamples) {
                processingTimes.removeAt(0)
            }
        }

        totalFrames++

        // Record memory
        val runtime = Runtime.getRuntime()
        val usedMemory = (runtime.totalMemory() - runtime.freeMemory()) / (1024 * 1024)
        synchronized(memorySamples) {
            memorySamples.add(usedMemory)
            if (memorySamples.size > maxSamples) {
                memorySamples.removeAt(0)
            }
        }
    }

    /**
     * Record dropped frame.
     */
    fun recordDroppedFrame() {
        droppedFrames++
    }

    /**
     * Get current FPS.
     */
    fun getCurrentFps(): Float {
        if (frameTimes.isEmpty()) return 0f

        val avgFrameTime = frameTimes.average()
        return if (avgFrameTime > 0) 1000f / avgFrameTime.toFloat() else 0f
    }

    /**
     * Get average processing time in milliseconds.
     */
    fun getAverageProcessingTime(): Long {
        if (processingTimes.isEmpty()) return 0L
        return processingTimes.average().toLong()
    }

    /**
     * Get average memory usage in MB.
     */
    fun getAverageMemoryUsage(): Long {
        if (memorySamples.isEmpty()) return 0L
        return memorySamples.average().toLong()
    }

    /**
     * Get performance statistics.
     */
    fun getStats(): PerformanceStats {
        val fps = getCurrentFps()
        val avgProcessing = getAverageProcessingTime()
        val avgMemory = getAverageMemoryUsage()

        val fpsRating = when {
            fps >= TARGET_FPS -> Rating.GOOD
            fps >= TARGET_FPS * 0.7f -> Rating.MODERATE
            else -> Rating.POOR
        }

        val processingRating = when {
            avgProcessing <= MAX_PROCESSING_TIME_MS * 0.5 -> Rating.GOOD
            avgProcessing <= MAX_PROCESSING_TIME_MS -> Rating.MODERATE
            else -> Rating.POOR
        }

        val memoryRating = when {
            avgMemory <= MAX_MEMORY_MB * 0.5 -> Rating.GOOD
            avgMemory <= MAX_MEMORY_MB -> Rating.MODERATE
            else -> Rating.POOR
        }

        return PerformanceStats(
            fps = fps,
            avgProcessingTimeMs = avgProcessing,
            avgMemoryMb = avgMemory,
            totalFrames = totalFrames,
            droppedFrames = droppedFrames,
            fpsRating = fpsRating,
            processingRating = processingRating,
            memoryRating = memoryRating
        )
    }

    /**
     * Check if performance is acceptable.
     */
    fun isPerformanceAcceptable(): Boolean {
        val stats = getStats()
        return stats.fpsRating != Rating.POOR &&
               stats.processingRating != Rating.POOR &&
               stats.memoryRating != Rating.POOR
    }

    /**
     * Get performance recommendations.
     */
    fun getRecommendations(): List<String> {
        val stats = getStats()
        val recommendations = mutableListOf<String>()

        if (stats.fps < TARGET_FPS) {
            recommendations.add("Consider reducing frame resolution for better FPS")
        }
        if (stats.avgProcessingTimeMs > MAX_PROCESSING_TIME_MS) {
            recommendations.add("Processing time exceeds target - consider model optimization")
        }
        if (stats.avgMemoryMb > MAX_MEMORY_MB) {
            recommendations.add("High memory usage - check for memory leaks")
        }

        return recommendations
    }

    /**
     * Log performance stats.
     */
    fun logStats() {
        val stats = getStats()
        Log.d(TAG, """
            Performance Stats:
            - FPS: ${String.format("%.1f", stats.fps)} (${stats.fpsRating})
            - Avg Processing: ${stats.avgProcessingTimeMs}ms (${stats.processingRating})
            - Avg Memory: ${stats.avgMemoryMb}MB (${stats.memoryRating})
            - Total Frames: ${stats.totalFrames}
            - Dropped Frames: ${stats.droppedFrames}
        """.trimIndent())
    }

    enum class Rating {
        GOOD, MODERATE, POOR
    }

    data class PerformanceStats(
        val fps: Float,
        val avgProcessingTimeMs: Long,
        val avgMemoryMb: Long,
        val totalFrames: Int,
        val droppedFrames: Int,
        val fpsRating: Rating,
        val processingRating: Rating,
        val memoryRating: Rating
    )
}