#include "signal_fusion.h"
#include <android/log.h>
#include <algorithm>
#include <cmath>
#include <numeric>

#define LOG_TAG "SignalFusion"
#define LOGD(...) __android_log_print(ANDROID_LOG_DEBUG, LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

namespace sentinel {

SignalFusion::SignalFusion()
    : initialized_(false)
    , smoothingWindow_(10)
    , lastFrameCount_(0) {
    // Default weights: facial consistency most important
    weights_ = {0.35f, 0.30f, 0.20f, 0.15f};
    lastFusedSignals_.resize(4, 0.5f);
}

SignalFusion::~SignalFusion() {
    release();
}

bool SignalFusion::initialize() {
    if (initialized_) {
        return true;
    }

    signalHistory_.clear();
    lastFusedSignals_.assign(4, 0.5f);
    lastFrameCount_ = 0;

    initialized_ = true;
    LOGD("SignalFusion initialized with weights: %.2f, %.2f, %.2f, %.2f",
         weights_[0], weights_[1], weights_[2], weights_[3]);
    return true;
}

void SignalFusion::release() {
    signalHistory_.clear();
    initialized_ = false;
    LOGD("SignalFusion released");
}

std::vector<float> SignalFusion::fuse(const std::vector<float>& rawSignals, int frameCount) {
    std::vector<float> fused(4, 0.5f);

    if (!initialized_) {
        LOGE("SignalFusion not initialized");
        return fused;
    }

    if (rawSignals.size() < 4) {
        LOGE("Invalid signal count: %zu", rawSignals.size());
        return fused;
    }

    // Apply temporal smoothing if we have history
    if (!signalHistory_.empty()) {
        auto previous = signalHistory_.back();
        fused = applyEMA(rawSignals, previous);
    } else {
        fused = rawSignals;
    }

    // Add to history
    signalHistory_.push_back(fused);
    if (static_cast<int>(signalHistory_.size()) > smoothingWindow_) {
        signalHistory_.pop_front();
    }

    // Store for explanation
    lastFusedSignals_ = fused;
    lastFrameCount_ = frameCount;

    return fused;
}

float SignalFusion::computeConfidence(const std::vector<float>& signals) {
    if (signals.size() < 4) {
        return 0.5f;
    }

    // Weighted combination
    float rawScore = weightedAverage(signals, weights_);

    // Apply sigmoid calibration for better separation
    // Center around 0.5, amplify differences
    float centered = (rawScore - 0.5f) * 3.0f;
    float confidence = 1.0f / (1.0f + std::exp(-centered));

    // Apply temporal consistency bonus
    if (signalHistory_.size() >= 3) {
        float variance = calculateVariance(signals);
        // Lower variance = more consistent = higher confidence in the score
        float consistencyBonus = (1.0f - variance) * 0.1f;

        // Apply bonus towards current score direction
        if (confidence > 0.5f) {
            confidence = std::min(1.0f, confidence + consistencyBonus);
        } else {
            confidence = std::max(0.0f, confidence - consistencyBonus);
        }
    }

    return confidence;
}

std::string SignalFusion::getUncertaintyExplanation() const {
    if (lastFusedSignals_.empty()) {
        return "No analysis performed yet";
    }

    std::vector<std::string> concerns;
    std::vector<std::string> strengths;

    // Analyze individual signals
    struct SignalInfo {
        float value;
        std::string name;
    };

    std::vector<SignalInfo> signalInfo = {
        {lastFusedSignals_[0], "facial consistency"},
        {lastFusedSignals_[1], "temporal coherence"},
        {lastFusedSignals_[2], "biological signals"},
        {lastFusedSignals_[3], "texture analysis"}
    };

    for (const auto& info : signalInfo) {
        if (info.value < 0.35f) {
            concerns.push_back("Low " + info.name);
        } else if (info.value > 0.65f) {
            strengths.push_back("Strong " + info.name);
        }
    }

    // Check for signal disagreement
    float variance = calculateVariance(lastFusedSignals_);
    if (variance > 0.15f) {
        concerns.push_back("high signal variance");
    }

    // Check temporal stability
    if (signalHistory_.size() >= 3) {
        bool stable = true;
        for (size_t i = 1; i < signalHistory_.size(); ++i) {
            for (size_t j = 0; j < 4; ++j) {
                if (std::abs(signalHistory_[i][j] - signalHistory_[i-1][j]) > 0.2f) {
                    stable = false;
                    break;
                }
            }
        }
        if (!stable) {
            concerns.push_back("unstable readings over time");
        }
    }

    // Build explanation
    std::string explanation;

    if (concerns.empty() && strengths.empty()) {
        explanation = "All detection signals appear neutral. Insufficient data for confident assessment.";
    } else if (!strengths.empty() && concerns.empty()) {
        explanation = "Strong indicators of authenticity detected. " +
                      std::accumulate(strengths.begin(), strengths.end(), std::string(),
                          [](const std::string& a, const std::string& b) {
                              return a.empty() ? b : a + ", " + b;
                          }) + ".";
    } else if (!concerns.empty()) {
        explanation = "Potential manipulation detected. Concerns: " +
                      std::accumulate(concerns.begin(), concerns.end(), std::string(),
                          [](const std::string& a, const std::string& b) {
                              return a.empty() ? b : a + ", " + b;
                          }) + ".";
    }

    return explanation;
}

void SignalFusion::reset() {
    signalHistory_.clear();
    lastFusedSignals_.assign(4, 0.5f);
    lastFrameCount_ = 0;
    LOGD("SignalFusion reset");
}

void SignalFusion::setWeights(const std::vector<float>& weights) {
    if (weights.size() == weights_.size()) {
        weights_ = weights;
        // Normalize weights
        float sum = std::accumulate(weights_.begin(), weights_.end(), 0.0f);
        if (sum > 0) {
            for (auto& w : weights_) {
                w /= sum;
            }
        }
    }
}

void SignalFusion::setSmoothingWindow(int size) {
    smoothingWindow_ = std::max(1, size);
    while (static_cast<int>(signalHistory_.size()) > smoothingWindow_) {
        signalHistory_.pop_front();
    }
}

std::vector<float> SignalFusion::applyEMA(
    const std::vector<float>& current,
    const std::vector<float>& previous) {

    std::vector<float> smoothed(4);
    float alpha = 0.3f; // EMA smoothing factor

    for (size_t i = 0; i < 4; ++i) {
        smoothed[i] = alpha * current[i] + (1.0f - alpha) * previous[i];
    }

    return smoothed;
}

float SignalFusion::weightedAverage(
    const std::vector<float>& values,
    const std::vector<float>& weights) {

    if (values.size() != weights.size() || values.empty()) {
        return 0.5f;
    }

    float sum = 0.0f;
    for (size_t i = 0; i < values.size(); ++i) {
        sum += values[i] * weights[i];
    }

    return sum;
}

float SignalFusion::calculateVariance(const std::vector<float>& values) {
    if (values.empty()) {
        return 0.0f;
    }

    float mean = std::accumulate(values.begin(), values.end(), 0.0f) / values.size();
    float variance = 0.0f;

    for (const auto& val : values) {
        float diff = val - mean;
        variance += diff * diff;
    }

    return variance / values.size();
}

} // namespace sentinel