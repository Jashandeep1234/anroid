#pragma once

#include <vector>
#include <string>
#include <deque>
#include <mutex>

namespace sentinel {

/**
 * Fused detection result with confidence and signals.
 */
struct FusedResult {
    float confidence;           // Overall confidence (0-1)
    std::vector<float> signals; // Individual signal scores
    std::string explanation;    // Uncertainty explanation
};

/**
 * Signal fusion engine for combining multiple detection signals.
 * Implements weighted averaging with temporal smoothing.
 */
class SignalFusion {
public:
    SignalFusion();
    ~SignalFusion();

    bool initialize();
    void release();

    /**
     * Fuse raw detection signals into combined confidence.
     * @param rawSignals Raw signals from model [facial, temporal, biological, texture]
     * @param frameCount Current frame count for temporal context
     * @return Fused signal values
     */
    std::vector<float> fuse(const std::vector<float>& rawSignals, int frameCount);

    /**
     * Compute final confidence score from fused signals.
     * @param signals Fused signal values
     * @return Confidence score (0-1)
     */
    float computeConfidence(const std::vector<float>& signals);

    /**
     * Generate uncertainty explanation.
     */
    std::string getUncertaintyExplanation() const;

    /**
     * Reset fusion state.
     */
    void reset();

    /**
     * Set signal weights.
     */
    void setWeights(const std::vector<float>& weights);

    /**
     * Set smoothing window size.
     */
    void setSmoothingWindow(int size);

private:
    bool initialized_;

    // Signal weights (configurable)
    std::vector<float> weights_;

    // Temporal smoothing
    int smoothingWindow_;
    std::deque<std::vector<float>> signalHistory_;

    // Cached values for explanation
    std::vector<float> lastFusedSignals_;
    int lastFrameCount_;

    // Apply exponential moving average
    std::vector<float> applyEMA(const std::vector<float>& current, const std::vector<float>& previous);

    // Apply weighted average
    float weightedAverage(const std::vector<float>& values, const std::vector<float>& weights);

    // Calculate signal variance (for uncertainty)
    float calculateVariance(const std::vector<float>& values);
};

} // namespace sentinel